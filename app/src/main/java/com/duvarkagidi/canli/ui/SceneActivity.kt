package com.duvarkagidi.canli.ui

import android.app.Activity
import android.graphics.Color
import android.graphics.Point
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.duvarkagidi.canli.scene.SceneId
import com.duvarkagidi.canli.scene.SceneState
import com.duvarkagidi.canli.settings.AppSettings
import com.duvarkagidi.canli.settings.SceneConfig
import com.duvarkagidi.canli.settings.TestSettings

/** Sahne seçimi: her sahne için küçük canlı önizleme; dokununca seçilir. */
class SceneActivity : Activity() {
    private val cards = ArrayList<Pair<SceneId, LinearLayout>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dark = Ui.isDark(this)
        val dp = resources.displayMetrics.density
        val pad = (12 * dp).toInt()
        val aspect = screenAspect()
        val columns = 2
        val cardW = (resources.displayMetrics.widthPixels - pad * (columns * 2 + 2)) / columns
        val previewH = (cardW / aspect).toInt().coerceAtMost((resources.displayMetrics.heightPixels * 0.6f).toInt())

        val appPrefs = AppSettings.prefs(this)
        val testPrefs = TestSettings.prefs(this)
        val grid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Ui.bgColor(dark))
            setPadding(pad, pad, pad, pad)
        }
        grid.addView(Ui.topBar(this, "Sahne seç", dark),
            LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        grid.addView(TextView(this).apply {
            text = "Önizlemeler şu anki saati ve havayı gösterir. Seçtiğin sahne duvar kâğıdına hemen uygulanır."
            textSize = 13f
            setTextColor(Ui.textSecondary(dark))
            setPadding(pad, 0, pad, pad)
        })
        var row: LinearLayout? = null
        SceneId.selectable.forEachIndexed { i, id ->
            if (i % columns == 0) {
                row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                grid.addView(row)
            }
            // Her önizleme kendi durumunu taşır: gerçek şehir ve hava, kendi sahnesi
            val state = SceneState()
            SceneConfig.apply(appPrefs, testPrefs, state)
            state.sceneId = id
            val preview = PreviewView(this, state).apply { this.aspect = aspect }
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(pad / 2, pad / 2, pad / 2, pad / 2)
                addView(FrameLayout(this@SceneActivity).apply {
                    addView(preview, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER))
                }, LinearLayout.LayoutParams(cardW, previewH))
                addView(TextView(this@SceneActivity).apply {
                    text = id.label
                    textSize = 15f
                    gravity = Gravity.CENTER
                    setPadding(0, pad / 2, 0, 0)
                })
                setOnClickListener { select(id) }
            }
            cards.add(id to card)
            row!!.addView(card, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply {
                setMargins(pad / 2, pad / 2, pad / 2, pad / 2)
            })
        }
        // Tek kalan kart yarım genişlikte kalsın
        if (SceneId.selectable.size % columns != 0) {
            row!!.addView(android.view.View(this), LinearLayout.LayoutParams(0, 1, 1f))
        }
        val scrollRoot = ScrollView(this).apply {
            setBackgroundColor(Ui.bgColor(dark))
            addView(grid, MATCH_PARENT, WRAP_CONTENT)
        }
        setContentView(scrollRoot)
        Ui.applyInsets(this, scrollRoot)
        highlight(AppSettings.scene(appPrefs))
    }

    private fun select(id: SceneId) {
        AppSettings.saveScene(this, id)
        highlight(id)
    }

    private fun highlight(selected: SceneId) {
        val dark = Ui.isDark(this)
        for ((id, card) in cards) {
            card.background = if (id == selected)
                Ui.roundRect(Ui.accent(dark), 12f, this)
            else
                Ui.roundRect(Ui.cardColor(dark), 12f, this)
        }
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
}
