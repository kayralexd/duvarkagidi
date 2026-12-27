package com.duvarkagidi.canli

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Önceki çalışmada yakalanan hata izini gösterir. */
class CrashActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val crash = intent.getStringExtra("crash") ?: "Hata metni bulunamadı."
        val dp = resources.displayMetrics.density
        val pad = (16 * dp).toInt()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFF1A0010.toInt())
            setPadding(pad, (40 * dp).toInt(), pad, pad)
        }

        root.addView(TextView(this).apply {
            text = "Uygulama çöktü"
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            setTextColor(0xFFFF6B6B.toInt())
        }, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).also { it.bottomMargin = pad / 2 })

        root.addView(TextView(this).apply {
            text = "Önceki oturumda yakalanan hata:"
            textSize = 13f
            setTextColor(0xFFCCCCCC.toInt())
        }, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).also { it.bottomMargin = pad / 2 })

        val crashText = TextView(this).apply {
            text = crash
            textSize = 11f
            setTextColor(0xFFFFDD99.toInt())
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
        }
        val scroll = ScrollView(this).apply {
            setBackgroundColor(0xFF0D0D0D.toInt())
            setPadding(pad / 2, pad / 2, pad / 2, pad / 2)
            addView(crashText)
        }
        root.addView(scroll, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f).also { it.bottomMargin = pad })

        val copyBtn = Button(this).apply {
            text = "Kopyala"
            isAllCaps = false
            textSize = 15f
            setTextColor(Color.WHITE)
            setBackgroundColor(0xFF5B8FE8.toInt())
            gravity = Gravity.CENTER
            setOnClickListener {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("crash", crash))
                Toast.makeText(this@CrashActivity, "Kopyalandı", Toast.LENGTH_SHORT).show()
            }
        }
        root.addView(copyBtn, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).also { it.bottomMargin = pad / 2 })

        root.addView(Button(this).apply {
            text = "Uygulamayı aç"
            isAllCaps = false
            textSize = 14f
            setTextColor(0xFFCCCCCC.toInt())
            setBackgroundColor(Color.TRANSPARENT)
            setOnClickListener {
                startActivity(android.content.Intent(this@CrashActivity, MainActivity::class.java).apply {
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP)
                })
                finish()
            }
        }, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))

        setContentView(root)
    }
}
