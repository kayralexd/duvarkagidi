package com.duvarkagidi.canli.scene.istanbul

import android.graphics.Path
import android.graphics.RectF

/** İstanbul sahnesinin bina şekilleri (yalnızca kurulumda çağrılır). */
object IstanbulShapes {
    private val oval = RectF()

    /** Üst yarım daire (kubbe). */
    fun addHalfDisc(p: Path, cx: Float, baseY: Float, r: Float) {
        oval.set(cx - r, baseY - r, cx + r, baseY + r)
        p.moveTo(cx - r, baseY)
        p.arcTo(oval, 180f, 180f, false)
        p.close()
    }

    /**
     * Klasik bir selatin camisi: ana kubbe, yarım kubbeler, küçük kubbeler ve minareler.
     * s: ana kubbenin yarıçapı. Taş kısımlar [stone]'a, kurşun kubbe ve külahlar [lead]'e eklenir.
     * Pencereler [windows]'a (null olabilir).
     */
    fun addMosque(
        stone: Path, lead: Path, windows: Path?, cx: Float, base: Float, s: Float,
        minarets: Int, minaretH: Float
    ) {
        // Avlu duvarı, gövde, kasnak
        stone.addRect(cx - 2.6f * s, base - 0.45f * s, cx + 2.6f * s, base, Path.Direction.CW)
        stone.addRect(cx - 1.7f * s, base - 1.15f * s, cx + 1.7f * s, base, Path.Direction.CW)
        stone.addRect(cx - 1.0f * s, base - 1.45f * s, cx + 1.0f * s, base - 1.15f * s, Path.Direction.CW)
        // Kubbeler
        addHalfDisc(lead, cx - 1.05f * s, base - 1.15f * s, 0.62f * s)
        addHalfDisc(lead, cx + 1.05f * s, base - 1.15f * s, 0.62f * s)
        addHalfDisc(lead, cx - 1.55f * s, base - 1.15f * s, 0.26f * s)
        addHalfDisc(lead, cx + 1.55f * s, base - 1.15f * s, 0.26f * s)
        addHalfDisc(lead, cx - 2.2f * s, base - 0.45f * s, 0.22f * s)
        addHalfDisc(lead, cx + 2.2f * s, base - 0.45f * s, 0.22f * s)
        addHalfDisc(lead, cx, base - 1.45f * s, s)
        lead.addRect(cx - 0.025f * s, base - 2.8f * s, cx + 0.025f * s, base - 2.42f * s, Path.Direction.CW)

        if (windows != null) {
            for (i in 0 until 7) {
                val x = cx - 0.82f * s + i * 0.27f * s
                windows.addRect(x, base - 1.4f * s, x + 0.1f * s, base - 1.22f * s, Path.Direction.CW)
            }
            for (i in 0 until 9) {
                val x = cx - 1.5f * s + i * 0.36f * s
                windows.addRect(x, base - 0.95f * s, x + 0.14f * s, base - 0.7f * s, Path.Direction.CW)
                windows.addRect(x, base - 0.5f * s, x + 0.14f * s, base - 0.25f * s, Path.Direction.CW)
            }
        }

        // Minareler: içteki çift daha uzun
        val xs = when {
            minarets >= 6 -> floatArrayOf(-3.15f, -2.55f, -1.95f, 1.95f, 2.55f, 3.15f)
            minarets >= 4 -> floatArrayOf(-2.55f, -1.95f, 1.95f, 2.55f)
            else -> floatArrayOf(-1.95f, 1.95f)
        }
        for (rel in xs) {
            val inner = kotlin.math.abs(rel) < 2f
            val mh = if (inner || minarets < 4) minaretH else minaretH * (if (kotlin.math.abs(rel) > 3f) 0.78f else 0.86f)
            val x = cx + rel * s
            val hw = 0.085f * s
            val top = base - mh
            stone.addRect(x - hw, top, x + hw, base, Path.Direction.CW)
            // Şerefeler
            val balconies = if (inner) 3 else 2
            for (b in 0 until balconies) {
                val y = top + mh * (0.12f + 0.16f * b)
                stone.addRect(x - hw * 1.8f, y, x + hw * 1.8f, y + 0.06f * s, Path.Direction.CW)
            }
            // Külah
            lead.moveTo(x - hw * 1.15f, top)
            lead.lineTo(x, top - 0.55f * s)
            lead.lineTo(x + hw * 1.15f, top)
            lead.close()
            lead.addRect(x - 0.012f * s, top - 0.72f * s, x + 0.012f * s, top - 0.5f * s, Path.Direction.CW)
        }
    }

