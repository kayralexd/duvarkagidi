package com.duvarkagidi.canli.ui

import android.app.Activity
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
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
import com.duvarkagidi.canli.data.CityList
import com.duvarkagidi.canli.data.OpenMeteo
import com.duvarkagidi.canli.settings.AppSettings
import com.duvarkagidi.canli.settings.WeatherUpdater

/** Şehir seçimi: yerleşik liste internetsiz çalışır, arama kutusu hem yerel hem online filtreler. */
class CityActivity : Activity() {
    private lateinit var input: EditText
    private lateinit var status: TextView
    private lateinit var adapter: ArrayAdapter<String>
    private var displayed: List<City> = emptyList()
    private var searchId = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "Şehir seç"
        val dp = resources.displayMetrics.density
        val pad = (16 * dp).toInt()

        input = EditText(this).apply {
            hint = "Şehir adı ara…"
            isSingleLine = true
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            setOnEditorActionListener { _, actionId, event ->
                if (actionId == EditorInfo.IME_ACTION_SEARCH ||
                    (event != null && event.keyCode == KeyEvent.KEYCODE_ENTER)) {
                    searchOnline(); true
                } else false
            }
        }
        val searchBtn = Button(this).apply {
            text = "Çevrimiçi ara"
            setOnClickListener { searchOnline() }
        }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(input, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            addView(searchBtn)
        }

        status = TextView(this).apply { setPadding(0, pad / 3, 0, pad / 3); textSize = 12f; alpha = 0.75f }
        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, mutableListOf())
        val list = ListView(this).apply {
            adapter = this@CityActivity.adapter
            setOnItemClickListener { _, _, pos, _ -> choose(displayed[pos]) }
        }

        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            addView(TextView(this@CityActivity).apply {
                text = "Seçili: " + AppSettings.cityLabel(AppSettings.prefs(this@CityActivity))
                textSize = 13f
                setPadding(0, 0, 0, pad / 2)
            })
            addView(row, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            addView(status)
            addView(list, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        })

        // Listeyi hemen göster; kullanıcı yazarken yerel filtrele
        showLocal("")
        input.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) { showLocal(s?.toString() ?: "") }
        })
    }

    /** Yerleşik listeyi filtrele ve göster (her zaman anlık). */
    private fun showLocal(query: String) {
        ++searchId
        val results = CityList.search(query)
        displayed = results
        adapter.clear()
        adapter.addAll(results.map { it.label })
        status.text = if (query.length >= 2)
            "${results.size} yerel sonuç · \"Çevrimiçi ara\" ile daha fazlasını bul"
        else
            "${results.size} şehir · aramak için yazmaya başla"
    }

    /** Open-Meteo geocoding ile online arama (internet gerektir). */
    private fun searchOnline() {
        val q = input.text.toString().trim()
        if (q.length < 2) { status.text = "En az 2 harf yaz."; return }
        val id = ++searchId
        status.text = "Çevrimiçi aranıyor…"
        Thread {
            val found = try { OpenMeteo.searchCity(q) } catch (_: Exception) { null }
            runOnUiThread {
                if (id != searchId || isFinishing) return@runOnUiThread
                val local = CityList.search(q)
                val onlineOnly = found?.filter { r ->
                    local.none { l -> l.name == r.name && l.country == r.country }
                } ?: emptyList()
                val merged = local + onlineOnly
                displayed = merged
                adapter.clear()
                adapter.addAll(merged.map { it.label })
                status.text = when {
                    found == null -> "${local.size} yerel sonuç (çevrimiçi erişilemedi)"
                    found.isEmpty() && local.isEmpty() -> "Sonuç bulunamadı."
                    else -> "${merged.size} sonuç (${local.size} yerel + ${onlineOnly.size} çevrimiçi)"
                }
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
