package com.duvarkagidi.canli.scene

import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import com.duvarkagidi.canli.scene.SkyPalette.Companion.withAlpha

/** Kenarlara doğru yumuşakça sönen ışık halesi (lamba, far). Gradyan bir kez kurulur. */
class Glow(color: Int) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(0f, 0f, 1f,
            intArrayOf(withAlpha(color, 0.6f), withAlpha(color, 0.25f), withAlpha(color, 0.07f), withAlpha(color, 0f)),
            floatArrayOf(0f, 0.22f, 0.55f, 1f), Shader.TileMode.CLAMP)
    }

    fun draw(c: SceneContext, x: Float, y: Float, radius: Float, alpha: Float) {
        if (alpha <= 0.01f || radius <= 0f) return
        paint.alpha = (alpha.coerceAtMost(1f) * 255).toInt()
        val canvas = c.canvas
        canvas.save()
        canvas.translate(x, y)
        canvas.scale(radius, radius)
        canvas.drawCircle(0f, 0f, 1f, paint)
        canvas.restore()
    }
}
