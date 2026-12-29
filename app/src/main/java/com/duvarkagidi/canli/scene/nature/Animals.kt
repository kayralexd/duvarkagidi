package com.duvarkagidi.canli.scene.nature

import android.graphics.Path
import com.duvarkagidi.canli.scene.SceneContext
import com.duvarkagidi.canli.scene.SkyPalette.Companion.withAlpha
import com.duvarkagidi.canli.scene.city.CityDetail
import kotlin.math.abs
import kotlin.math.sin

/** Doğa sahnesinin hayvanları. Birim boy 1, taban y = 0, yüz +x yönünde. */
class Animals {
    private val deerBody = Path(); private val deerNeck = Path(); private val deerEar = Path(); private val antler = Path(); private val deerSpots = Path()
    private val foxBody = Path(); private val foxTail = Path(); private val foxTip = Path(); private val foxHead = Path(); private val foxWhite = Path(); private val foxEar = Path()
    private val rabbit = Path(); private val rabbitEar = Path()
    private val duck = Path(); private val duckHead = Path(); private val duckWing = Path(); private val bill = Path()
    private val fish = Path()

    init {
        val cw = Path.Direction.CW
        deerBody.moveTo(-0.36f, -0.50f); deerBody.cubicTo(-0.36f, -0.68f, -0.10f, -0.66f, 0.08f, -0.64f); deerBody.cubicTo(0.24f, -0.66f, 0.34f, -0.60f, 0.32f, -0.46f)
        deerBody.cubicTo(0.28f, -0.32f, 0.05f, -0.36f, -0.10f, -0.36f); deerBody.cubicTo(-0.24f, -0.34f, -0.36f, -0.34f, -0.36f, -0.50f); deerBody.close()
        deerNeck.moveTo(0.14f, -0.62f); deerNeck.quadTo(0.28f, -0.76f, 0.34f, -0.95f); deerNeck.quadTo(0.42f, -1.03f, 0.50f, -0.96f); deerNeck.lineTo(0.63f, -0.885f); deerNeck.quadTo(0.655f, -0.845f, 0.60f, -0.835f)
        deerNeck.lineTo(0.47f, -0.845f); deerNeck.quadTo(0.42f, -0.66f, 0.32f, -0.46f); deerNeck.close()
        deerEar.moveTo(0.37f, -0.985f); deerEar.quadTo(0.24f, -1.07f, 0.22f, -1.01f); deerEar.quadTo(0.28f, -0.95f, 0.38f, -0.94f); deerEar.close()
        for (o in floatArrayOf(0f, 0.045f)) {
            antler.moveTo(0.41f + o, -1.0f); antler.quadTo(0.30f + o, -1.16f, 0.36f + o, -1.34f); antler.moveTo(0.345f + o, -1.16f); antler.quadTo(0.44f + o, -1.18f, 0.47f + o, -1.28f)
            antler.moveTo(0.335f + o, -1.24f); antler.quadTo(0.26f + o, -1.28f, 0.25f + o, -1.36f)
        }
        for (i in 0 until 9) deerSpots.addCircle(-0.28f + (i % 5) * 0.085f + (i / 5) * 0.04f, -0.58f + (i / 5) * 0.065f, 0.013f, cw)

        foxBody.moveTo(-0.42f, -0.32f); foxBody.cubicTo(-0.36f, -0.50f, 0.10f, -0.46f, 0.30f, -0.52f); foxBody.quadTo(0.42f, -0.44f, 0.32f, -0.26f); foxBody.cubicTo(0.10f, -0.18f, -0.20f, -0.22f, -0.40f, -0.20f); foxBody.close()
        foxTail.moveTo(-0.36f, -0.36f); foxTail.cubicTo(-0.60f, -0.56f, -0.98f, -0.44f, -1.05f, -0.22f); foxTail.cubicTo(-0.86f, -0.16f, -0.58f, -0.18f, -0.38f, -0.24f); foxTail.close()
        foxTip.moveTo(-0.90f, -0.425f); foxTip.quadTo(-1.0f, -0.36f, -1.05f, -0.22f); foxTip.quadTo(-0.95f, -0.175f, -0.84f, -0.185f); foxTip.quadTo(-0.92f, -0.30f, -0.90f, -0.425f); foxTip.close()
        foxHead.moveTo(0.24f, -0.58f); foxHead.quadTo(0.34f, -0.74f, 0.50f, -0.66f); foxHead.lineTo(0.74f, -0.52f); foxHead.quadTo(0.60f, -0.44f, 0.42f, -0.42f); foxHead.quadTo(0.28f, -0.42f, 0.24f, -0.58f); foxHead.close()
        foxWhite.moveTo(0.74f, -0.52f); foxWhite.quadTo(0.60f, -0.44f, 0.42f, -0.42f); foxWhite.quadTo(0.52f, -0.50f, 0.74f, -0.52f); foxWhite.close(); foxWhite.addOval(0.18f, -0.42f, 0.36f, -0.24f, cw)
        foxEar.moveTo(0.28f, -0.64f); foxEar.lineTo(0.29f, -0.84f); foxEar.lineTo(0.40f, -0.70f); foxEar.close(); foxEar.moveTo(0.39f, -0.69f); foxEar.lineTo(0.44f, -0.85f); foxEar.lineTo(0.50f, -0.66f); foxEar.close()

        rabbit.addOval(-0.40f, -0.50f, 0.22f, -0.02f, cw); rabbit.addOval(0.06f, -0.66f, 0.42f, -0.34f, cw); rabbit.addOval(-0.30f, -0.14f, 0.02f, 0f, cw); rabbit.addOval(0.08f, -0.18f, 0.24f, 0f, cw)
        rabbitEar.moveTo(0.15f, -0.60f); rabbitEar.quadTo(-0.06f, -0.94f, 0.03f, -1.0f); rabbitEar.quadTo(0.16f, -0.94f, 0.23f, -0.63f); rabbitEar.close()
        rabbitEar.moveTo(0.20f, -0.62f); rabbitEar.quadTo(0.10f, -0.98f, 0.18f, -1.02f); rabbitEar.quadTo(0.30f, -0.94f, 0.30f, -0.62f); rabbitEar.close()

        duck.moveTo(-0.52f, -0.30f); duck.quadTo(-0.38f, -0.24f, -0.20f, -0.30f); duck.quadTo(0.10f, -0.34f, 0.30f, -0.22f); duck.quadTo(0.42f, -0.04f, 0.20f, 0.03f); duck.lineTo(-0.28f, 0.03f); duck.quadTo(-0.48f, -0.04f, -0.52f, -0.30f); duck.close()
        duckHead.moveTo(0.10f, -0.22f); duckHead.quadTo(0.18f, -0.36f, 0.14f, -0.46f); duckHead.quadTo(0.14f, -0.62f, 0.29f, -0.62f); duckHead.quadTo(0.43f, -0.60f, 0.41f, -0.46f); duckHead.quadTo(0.36f, -0.32f, 0.36f, -0.14f); duckHead.close()
        duckWing.moveTo(-0.34f, -0.20f); duckWing.quadTo(-0.06f, -0.32f, 0.12f, -0.18f); duckWing.quadTo(-0.02f, -0.02f, -0.34f, -0.20f); duckWing.close()
        bill.moveTo(0.39f, -0.53f); bill.lineTo(0.56f, -0.47f); bill.quadTo(0.52f, -0.42f, 0.39f, -0.44f); bill.close()

        fish.moveTo(0.5f, 0f); fish.quadTo(0.15f, -0.30f, -0.25f, -0.05f); fish.lineTo(-0.52f, -0.24f); fish.lineTo(-0.44f, 0f); fish.lineTo(-0.52f, 0.24f); fish.lineTo(-0.25f, 0.05f); fish.quadTo(0.15f, 0.30f, 0.5f, 0f); fish.close()
    }

