package com.duvarkagidi.canli.scene.newyork

import android.graphics.Path
import com.duvarkagidi.canli.scene.Glow
import com.duvarkagidi.canli.scene.SceneContext
import com.duvarkagidi.canli.scene.SkyPalette.Companion.lerpColor
import com.duvarkagidi.canli.scene.SkyPalette.Companion.withAlpha
import com.duvarkagidi.canli.scene.city.CityDetail
import com.duvarkagidi.canli.scene.city.CityShapes
import com.duvarkagidi.canli.scene.effects.Pigeon
import kotlin.math.cos
import kotlin.math.sin

/** Brooklyn sahili: şemsiyeli sosisli arabası, yangın musluğu ve kırıntı bekleyen güvercinler. */
class NewYorkProps {
    private val umbA = Path(); private val umbB = Path(); private val umbShade = Path(); private val pole = Path()
    private val steel = Path(); private val steelDark = Path(); private val red = Path(); private val wheel = Path(); private val cartShade = Path()
    private val bun = Path(); private val dog = Path(); private val mustard = Path(); private val bottleR = Path(); private val bottleY = Path()
    private val hyd = Path(); private val hydDark = Path(); private val hydShade = Path()
    private val glow = Glow(0xFFFFD58A.toInt()); private val pigeon = Pigeon()
    private var cx = 0f; private var hx = 0f; private var y = 0f; private var s = 1f

    /** Birim 1 = şemsiyeyle birlikte arabanın boyu. */
    fun build(cartX: Float, hydX: Float, base: Float, md: Float) {
        cx = cartX; hx = hydX; y = base; s = md * 0.215f
        val cw = Path.Direction.CW
        for (p in arrayOf(umbA, umbB, umbShade, pole, steel, steelDark, red, wheel, cartShade, bun, dog, mustard, bottleR, bottleY, hyd, hydDark, hydShade)) p.reset()
        for (i in 0 until 6) { val a = -0.42f + i * 0.14f; val p = if (i % 2 == 0) umbA else umbB
            p.moveTo(0f, -1.0f); p.quadTo(a * 0.75f, -0.95f, a, -0.79f); p.quadTo(a + 0.07f, -0.750f, a + 0.14f, -0.79f); p.quadTo((a + 0.14f) * 0.75f, -0.95f, 0f, -1.0f); p.close() }
        umbShade.moveTo(0f, -1f); umbShade.quadTo(0.315f, -0.95f, 0.42f, -0.79f); umbShade.quadTo(0.35f, -0.75f, 0.28f, -0.79f); umbShade.quadTo(0.21f, -0.95f, 0f, -1f); umbShade.close()
        pole.addRect(-0.010f, -0.96f, 0.010f, -0.40f, cw)
        steel.addRect(-0.40f, -0.44f, 0.40f, -0.13f, cw); steelDark.addRect(-0.42f, -0.465f, 0.42f, -0.435f, cw)
        for (q in floatArrayOf(-0.30f, -0.12f)) { steelDark.addRoundRect(q - 0.075f, -0.485f, q + 0.075f, -0.463f, 0.01f, 0.01f, cw); steelDark.addCircle(q, -0.495f, 0.012f, cw) }
        steelDark.moveTo(0.40f, -0.42f); steelDark.lineTo(0.56f, -0.475f); steelDark.lineTo(0.56f, -0.450f); steelDark.lineTo(0.40f, -0.390f); steelDark.close()
        red.addRect(-0.40f, -0.40f, 0.40f, -0.18f, cw)
        for (q in floatArrayOf(-0.25f, 0.25f)) { wheel.addCircle(q, -0.105f, 0.105f, cw); wheel.addCircle(q, -0.105f, 0.075f, Path.Direction.CCW); wheel.addCircle(q, -0.105f, 0.020f, cw)
            for (a in 0 until 4) { val dx = cos(a * 0.785f) * 0.08f; val dy = sin(a * 0.785f) * 0.08f; val nx = -dy * 0.07f; val ny = dx * 0.07f; wheel.moveTo(q - dx + nx, -0.105f - dy + ny); wheel.lineTo(q + dx + nx, -0.105f + dy + ny); wheel.lineTo(q + dx - nx, -0.105f + dy - ny); wheel.lineTo(q - dx - nx, -0.105f - dy - ny); wheel.close() } }
        // Tabeladaki sosisli
        bun.addRoundRect(-0.150f, -0.325f, 0.150f, -0.235f, 0.045f, 0.045f, cw); dog.addRoundRect(-0.180f, -0.345f, 0.180f, -0.280f, 0.033f, 0.033f, cw)
        mustard.moveTo(-0.145f, -0.318f); for (i in 0 until 8) { val a = -0.145f + i * 0.036f; mustard.quadTo(a + 0.018f, -0.318f + (if (i % 2 == 0) -0.030f else 0.030f), a + 0.036f, -0.318f) }
        for ((i, p) in arrayOf(bottleR, bottleY).withIndex()) { val q = 0.16f + i * 0.09f; p.addRoundRect(q - 0.024f, -0.555f, q + 0.024f, -0.465f, 0.012f, 0.012f, cw); CityShapes.addTriangle(p, q - 0.016f, -0.552f, q, -0.605f, q + 0.016f, -0.552f) }
        CityDetail.rectShade(cartShade, -0.40f, -0.435f, 0.40f, -0.13f, 0.24f); cartShade.addRect(-0.40f, -0.435f, 0.40f, -0.415f, cw)
        // Yangın musluğu
        hyd.addRect(-0.085f, -0.36f, 0.085f, -0.03f, cw); CityShapes.addHalfEllipse(hyd, 0f, -0.375f, 0.090f, 0.095f); hyd.addRect(-0.115f, -0.040f, 0.115f, 0f, cw); hyd.addRect(-0.024f, -0.50f, 0.024f, -0.46f, cw)
        hyd.addRoundRect(-0.150f, -0.300f, 0.150f, -0.215f, 0.02f, 0.02f, cw); hydDark.addRect(-0.108f, -0.388f, 0.108f, -0.362f, cw); hydDark.addCircle(0f, -0.225f, 0.054f, cw); hydDark.addRect(-0.168f, -0.312f, -0.145f, -0.203f, cw); hydDark.addRect(0.145f, -0.312f, 0.168f, -0.203f, cw)
        CityDetail.rectShade(hydShade, -0.085f, -0.36f, 0.085f, -0.03f, 0.34f); CityDetail.domeShade(hydShade, 0f, -0.375f, 0.090f, 0.095f)
    }

