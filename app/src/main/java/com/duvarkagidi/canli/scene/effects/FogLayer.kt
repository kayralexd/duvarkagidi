package com.duvarkagidi.canli.scene.effects

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import com.duvarkagidi.canli.scene.Landscape
import com.duvarkagidi.canli.scene.SkyPalette.Companion.withAlpha
import java.util.Random

/**
 * Sis: üç yükseklikte (dağ eteği, göl, zemin) yavaşça kayan,
 * kenarları yumuşak yarı saydam katmanlar.
 */
class FogLayer {
    private val bx = FloatArray(LAYERS * BLOBS)
    private val by = FloatArray(LAYERS * BLOBS)
    private val rx = FloatArray(LAYERS * BLOBS)
    private val ry = FloatArray(LAYERS * BLOBS)
    private val spd = FloatArray(LAYERS * BLOBS)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var width = 1f
    private var lastColor = 0
    private var lastBuildMs = 0L

    fun build(land: Landscape) {
        val rnd = Random(9090L)
        width = land.width
        val h = land.height
        for (l in 0 until LAYERS) {
            val yc = when (l) {
                0 -> land.horizonY - h * 0.035f
                1 -> (land.horizonY + land.lakeBottom) * 0.5f
                else -> land.lakeBottom + h * 0.07f
            }
            for (b in 0 until BLOBS) {
                val i = l * BLOBS + b
                bx[i] = -0.2f * width + rnd.nextFloat() * 1.4f * width
                by[i] = yc + (rnd.nextFloat() - 0.5f) * h * 0.03f
                rx[i] = width * (0.35f + rnd.nextFloat() * 0.25f)
                ry[i] = h * (0.045f + rnd.nextFloat() * 0.03f)
                spd[i] = (0.4f + rnd.nextFloat() * 0.5f) * (0.7f + l * 0.25f)
            }
        }
        lastColor = 0
    }

    fun update(dt: Float, windPxPerSec: Float) {
        val v = windPxPerSec * 0.6f + width * 0.004f
        for (i in bx.indices) {
            bx[i] += v * spd[i] * dt
            if (bx[i] > width + rx[i]) bx[i] = -rx[i]
        }
    }

    fun draw(canvas: Canvas, layer: Int, amount: Float, color: Int, nowMs: Long) {
        if (amount < 0.01f) return
        ensureShader(color, nowMs)
        paint.alpha = (amount * 0.8f * 255).toInt().coerceIn(0, 255)
        for (b in 0 until BLOBS) {
            val i = layer * BLOBS + b
            canvas.save()
            canvas.translate(bx[i], by[i])
            canvas.scale(rx[i], ry[i])
            canvas.drawCircle(0f, 0f, 1f, paint)
            canvas.restore()
        }
    }

    /** Renk değişince gradyanı yeniden kur (en fazla saniyede 10 kez). */
    private fun ensureShader(color: Int, nowMs: Long) {
        if (color == lastColor) return
        if (lastColor != 0 && nowMs - lastBuildMs < 100) return
        lastColor = color
        lastBuildMs = nowMs
        paint.shader = RadialGradient(0f, 0f, 1f,
            intArrayOf(withAlpha(color, 0.85f), withAlpha(color, 0.5f), withAlpha(color, 0.15f), withAlpha(color, 0f)),
            floatArrayOf(0f, 0.4f, 0.75f, 1f), Shader.TileMode.CLAMP)
    }

    private companion object {
        const val LAYERS = 3
        const val BLOBS = 5
    }
}