    private fun f(c: SceneContext, p: Path, col: Int, h: Float = 0.02f) { c.fill.color = c.pal.shade(col, h); c.canvas.drawPath(p, c.fill) }
    private fun begin(c: SceneContext, x: Float, y: Float, s: Float, dir: Float, shadowW: Float) {
        val k = c.canvas; k.save(); k.translate(x, y); k.scale(s * dir, s)
        c.fill.color = CityDetail.shade(c, 1f); k.drawOval(-shadowW, -0.03f, shadowW, 0.035f, c.fill)
    }
    /** Yürürken sallanan bacak. */
    private fun leg(c: SceneContext, x: Float, top: Float, ph: Float, amp: Float, w: Float, col: Int) {
        val a = sin(ph) * amp; val kx = x + a * 0.45f; val lift = maxOf(0f, sin(ph + 1.4f)) * amp * 0.22f
        c.stroke.color = c.pal.shade(col, 0.02f); c.stroke.strokeWidth = w
        c.canvas.drawLine(x, top, kx, top * 0.48f, c.stroke); c.canvas.drawLine(kx, top * 0.48f, x + a * 0.55f, -lift, c.stroke)
    }

    /** walk 0..1 yürüyüş; graze 0..1 başını eğme (otlama ya da su içme). */
    fun deer(c: SceneContext, x: Float, y: Float, s: Float, dir: Float, phase: Float, walk: Float, graze: Float, antlers: Boolean) {
        val k = c.canvas; begin(c, x, y, s, dir, 0.36f)
        val amp = 0.24f * walk
        leg(c, -0.24f, -0.40f, phase + 3.1f, amp, 0.040f, DEER_D); leg(c, 0.20f, -0.40f, phase, amp, 0.040f, DEER_D)
        f(c, deerBody, DEER); c.fill.color = c.pal.shade(0xFFF4EAD8.toInt(), 0.02f); k.drawOval(-0.41f, -0.60f, -0.33f, -0.46f, c.fill); k.drawPath(deerSpots, c.fill)
        leg(c, -0.29f, -0.42f, phase, amp, 0.046f, DEER); leg(c, 0.25f, -0.42f, phase + 3.1f, amp, 0.046f, DEER)
        k.save(); k.rotate(graze * 92f, 0.22f, -0.54f)
        if (antlers) { c.stroke.color = c.pal.shade(0xFF7A5C40.toInt(), 0.02f); c.stroke.strokeWidth = 0.024f; k.drawPath(antler, c.stroke) }
        f(c, deerNeck, DEER); f(c, deerEar, DEER_D)
        c.fill.color = c.pal.shade(0xFF2A211C.toInt(), 0f); k.drawCircle(0.625f, -0.862f, 0.019f, c.fill); k.drawCircle(0.465f, -0.935f, 0.015f, c.fill)
        k.restore(); k.restore()
    }