    fun draw(c: SceneContext) {
        val k = c.canvas; val f = c.fill; val lit = c.nightLit
        fun p(q: Path, col: Int) { f.color = c.pal.shade(col, 0f); k.drawPath(q, f) }
        k.save(); k.translate(cx, y); k.scale(s, s)
        f.color = CityDetail.shade(c, 1.1f); k.drawOval(-0.46f, -0.025f, 0.60f, 0.04f, f)
        p(pole, 0xFF8A929A.toInt()); p(bottleR, 0xFFC93A30.toInt()); p(bottleY, 0xFFEDBE3A.toInt())
        // Buhar
        for (i in 0..3) { val q = (c.t * 0.28f + i / 4f) % 1f; f.color = withAlpha(c.pal.shade(0xFFFFFFFF.toInt(), 0f), 0.34f * (1f - q) * minOf(1f, q * 5f)); k.drawCircle(-0.21f + sin(c.t * 1.1f + i * 2f) * 0.03f, -0.50f - 0.20f * q, 0.020f + 0.028f * q, f) }
        p(steel, 0xFFC7CED4.toInt()); p(steelDark, 0xFF8D969E.toInt()); p(red, 0xFFC93A30.toInt()); p(wheel, 0xFF33383E.toInt())
        p(bun, 0xFFE8B36B.toInt()); p(dog, 0xFFB5522E.toInt()); c.stroke.color = c.pal.shade(0xFFFFD54A.toInt(), 0f); c.stroke.strokeWidth = 0.015f; k.drawPath(mustard, c.stroke)
        f.color = CityDetail.shade(c, 1f); k.drawPath(cartShade, f)
        k.save(); k.rotate(sin(c.t * 0.8f) * 0.7f, 0f, -0.45f); p(umbA, 0xFFEDB92E.toInt()); p(umbB, 0xFF2F62A8.toInt()); f.color = CityDetail.shade(c, 1f); k.drawPath(umbShade, f); k.restore()
        k.restore()
        glow.draw(c, cx, y - s * 0.62f, s * 0.9f, lit * 0.6f)
        k.save(); k.translate(hx, y); k.scale(s, s)
        f.color = CityDetail.shade(c, 1.1f); k.drawOval(-0.14f, -0.02f, 0.26f, 0.03f, f)
        p(hyd, 0xFFD0392F.toInt()); p(hydDark, 0xFF9E2A24.toInt()); f.color = CityDetail.shade(c, 1f); k.drawPath(hydShade, f)
        k.restore()
        pigeon.draw(c, cx + s * 0.80f, y + s * 0.12f, s * 0.15f, -1f, 0.0f); pigeon.draw(c, cx + s * 1.12f, y + s * 0.24f, s * 0.15f, -1f, 0.5f); pigeon.draw(c, hx - s * 0.42f, y + s * 0.14f, s * 0.14f, 1f, 0.75f)
    }
}

