package com.duvarkagidi.canli.scene.effects

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import com.duvarkagidi.canli.scene.Scenery
import com.duvarkagidi.canli.scene.SkyPalette
import com.duvarkagidi.canli.scene.SkyPalette.Companion.clamp01
import com.duvarkagidi.canli.scene.SkyPalette.Companion.lerpColor
import com.duvarkagidi.canli.scene.SkyPalette.Companion.multiply
import com.duvarkagidi.canli.scene.SkyPalette.Companion.withAlpha
import java.util.Random

/**
 * Düz renkli, yuvarlak hatlı bulutlar. Rüzgâra göre sağa kayarlar.
 * Bulut örtüsü arttıkça daha çok bulut yumuşakça belirir. Bulutlar
 * göğe eşit dağılır; kapalı havada da birbirinden ayrı durur.
 */
class CloudLayer {
    private val shapes = Array(SHAPES) { Path() }
    private val shades = Array(SHAPES) { Path() }   // alt gölge
    private val lights = Array(SHAPES) { Path() }   // üst ışık
    private val x = FloatArray(N)
    private val y = FloatArray(N)
    private val size = FloatArray(N)
    private val threshold = FloatArray(N)
    private val speed = FloatArray(N)
    private val shape = IntArray(N)
    private val far = BooleanArray(N)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var width = 1f

    fun build(land: Scenery) {
        val rnd = Random(4242L)
        width = land.width
        for (s in 0 until SHAPES) {
            buildShape(shapes[s], rnd)
            cutShifted(shades[s], shapes[s], 0.02f, -0.045f)
            cutShifted(lights[s], shapes[s], 0.022f, 0.026f)
        }
        for (i in 0 until N) {
            val f = i % 3 != 0
            far[i] = f
            size[i] = land.minDim * if (f) 0.22f + rnd.nextFloat() * 0.18f else 0.36f + rnd.nextFloat() * 0.20f
            val top = land.skyTopY * (if (f) 0.7f else 0.9f)
            val bottom = land.mountainTopY * (if (f) 0.92f else 1.0f)
            // Birkaç aday yerden öncekilere en uzağı seçilir: bulutlar ayrı ayrı durur
            var best = -1f
            for (k in 0 until 40) {
                val px = -0.15f * width + rnd.nextFloat() * 1.2f * width
                val py = top + (bottom - top) * rnd.nextFloat()
                var d = 9f
                for (j in 0 until i) {
                    val ddx = kotlin.math.abs(px + size[i] / 2 - x[j] - size[j] / 2) / ((size[i] + size[j]) * 0.5f)
                    val ddy = kotlin.math.abs(py - y[j]) / ((size[i] + size[j]) * 0.17f)
                    d = minOf(d, maxOf(ddx, ddy))
                }
                if (d > best) { best = d; x[i] = px; y[i] = py }
            }
            // Eşikler: açık havada 1-2 bulut, parçalıda yarısı
            threshold[i] = i / N.toFloat() * 0.85f
            speed[i] = if (f) 0.55f else 0.95f   // aynı kattakiler birlikte kayar, birbirine girmez
            shape[i] = rnd.nextInt(SHAPES)
        }
    }

    /** [src] içinden kendisinin kaydırılmış hâlini çıkarır: kenarda ince bir hilal kalır. */
    private fun cutShifted(out: Path, src: Path, dx: Float, dy: Float) {
        val m = Path(); val t = Path()
        t.addPath(src); t.op(src, Path.Op.UNION)
        shifted(m, dx, dy)
        out.reset(); out.op(t, m, Path.Op.DIFFERENCE)
    }

    private val bumpX = FloatArray(MAX_BUMPS); private val bumpY = FloatArray(MAX_BUMPS); private val bumpR = FloatArray(MAX_BUMPS)
    private var bumpN = 0

    /** Son kurulan bulutun (dx, dy) kaydırılmış kopyası. */
    private fun shifted(path: Path, dx: Float, dy: Float) {
        path.reset()
        val tmp = Path()
        tmp.addRoundRect(0.03f + dx, -0.12f + dy, 0.97f + dx, dy, 0.06f, 0.06f, Path.Direction.CW)
        path.op(tmp, Path.Op.UNION)
        for (b in 0 until bumpN) {
            tmp.reset(); tmp.addCircle(bumpX[b] + dx, bumpY[b] + dy, bumpR[b], Path.Direction.CW)
            path.op(tmp, Path.Op.UNION)
        }
        tmp.reset(); tmp.addRect(-1f, dy, 2f, 1f, Path.Direction.CW)
        path.op(tmp, Path.Op.DIFFERENCE)
    }

    /** Birim bulut: genişlik 1, taban y=0. Ortası kabarık, iki yana alçalan tümsekler. */
    private fun buildShape(path: Path, rnd: Random) {
        bumpN = 5 + rnd.nextInt(3)
        val peak = 0.36f + rnd.nextFloat() * 0.28f
        for (b in 0 until bumpN) {
            val t = b / (bumpN - 1f)
            val d = (t - peak) / (if (t < peak) peak else 1f - peak)
            val mid = 1f - d * d
            val r = 0.070f + 0.075f * mid + rnd.nextFloat() * 0.022f
            bumpX[b] = 0.12f + 0.76f * t + (rnd.nextFloat() - 0.5f) * 0.03f
            bumpY[b] = -0.045f - r * 0.35f - 0.075f * mid
            bumpR[b] = r
        }
        shifted(path, 0f, 0f)
    }

    fun update(dt: Float, windPxPerSec: Float) {
        for (i in 0 until N) {
            x[i] += windPxPerSec * speed[i] * dt
            if (x[i] > width + size[i] * 0.05f) x[i] = -size[i] * 1.05f
        }
    }

    fun draw(canvas: Canvas, pal: SkyPalette, cover: Float, overcast: Float, farLayer: Boolean) {
        if (cover < 0.01f) return
        // Işığa göre renk: gün batımında turuncu, gece koyu mavi-gri, kapalı havada gri
        var body = lerpColor(multiply(WHITE, pal.light), pal.skyHorizon, 0.12f)
        body = lerpColor(body, multiply(GRAY, pal.light), overcast * 0.75f)
        if (farLayer) body = lerpColor(body, pal.skyMid, 0.3f)
        val under = multiply(body, UNDER)
        val top = lerpColor(body, multiply(WHITE, pal.light), 0.55f * (1f - overcast * 0.6f))
        for (i in 0 until N) {
            if (far[i] != farLayer) continue
            val a = clamp01((cover - threshold[i]) * 8f)
            if (a < 0.01f) continue
            val s = size[i]; val k = shape[i]
            canvas.save()
            canvas.translate(x[i], y[i])
            canvas.scale(s, s)
            paint.color = withAlpha(body, a); canvas.drawPath(shapes[k], paint)
            paint.color = withAlpha(under, a); canvas.drawPath(shades[k], paint)
            paint.color = withAlpha(top, a * 0.85f); canvas.drawPath(lights[k], paint)
            canvas.restore()
        }
    }

    private companion object {
        const val N = 12
        const val SHAPES = 5
        const val MAX_BUMPS = 8
        val WHITE = 0xFFFFFFFF.toInt()
        val GRAY = 0xFFA0A8B4.toInt()
        val UNDER = 0xFFD2D8E4.toInt()
    }
}