    fun fox(c: SceneContext, x: Float, y: Float, s: Float, dir: Float, phase: Float, walk: Float) {
        val k = c.canvas; begin(c, x, y - abs(sin(phase)) * s * 0.02f * walk, s, dir, 0.45f)
        val amp = 0.26f * walk
        leg(c, -0.30f, -0.26f, phase + 3.1f, amp, 0.050f, FOX_D); leg(c, 0.22f, -0.28f, phase, amp, 0.050f, FOX_D)
        k.save(); k.rotate(sin(phase * 0.5f) * 5f, -0.36f, -0.3f); f(c, foxTail, FOX); f(c, foxTip, WHITE); k.restore()
        f(c, foxBody, FOX); leg(c, -0.35f, -0.26f, phase, amp, 0.055f, FOX_L); leg(c, 0.27f, -0.28f, phase + 3.1f, amp, 0.055f, FOX_L)
        f(c, foxEar, FOX_D); f(c, foxHead, FOX); f(c, foxWhite, WHITE)
        c.fill.color = c.pal.shade(0xFF2A211C.toInt(), 0f); k.drawCircle(0.735f, -0.52f, 0.024f, c.fill); k.drawCircle(0.49f, -0.575f, 0.019f, c.fill); k.restore()
    }

    /** hop: 0..1 tek zıplayışın ilerlemesi (0 = yerde). */
    fun rabbit(c: SceneContext, x: Float, y: Float, s: Float, dir: Float, hop: Float) {
        val k = c.canvas; val up = 4f * hop * (1f - hop)
        k.save(); k.translate(x, y); k.scale(s * dir, s); c.fill.color = CityDetail.shade(c, 1f - up * 0.4f); k.drawOval(-0.36f, -0.03f, 0.32f, 0.04f, c.fill)
        k.translate(0f, -up * 0.42f); k.rotate((hop - 0.5f) * 26f * (if (hop > 0f) 1f else 0f))
        c.fill.color = c.pal.shade(WHITE, 0.02f); k.drawCircle(-0.40f, -0.24f, 0.085f, c.fill)
        f(c, rabbitEar, HARE_D); f(c, rabbit, HARE)
        c.fill.color = c.pal.shade(0xFF2A211C.toInt(), 0f); k.drawCircle(0.31f, -0.53f, 0.024f, c.fill); k.restore()
    }

