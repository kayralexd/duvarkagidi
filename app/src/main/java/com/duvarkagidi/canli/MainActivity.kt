package com.duvarkagidi.canli

import android.Manifest
import android.app.Activity
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.duvarkagidi.canli.data.City
import com.duvarkagidi.canli.data.DeviceLocation
import com.duvarkagidi.canli.settings.AppSettings
import com.duvarkagidi.canli.settings.TestSettings
import com.duvarkagidi.canli.settings.WeatherUpdater
import com.duvarkagidi.canli.ui.CityActivity
import com.duvarkagidi.canli.ui.SceneActivity
import com.duvarkagidi.canli.ui.TestActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** Ana ekran: konum, hava, sahne, akıcılık, duvar kâğıdını ayarlama ve test ekranı. */
class MainActivity : Activity() {
    private lateinit var cityText: TextView
    private lateinit var weatherText: TextView
    private lateinit var testNote: TextView
    private lateinit var sceneButton: Button
    private lateinit var locationBox: CheckBox
    private val appPrefs by lazy { AppSettings.prefs(this) }
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> runOnUiThread { updateUi() } }
    private var updatingUi = false
    private var pad = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pad = (20 * resources.displayMetrics.density).toInt()

        // Tablette taşmayı önle: ekran genişliği 600dp'yi aşarsa içeriği kısıtla
        val screenW = resources.displayMetrics.widthPixels
        val maxW = minOf(screenW, (600 * resources.displayMetrics.density).toInt())
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad + pad / 2)
        }
        layout.addView(TextView(this).apply {
            text = "Tuğçe hocama"
            textSize = 22f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            gravity = android.view.Gravity.CENTER
            setPadding(0, 0, 0, pad / 3)
        }, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        layout.addView(TextView(this).apply {
            setText(R.string.intro)
            textSize = 15f
            setPadding(0, 0, 0, pad / 2)
        }, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        layout.addView(button(getString(R.string.set_wallpaper)) { openWallpaperPicker() })

        // Konum ve hava
        layout.addView(header("Konum ve hava"))
        cityText = TextView(this).apply { textSize = 19f }
        layout.addView(cityText)
        weatherText = TextView(this).apply { textSize = 14f; setPadding(0, pad / 5, 0, pad / 3) }
        layout.addView(weatherText)
        locationBox = CheckBox(this).apply {
            text = "Konumumu kullan (yaklaşık konum)"
            setOnCheckedChangeListener { _, checked -> if (!updatingUi) onLocationToggled(checked) }
        }
        layout.addView(locationBox)
        layout.addView(button("Şehri elle seç") { startActivity(Intent(this, CityActivity::class.java)) })
        layout.addView(button("Havayı şimdi yenile") { refreshNow() })

        // Görünüm
        layout.addView(header("Görünüm"))
        sceneButton = button("Sahne") { startActivity(Intent(this, SceneActivity::class.java)) }
        layout.addView(sceneButton)

        // Akıcılık ve pil
        layout.addView(header("Akıcılık ve pil"))
        val group = RadioGroup(this)
        val options = listOf(30 to "Akıcı (30 kare/sn)", 20 to "Dengeli (20 kare/sn)", 12 to "Pil dostu (12 kare/sn)")
        val current = AppSettings.fps(appPrefs)
        for ((fps, label) in options) {
            group.addView(RadioButton(this).apply {
                id = View.generateViewId()
                text = label
                isChecked = fps == current
                setOnClickListener { AppSettings.setFps(this@MainActivity, fps) }
            })
        }
        layout.addView(group)
        layout.addView(note("Duvar kâğıdı yalnızca ekran görünürken çizilir. Pil tasarrufu modunda kendiliğinden yavaşlar."))

        // Test
        layout.addView(header("Deneme"))
        layout.addView(button("Test ekranı") { startActivity(Intent(this, TestActivity::class.java)) })
        testNote = note("Test modu açık: duvar kâğıdı gerçek hava yerine test ekranındaki ayarları gösteriyor.")
        layout.addView(testNote)

        layout.addView(note("Hava verisi: Open-Meteo.com").apply { gravity = Gravity.CENTER; setPadding(0, pad, 0, 0) })
        // Tablette: içerik maxW genişliğinde, ortada
        val wrapper = android.widget.FrameLayout(this).apply {
            addView(layout, android.widget.FrameLayout.LayoutParams(maxW, WRAP_CONTENT, Gravity.CENTER_HORIZONTAL))
        }
        setContentView(ScrollView(this).apply {
            addView(wrapper, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        })
    }

    override fun onResume() {
        super.onResume()
        appPrefs.registerOnSharedPreferenceChangeListener(listener)
        updateUi()
        // Konum açıksa ve izin hâlâ varsa konumu sessizce tazele
        if (AppSettings.useLocation(appPrefs)) {
            if (DeviceLocation.hasPermission(this)) locate(silent = true)
            else AppSettings.setUseLocation(this, false)
        }
        WeatherUpdater.refreshIfNeeded(this)
    }

    override fun onPause() {
        super.onPause()
        appPrefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    private fun onLocationToggled(checked: Boolean) {
        if (!checked) {
            AppSettings.setUseLocation(this, false)
            return
        }
        if (DeviceLocation.hasPermission(this)) locate(silent = false)
        else requestPermissions(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION), REQ_LOCATION)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQ_LOCATION) return
        if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            locate(silent = false)
        } else {
            AppSettings.setUseLocation(this, false)
            updateUi()
            Toast.makeText(this, "Konum izni verilmedi. Şehir seçimi kullanılmaya devam ediyor.", Toast.LENGTH_LONG).show()
        }
    }

    /** Konumu bul, yer adını çöz, şehir olarak kaydet. */
    private fun locate(silent: Boolean) {
        if (!silent) weatherText.text = "Konum bulunuyor…"
        DeviceLocation.request(this) { loc ->
            if (loc == null) {
                if (!silent) {
                    Toast.makeText(this, "Konum bulunamadı. Konum servisinin açık olduğundan emin ol; şimdilik seçili şehir kullanılıyor.",
                        Toast.LENGTH_LONG).show()
                    AppSettings.setUseLocation(this, false)
                }
                updateUi()
                return@request
            }
            val lat = DeviceLocation.round(loc.latitude)
            val lon = DeviceLocation.round(loc.longitude)
            // Aynı yerdeysek (≈3 km) bir şey değiştirme
            if (AppSettings.useLocation(appPrefs) &&
                abs(AppSettings.latitude(appPrefs) - lat) < 0.03 && abs(AppSettings.longitude(appPrefs) - lon) < 0.03) {
                updateUi(); return@request
            }
            Thread {
                val city = DeviceLocation.placeName(applicationContext, lat, lon)
                    ?: City("Konumum", "", "", lat, lon, "")
                runOnUiThread {
                    AppSettings.saveCity(this, city.copy(timezone = ""))
                    AppSettings.setUseLocation(this, true)
                    WeatherUpdater.refreshIfNeeded(this, force = true)
                    updateUi()
                }
            }.start()
        }
    }

    private fun updateUi() {
        val p = appPrefs
        updatingUi = true
        locationBox.isChecked = AppSettings.useLocation(p)
        updatingUi = false
        cityText.text = (if (AppSettings.useLocation(p)) "📍 " else "") + AppSettings.cityLabel(p)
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

    private fun header(text: String) = TextView(this).apply {
        this.text = text
        textSize = 13f
        setTypeface(typeface, Typeface.BOLD)
        setTextColor(0xFF3D7BD9.toInt())
        setPadding(0, pad, 0, pad / 4)
    }

    private fun note(text: String) = TextView(this).apply {
        this.text = text
        textSize = 12f
        alpha = 0.8f
    }

    private fun button(label: String, onClick: () -> Unit) = Button(this).apply {
        text = label
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT)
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

    private companion object {
        const val REQ_LOCATION = 41
    }
}
