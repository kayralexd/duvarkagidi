package com.duvarkagidi.canli

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader

/**
 * Çizim katmanı. Aşama 1: basit bir gökyüzü gradyanı ve
 * döngünün çalıştığını gösteren, yavaşça süzülen bir ışık.
 * draw() içinde nesne oluşturulmaz; tüm nesneler setSize'da hazırlanır.
 */
class SceneRenderer {
    private var width = 1
    private var height = 1

    private val skyPaint = Paint()
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(200, 255, 236, 180)
    }

    fun setSize(w: Int, h: Int) {
        width = w.coerceAtLeast(1)
        height = h.coerceAtLeast(1)
        skyPaint.shader = LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            intArrayOf(
                Color.rgb(22, 40, 84),
                Color.rgb(70, 110, 170),
                Color.rgb(240, 170, 120)
            ),
            floatArrayOf(0f, 0.6f, 1f),
            Shader.TileMode.CLAMP
        )
    }

    fun draw(canvas: Canvas, timeMs: Long) {
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), skyPaint)

        // 20 saniyede bir soldan sağa süzülen ışık: animasyonun çalıştığının kanıtı.
        val t = (timeMs % 20_000L) / 20_000f
        val x = width * (0.1f + 0.8f * t)
        val y = height * 0.35f
        canvas.drawCircle(x, y, width * 0.05f, glowPaint)
    }
}