    /** Anne ördek ve arkasında sıra sıra yavrular. */
    fun ducks(c: SceneContext, x: Float, y: Float, s: Float, dir: Float) {
        for (i in 5 downTo 0) {
            val m = i == 0; val sz = if (m) s else s * 0.52f; val dx = x - dir * (if (m) 0f else s * (0.62f + i * 0.60f)); val dy = y + sin(c.t * 2.2f + i * 1.1f) * s * 0.02f + (if (m) 0f else s * 0.06f * (i % 2))
            val k = c.canvas; k.save(); k.translate(dx, dy); k.scale(sz * dir, sz)
            c.fill.color = withAlpha(c.pal.shade(0xFFFFFFFF.toInt(), 0.1f), 0.28f); k.drawOval(-1.0f, -0.02f, 0.45f, 0.07f, c.fill)
            f(c, duck, if (m) 0xFF9B7F63.toInt() else 0xFFE8C95A.toInt()); f(c, duckWing, if (m) 0xFF7C634C.toInt() else 0xFFD3B044.toInt())
            f(c, duckHead, if (m) 0xFF2F6B4F.toInt() else 0xFFEFD36C.toInt()); f(c, bill, 0xFFE59A35.toInt())
            c.fill.color = c.pal.shade(0xFF2A211C.toInt(), 0f); k.drawCircle(0.31f, -0.52f, 0.022f, c.fill); k.restore()
        }
    }

    fun fishJump(c: SceneContext, ox: Float, oy: Float, s: Float, dir: Float, p: Float, width: Float) {
        val reach = s * 2.6f; val high = s * 2.2f
        if (p > 0f && p < 1f) {
            val k = c.canvas; k.save(); k.clipRect(0f, 0f, width, oy)
            k.translate(ox + dir * reach * (p - 0.5f), oy + s * 0.2f - (high + s * 0.2f) * 4f * p * (1f - p)); k.scale(dir * s, s)
            k.rotate((kotlin.math.atan2(-(high * 4f) * (1f - 2f * p), reach) * 57.2958f)); f(c, fish, 0xFFB9C7CE.toInt()); k.restore()
        }
        com.duvarkagidi.canli.scene.effects.splash(c, ox - dir * reach * 0.45f, oy, p / 0.4f, s * 0.7f); com.duvarkagidi.canli.scene.effects.splash(c, ox + dir * reach * 0.45f, oy, (p - 0.92f) / 0.5f, s * 0.9f)
    }

    private companion object {
        val DEER = 0xFFB07A4A.toInt(); val DEER_D = 0xFF8C5D38.toInt(); val FOX = 0xFFD9742F.toInt(); val FOX_L = 0xFFBF5F22.toInt(); val FOX_D = 0xFF4A3128.toInt()
        val WHITE = 0xFFF7F1E6.toInt(); val HARE = 0xFFA98E70.toInt(); val HARE_D = 0xFF8C7257.toInt()
    }
}
