package com.duvarkagidi.canli.ui

import android.app.Activity
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Point
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import com.duvarkagidi.canli.astro.SunCalc
import com.duvarkagidi.canli.scene.SceneState
import com.duvarkagidi.canli.scene.Weather
import com.duvarkagidi.canli.settings.AppSettings
import com.duvarkagidi.canli.settings.TestSettings
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

/**
 * Test ekranı: saat ve tarih kaydırıcısı, sıcaklık, hava durumu seçici
 * ve canlı önizleme. İstenirse ayarlar duvar kâğıdına da uygulanır.
 */
class TestActivity : Activity() {
    private val state = SceneState()
    private val sun = SunCalc()
    private val handler = Handler(Looper.getMainLooper())
    private val tr = Locale("tr", "TR")
    private val appPrefs by lazy { AppSettings.prefs(this) }
    /** Saatler seçili şehrin saat diliminde gösterilir */
    private val cityTz: TimeZone by lazy { AppSettings.timeZone(appPrefs) }
    private val hourFmt by lazy { SimpleDateFormat("HH:mm", tr).apply { timeZone = cityTz } }
    private val dateFmt by lazy { SimpleDateFormat("d MMMM yyyy", tr).apply { timeZone = cityTz } }

    private lateinit var preview: PreviewView
    private lateinit var weatherBadge: TextView
    private lateinit var infoText: TextView
    private lateinit var timeLabel: TextView
    private lateinit var dateLabel: TextView
    private lateinit var tempLabel: TextView
    private lateinit var windLabel: TextView
    private lateinit var windBar: SeekBar
    private lateinit var timeBar: SeekBar
    private lateinit var dateBar: SeekBar
    private lateinit var tempBar: SeekBar
    private lateinit var weatherSpinner: Spinner
    private lateinit var applyBox: CheckBox