    /**
     * Ayasofya: kare gövde, payanda kuleleri, basık ana kubbe, yarım kubbeler,
     * köşelerde biri kalın biri ince dört minare. s: ana kubbenin yarı genişliği.
     */
    fun addHagiaSophia(stone: Path, lead: Path, windows: Path?, cx: Float, base: Float, s: Float) {
        stone.addRect(cx - 1.5f * s, base - 1.0f * s, cx + 1.5f * s, base, Path.Direction.CW)
        stone.addRect(cx - 1.3f * s, base - 1.42f * s, cx - 0.86f * s, base - 0.99f * s, Path.Direction.CW)
        stone.addRect(cx + 0.86f * s, base - 1.42f * s, cx + 1.3f * s, base - 0.99f * s, Path.Direction.CW)
        stone.addRect(cx - 0.86f * s, base - 1.27f * s, cx + 0.86f * s, base - 0.99f * s, Path.Direction.CW)
        addHalfEllipse(lead, cx - 1.0f * s, base - 1.0f * s, 0.55f * s, 0.34f * s)
        addHalfEllipse(lead, cx + 1.0f * s, base - 1.0f * s, 0.55f * s, 0.34f * s)
        addHalfEllipse(lead, cx, base - 1.33f * s, 0.86f * s, 0.56f * s)
        stone.addRect(cx - 0.8f * s, base - 1.35f * s, cx + 0.8f * s, base - 1.26f * s, Path.Direction.CW)
        lead.addRect(cx - 0.02f * s, base - 2.1f * s, cx + 0.02f * s, base - 1.86f * s, Path.Direction.CW)
        if (windows != null) {
            for (i in 0 until 9) {
                val x = cx - 0.72f * s + i * 0.17f * s
                windows.addRect(x, base - 1.24f * s, x + 0.07f * s, base - 1.07f * s, Path.Direction.CW)
            }
            for (i in 0 until 7) {
                val x = cx - 1.25f * s + i * 0.4f * s
                windows.addRect(x, base - 0.75f * s, x + 0.12f * s, base - 0.5f * s, Path.Direction.CW)
            }
        }
        // Minareler: dışta kalın ve kısa, içte ince ve uzun
        for (rel in floatArrayOf(-2.15f, -1.75f, 1.75f, 2.15f)) {
            val outer = kotlin.math.abs(rel) > 2f
            val hw = (if (outer) 0.13f else 0.09f) * s
            val mh = (if (outer) 2.5f else 2.8f) * s
            val x = cx + rel * s
            val top = base - mh
            stone.addRect(x - hw, top, x + hw, base, Path.Direction.CW)
            stone.addRect(x - hw * 1.7f, top + mh * 0.2f, x + hw * 1.7f, top + mh * 0.2f + 0.06f * s, Path.Direction.CW)
            lead.moveTo(x - hw * 1.1f, top)
            lead.lineTo(x, top - 0.5f * s)
            lead.lineTo(x + hw * 1.1f, top)
            lead.close()
        }
    }

    fun addHalfEllipse(p: Path, cx: Float, baseY: Float, rx: Float, ry: Float) {
        oval.set(cx - rx, baseY - ry, cx + rx, baseY + ry)
        p.moveTo(cx - rx, baseY)
        p.arcTo(oval, 180f, 180f, false)
        p.close()
    }

    /** Birim vapur: boy 1, su çizgisi y=0, yukarı negatif. */
    fun buildFerry(dark: Path, white: Path, chimney: Path, chimneyTop: Path, windows: Path) {
        dark.reset(); white.reset(); chimney.reset(); chimneyTop.reset(); windows.reset()
        dark.moveTo(-0.47f, 0f)
        dark.lineTo(0.47f, 0f)
        dark.lineTo(0.52f, -0.065f)
        dark.lineTo(-0.52f, -0.065f)
        dark.close()
        white.addRect(-0.52f, -0.12f, 0.52f, -0.064f, Path.Direction.CW)
        white.addRect(-0.40f, -0.20f, 0.38f, -0.119f, Path.Direction.CW)
        white.addRect(-0.26f, -0.27f, 0.22f, -0.199f, Path.Direction.CW)
        chimney.addRect(-0.03f, -0.38f, 0.06f, -0.269f, Path.Direction.CW)
        chimneyTop.addRect(-0.03f, -0.41f, 0.06f, -0.379f, Path.Direction.CW)
        for (i in 0 until 10) {
            val x = -0.36f + i * 0.072f
            windows.addRect(x, -0.185f, x + 0.04f, -0.14f, Path.Direction.CW)
        }
        for (i in 0 until 6) {
            val x = -0.22f + i * 0.072f
            windows.addRect(x, -0.255f, x + 0.04f, -0.215f, Path.Direction.CW)
        }
    }
}
