package com.duvarkagidi.canli.scene.istanbul

import android.graphics.Path
import com.duvarkagidi.canli.scene.Glow
import com.duvarkagidi.canli.scene.SceneContext
import com.duvarkagidi.canli.scene.SkyPalette.Companion.lerpColor
import com.duvarkagidi.canli.scene.city.CityDetail
import kotlin.math.sin

/** Sahildeki kırmızı simitçi arabası ve bankta uyuyan kedi. */
class SimitCart {
    private val body = Path(); private val glass = Path(); private val awnRed = Path(); private val awnWhite = Path()
    private val metal = Path(); private val simits = Path(); private val shade = Path(); private val trim = Path()
    private val seat = Path(); private val iron = Path(); private val cat = Path(); private val ears = Path()
    private val glow = Glow(0xFFFFD58A.toInt())
    private var x = 0f; private var y = 0f; private var bx = 0f; private var s = 1f

    /** Martının simit kapacağı nokta. */
    val simitX get() = x - s * 0.30f
    val simitY get() = y - s * 0.70f

    /** Birim: araba yüksekliği 1, taban y = 0. */
    fun build(cartX: Float, base: Float, benchX: Float, minDim: Float) {
        x = cartX; y = base; bx = benchX; s = minDim * 0.150f
        val cw = Path.Direction.CW
        for (p in arrayOf(body, glass, awnRed, awnWhite, metal, simits, shade, trim, seat, iron, cat, ears)) p.reset()
        body.addRect(-0.46f, -0.46f, 0.46f, -0.14f, cw)
        trim.addRect(-0.49f, -0.485f, 0.49f, -0.45f, cw); trim.addRect(-0.40f, -0.40f, 0.40f, -0.385f, cw); trim.addRect(-0.40f, -0.215f, 0.40f, -0.20f, cw)
        glass.addRect(-0.44f, -0.82f, 0.44f, -0.485f, cw)
        for (px in floatArrayOf(-0.46f, 0.43f)) metal.addRect(px, -0.88f, px + 0.03f, -0.46f, cw)
        metal.addRect(-0.44f, -0.655f, 0.44f, -0.640f, cw)
        // Çizgili tente
        for (i in 0 until 8) {
            val a = -0.56f + i * 0.14f; val p = if (i % 2 == 0) awnRed else awnWhite
            p.moveTo(a + (0.10f - 0.025f * i).coerceIn(-0.10f, 0.10f), -1.0f); p.lineTo(a + 0.14f + (0.075f - 0.025f * i).coerceIn(-0.10f, 0.10f), -1.0f)
            p.lineTo(a + 0.14f, -0.86f); p.quadTo(a + 0.07f, -0.80f, a, -0.86f); p.close()
        }
        // Simitler: iki rafta halkalar
        for (r in 0..1) for (i in 0 until 7) { val q = -0.36f + i * 0.12f; simits.addCircle(q, -0.70f + r * 0.165f, 0.044f, cw); simits.addCircle(q, -0.70f + r * 0.165f, 0.018f, Path.Direction.CCW) }
        CityDetail.rectShade(shade, -0.46f, -0.46f, 0.46f, -0.14f, 0.26f)
        shade.addRect(-0.44f, -0.86f, 0.44f, -0.80f, cw)
        for (q in floatArrayOf(-0.27f, 0.27f)) { metal.addCircle(q, -0.115f, 0.115f, cw); metal.addCircle(q, -0.115f, 0.085f, Path.Direction.CCW); metal.addRect(q - 0.10f, -0.120f, q + 0.10f, -0.108f, cw); metal.addRect(q - 0.006f, -0.21f, q + 0.006f, -0.02f, cw) }
        metal.moveTo(0.46f, -0.44f); metal.lineTo(0.66f, -0.52f); metal.lineTo(0.66f, -0.49f); metal.lineTo(0.46f, -0.405f); metal.close()
        // Bank
        for (k in 0..2) seat.addRect(-0.62f, -0.54f + k * 0.075f, 0.62f, -0.485f + k * 0.075f, cw)
        seat.addRect(-0.64f, -0.285f, 0.64f, -0.235f, cw)
        for (q in floatArrayOf(-0.54f, 0.50f)) { iron.addRect(q, -0.56f, q + 0.04f, 0f, cw); iron.addRect(q - 0.05f, -0.02f, q + 0.10f, 0.01f, cw) }
        // Kıvrılmış uyuyan kedi (nefes alır)
        cat.addOval(-0.18f, -0.17f, 0.16f, 0f, cw); cat.addCircle(-0.15f, -0.085f, 0.075f, cw)
        cat.moveTo(0.10f, -0.02f); cat.quadTo(0.26f, 0.00f, 0.20f, 0.10f); cat.lineTo(0.165f, 0.09f); cat.quadTo(0.19f, 0.03f, 0.08f, 0.0f); cat.close()
        ears.moveTo(-0.21f, -0.12f); ears.lineTo(-0.205f, -0.195f); ears.lineTo(-0.155f, -0.15f); ears.close()
        ears.moveTo(-0.145f, -0.15f); ears.lineTo(-0.105f, -0.195f); ears.lineTo(-0.09f, -0.115f); ears.close()
    }

    fun draw(c: SceneContext) {
        val k = c.canvas; val f = c.fill
        fun p(q: Path, col: Int) { f.color = c.pal.shade(col, 0f); k.drawPath(q, f) }
        // Bank ve kedi
        k.save(); k.translate(bx, y); k.scale(s, s)
        f.color = CityDetail.shade(c, 1.1f); k.drawOval(-0.68f, -0.035f, 0.76f, 0.05f, f)
        p(iron, IRON); p(seat, WOOD)
        k.save(); k.translate(0.20f, -0.285f); k.scale(1f, 1f + 0.035f * sin(c.t * 1.5f)); p(cat, CAT); p(ears, CAT); k.restore()
        k.restore()
        // Araba
        k.save(); k.translate(x, y); k.scale(s, s)
        f.color = CityDetail.shade(c, 1.1f); k.drawOval(-0.52f, -0.04f, 0.66f, 0.05f, f)
        f.color = lerpColor(c.pal.shade(GLASS, 0f), LIT, c.nightLit * 0.85f); k.drawPath(glass, f)
        f.color = lerpColor(c.pal.shade(SIMIT, 0f), SIMIT, c.nightLit * 0.7f); k.drawPath(simits, f)
        p(body, RED); p(trim, GOLD); p(metal, IRON); p(awnRed, RED); p(awnWhite, WHITE)
        f.color = CityDetail.shade(c, 1f); k.drawPath(shade, f)
        k.restore()
        glow.draw(c, x, y - s * 0.66f, s * 1.1f, c.nightLit * 0.6f)
    }

    private companion object {
        val RED = 0xFFC8443A.toInt(); val WHITE = 0xFFF4EFE4.toInt(); val GOLD = 0xFFE3B04B.toInt(); val IRON = 0xFF3B4047.toInt()
        val GLASS = 0xFFD5E3E6.toInt(); val LIT = 0xFFFFDFA0.toInt(); val SIMIT = 0xFFB9722F.toInt(); val WOOD = 0xFFA0714A.toInt(); val CAT = 0xFFE39A4F.toInt()
    }
}
