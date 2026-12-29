package com.duvarkagidi.canli.scene.paris

import android.graphics.Path
import com.duvarkagidi.canli.scene.SceneContext
import com.duvarkagidi.canli.scene.SkyPalette.Companion.withAlpha
import com.duvarkagidi.canli.scene.city.CityDetail
import com.duvarkagidi.canli.scene.effects.Pigeon
import kotlin.math.sin

/** Seine kıyısı: şemsiyeli kafe masası, bukinist (yeşil kitap sandığı) ve güvercinler. */
class ParisProps {
    private val pole = Path(); private val topA = Path(); private val topB = Path(); private val topShade = Path(); private val table = Path(); private val chair = Path(); private val chairSeat = Path()
    private val cup = Path(); private val croissant = Path(); private val box = Path(); private val lid = Path(); private val legs = Path(); private val inner = Path(); private val boxShade = Path()
    private val books = Array(4) { Path() }; private val prints = Path(); private val pigeon = Pigeon()
    private var cx = 0f; private var bx = 0f; private var y = 0f; private var s = 1f

    /** Birim 1 = kafe masası şemsiyesinin yüksekliği. */
    fun build(cafeX: Float, stallX: Float, base: Float, md: Float) {
        cx = cafeX; bx = stallX; y = base; s = md * 0.205f
        val cw = Path.Direction.CW
        for (p in arrayOf(pole, topA, topB, topShade, table, chair, chairSeat, cup, croissant, box, lid, legs, inner, boxShade, prints)) p.reset(); for (b in books) b.reset()
        pole.addRect(-0.010f, -0.98f, 0.010f, 0f, cw); pole.addRect(-0.07f, -0.02f, 0.07f, 0.005f, cw)
        // Dilimli şemsiye
        for (i in 0 until 6) { val a = -0.42f + i * 0.14f; val p = if (i % 2 == 0) topA else topB
            p.moveTo(0f, -1.0f); p.quadTo(a * 0.75f, -0.94f, a, -0.76f); p.quadTo(a + 0.07f, -0.715f, a + 0.14f, -0.76f); p.quadTo((a + 0.14f) * 0.75f, -0.94f, 0f, -1.0f); p.close() }
        topShade.moveTo(0f, -1.0f); topShade.quadTo(0.315f, -0.94f, 0.42f, -0.76f); topShade.quadTo(0.35f, -0.715f, 0.28f, -0.76f); topShade.quadTo(0.21f, -0.94f, 0f, -1.0f); topShade.close()
        table.addOval(-0.20f, -0.375f, 0.20f, -0.335f, cw); table.addRect(-0.012f, -0.35f, 0.012f, -0.02f, cw); table.addOval(-0.10f, -0.025f, 0.10f, 0.012f, cw)
        for (o in intArrayOf(-1, 1)) {
            fun x(v: Float) = o * v
            chairSeat.addOval(minOf(x(0.27f), x(0.47f)), -0.255f, maxOf(x(0.27f), x(0.47f)), -0.225f, cw)
            chair.moveTo(x(0.29f), -0.24f); chair.lineTo(x(0.27f), 0f); chair.moveTo(x(0.45f), -0.24f); chair.lineTo(x(0.48f), 0f)
            chair.moveTo(x(0.455f), -0.24f); chair.cubicTo(x(0.50f), -0.40f, x(0.49f), -0.52f, x(0.44f), -0.53f); chair.moveTo(x(0.43f), -0.24f); chair.cubicTo(x(0.46f), -0.38f, x(0.45f), -0.46f, x(0.44f), -0.53f)
        }
        cup.addRoundRect(-0.115f, -0.415f, -0.060f, -0.365f, 0.012f, 0.012f, cw); cup.addOval(-0.135f, -0.372f, -0.040f, -0.358f, cw); cup.addRect(-0.063f, -0.402f, -0.045f, -0.380f, cw)
        croissant.moveTo(0.035f, -0.362f); croissant.quadTo(0.055f, -0.425f, 0.10f, -0.420f); croissant.quadTo(0.145f, -0.425f, 0.165f, -0.362f); croissant.quadTo(0.10f, -0.385f, 0.035f, -0.362f); croissant.close()
        // Bukinist sandığı: açık kapak, kitap sıraları, asılı resimler
        legs.addRect(-0.46f, -0.20f, -0.42f, 0f, cw); legs.addRect(0.42f, -0.20f, 0.46f, 0f, cw)
        box.addRect(-0.52f, -0.42f, 0.52f, -0.17f, cw); inner.addRect(-0.49f, -0.66f, 0.49f, -0.40f, cw)
        lid.moveTo(-0.52f, -0.66f); lid.lineTo(-0.58f, -0.80f); lid.lineTo(0.58f, -0.80f); lid.lineTo(0.52f, -0.66f); lid.close()
        for (q in floatArrayOf(-0.52f, 0.49f)) lid.addRect(q, -0.68f, q + 0.03f, -0.40f, cw)
        var x = -0.475f; var i = 0
        while (x < 0.45f) { val bw = 0.022f + 0.014f * ((i * 7) % 3); val bh = 0.125f + 0.030f * ((i * 5) % 4) / 3f; books[(i * 3 + i / 4) % 4].addRect(x, -0.42f - bh, x + bw * 0.92f, -0.415f, cw); x += bw; i++ }
        for (q in floatArrayOf(-0.36f, -0.12f, 0.12f, 0.36f)) prints.addRect(q - 0.075f, -0.385f, q + 0.075f, -0.205f, cw)
        CityDetail.rectShade(boxShade, -0.52f, -0.42f, 0.52f, -0.17f, 0.18f); boxShade.addRect(-0.49f, -0.66f, 0.49f, -0.615f, cw)
    }

