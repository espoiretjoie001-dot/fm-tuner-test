package com.radiotunertest

import android.app.Activity
import android.os.Bundle
import android.content.Context
import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.content.pm.PackageManager
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {

    private lateinit var report: TextView

    private val fmPackages = listOf(
        "com.miui.fm",
        "com.android.fmradio",
        "com.mediatek.fmradio",
        "com.miui.fmservice"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
            setBackgroundColor(0xFF101827.toInt())
        }

        val title = TextView(this).apply {
            text = "FM Tuner Test"
            textSize = 27f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(8, 20, 8, 20)
        }

        val description = TextView(this).apply {
            text = "أداة تشخيص مستقبل راديو FM"
            textSize = 17f
            gravity = Gravity.CENTER
            setTextColor(0xFFB8C7DA.toInt())
        }

        report = TextView(this).apply {
            textSize = 15f
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(12, 20, 12, 20)
        }

        val scanButton = Button(this).apply {
            text = "إعادة الفحص"
            setOnClickListener { scanDevice() }
        }

        val openButton = Button(this).apply {
            text = "فتح تطبيق FM الأصلي"
            setOnClickListener { openFmApp() }
        }

        layout.addView(title)
        layout.addView(description)
        layout.addView(scanButton)
        layout.addView(openButton)
        layout.addView(report)

        val scroll = ScrollView(this)
        scroll.addView(layout)
        setContentView(scroll)

        scanDevice()
    }

    private fun scanDevice() {
        val result = StringBuilder()

        result.append("نتائج فحص الجهاز\n\n")

        val fmFeature = packageManager.hasSystemFeature(
            "android.hardware.radio.fm"
        )

        result.append("خاصية FM في النظام: ")
        result.append(if (fmFeature) "موجودة" else "غير معلنة")
        result.append("\n\n")

        val audioManager =
            getSystemService(Context.AUDIO_SERVICE) as AudioManager

        val devices = audioManager.getDevices(
            AudioManager.GET_DEVICES_OUTPUTS
        )

        var wiredFound = false

        result.append("فحص مخارج الصوت:\n")

        for (device in devices) {
            val typeName = when (device.type) {
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES ->
                    "سماعات سلكية"

                AudioDeviceInfo.TYPE_WIRED_HEADSET ->
                    "سماعة سلكية بميكروفون"

                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ->
                    "Bluetooth"

                AudioDeviceInfo.TYPE_BUILTIN_SPEAKER ->
                    "مكبر الهاتف"

                else -> "نوع آخر: ${device.type}"
            }

            result.append("• $typeName\n")

            if (
                device.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                device.type == AudioDeviceInfo.TYPE_WIRED_HEADSET
            ) {
                wiredFound = true
            }
        }

        result.append("\nالسماعات السلكية: ")
        result.append(if (wiredFound) "تم اكتشافها" else "غير مكتشفة")
        result.append("\n\n")

        result.append("فحص تطبيقات FM:\n")

        var appFound = false

        for (pkg in fmPackages) {
            try {
                packageManager.getPackageInfo(pkg, 0)
                result.append("• $pkg : موجود\n")
                appFound = true
            } catch (e: PackageManager.NameNotFoundException) {
                result.append("• $pkg : غير موجود أو غير ظاهر\n")
            }
        }

        result.append("\n")

        val radioIntent = Intent(Intent.ACTION_MAIN)
        radioIntent.addCategory("android.intent.category.APP_RADIO")

        val radioApps = packageManager.queryIntentActivities(
            radioIntent,
            PackageManager.MATCH_DEFAULT_ONLY
        )

        result.append("تطبيقات تستجيب لفئة APP_RADIO: ")
        result.append(radioApps.size)
        result.append("\n\n")

        if (appFound || radioApps.isNotEmpty()) {
            result.append("تم العثور على مؤشر لوجود تطبيق FM.")
        } else {
            result.append("لم يتم العثور على تطبيق FM معروف.")
        }

        result.append(
            "\n\nملاحظة: هذه الفحوصات تشخيصية فقط، " +
            "ولا تثبت وحدها وجود شريحة FM أو إمكانية التحكم بها."
        )

        report.text = result.toString()
    }

    private fun openFmApp() {
        for (pkg in fmPackages) {
            val launchIntent =
                packageManager.getLaunchIntentForPackage(pkg)

            if (launchIntent != null) {
                startActivity(launchIntent)
                return
            }
        }

        val radioIntent = Intent(Intent.ACTION_MAIN)
        radioIntent.addCategory("android.intent.category.APP_RADIO")

        val activities = packageManager.queryIntentActivities(
            radioIntent,
            PackageManager.MATCH_DEFAULT_ONLY
        )

        if (activities.isNotEmpty()) {
            val info = activities[0].activityInfo
            val intent = Intent(Intent.ACTION_MAIN)
            intent.setClassName(info.packageName, info.name)
            startActivity(intent)
        } else {
            Toast.makeText(
                this,
                "لم يتم العثور على تطبيق FM قابل للفتح",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
