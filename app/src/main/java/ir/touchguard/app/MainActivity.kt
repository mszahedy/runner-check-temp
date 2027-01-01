package ir.touchguard.app

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.graphics.Typeface
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("touchguard", MODE_PRIVATE) }
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = 0xFF101827.toInt()
        window.navigationBarColor = 0xFF101827.toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 36, 28, 36)
            setBackgroundColor(0xFF101827.toInt())
        }
        val title = TextView(this).apply {
            text = "TouchGuard"
            textSize = 30f
            setTextColor(0xFFFFFFFF.toInt())
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "قفل لمس صفحه با رمز شخصی"
            textSize = 17f
            setTextColor(0xFFCBD5E1.toInt())
            gravity = Gravity.CENTER
        }
        val pin = EditText(this).apply {
            hint = "رمز دلخواه (حداقل ۴ رقم)"
            inputType = 2
            textSize = 18f
            gravity = Gravity.CENTER
            setSingleLine()
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFF94A3B8.toInt())
        }
        val save = Button(this).apply { text = "ذخیره رمز" }
        status = TextView(this).apply {
            textSize = 14f
            setTextColor(0xFF93C5FD.toInt())
            gravity = Gravity.CENTER
        }
        val lock = Button(this).apply {
            text = "قفل کردن تاچ"
            textSize = 18f
            isAllCaps = false
            setOnClickListener {
                val saved = prefs.getString("pin", null)
                if (saved == null) {
                    Toast.makeText(this@MainActivity, "ابتدا رمز را ذخیره کن", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                    status.text = "اجازه نمایش روی برنامه‌ها را فعال کن و دوباره بزن."
                    return@setOnClickListener
                }
                startService(Intent(this@MainActivity, TouchLockService::class.java))
                moveTaskToBack(true)
            }
        }
        save.setOnClickListener {
            val value = pin.text.toString()
            if (value.length < 4) {
                pin.error = "رمز باید حداقل ۴ رقم باشد"
            } else {
                prefs.edit().putString("pin", value).apply()
                status.text = "رمز ذخیره شد. برای قفل، دکمه زیر را بزن."
                pin.text.clear()
            }
        }
        root.addView(title, LinearLayout.LayoutParams(-1, -2))
        root.addView(subtitle, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 12 })
        root.addView(pin, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 34 })
        root.addView(save, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 10 })
        root.addView(status, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 14 })
        root.addView(lock, LinearLayout.LayoutParams(-1, 58).apply { topMargin = 30 })
        setContentView(root)
        status.text = if (prefs.getString("pin", null) == null) "برای شروع یک رمز تعیین کن." else "رمز تنظیم شده است."
    }
}