    fun draw(c: SceneContext) {
        val k = c.canvas; val f = c.fill
        fun p(q: Path, col: Int) { f.color = c.pal.shade(col, 0f); k.drawPath(q, f) }
        k.save(); k.translate(cx, y); k.scale(s, s)
        f.color = CityDetail.shade(c, 1.1f); k.drawOval(-0.55f, -0.03f, 0.62f, 0.05f, f)
        c.stroke.color = c.pal.shade(0xFF7A5434.toInt(), 0f); c.stroke.strokeWidth = 0.020f; k.drawPath(chair, c.stroke)
        p(chairSeat, 0xFFD8B27A.toInt()); p(pole, 0xFF4A4F52.toInt()); p(table, 0xFF3F474A.toInt())
        f.color = c.pal.shade(0xFFE9E4DA.toInt(), 0f); k.drawOval(-0.185f, -0.374f, 0.185f, -0.345f, f)
        p(cup, 0xFFFDFBF6.toInt()); p(croissant, 0xFFD29A4A.toInt())
        for (i in 0..2) { val q = (c.t * 0.32f + i / 3f) % 1f; f.color = withAlpha(c.pal.shade(0xFFFFFFFF.toInt(), 0f), 0.32f * (1f - q) * minOf(1f, q * 5f)); k.drawCircle(-0.088f + sin(c.t * 1.2f + i * 2f) * 0.018f, -0.42f - 0.13f * q, 0.012f + 0.014f * q, f) }
        k.save(); k.rotate(sin(c.t * 0.8f) * 0.7f, 0f, -0.4f); p(topA, 0xFFC8443A.toInt()); p(topB, 0xFFF4EFE4.toInt()); f.color = CityDetail.shade(c, 1f); k.drawPath(topShade, f); k.restore()
        k.restore()
        k.save(); k.translate(bx, y); k.scale(s, s)
        f.color = CityDetail.shade(c, 1.1f); k.drawOval(-0.56f, -0.03f, 0.66f, 0.05f, f)
        p(legs, 0xFF24473A.toInt()); p(inner, 0xFF1F3A30.toInt()); for (i in 0..3) p(books[i], BOOK[i])
        p(box, 0xFF2F5D4B.toInt()); p(lid, 0xFF3A6F5A.toInt()); p(prints, 0xFFEFE6D0.toInt()); f.color = CityDetail.shade(c, 1.1f); k.drawPath(boxShade, f)
        k.restore()
        pigeon.draw(c, cx + s * 1.05f, y + s * 0.22f, s * 0.15f, 1f, 0.1f); pigeon.draw(c, cx + s * 1.42f, y + s * 0.10f, s * 0.14f, -1f, 0.6f)
    }

    private companion object { val BOOK = intArrayOf(0xFFB8493E.toInt(), 0xFFE3C98E.toInt(), 0xFF3F6E9E.toInt(), 0xFF7A8F4A.toInt()) }
}
