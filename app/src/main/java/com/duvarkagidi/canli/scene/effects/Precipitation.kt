package com.duvarkagidi.canli.scene.effects

import android.graphics.Canvas
import android.graphics.Paint
import com.duvarkagidi.canli.scene.Landscape
import com.duvarkagidi.canli.scene.Rand
import com.duvarkagidi.canli.scene.SkyPalette.Companion.withAlpha
import kotlin.math.min
import kotlin.math.sin

/**
 * Yağmur damlaları (göle düşenler halka bırakır) ve salınarak düşen kar taneleri.
 * Tüm parçacıklar baştan ayrılmış dizilerde tutulur.
 */
class Precipitation {
    private val rand = Rand(31337L)
    private lateinit var land: Landscape

    // Yağmur
    private val rx = FloatArray(RAIN_N)
    private val ry = FloatArray(RAIN_N)
    private val rv = FloatArray(RAIN_N)
    private val rl = FloatArray(RAIN_N)
    private val rEnd = FloatArray(RAIN_N)
    private val lines = FloatArray(RAIN_N * 4)
    private var rainActive = 0
    private var slant = 0f

    // Kar
    private val sx = FloatArray(SNOW_N)
    private val sy = FloatArray(SNOW_N)
    private val sv = FloatArray(SNOW_N)
    private val ss = FloatArray(SNOW_N)
    private val sp = FloatArray(SNOW_N)
    private val sf = FloatArray(SNOW_N)
    private var snowActive = 0

    // Göldeki halkalar
    private val ripX = FloatArray(RIP_N)
    private val ripY = FloatArray(RIP_N)
    private val ripAge = FloatArray(RIP_N) { 99f }
    private val ripLife = FloatArray(RIP_N) { 1f }
    private val ripR = FloatArray(RIP_N)
    private var nextRip = 0

    private val rainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND
    }
    private val snowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ripPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    fun build(land: Landscape) {
        this.land = land
        for (i in 0 until RAIN_N) respawnDrop(i, initial = true)
        for (i in 0 until SNOW_N) {
            sx[i] = rand.next() * land.width
            sy[i] = rand.next() * land.height
            val near = rand.next()
            ss[i] = land.minDim * (0.0022f + near * near * 0.0058f)
            sv[i] = land.height * (0.035f + 0.055f * near)   // yakındakiler daha hızlı
            sp[i] = rand.next() * 6.283f
            sf[i] = 0.5f + rand.next() * 1.1f
        }
        for (i in 0 until RIP_N) ripAge[i] = 99f
    }

    private fun respawnDrop(i: Int, initial: Boolean) {
        val l = land
        rl[i] = l.minDim * (0.02f + 0.025f * rand.next())
        rv[i] = l.height * (1.1f + 0.6f * rand.next())
        // Bir kısmı göle düşer (halka bırakır), kalanı öndeki zemine
        rEnd[i] = if (rand.next() < 0.4f) rand.range(l.horizonY, l.lakeBottom)
            else rand.range(l.lakeBottom, l.height * 1.02f)
        ry[i] = if (initial) rand.next() * rEnd[i] else -rl[i] - rand.next() * l.height * 0.25f
        rx[i] = rand.next() * l.width * 1.3f - l.width * 0.15f
    }

    fun update(dt: Float, timeSec: Float, rain: Float, snow: Float, windKmh: Float) {
        val l = land
        slant = (windKmh / 60f).coerceAtMost(1.2f) * 0.35f

        rainActive = if (rain > 0.01f) (RAIN_N * min(1f, rain * 1.2f)).toInt() else 0
        for (i in 0 until rainActive) {
            ry[i] += rv[i] * dt
            rx[i] += rv[i] * slant * dt
            if (ry[i] >= rEnd[i]) {
                if (rEnd[i] < l.lakeBottom) spawnRipple(rx[i], rEnd[i])
                respawnDrop(i, initial = false)
            }
        }

        snowActive = if (snow > 0.01f) (SNOW_N * min(1f, snow * 1.2f)).toInt() else 0
        val drift = l.minDim * windKmh * 0.0007f
        val sway = l.minDim * 0.025f
        for (i in 0 until snowActive) {
            sy[i] += sv[i] * dt
            sx[i] += (sin(timeSec * sf[i] + sp[i]) * sway + drift * (0.5f + ss[i] / (l.minDim * 0.008f))) * dt
            if (sy[i] > l.height + ss[i]) {
                sy[i] = -ss[i]
                sx[i] = rand.next() * l.width
            }
            if (sx[i] > l.width + ss[i]) sx[i] = -ss[i]
            else if (sx[i] < -ss[i]) sx[i] = l.width + ss[i]
        }

        for (i in 0 until RIP_N) if (ripAge[i] < ripLife[i]) ripAge[i] += dt
    }

    private fun spawnRipple(x: Float, y: Float) {
        if (x < 0f || x > land.width) return
        val i = nextRip
        nextRip = (nextRip + 1) % RIP_N
        // Uzaktakiler (ufka yakın) küçük, yakındakiler büyük
        val depth = (y - land.horizonY) / (land.lakeBottom - land.horizonY)
        ripX[i] = x; ripY[i] = y; ripAge[i] = 0f
        ripLife[i] = 0.8f + rand.next() * 0.5f
        ripR[i] = land.minDim * (0.010f + 0.016f * rand.next()) * (0.35f + depth * 0.9f)
    }

    fun drawRipples(canvas: Canvas, color: Int) {
        ripPaint.strokeWidth = (land.minDim * 0.0014f).coerceAtLeast(1f)
        for (i in 0 until RIP_N) {
            if (ripAge[i] >= ripLife[i]) continue
            val p = ripAge[i] / ripLife[i]
            val r = ripR[i] * (0.2f + 0.8f * p)
            ripPaint.color = withAlpha(color, (1f - p) * 0.55f)
            canvas.drawOval(ripX[i] - r, ripY[i] - r * 0.28f, ripX[i] + r, ripY[i] + r * 0.28f, ripPaint)
        }
    }

    fun drawRain(canvas: Canvas, color: Int, rain: Float) {
        if (rainActive == 0) return
        for (i in 0 until rainActive) {
            val k = i * 4
            lines[k] = rx[i]
            lines[k + 1] = ry[i]
            lines[k + 2] = rx[i] - rl[i] * slant
            lines[k + 3] = ry[i] - rl[i]
        }
        rainPaint.strokeWidth = (land.minDim * 0.0016f).coerceAtLeast(1f)
        rainPaint.color = withAlpha(color, 0.45f * min(1f, rain * 1.5f))
        canvas.drawLines(lines, 0, rainActive * 4, rainPaint)
    }

    fun drawSnow(canvas: Canvas, color: Int, snow: Float) {
        if (snowActive == 0) return
        snowPaint.color = withAlpha(color, 0.9f * min(1f, snow * 1.5f))
        for (i in 0 until snowActive) canvas.drawCircle(sx[i], sy[i], ss[i], snowPaint)
    }

    private companion object {
        const val RAIN_N = 280
        const val SNOW_N = 220
        const val RIP_N = 48
    }
}
