package com.duvarkagidi.canli.ui

import android.app.Activity
import android.os.Bundle
import android.view.KeyEvent
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.inputmethod.EditorInfo
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import com.duvarkagidi.canli.data.City
import com.duvarkagidi.canli.data.OpenMeteo
import com.duvarkagidi.canli.settings.AppSettings
import com.duvarkagidi.canli.settings.WeatherUpdater

/** Şehir arama (Open-Meteo geocoding). Konum izni istenmez. */
class CityActivity : Activity() {
    private lateinit var input: EditText
    private lateinit var status: TextView
    private lateinit var adapter: ArrayAdapter<String>
    private var results: List<City> = emptyList()
    private var searchId = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "Şehir seç"
        val pad = (16 * resources.displayMetrics.density).toInt()

        input = EditText(this).apply {
            hint = "Şehir adı (ör. Ankara)"
            isSingleLine = true
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            setOnEditorActionListener { _, actionId, event ->
                if (actionId == EditorInfo.IME_ACTION_SEARCH ||
                    (event != null && event.keyCode == KeyEvent.KEYCODE_ENTER)) { search(); true } else false
            }
        }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(input, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            addView(Button(this@CityActivity).apply { text = "Ara"; setOnClickListener { search() } })
        }
        status = TextView(this).apply { setPadding(0, pad / 2, 0, pad / 2) }
        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, mutableListOf())
        val list = ListView(this).apply {
            adapter = this@CityActivity.adapter
            setOnItemClickListener { _, _, pos, _ -> choose(results[pos]) }
        }

        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            addView(TextView(this@CityActivity).apply {
                text = "Şu anki şehir: " + AppSettings.cityLabel(AppSettings.prefs(this@CityActivity))
            })
            addView(row, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            addView(status)
            addView(list, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        })
    }

    private fun search() {
        val q = input.text.toString().trim()
        if (q.length < 2) { status.text = "En az 2 harf yaz."; return }
        status.text = "Aranıyor…"
        val id = ++searchId
        Thread {
            val found = try { OpenMeteo.searchCity(q) } catch (e: Exception) { null }
            runOnUiThread {
                if (id != searchId || isFinishing) return@runOnUiThread
                when {
                    found == null -> status.text = "Arama yapılamadı. İnternet bağlantısını kontrol et."
                    found.isEmpty() -> status.text = "Sonuç bulunamadı."
                    else -> status.text = "Bir şehir seç:"
                }
                results = found ?: emptyList()
                adapter.clear()
                adapter.addAll(results.map { it.label })
            }
        }.start()
    }

    private fun choose(city: City) {
        AppSettings.saveCity(this, city)
        AppSettings.setUseLocation(this, false)
        WeatherUpdater.refreshIfNeeded(this, force = true)
        finish()
    }
}
