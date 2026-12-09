package com.duvarkagidi.canli

import android.app.Activity
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.duvarkagidi.canli.settings.TestSettings
import com.duvarkagidi.canli.ui.TestActivity

/** Açılış ekranı: duvar kâğıdını ayarlama düğmesi. */
class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (24 * resources.displayMetrics.density).toInt()

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(pad, pad, pad, pad)
        }
        layout.addView(TextView(this).apply {
            setText(R.string.intro)
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, pad)
        })
        layout.addView(Button(this).apply {
            setText(R.string.set_wallpaper)
            setOnClickListener { openWallpaperPicker() }
        })
        layout.addView(Button(this).apply {
            text = "Test ekranı"
            setOnClickListener { startActivity(Intent(this@MainActivity, TestActivity::class.java)) }
        })
        testNote = TextView(this).apply {
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, pad, 0, 0)
            text = "Test modu açık: duvar kâğıdı test ekranındaki ayarları gösteriyor."
        }
        layout.addView(testNote)
        setContentView(layout)
    }

    private lateinit var testNote: TextView

    override fun onResume() {
        super.onResume()
        testNote.visibility = if (TestSettings.isEnabled(this)) View.VISIBLE else View.GONE
    }

    private fun openWallpaperPicker() {
        val direct = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(
            WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
            ComponentName(this, SceneWallpaperService::class.java)
        )
        try {
            startActivity(direct)
        } catch (e: Exception) {
            try {
                startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
            } catch (e2: Exception) {
                Toast.makeText(this, "Duvar kâğıdı seçici açılamadı", Toast.LENGTH_LONG).show()
            }
        }
    }
}
