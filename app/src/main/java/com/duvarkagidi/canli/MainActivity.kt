package com.duvarkagidi.canli

import android.app.Activity
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.duvarkagidi.canli.settings.AppSettings
import com.duvarkagidi.canli.settings.TestSettings
import com.duvarkagidi.canli.settings.WeatherUpdater
import com.duvarkagidi.canli.ui.CityActivity
import com.duvarkagidi.canli.ui.SceneActivity
import com.duvarkagidi.canli.ui.TestActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/** Ana ekran: şehir, anlık hava, duvar kâğıdını ayarlama ve test ekranı. */
class MainActivity : Activity() {
    private lateinit var cityText: TextView
    private lateinit var weatherText: TextView
    private lateinit var testNote: TextView
    private lateinit var sceneButton: Button
    private val appPrefs by lazy { AppSettings.prefs(this) }
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> updateUi() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (24 * resources.displayMetrics.density).toInt()

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(pad, pad, pad, pad)
        }
        layout.addView(TextView(this).apply {
            setText(R.string.intro)
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, pad)
        })
        cityText = TextView(this).apply { textSize = 20f; gravity = Gravity.CENTER }
        layout.addView(cityText)
        weatherText = TextView(this).apply {
            textSize = 15f; gravity = Gravity.CENTER; setPadding(0, pad / 4, 0, pad / 2)
        }
        layout.addView(weatherText)

        sceneButton = button("Sahne") {
            startActivity(Intent(this, SceneActivity::class.java))
        }
        layout.addView(sceneButton)
        layout.addView(button("Şehri değiştir") {
            startActivity(Intent(this, CityActivity::class.java))
        })
        layout.addView(button("Havayı şimdi yenile") { refreshNow() })
        layout.addView(button(getString(R.string.set_wallpaper)) { openWallpaperPicker() })
        layout.addView(button("Test ekranı") {
            startActivity(Intent(this, TestActivity::class.java))
        })
        testNote = TextView(this).apply {
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, pad, 0, 0)
            text = "Test modu açık: duvar kâğıdı gerçek hava yerine test ekranındaki ayarları gösteriyor."
        }
        layout.addView(testNote)
        layout.addView(TextView(this).apply {
            textSize = 11f
            gravity = Gravity.CENTER
            setPadding(0, pad, 0, 0)
            text = "Hava verisi: Open-Meteo.com"
        })
        setContentView(ScrollView(this).apply { addView(layout) })
    }

    override fun onResume() {
        super.onResume()
        appPrefs.registerOnSharedPreferenceChangeListener(listener)
        updateUi()
        WeatherUpdater.refreshIfNeeded(this)
    }

    override fun onPause() {
        super.onPause()
        appPrefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    private fun updateUi() {
        val p = appPrefs
        cityText.text = AppSettings.cityLabel(p)
        sceneButton.text = "Sahne: ${AppSettings.scene(p).label} (değiştir)"
        weatherText.text = if (AppSettings.hasWeather(p)) {
            val ageMin = ((System.currentTimeMillis() - AppSettings.weatherTimeMs(p)) / 60_000L).toInt()
            val time = SimpleDateFormat("HH:mm", Locale("tr", "TR")).format(Date(AppSettings.weatherTimeMs(p)))
            "${AppSettings.temperature(p).roundToInt()}°C · ${AppSettings.weather(p).label} · " +
                "rüzgâr ${AppSettings.wind(p).roundToInt()} km/sa\n" +
                (if (ageMin < 1) "Az önce güncellendi" else "Son güncelleme $time ($ageMin dk önce)")
        } else {
            "Hava verisi henüz yok: açık hava gösteriliyor."
        }
        testNote.visibility = if (TestSettings.isEnabled(this)) View.VISIBLE else View.GONE
    }

    private fun refreshNow() {
        weatherText.text = "Hava verisi alınıyor…"
        WeatherUpdater.refreshIfNeeded(this, force = true) { ok ->
            runOnUiThread {
                if (!ok) Toast.makeText(this, "Hava verisi alınamadı. İnternet bağlantısını kontrol et.",
                    Toast.LENGTH_LONG).show()
                updateUi()
            }
        }
    }

    private fun button(label: String, onClick: () -> Unit) = Button(this).apply {
        text = label
        setOnClickListener { onClick() }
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
