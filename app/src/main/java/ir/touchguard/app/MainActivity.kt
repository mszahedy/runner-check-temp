package ir.touchguard.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.*

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("touchguard", MODE_PRIVATE) }
    private lateinit var status: TextView
    private lateinit var pin: EditText
    private lateinit var confirmPin: EditText
    private lateinit var setupButton: Button
    private lateinit var lockButton: Button
    private lateinit var permissionButton: Button

    private val navy = Color.rgb(15, 23, 42)
    private val panel = Color.rgb(30, 41, 59)
    private val muted = Color.rgb(203, 213, 225)
    private val accent = Color.rgb(56, 189, 248)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = navy
        window.navigationBarColor = navy
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL
        buildScreen()
        refreshStatus()
    }

    private fun rounded(color: Int, radius: Float = 18f): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius * resources.displayMetrics.density
        }

    private fun buildScreen() {
        val scroll = ScrollView(this).apply { setBackgroundColor(navy) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(28), dp(24), dp(28))
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val mark = TextView(this).apply {
            text = "◉"
            textSize = 38f
            gravity = Gravity.CENTER
            setTextColor(accent)
            typeface = Typeface.DEFAULT_BOLD
        }
        val title = TextView(this).apply {
            text = "TouchGuard"
            textSize = 29f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
        }
        val subtitle = TextView(this).apply {
            text = "محافظ لمس صفحه"
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(muted)
        }
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(22))
            background = rounded(panel, 22f)
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val section = TextView(this).apply {
            text = "رمز ورود"
            textSize = 18f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
        }
        pin = EditText(this).apply {
            hint = "رمز دلخواه، حداقل ۴ رقم"
            inputType = 2
            textSize = 17f
            gravity = Gravity.CENTER
            setSingleLine()
            imeOptions = EditorInfo.IME_ACTION_NEXT
            setTextColor(Color.WHITE)
            setHintTextColor(muted)
            background = rounded(Color.rgb(51, 65, 85), 12f)
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        confirmPin = EditText(this).apply {
            hint = "تکرار رمز"
            inputType = 2
            textSize = 17f
            gravity = Gravity.CENTER
            setSingleLine()
            setTextColor(Color.WHITE)
            setHintTextColor(muted)
            background = rounded(Color.rgb(51, 65, 85), 12f)
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        setupButton = Button(this).apply {
            text = "ذخیره رمز"
            isAllCaps = false
            setOnClickListener { savePin() }
        }
        status = TextView(this).apply {
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(accent)
        }
        lockButton = Button(this).apply {
            text = "قفل کردن تاچ"
            textSize = 17f
            isAllCaps = false
            setOnClickListener { startLock() }
        }
        permissionButton = Button(this).apply {
            text = "بررسی مجوز نمایش روی برنامه‌ها"
            isAllCaps = false
            setOnClickListener { openOverlaySettings() }
        }
        val note = TextView(this).apply {
            text = "برای بازکردن قفل، رمز تعیین‌شده را وارد کن. این برنامه از یک لایه روی صفحه استفاده می‌کند."
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(muted)
        }

        root.addView(mark, lp(-1, -2))
        root.addView(title, lp(-1, -2))
        root.addView(subtitle, lp(-1, -2).apply { topMargin = dp(6); bottomMargin = dp(24) })
        card.addView(section, lp(-1, -2))
        card.addView(pin, lp(-1, dp(54)).apply { topMargin = dp(16) })
        card.addView(confirmPin, lp(-1, dp(54)).apply { topMargin = dp(10) })
        card.addView(setupButton, lp(-1, dp(52)).apply { topMargin = dp(12) })
        card.addView(status, lp(-1, -2).apply { topMargin = dp(14) })
        root.addView(card, lp(-1, -2))
        root.addView(lockButton, lp(-1, dp(58)).apply { topMargin = dp(22) })
        root.addView(permissionButton, lp(-1, dp(50)).apply { topMargin = dp(8) })
        root.addView(note, lp(-1, -2).apply { topMargin = dp(18) })
        scroll.addView(root)
        setContentView(scroll)
    }

    private fun savePin() {
        val value = pin.text.toString()
        val confirm = confirmPin.text.toString()
        if (value.length < 4 || value.any { !it.isDigit() }) {
            pin.error = "رمز باید حداقل ۴ رقم باشد"
            return
        }
        if (value != confirm) {
            confirmPin.error = "دو رمز یکسان نیستند"
            return
        }
        prefs.edit().putString("pin", value).apply()
        pin.text.clear()
        confirmPin.text.clear()
        refreshStatus("رمز با موفقیت ذخیره شد.")
    }

    private fun refreshStatus(message: String? = null) {
        val hasPin = !prefs.getString("pin", null).isNullOrBlank()
        status.text = message ?: if (hasPin) "رمز تنظیم شده است؛ آماده قفل کردن." else "برای شروع، یک رمز تعیین و ذخیره کن."
        setupButton.text = if (hasPin) "تغییر رمز" else "ذخیره رمز"
        confirmPin.visibility = View.VISIBLE
    }

    private fun openOverlaySettings() {
        if (Build.VERSION.SDK_INT >= 23) {
            try {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            } catch (_: Exception) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::status.isInitialized) {
            val allowed = Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(this)
            refreshStatus(if (allowed) null else "برای قفل‌کردن، مجوز نمایش روی برنامه‌ها لازم است.")
        }
    }

    private fun startLock() {
        if (prefs.getString("pin", null).isNullOrBlank()) {
            status.text = "ابتدا رمز را تعیین و ذخیره کن."
            return
        }
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            status.text = "ابتدا مجوز نمایش روی برنامه‌ها را فعال کن."
            openOverlaySettings()
            return
        }
        try {
            val intent = Intent(this, TouchLockService::class.java)
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
            window.decorView.postDelayed({ moveTaskToBack(true) }, 350)
        } catch (e: Exception) {
            status.text = "اجرای قفل ناموفق بود: ${e.localizedMessage ?: "خطای نامشخص"}"
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun lp(width: Int, height: Int) = LinearLayout.LayoutParams(width, height)
}