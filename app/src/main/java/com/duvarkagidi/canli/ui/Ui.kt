package com.duvarkagidi.canli.ui

import android.app.Activity
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Paylaşılan UI yardımcıları: renkler, kartlar, butonlar, inset, geri tuşu. */
object Ui {

    // ── Renkler ──────────────────────────────────────────────────────────────

    fun isDark(activity: Activity): Boolean =
        (activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    fun bgColor(dark: Boolean)      = if (dark) 0xFF0F1117.toInt() else 0xFFF2F4F8.toInt()
    fun cardColor(dark: Boolean)    = if (dark) 0xFF1E2030.toInt() else 0xFFFFFFFF.toInt()
    fun textPrimary(dark: Boolean)  = if (dark) 0xFFE8EAED.toInt() else 0xFF1A1A2E.toInt()
    fun textSecondary(dark: Boolean)= if (dark) 0xFF9BA1A6.toInt() else 0xFF6B7280.toInt()
    fun accent(dark: Boolean)       = if (dark) 0xFF5B8FE8.toInt() else 0xFF3D7BD9.toInt()
    fun divider(dark: Boolean)      = if (dark) 0x1AFFFFFF.toInt() else 0x1A000000.toInt()

    // ── Drawable ──────────────────────────────────────────────────────────────

    fun roundRect(color: Int, radiusDp: Float, activity: Activity): GradientDrawable {
        val r = radiusDp * activity.resources.displayMetrics.density
        return GradientDrawable().apply { cornerRadius = r; setColor(color) }
    }

    /** RadioButton ve CheckBox'u tema rengiyle boyar. */
    fun tintCompoundButton(view: android.widget.CompoundButton, color: Int) {
        view.buttonTintList = android.content.res.ColorStateList.valueOf(color)
    }

    fun ripple(base: GradientDrawable, rippleColor: Int): RippleDrawable =
        RippleDrawable(android.content.res.ColorStateList.valueOf(rippleColor), base, null)

    // ── Kartlar ───────────────────────────────────────────────────────────────

    fun card(activity: Activity, dark: Boolean, block: LinearLayout.() -> Unit): LinearLayout {
        val dp = activity.resources.displayMetrics.density
        val p = (16 * dp).toInt()
        return LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(p, p, p, p)
            background = roundRect(cardColor(dark), 16f, activity)
            elevation = 2 * dp
            block()
        }
    }

    // ── Başlık satırı (geri butonu + başlık metni) ────────────────────────────

    fun topBar(activity: Activity, title: String, dark: Boolean): LinearLayout {
        val dp = activity.resources.displayMetrics.density
        val p = (16 * dp).toInt()
        return LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(p / 2, 0, p, 0)
            addView(Button(activity).apply {
                text = "←"
                isAllCaps = false
                textSize = 20f
                setTextColor(accent(dark))
                background = null
                setOnClickListener { activity.finish() }
                minWidth = (48 * dp).toInt()
                minHeight = (48 * dp).toInt()
            })
            addView(TextView(activity).apply {
                text = title
                textSize = 18f
                setTypeface(null, Typeface.BOLD)
                setTextColor(textPrimary(dark))
            })
        }
    }

    // ── Bölüm başlığı ─────────────────────────────────────────────────────────

    fun sectionHeader(activity: Activity, text: String, dark: Boolean): TextView {
        val dp = activity.resources.displayMetrics.density
        return TextView(activity).apply {
            this.text = text
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(accent(dark))
            letterSpacing = 0.08f
            setPadding(0, (12 * dp).toInt(), 0, (4 * dp).toInt())
        }
    }

    // ── Birincil buton ────────────────────────────────────────────────────────

    fun primaryButton(activity: Activity, label: String, dark: Boolean, onClick: () -> Unit): Button {
        val dp = activity.resources.displayMetrics.density
        val base = roundRect(accent(dark), 10f, activity)
        return Button(activity).apply {
            text = label
            isAllCaps = false
            textSize = 15f
            setTextColor(Color.WHITE)
            background = ripple(base, 0x33FFFFFF)
            setPadding((16 * dp).toInt(), (10 * dp).toInt(), (16 * dp).toInt(), (10 * dp).toInt())
            layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).also { it.topMargin = (8 * dp).toInt() }
            setOnClickListener { onClick() }
        }
    }

    // ── İkincil buton ─────────────────────────────────────────────────────────

    fun secondaryButton(activity: Activity, label: String, dark: Boolean, onClick: () -> Unit): Button {
        val dp = activity.resources.displayMetrics.density
        val border = GradientDrawable().apply {
            cornerRadius = 10 * dp
            setColor(Color.TRANSPARENT)
            setStroke((1 * dp).toInt(), accent(dark))
        }
        return Button(activity).apply {
            text = label
            isAllCaps = false
            textSize = 14f
            setTextColor(accent(dark))
            background = ripple(border, 0x1A3D7BD9)
            setPadding((16 * dp).toInt(), (8 * dp).toInt(), (16 * dp).toInt(), (8 * dp).toInt())
            layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).also { it.topMargin = (6 * dp).toInt() }
            setOnClickListener { onClick() }
        }
    }

    // ── Edge-to-edge inset ────────────────────────────────────────────────────

    /**
     * Status bar + nav bar boşluklarını scrollRoot padding'ine ekle.
     * Activity onCreate'de setContentView'dan SONRA çağır.
     */
    fun applyInsets(activity: Activity, scrollRoot: View) {
        @Suppress("DEPRECATION")
        activity.window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION

        scrollRoot.setOnApplyWindowInsetsListener { view, insets ->
            val top = insets.systemWindowInsetTop
            val bottom = insets.systemWindowInsetBottom
            view.setPadding(0, top, 0, bottom)
            insets
        }
        scrollRoot.requestApplyInsets()
    }

    // ── İçerik genişliği (tablette max 600dp) ─────────────────────────────────

    fun contentWidth(activity: Activity): Int {
        val dp = activity.resources.displayMetrics.density
        val screenW = activity.resources.displayMetrics.widthPixels
        return minOf(screenW, (600 * dp).toInt())
    }

    /** ScrollView içinde ortalanmış, maxW genişliğinde içerik döndürür. */
    fun centeredScroll(activity: Activity, dark: Boolean, block: LinearLayout.() -> Unit): ScrollView {
        val dp = activity.resources.displayMetrics.density
        val pad = (16 * dp).toInt()
        val maxW = contentWidth(activity)
        val inner = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad + (16 * dp).toInt())
            block()
        }
        val wrapper = FrameLayout(activity).apply {
            setBackgroundColor(bgColor(dark))
            addView(inner, FrameLayout.LayoutParams(maxW, WRAP_CONTENT, Gravity.CENTER_HORIZONTAL))
        }
        return ScrollView(activity).apply {
            setBackgroundColor(bgColor(dark))
            addView(wrapper, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        }
    }
}
