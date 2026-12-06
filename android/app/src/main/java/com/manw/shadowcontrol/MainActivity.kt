package com.manw.shadowcontrol

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var selectedInfo: TextView

    private val background = Color.rgb(10, 10, 12)
    private val panel = Color.rgb(25, 25, 29)
    private val red = Color.rgb(220, 35, 48)
    private val white = Color.rgb(245, 245, 245)
    private val muted = Color.rgb(170, 170, 178)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
    }

    private fun buildScreen() {
        val scroll = ScrollView(this).apply {
            setBackgroundColor(background)
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(28))
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        scroll.addView(root)
        setContentView(scroll)

        addText("🦅 MANW", 30f, red, true)
        addText("SHADOW CONTROL", 13f, muted, true)
        addText("إدارة أجهزتك الشخصية بموافقتك", 18f, white, true, 22)

        addPanel {
            addPanelText("حالة التطبيق", 18f, white, true)
            addPanelText("التطبيق يعمل محليًا. ربط الأجهزة والسيرفر لم يتم تفعيله بعد.", 14f, muted)
            addPanelText("الحالة: غير متصل بسيرفر", 14f, red, true)
        }

        addPanel {
            addPanelText("الأذونات", 18f, white, true)
            addPanelText("لن نطلب أي إذن إلا عند تشغيل الميزة المرتبطة به. ويمكنك سحب الإذن من إعدادات الهاتف.", 14f, muted)
            addPanelButton("تفعيل إشعارات MANW") { requestNotificationPermission() }
        }

        addPanel {
            addPanelText("مشاركة الصور والفيديوهات", 18f, white, true)
            addPanelText("اختر بنفسك الملفات التي تريد مشاركتها. الاختيار لا يرفع الملفات إلى أي خادم في هذه النسخة.", 14f, muted)
            addPanelButton("اختيار صورة أو فيديو") { openSystemPicker() }
            selectedInfo = addPanelText("لم يتم اختيار ملف بعد", 13f, muted)
        }

        addPanel {
            addPanelText("ربط جهاز", 18f, white, true)
            addPanelText("سيُضاف الاقتران الآمن برمز مؤقت بعد تجهيز الخادم. لا يوجد اتصال خفي أو تحكم دون موافقة.", 14f, muted)
            addPanelText("الاقتران: قيد التطوير", 13f, red, true)
        }

        addText("MANW • إصدار 0.1.0 • تحكم واضح وآمن", 12f, muted, false, 24)
    }

    private fun addPanel(content: LinearLayout.() -> Unit) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            setBackgroundColor(panel)
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(16) }
        root.addView(card, params)
        card.content()
    }

    private fun addText(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false,
        top: Int = 8
    ): TextView {
        val view = TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = Gravity.RIGHT
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, dp(top), 0, dp(4))
        }
        root.addView(view)
        return view
    }

    private fun LinearLayout.addPanelText(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false
    ): TextView {
        val view = TextView(this@MainActivity).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = Gravity.RIGHT
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, dp(5), 0, dp(5))
        }
        addView(view)
        return view
    }

    private fun addButton(label: String, action: () -> Unit) {
        val button = Button(this).apply {
            text = label
            setTextColor(white)
            setBackgroundColor(red)
            isAllCaps = false
            setOnClickListener { action() }
        }
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(10) }
        root.addView(button, params)
    }

    private fun LinearLayout.addPanelButton(label: String, action: () -> Unit) {
        val button = Button(this@MainActivity).apply {
            text = label
            setTextColor(white)
            setBackgroundColor(red)
            isAllCaps = false
            setOnClickListener { action() }
        }
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(10) }
        addView(button, params)
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < 33) {
            Toast.makeText(this, "إشعارات التطبيق لا تحتاج إذنًا منفصلًا على هذا الإصدار.", Toast.LENGTH_LONG).show()
            return
        }
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "إذن الإشعارات ممنوح بالفعل.", Toast.LENGTH_SHORT).show()
        } else {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 2101)
        }
    }

    private fun openSystemPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/*", "video/*"))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(intent, 2102)
    }

    @Deprecated("Uses the platform document picker for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 2102 && resultCode == RESULT_OK) {
            val uri: Uri = data?.data ?: return
            try {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: SecurityException) {
                // Some document providers issue a temporary grant only.
            }
            selectedInfo.text = "تم اختيار ملف محليًا. لم يتم رفعه أو إرساله."
            Toast.makeText(this, "تم الاختيار بنجاح", Toast.LENGTH_SHORT).show()
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
