package com.duvarkagidi.canli.scene.effects

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import com.duvarkagidi.canli.scene.Landscape
import com.duvarkagidi.canli.scene.SkyPalette
import com.duvarkagidi.canli.scene.SkyPalette.Companion.clamp01
import com.duvarkagidi.canli.scene.SkyPalette.Companion.lerpColor
import com.duvarkagidi.canli.scene.SkyPalette.Companion.multiply
import com.duvarkagidi.canli.scene.SkyPalette.Companion.withAlpha
import java.util.Random

/**
 * Düz renkli, yuvarlak hatlı bulutlar. Rüzgâra göre sağa kayarlar.
 * Bulut örtüsü arttıkça daha çok bulut yumuşakça belirir.
 */
class CloudLayer {
    private val shapes = Array(SHAPES) { Path() }
    private val x = FloatArray(N)
    private val y = FloatArray(N)
    private val size = FloatArray(N)
    private val threshold = FloatArray(N)
    private val speed = FloatArray(N)
    private val shape = IntArray(N)
    private val far = BooleanArray(N)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var width = 1f

    fun build(land: Landscape) {
        val rnd = Random(4242L)
        width = land.width
        for (s in 0 until SHAPES) buildShape(shapes[s], rnd)
        for (i in 0 until N) {
            val extra = i >= BASE_N
            val f = if (extra) i % 2 == 0 else i % 3 != 0
            far[i] = f
            size[i] = land.minDim * when {
                extra -> if (f) 0.38f + rnd.nextFloat() * 0.2f else 0.5f + rnd.nextFloat() * 0.3f
                f -> 0.20f + rnd.nextFloat() * 0.16f
                else -> 0.36f + rnd.nextFloat() * 0.24f
            }
            val top = if (extra) land.skyTopY * 0.35f else land.skyTopY * (if (f) 0.7f else 0.9f)
            val bottom = land.mountainTopY * (if (f) 0.92f else 1.0f)
            y[i] = top + (bottom - top) * rnd.nextFloat()
            x[i] = -0.2f * width + rnd.nextFloat() * 1.4f * width
            // Eşikler: açık havada 1-2 bulut, parçalıda yarısı; ek büyük bulutlar
            // yalnızca kapalı havada (örtü > 0.6) belirir ve gökyüzünü doldurur.
            threshold[i] = if (extra) 0.6f + ((i - BASE_N) + rnd.nextFloat() * 0.8f) / (N - BASE_N) * 0.18f
                else ((i + rnd.nextFloat() * 0.8f) / BASE_N) * 0.78f
            speed[i] = if (f) 0.5f + rnd.nextFloat() * 0.2f else 0.9f + rnd.nextFloat() * 0.3f
            shape[i] = rnd.nextInt(SHAPES)
        }
    }

    /** Birim bulut: genişlik 1, taban y=0, tümsekler yukarıda. */
    private fun buildShape(path: Path, rnd: Random) {
        path.reset()
        val tmp = Path()
        tmp.addRoundRect(0.04f, -0.13f, 0.96f, 0f, 0.065f, 0.065f, Path.Direction.CW)
        path.op(tmp, Path.Op.UNION)
        val bumps = 3 + rnd.nextInt(3)
        for (b in 0 until bumps) {
            val t = b / (bumps - 1f)
            val cx = 0.17f + 0.66f * t + (rnd.nextFloat() - 0.5f) * 0.06f
            val mid = 1f - kotlin.math.abs(t - 0.5f) * 1.4f
            val r = 0.09f + 0.07f * mid + rnd.nextFloat() * 0.05f
            tmp.reset()
            tmp.addCircle(cx, -0.06f - r * 0.6f, r, Path.Direction.CW)
            path.op(tmp, Path.Op.UNION)
        }
        tmp.reset()
        tmp.addRect(-1f, 0f, 2f, 1f, Path.Direction.CW)
        path.op(tmp, Path.Op.DIFFERENCE)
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
        var body = lerpColor(multiply(WHITE, pal.light), pal.skyHorizon, 0.18f)
        body = lerpColor(body, multiply(GRAY, pal.light), overcast * 0.85f)
        if (farLayer) body = lerpColor(body, pal.skyMid, 0.3f)
        val under = multiply(body, UNDER)
        for (i in 0 until N) {
            if (far[i] != farLayer) continue
            val a = clamp01((cover - threshold[i]) * 5f) * (if (farLayer) 0.85f else 0.95f)
            if (a < 0.01f) continue
            val s = size[i]
            canvas.save()
            canvas.translate(x[i], y[i])
            canvas.scale(s, s)
            paint.color = withAlpha(under, a)
            canvas.drawPath(shapes[shape[i]], paint)
            canvas.translate(0f, -0.035f)
            paint.color = withAlpha(body, a)
            canvas.drawPath(shapes[shape[i]], paint)
            canvas.restore()
        }
    }

    private companion object {
        const val BASE_N = 18
        const val N = 34
        const val SHAPES = 4
        val WHITE = 0xFFFFFFFF.toInt()
        val GRAY = 0xFF8E97A4.toInt()
        val UNDER = 0xFFC4CAD8.toInt()
    }
}