/** Yavaşça süzülen zeplin; yan tarafındaki ışıklı yazı geceleri de okunur. */
class Blimp {
    private val hull = Path(); private val stripe = Path(); private val fins = Path(); private val gondola = Path(); private val glass = Path(); private val shade = Path()
    init {
        val cw = Path.Direction.CW
        hull.moveTo(0.50f, 0f); hull.cubicTo(0.48f, -0.17f, 0.15f, -0.185f, 0f, -0.18f); hull.cubicTo(-0.22f, -0.17f, -0.42f, -0.09f, -0.50f, 0f); hull.cubicTo(-0.42f, 0.09f, -0.22f, 0.17f, 0f, 0.18f); hull.cubicTo(0.15f, 0.185f, 0.48f, 0.17f, 0.50f, 0f); hull.close()
        stripe.moveTo(0.497f, 0.03f); stripe.quadTo(0f, 0.115f, -0.47f, 0.025f); stripe.lineTo(-0.43f, 0.060f); stripe.quadTo(0f, 0.165f, 0.485f, 0.075f); stripe.close()
        fins.moveTo(-0.33f, -0.12f); fins.lineTo(-0.47f, -0.225f); fins.lineTo(-0.55f, -0.225f); fins.lineTo(-0.47f, -0.03f); fins.close(); fins.moveTo(-0.33f, 0.12f); fins.lineTo(-0.47f, 0.225f); fins.lineTo(-0.55f, 0.225f); fins.lineTo(-0.47f, 0.03f); fins.close()
        fins.addRect(-0.56f, -0.018f, -0.40f, 0.018f, cw)
        gondola.addRoundRect(-0.07f, 0.17f, 0.13f, 0.235f, 0.022f, 0.022f, cw); for (i in 0..3) glass.addRect(-0.050f + i * 0.043f, 0.185f, -0.018f + i * 0.043f, 0.210f, cw)
        shade.moveTo(0.50f, 0f); shade.cubicTo(0.48f, 0.17f, 0.15f, 0.185f, 0f, 0.18f); shade.cubicTo(-0.22f, 0.17f, -0.42f, 0.09f, -0.50f, 0f); shade.quadTo(-0.1f, 0.17f, 0.50f, 0f); shade.close()
    }
    fun draw(c: SceneContext, x: Float, y: Float, s: Float, dir: Float, text: String) {
        val k = c.canvas; val f = c.fill; val lit = c.nightLit
        fun p(q: Path, col: Int, l: Float = 0f) { f.color = lerpColor(c.pal.shade(col, 0.10f), col, l); k.drawPath(q, f) }
        k.save(); k.translate(x, y + sin(c.t * 0.5f) * s * 0.015f); k.rotate(sin(c.t * 0.35f) * 1.2f)
        k.save(); k.scale(s * dir, s); p(fins, 0xFFD0453B.toInt()); p(gondola, 0xFF5B646E.toInt()); p(hull, 0xFFEDEFF0.toInt(), lit * 0.35f); p(stripe, 0xFFD0453B.toInt()); f.color = lerpColor(c.pal.shade(0xFF33465A.toInt(), 0f), 0xFFFFDFA0.toInt(), lit); k.drawPath(glass, f)
        f.color = CityDetail.shade(c, 0.9f); k.drawPath(shade, f)
        if (lit > 0.05f && sin(c.t * 3f) > 0.6f) { f.color = withAlpha(0xFFFF5A4A.toInt(), lit); k.drawCircle(-0.52f, -0.225f, 0.014f, f); k.drawCircle(0.03f, 0.243f, 0.012f, f) }
        k.restore()
        k.scale(s / 1000f, s / 1000f); f.textAlign = android.graphics.Paint.Align.CENTER; f.textSize = minOf(118f, 1180f / text.length)
        f.color = lerpColor(c.pal.shade(0xFF274B7A.toInt(), 0f), 0xFFFFC94A.toInt(), lit); k.drawText(text, 0f, -8f, f)
        k.restore()
    }
}

