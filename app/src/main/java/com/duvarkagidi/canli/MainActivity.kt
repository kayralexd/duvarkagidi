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
import com.duvarkagidi.canli.ui.Ui
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** Ana ekran: konum, hava, sahne, akıcılık, duvar kâğıdı ayarı ve test ekranı. */
class MainActivity : Activity() {
    private lateinit var cityText: TextView
    private lateinit var tempText: TextView
    private lateinit var weatherText: TextView
    private lateinit var weatherDetailText: TextView
    private lateinit var testNote: TextView
    private lateinit var testSection: LinearLayout
    private lateinit var sceneText: TextView
    private lateinit var locationBox: CheckBox
    private val appPrefs by lazy { AppSettings.prefs(this) }
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> runOnUiThread { updateUi() } }
    private var updatingUi = false
    private lateinit var scrollRoot: ScrollView
    private var subtitleTapCount = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dark = Ui.isDark(this)
        val dp = resources.displayMetrics.density
        val p = (16 * dp).toInt()

        scrollRoot = Ui.centeredScroll(this, dark) {

            // ── Başlık ────────────────────────────────────────────────────
            addView(TextView(this@MainActivity).apply {
                text = "Tuğçe hocama"
                textSize = 26f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Ui.textPrimary(dark))
                gravity = Gravity.CENTER
            }, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).also {
                it.bottomMargin = (2 * dp).toInt()
            })
            addView(TextView(this@MainActivity).apply {
                text = "Canlı Manzara"
                textSize = 13f
                setTextColor(Ui.textSecondary(dark))
                gravity = Gravity.CENTER
                // 5 kez dokunulunca test bölümü açılır
                setOnClickListener {
                    subtitleTapCount++
                    if (subtitleTapCount >= 5) {
                        testSection.visibility = View.VISIBLE
                        subtitleTapCount = 0
                    }
                }
            }, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).also {
                it.bottomMargin = (20 * dp).toInt()
            })

            // ── Ana buton ─────────────────────────────────────────────────
            addView(Ui.primaryButton(this@MainActivity, getString(R.string.set_wallpaper), dark) {
                openWallpaperPicker()
            })

            // ── Konum ve hava kartı ───────────────────────────────────────
            addView(Ui.sectionHeader(this@MainActivity, "KONUM VE HAVA", dark))
            addView(Ui.card(this@MainActivity, dark) {
                cityText = TextView(this@MainActivity).apply {
                    textSize = 20f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Ui.textPrimary(dark))
                }
                addView(cityText, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))

                // Sıcaklık + hava satırı
                val tempRow = LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = android.view.Gravity.BOTTOM
                    setPadding(0, (8 * dp).toInt(), 0, (2 * dp).toInt())
                }
                tempText = TextView(this@MainActivity).apply {
                    textSize = 40f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Ui.textPrimary(dark))
                }
                weatherText = TextView(this@MainActivity).apply {
                    textSize = 16f
                    setTextColor(Ui.textSecondary(dark))
                    setPadding((10 * dp).toInt(), 0, 0, (6 * dp).toInt())
                }
                tempRow.addView(tempText)
                tempRow.addView(weatherText)
                addView(tempRow, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))

                // Rüzgâr + güncelleme zamanı
                weatherDetailText = TextView(this@MainActivity).apply {
                    textSize = 12f
                    setTextColor(Ui.textSecondary(dark))
                    setPadding(0, 0, 0, (10 * dp).toInt())
                }
                addView(weatherDetailText, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))

                locationBox = CheckBox(this@MainActivity).apply {
                    text = "Konumumu kullan (yaklaşık konum)"
                    setTextColor(Ui.textPrimary(dark))
                    setOnCheckedChangeListener { _, checked -> if (!updatingUi) onLocationToggled(checked) }
                    Ui.tintCompoundButton(this, Ui.accent(dark))
                }
                addView(locationBox)
                addView(Ui.secondaryButton(this@MainActivity, "Şehri elle seç", dark) {
                    startActivity(Intent(this@MainActivity, CityActivity::class.java))
                })
                // Biraz daha boşluk
                addView(Ui.secondaryButton(this@MainActivity, "Havayı şimdi yenile", dark) {
                    refreshNow()
                }.also { it.layoutParams = (it.layoutParams as LinearLayout.LayoutParams).also { lp -> lp.topMargin = (12 * dp).toInt() } })
            }, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))

            // ── Görünüm kartı ─────────────────────────────────────────────
            addView(Ui.sectionHeader(this@MainActivity, "GÖRÜNÜM", dark))
            addView(Ui.card(this@MainActivity, dark) {
                sceneText = TextView(this@MainActivity).apply {
                    textSize = 15f
                    setTextColor(Ui.textPrimary(dark))
                }
                addView(sceneText, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
                addView(Ui.secondaryButton(this@MainActivity, "Sahne seç", dark) {
                    startActivity(Intent(this@MainActivity, SceneActivity::class.java))
                })
            }, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))

            // ── Akıcılık kartı ────────────────────────────────────────────
            addView(Ui.sectionHeader(this@MainActivity, "AKICILIK VE P\u0130L", dark))
            addView(Ui.card(this@MainActivity, dark) {
                val group = RadioGroup(this@MainActivity)
                val options = listOf(
                    30 to "Akıcı (30 kare/sn)",
                    20 to "Dengeli (20 kare/sn)",
                    12 to "Pil dostu (12 kare/sn)"
                )
                val current = AppSettings.fps(appPrefs)
                for ((fps, label) in options) {
                    group.addView(RadioButton(this@MainActivity).apply {
                        id = View.generateViewId()
                        text = label
                        setTextColor(Ui.textPrimary(dark))
                        isChecked = fps == current
                        Ui.tintCompoundButton(this, Ui.accent(dark))
                        setOnClickListener { AppSettings.setFps(this@MainActivity, fps) }
                    })
                }
                addView(group)
                addView(TextView(this@MainActivity).apply {
                    text = "Duvar kâğıdı yalnızca ekran görünürken çizilir. Pil tasarrufu modunda kendiliğinden yavaşlar."
                    textSize = 12f
                    setTextColor(Ui.textSecondary(dark))
                    setPadding(0, (8 * dp).toInt(), 0, 0)
                }, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            }, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))

            // ── İthaf yazısı kartı ────────────────────────────────────────
            addView(Ui.sectionHeader(this@MainActivity, "DUVAR KÂĞIDI", dark))
            addView(Ui.card(this@MainActivity, dark) {
                val dedicBox = CheckBox(this@MainActivity).apply {
                    text = "\"Tuğçe hocama\" ithaf yazısını göster"
                    setTextColor(Ui.textPrimary(dark))
                    isChecked = AppSettings.showDedication(appPrefs)
                    setOnCheckedChangeListener { _, checked ->
                        AppSettings.setShowDedication(this@MainActivity, checked)
                    }
                }
                addView(dedicBox)
            }, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))

            // ── Test kartı (başlangıçta gizli, "Canlı Manzara"ya 5 kez dokununca açılır) ──
            val testHeader = Ui.sectionHeader(this@MainActivity, "DENEME", dark).also { it.visibility = View.GONE }
            addView(testHeader)
            val testCard = Ui.card(this@MainActivity, dark) {
                addView(Ui.secondaryButton(this@MainActivity, "Test ekranı", dark) {
                    startActivity(Intent(this@MainActivity, TestActivity::class.java))
                })
                testNote = TextView(this@MainActivity).apply {
                    text = "Test modu açık: duvar kâğıdı gerçek hava yerine test ekranındaki ayarları gösteriyor."
                    textSize = 12f
                    setTextColor(0xFFF59E0B.toInt())
                    setPadding(0, (8 * dp).toInt(), 0, 0)
                    visibility = View.GONE
                }
                addView(testNote, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            }
            testSection = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                visibility = View.GONE
                addView(testHeader.also { it.visibility = View.VISIBLE })
                addView(testCard, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            }
            addView(testSection, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))

            // ── Dipnot ────────────────────────────────────────────────────
            addView(TextView(this@MainActivity).apply {
                text = "Hava verisi: Open-Meteo.com"
                textSize = 11f
                setTextColor(Ui.textSecondary(dark))
                gravity = Gravity.CENTER
                setPadding(0, p, 0, 0)
            }, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        }

        setContentView(scrollRoot)
        Ui.applyInsets(this, scrollRoot)
    }

    override fun onResume() {
        super.onResume()
        appPrefs.registerOnSharedPreferenceChangeListener(listener)
        updateUi()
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
        if (!checked) { AppSettings.setUseLocation(this, false); return }
        if (DeviceLocation.hasPermission(this)) locate(silent = false)
        else requestPermissions(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION), REQ_LOCATION)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQ_LOCATION) return
        if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) locate(silent = false)
        else {
            AppSettings.setUseLocation(this, false)
            updateUi()
            Toast.makeText(this, "Konum izni verilmedi. Şehir seçimi kullanılmaya devam ediyor.", Toast.LENGTH_LONG).show()
        }
    }

    private fun locate(silent: Boolean) {
        if (!silent) weatherText.text = "Konum bulunuyor…"
        DeviceLocation.request(this) { loc ->
            if (loc == null) {
                if (!silent) {
                    Toast.makeText(this, "Konum bulunamadı. Şimdilik seçili şehir kullanılıyor.", Toast.LENGTH_LONG).show()
                    AppSettings.setUseLocation(this, false)
                }
                updateUi(); return@request
            }
            val lat = DeviceLocation.round(loc.latitude)
            val lon = DeviceLocation.round(loc.longitude)
            if (AppSettings.useLocation(appPrefs) &&
                abs(AppSettings.latitude(appPrefs) - lat) < 0.03 &&
                abs(AppSettings.longitude(appPrefs) - lon) < 0.03) {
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
        sceneText.text = "Seçili sahne: ${AppSettings.scene(p).label}"
        if (AppSettings.hasWeather(p)) {
            val ageMin = ((System.currentTimeMillis() - AppSettings.weatherTimeMs(p)) / 60_000L).toInt()
            val time = SimpleDateFormat("HH:mm", Locale("tr", "TR")).format(Date(AppSettings.weatherTimeMs(p)))
            tempText.text = "${AppSettings.temperature(p).roundToInt()}°"
            weatherText.text = AppSettings.weather(p).label
            weatherDetailText.text = "Rüzgâr ${AppSettings.wind(p).roundToInt()} km/sa · " +
                if (ageMin < 1) "az önce güncellendi" else "$time ($ageMin dk önce)"
        } else {
            tempText.text = "—"
            weatherText.text = "Veri yok"
            weatherDetailText.text = "Hava verisi bekleniyor…"
        }
        testNote.visibility = if (TestSettings.isEnabled(this)) View.VISIBLE else View.GONE
    }

    private fun refreshNow() {
        weatherText.text = "Hava verisi alınıyor…"
        WeatherUpdater.refreshIfNeeded(this, force = true) { ok ->
            runOnUiThread {
                if (!ok) Toast.makeText(this, "Hava verisi alınamadı.", Toast.LENGTH_LONG).show()
                updateUi()
            }
        }
    }

    private fun openWallpaperPicker() {
        val direct = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(
            WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
            ComponentName(this, SceneWallpaperService::class.java)
        )
        try { startActivity(direct) } catch (_: Exception) {
            try { startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)) } catch (_: Exception) {
                Toast.makeText(this, "Duvar kâğıdı seçici açılamadı", Toast.LENGTH_LONG).show()
            }
        }
    }

    private companion object { const val REQ_LOCATION = 41 }
}
