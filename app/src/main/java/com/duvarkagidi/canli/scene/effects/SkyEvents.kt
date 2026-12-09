package com.duvarkagidi.canli.scene.effects

import android.graphics.Canvas
import android.graphics.Paint
import com.duvarkagidi.canli.scene.Landscape
import com.duvarkagidi.canli.scene.Rand
import com.duvarkagidi.canli.scene.SkyPalette.Companion.withAlpha
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/**
 * Seyrek olaylar: fırtınada yumuşak şimşek, açık gecelerde kayan yıldız.
 * Şimşek göz yormasın diye yalnızca hafif bir aydınlanmadır, keskin çakma yoktur.
 */
class SkyEvents {
    private val rand = Rand(777L)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND
    }
    private val fill = Paint()

    /** Şu anki şimşek parlaklığı 0..1 */
    var flash = 0f; private set
    private var flashT = 99f
    private var doubleFlash = false
    private var nextFlash = 3f
    private var flashPower = 1f

    private var shootT = 99f
    private var shootLife = 0.8f
    private var nextShoot = 8f
    private var shootX = 0f
    private var shootY = 0f
    private var dirX = 0f
    private var dirY = 0f
    private var shootSpeed = 0f

    fun update(dt: Float, storm: Float, rain: Float, clearNight: Boolean, land: Landscape) {
        // Şimşek: fırtınada ~3 sn sonra ilki, sonra 9-23 sn arayla.
        // Yağmurda daha seyrek (25-55 sn) ve daha hafif.
        val stormy = storm > 0.4f
        if (stormy || rain > 0.4f) {
            nextFlash -= dt
            if (nextFlash <= 0f) {
                flashT = 0f
                doubleFlash = rand.next() < (if (stormy) 0.45f else 0.2f)
                flashPower = if (stormy) 1f else 0.6f + rand.next() * 0.2f
                nextFlash = if (stormy) 9f + rand.next() * 14f else 25f + rand.next() * 30f
            }
        } else {
            nextFlash = 3f
        }
        flashT += dt
        flash = envelope(flashT) * flashPower * maxOf(storm, rain).coerceAtMost(1f)

        // Kayan yıldız: açık gecelerde 25-70 sn arayla
        if (clearNight) {
            nextShoot -= dt
            if (nextShoot <= 0f) startShootingStar(land)
        }
        shootT += dt
    }

    private fun envelope(t: Float): Float {
        if (t > 3f) return 0f
        var v = if (t < 0.07f) t / 0.07f else exp(-(t - 0.07f) / 0.32f)
        if (doubleFlash && t > 0.22f) {
            val u = t - 0.22f
            v += 0.6f * (if (u < 0.06f) u / 0.06f else exp(-(u - 0.06f) / 0.25f))
        }
        return v.coerceAtMost(1f)
    }

    private fun startShootingStar(land: Landscape) {
        shootT = 0f
        shootLife = 0.7f + rand.next() * 0.4f
        nextShoot = 25f + rand.next() * 45f
        shootX = land.width * (0.15f + 0.7f * rand.next())
        shootY = land.skyTopY * 0.5f + rand.next() * land.mountainTopY * 0.4f
        val angle = (0.3f + rand.next() * 0.35f).toDouble()     // 17-37° aşağı
        val sign = if (rand.next() < 0.5f) -1f else 1f
        dirX = (cos(angle) * sign).toFloat()
        dirY = sin(angle).toFloat()
        shootSpeed = land.minDim * (1.1f + rand.next() * 0.5f)
    }

    fun drawShootingStar(canvas: Canvas, land: Landscape, alpha: Float) {
        if (shootT >= shootLife || alpha < 0.05f) return
        val p = shootT / shootLife
        val fade = sin(p * PI).toFloat() * alpha
        val hx = shootX + dirX * shootSpeed * shootT
        val hy = shootY + dirY * shootSpeed * shootT
        val len = land.minDim * 0.12f
        val w = (land.minDim * 0.0025f).coerceAtLeast(1.5f)
        for (k in 0 until SEGMENTS) {
            val a0 = k / SEGMENTS.toFloat()
            val a1 = (k + 1) / SEGMENTS.toFloat()
            paint.color = withAlpha(STAR, fade * (1f - a0))
            paint.strokeWidth = w * (1f - a0 * 0.7f)
            canvas.drawLine(hx - dirX * len * a0, hy - dirY * len * a0,
                hx - dirX * len * a1, hy - dirY * len * a1, paint)
        }
    }

    /** Gökyüzünün aydınlanması (dağların arkasında kalır). */
    fun drawSkyFlash(canvas: Canvas, land: Landscape) {
        if (flash < 0.005f) return
        fill.color = withAlpha(FLASH, flash * 0.20f)
        canvas.drawRect(0f, 0f, land.width, land.horizonY, fill)
    }

    /** Tüm sahneye çok hafif yansıma. */
    fun drawScreenFlash(canvas: Canvas, land: Landscape) {
        if (flash < 0.005f) return
        fill.color = withAlpha(FLASH, flash * 0.05f)
        canvas.drawRect(0f, 0f, land.width, land.height, fill)
    }

    private companion object {
        const val SEGMENTS = 6
        val STAR = 0xFFF4F6FF.toInt()
        val FLASH = 0xFFDDE4FF.toInt()
    }
}