/** Nehrin üstünden geçen helikopter. */
class Helicopter {
    private val body = Path(); private val glass = Path(); private val skid = Path(); private val stripe = Path()
    init {
        val cw = Path.Direction.CW
        body.addOval(-0.22f, -0.17f, 0.30f, 0.15f, cw); body.moveTo(-0.10f, -0.13f); body.lineTo(-0.66f, -0.075f); body.lineTo(-0.72f, -0.22f); body.lineTo(-0.79f, -0.22f); body.lineTo(-0.76f, -0.02f); body.lineTo(-0.10f, 0.05f); body.close(); body.addRect(-0.03f, -0.225f, 0.05f, -0.14f, cw)
        glass.moveTo(0.06f, -0.135f); glass.cubicTo(0.20f, -0.14f, 0.28f, -0.07f, 0.292f, -0.005f); glass.lineTo(0.06f, 0.0f); glass.close(); glass.addRect(-0.10f, -0.105f, 0.02f, -0.01f, cw)
        stripe.moveTo(0.29f, 0.03f); stripe.lineTo(-0.74f, -0.055f); stripe.lineTo(-0.76f, -0.025f); stripe.lineTo(0.26f, 0.065f); stripe.close()
        skid.addRect(-0.16f, 0.215f, 0.26f, 0.232f, cw); skid.addRect(-0.08f, 0.12f, -0.063f, 0.22f, cw); skid.addRect(0.13f, 0.12f, 0.147f, 0.22f, cw)
    }
    fun draw(c: SceneContext, x: Float, y: Float, s: Float, dir: Float) {
        val k = c.canvas; val f = c.fill; val lit = c.nightLit
        fun p(q: Path, col: Int) { f.color = c.pal.shade(col, 0.06f); k.drawPath(q, f) }
        k.save(); k.translate(x, y + sin(c.t * 1.3f) * s * 0.04f); k.scale(s * dir, s); k.rotate(6f + sin(c.t * 0.9f) * 1.5f)
        p(skid, 0xFF3A3F46.toInt()); p(body, 0xFF2F62A8.toInt()); p(stripe, 0xFFF4F1EA.toInt()); f.color = lerpColor(c.pal.shade(0xFFA9CADB.toInt(), 0f), 0xFFFFE2A8.toInt(), lit * 0.7f); k.drawPath(glass, f)
        // Dönen pervaneler: bulanık disk ve parlayan kanat
        val a = cos(c.t * 37f); f.color = withAlpha(c.pal.shade(0xFF3A3F46.toInt(), 0f), 0.22f); k.drawOval(-0.58f, -0.252f, 0.60f, -0.222f, f); k.drawCircle(-0.755f, -0.12f, 0.11f, f)
        f.color = withAlpha(c.pal.shade(0xFF3A3F46.toInt(), 0f), 0.75f); k.drawRect(minOf(0f, a * 0.58f), -0.243f, maxOf(0f, a * 0.58f), -0.231f, f); k.drawRect(minOf(0f, -a * 0.58f), -0.243f, maxOf(0f, -a * 0.58f), -0.231f, f)
        if (lit > 0.05f && (c.t * 1.4f) % 1f < 0.3f) { f.color = withAlpha(0xFFFF5A4A.toInt(), lit); k.drawCircle(0.02f, 0.16f, 0.028f, f) }
        k.restore()
    }
}