    /** Gerçek zamanı mı izliyoruz, yoksa kaydırıcıyla seçilmiş zamanı mı */
    private var followNow = true
    private var updatingUi = false
    private val todayStart by lazy { Calendar.getInstance(cityTz).apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    } }

    private val ticker = object : Runnable {
        override fun run() {
            if (followNow) syncSlidersToNow()
            updateInfo()
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "Test ekranı"
        state.sceneId = AppSettings.scene(appPrefs)
        state.timeZone = AppSettings.timeZone(appPrefs)
        state.latitude = AppSettings.latitude(appPrefs)
        state.longitude = AppSettings.longitude(appPrefs)
        val dp = resources.displayMetrics.density
        val pad = (16 * dp).toInt()
        val landscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

        // Önizleme
        preview = PreviewView(this, state).apply { aspect = screenAspect() }
        weatherBadge = TextView(this).apply {
            setTextColor(Color.WHITE)
            setBackgroundColor(0x88000000.toInt())
            setPadding(pad / 2, pad / 4, pad / 2, pad / 4)
            textSize = 13f
        }
        val previewBox = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            addView(preview, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER))
            addView(weatherBadge, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT,
                Gravity.TOP or Gravity.START).apply { setMargins(pad / 2, pad / 2, 0, 0) })
        }

        // Kontroller
        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }
        controls.addView(Ui.topBar(this, "Test ekranı", Ui.isDark(this)),
            LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        infoText = TextView(this).apply { textSize = 14f; setPadding(0, 0, 0, pad / 2) }
        controls.addView(infoText)

        timeLabel = label(controls)
        timeBar = seekBar(controls, 24 * 60 - 1) { userChangedTime() }
        dateLabel = label(controls)
        dateBar = seekBar(controls, 364) { userChangedTime() }
        controls.addView(Button(this).apply {
            text = "Şimdiye dön"
            setOnClickListener { followNow = true; syncSlidersToNow(); onSettingsChanged() }
        }, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
        controls.addView(Button(this).apply {
            text = "Sürpriz göster"
            setOnClickListener { state.surpriseRequests++ }
        }, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))

        tempLabel = label(controls)
        tempBar = seekBar(controls, 50) { onSettingsChanged() }   // -15..35 °C

        label(controls).text = "Hava durumu"
        weatherSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@TestActivity, android.R.layout.simple_spinner_dropdown_item,
                Weather.entries.map { it.label })
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) = onSettingsChanged()
                override fun onNothingSelected(p: AdapterView<*>?) {}
            }
        }
        controls.addView(weatherSpinner)

        windLabel = label(controls)
        windBar = seekBar(controls, 80) { onSettingsChanged() }   // 0..80 km/sa

        applyBox = CheckBox(this).apply {
            text = "Bu ayarları duvar kâğıdında da göster"
            setPadding(0, pad / 2, 0, 0)
            setOnCheckedChangeListener { _, _ -> onSettingsChanged() }
        }
        controls.addView(applyBox)
        controls.addView(TextView(this).apply {
            textSize = 12f
            text = "İşaretliyken duvar kâğıdı seçtiğin saati ve havayı gösterir. " +
                "Gerçek zamana dönmek için işareti kaldır."
        })

        val scroll = ScrollView(this).apply { addView(controls) }

        // Dikeyde önizleme üstte, yatayda solda
        val root = LinearLayout(this)
        if (landscape) {
            root.orientation = LinearLayout.HORIZONTAL
            root.addView(previewBox, LinearLayout.LayoutParams(0, MATCH_PARENT, 1f))
            root.addView(scroll, LinearLayout.LayoutParams(0, MATCH_PARENT, 1f))
        } else {
            root.orientation = LinearLayout.VERTICAL
            val previewH = (resources.displayMetrics.heightPixels * 0.5f).toInt()
            root.addView(previewBox, LinearLayout.LayoutParams(MATCH_PARENT, previewH))
            root.addView(scroll, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        }
        setContentView(root)
        Ui.applyInsets(this, root)

        loadSaved()
    }

    override fun onResume() {
        super.onResume()
        handler.post(ticker)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(ticker)
    }

    private fun loadSaved() {
        updatingUi = true
        val p = TestSettings.prefs(this)
        val enabled = TestSettings.isEnabled(this)
        applyBox.isChecked = enabled
        val t = if (enabled) TestSettings.timeMs(p) else -1L
        followNow = t < 0
        if (followNow) syncSlidersToNow() else setSlidersTo(t)
        // Test kapalıysa gerçek havadan başla (veri yoksa açık hava)
        val real = AppSettings.hasWeather(appPrefs)
        val temp = when {
            enabled -> TestSettings.temperature(p)
            real -> AppSettings.temperature(appPrefs)
            else -> TestSettings.DEFAULT_TEMP
        }
        val weather = when {
            enabled -> TestSettings.weather(p)
            real -> AppSettings.weather(appPrefs)
            else -> Weather.CLEAR
        }
        val wind = when {
            enabled -> TestSettings.wind(p)
            real -> AppSettings.wind(appPrefs)
            else -> TestSettings.DEFAULT_WIND
        }
        tempBar.progress = (temp + 15f).roundToInt().coerceIn(0, 50)
        weatherSpinner.setSelection(weather.ordinal)
        windBar.progress = wind.roundToInt().coerceIn(0, 80)
        updatingUi = false
        onSettingsChanged()
    }

    private fun userChangedTime() {
        followNow = false
        onSettingsChanged()
    }

    /** Kontrollerden durumu oku, önizlemeye ve (istenirse) duvar kâğıdına uygula. */
    private fun onSettingsChanged() {
        if (updatingUi) return
        val selected = selectedTimeMs()
        state.timeOverrideMs = if (followNow) -1L else selected
        state.temperatureC = tempBar.progress - 15f
        state.weather = Weather.fromOrdinal(weatherSpinner.selectedItemPosition)
        state.windKmh = windBar.progress.toFloat()
        windLabel.text = "Rüzgâr: ${windBar.progress} km/sa"

        timeLabel.text = "Saat: " + hourFmt.format(Date(selected)) + if (followNow) "  (şimdi)" else ""
        dateLabel.text = "Tarih: " + dateFmt.format(Date(selected))
        tempLabel.text = "Sıcaklık: ${state.temperatureC.toInt()}°C" + when {
            state.temperatureC < 3f -> "  (kırağı)"
            state.temperatureC < 12f -> "  (soğuk tonlar)"
            else -> ""
        }
        weatherBadge.text = state.weather.label
        updateInfo()

        TestSettings.save(this, applyBox.isChecked, state.timeOverrideMs,
            state.temperatureC, state.weather, state.windKmh)
    }

    private fun selectedTimeMs(): Long {
        val c = todayStart.clone() as Calendar
        c.add(Calendar.DAY_OF_YEAR, dateBar.progress - 182)
        c.set(Calendar.HOUR_OF_DAY, timeBar.progress / 60)
        c.set(Calendar.MINUTE, timeBar.progress % 60)
        return c.timeInMillis
    }

    private fun syncSlidersToNow() = setSlidersTo(System.currentTimeMillis())

    private fun setSlidersTo(ms: Long) {
        val was = updatingUi
        updatingUi = true
        val c = Calendar.getInstance(cityTz).apply { timeInMillis = ms }
        timeBar.progress = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
        val days = ((startOfDay(ms) - todayStart.timeInMillis) / 86_400_000.0).roundToInt()
        dateBar.progress = (days + 182).coerceIn(0, 364)
        updatingUi = was
        if (!was) {
            timeLabel.text = "Saat: " + hourFmt.format(Date(ms)) + if (followNow) "  (şimdi)" else ""
            dateLabel.text = "Tarih: " + dateFmt.format(Date(ms))
        }
    }

    private fun startOfDay(ms: Long): Long = Calendar.getInstance(cityTz).apply {
        timeInMillis = ms
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun updateInfo() {
        val t = state.currentTimeMs()
        sun.update(t, state.latitude, state.longitude)
        sun.updateTimes(t, state.latitude, state.longitude)
        val alt = Math.toDegrees(sun.sunAltitude)
        val rise = if (sun.sunriseMs.isNaN()) "—" else hourFmt.format(Date(sun.sunriseMs.toLong()))
        val set = if (sun.sunsetMs.isNaN()) "—" else hourFmt.format(Date(sun.sunsetMs.toLong()))
        val phase = when (val p = sun.moonPhase) {
            in 0.0..0.03, in 0.97..1.0 -> "yeni ay"
            in 0.03..0.22 -> "büyüyen hilal"
            in 0.22..0.28 -> "ilk dördün"
            in 0.28..0.47 -> "büyüyen ay"
            in 0.47..0.53 -> "dolunay"
            in 0.53..0.72 -> "küçülen ay"
            in 0.72..0.78 -> "son dördün"
            else -> if (p < 1.0) "küçülen hilal" else "yeni ay"
        }
        infoText.text = "Konum: ${AppSettings.cityLabel(appPrefs)}\n" +
            "Güneş yüksekliği: ${"%.1f".format(tr, alt)}° (${skyName(alt)})\n" +
            "Gün doğumu $rise · Gün batımı $set\n" +
            "Ay: %${(sun.moonFraction * 100).roundToInt()} aydınlık, $phase"
    }

    private fun skyName(alt: Double) = when {
        alt < -12 -> "gece"
        alt < -4 -> "alacakaranlık"
        alt < 0 -> "şafak / gün batımı"
        alt < 8 -> "altın saat"
        else -> "gündüz"
    }

    private fun screenAspect(): Float {
        val w: Int; val h: Int
        if (Build.VERSION.SDK_INT >= 30) {
            val b = windowManager.currentWindowMetrics.bounds
            w = b.width(); h = b.height()
        } else {
            val p = Point()
            @Suppress("DEPRECATION") windowManager.defaultDisplay.getRealSize(p)
            w = p.x; h = p.y
        }
        return if (w > 0 && h > 0) w.toFloat() / h else 9f / 16f
    }

    private fun label(parent: LinearLayout): TextView = TextView(this).apply {
        textSize = 15f
        setPadding(0, (12 * resources.displayMetrics.density).toInt(), 0, 0)
        parent.addView(this)
    }

    private fun seekBar(parent: LinearLayout, max: Int, onUserChange: () -> Unit): SeekBar =
        SeekBar(this).apply {
            this.max = max
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar, progress: Int, fromUser: Boolean) {
                    if (fromUser) onUserChange()
                }
                override fun onStartTrackingTouch(s: SeekBar) {}
                override fun onStopTrackingTouch(s: SeekBar) {}
            })
            parent.addView(this, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        }
}
