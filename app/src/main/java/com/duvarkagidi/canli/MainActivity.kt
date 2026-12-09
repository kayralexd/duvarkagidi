package com.duvarkagidi.canli

import android.app.Activity
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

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
        setContentView(layout)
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
