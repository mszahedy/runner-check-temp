package ir.touchguard.app

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.*
import android.widget.*
import android.graphics.Typeface

class TouchLockService : Service() {
    private var windowManager: WindowManager? = null
    private var overlay: View? = null
    private val prefs by lazy { getSharedPreferences("touchguard", Context.MODE_PRIVATE) }

    companion object {
        const val ACTION_LOCK = "ir.touchguard.app.ACTION_LOCK"
        private const val CHANNEL_ID = "touchguard_lock"
        private const val NOTIFICATION_ID = 71
    }

    override fun onCreate() {
        super.onCreate()
        startForeground(NOTIFICATION_ID, notification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_LOCK && overlay == null) showLock()
        return START_STICKY
    }

    private fun notification(): Notification {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL_ID, "قفل لمس", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val lockIntent = Intent(this, TouchLockService::class.java).setAction(ACTION_LOCK)
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0)
        val lockPendingIntent = PendingIntent.getService(this, 72, lockIntent, pendingFlags)
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL_ID) else Notification.Builder(this)
        return builder.setContentTitle("TouchGuard آماده است")
            .setContentText("برای قفل‌کردن لمس‌ها، دکمه «قفل تاچ» را بزن.")
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setOngoing(true)
            .addAction(android.R.drawable.ic_lock_lock, "قفل تاچ", lockPendingIntent)
            .build()
    }

    private fun showLock() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(32, 32, 32, 32)
            setBackgroundColor(0xF5101827.toInt())
            isClickable = true
            isFocusableInTouchMode = true
        }
        val title = TextView(this).apply {
            text = "تاچ قفل شده است"
            textSize = 26f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
        }
        val info = TextView(this).apply {
            text = "برای باز کردن صفحه، رمز خودت را وارد کن."
            textSize = 16f
            setTextColor(0xFFCBD5E1.toInt())
            gravity = Gravity.CENTER
        }
        val pin = EditText(this).apply {
            hint = "رمز عبور"
            inputType = 2
            gravity = Gravity.CENTER
            textSize = 22f
            setSingleLine()
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFF94A3B8.toInt())
        }
        val error = TextView(this).apply {
            setTextColor(0xFFFCA5A5.toInt())
            gravity = Gravity.CENTER
        }
        val unlock = Button(this).apply {
            text = "باز کردن قفل"
            isAllCaps = false
            setOnClickListener {
                if (pin.text.toString() == prefs.getString("pin", null)) {
                    removeOverlay()
                } else {
                    error.text = "رمز اشتباه است"
                    pin.text.clear()
                }
            }
        }
        root.addView(title, LinearLayout.LayoutParams(-1, -2))
        root.addView(info, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 18 })
        root.addView(pin, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 28 })
        root.addView(error, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 8 })
        root.addView(unlock, LinearLayout.LayoutParams(-1, 56).apply { topMargin = 18 })
        val flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_FULLSCREEN or
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }
        overlay = root
        try {
            windowManager?.addView(root, params)
            root.requestFocus()
        } catch (_: Exception) {
            overlay = null
        }
    }

    private fun removeOverlay() {
        try { overlay?.let { windowManager?.removeView(it) } } catch (_: Exception) {}
        overlay = null
    }

    override fun onDestroy() {
        removeOverlay()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
