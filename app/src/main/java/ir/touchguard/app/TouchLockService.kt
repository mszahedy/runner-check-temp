package ir.touchguard.app

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.Build
import android.os.IBinder
import android.view.*
import android.widget.*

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
        if (Build.VERSION.SDK_INT >= 23 && !android.provider.Settings.canDrawOverlays(this)) return
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        // Transparent full-screen touch interceptor: the app/video underneath remains visible.
        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.TRANSPARENT)
            isClickable = true
            isFocusable = true
        }

        val unlockBubble = Button(this).apply {
            text = "بازکردن"
            textSize = 12f
            isAllCaps = false
            setTextColor(Color.WHITE)
            setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(30, 41, 59)))
            setOnClickListener { showPinPanel(root) }
        }
        val bubbleSize = (64 * resources.displayMetrics.density).toInt()
        val bubbleParams = FrameLayout.LayoutParams(bubbleSize, (48 * resources.displayMetrics.density).toInt(), Gravity.TOP or Gravity.END).apply {
            topMargin = (48 * resources.displayMetrics.density).toInt()
            marginEnd = (12 * resources.displayMetrics.density).toInt()
        }
        root.addView(unlockBubble, bubbleParams)

        // Consume every touch that is not handled by the unlock control.
        root.setOnTouchListener { _, _ -> true }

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
        }
        overlay = root
        try {
            windowManager?.addView(root, params)
        } catch (_: Exception) {
            overlay = null
        }
    }

    private fun showPinPanel(root: FrameLayout) {
        if (root.findViewWithTag<View>("pin_panel") != null) return
        val panel = LinearLayout(this).apply {
            tag = "pin_panel"
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24, 20, 24, 20)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xEE0F172A.toInt())
                cornerRadius = 20f * resources.displayMetrics.density
                setStroke((1 * resources.displayMetrics.density).toInt(), 0xFF64748B.toInt())
            }
            isClickable = true
        }
        val title = TextView(this).apply {
            text = "قفل تاچ فعال است"
            textSize = 19f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        val pin = EditText(this).apply {
            hint = "رمز عبور"
            inputType = 2
            gravity = Gravity.CENTER
            textSize = 20f
            setSingleLine()
            setTextColor(Color.WHITE)
            setHintTextColor(0xFFCBD5E1.toInt())
        }
        val error = TextView(this).apply {
            setTextColor(0xFFFCA5A5.toInt())
            gravity = Gravity.CENTER
        }
        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val cancel = Button(this).apply {
            text = "لغو"
            isAllCaps = false
            setOnClickListener { root.removeView(panel) }
        }
        val unlock = Button(this).apply {
            text = "تأیید رمز"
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
        panel.addView(title, LinearLayout.LayoutParams(-1, -2))
        panel.addView(pin, LinearLayout.LayoutParams(-1, (54 * resources.displayMetrics.density).toInt()).apply { topMargin = 12 })
        panel.addView(error, LinearLayout.LayoutParams(-1, -2))
        actions.addView(cancel)
        actions.addView(unlock)
        panel.addView(actions, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 8 })
        val panelParams = FrameLayout.LayoutParams(
            (320 * resources.displayMetrics.density).toInt().coerceAtMost(resources.displayMetrics.widthPixels - 32),
            -2,
            Gravity.CENTER
        )
        root.addView(panel, panelParams)
        pin.requestFocus()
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
