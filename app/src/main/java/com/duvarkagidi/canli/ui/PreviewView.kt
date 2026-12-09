package com.duvarkagidi.canli.ui

import android.content.Context
import android.graphics.Canvas
import android.os.SystemClock
import android.view.View
import com.duvarkagidi.canli.scene.SceneRenderer
import com.duvarkagidi.canli.scene.SceneState

/**
 * Duvar kâğıdının canlı önizlemesi. Duvar kâğıdıyla aynı çizim kodunu kullanır
 * ve ekranın en-boy oranını korur; böylece gerçek görünümün küçültülmüş hali olur.
 */
class PreviewView(context: Context, state: SceneState) : View(context) {
    private val renderer = SceneRenderer(state)

    /** genişlik / yükseklik (ekranın oranı) */
    var aspect = 9f / 16f
        set(value) { field = value; requestLayout() }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val maxW = MeasureSpec.getSize(widthMeasureSpec)
        val maxH = MeasureSpec.getSize(heightMeasureSpec)
        var w = maxW
        var h = (w / aspect).toInt()
        if (maxH > 0 && h > maxH) {
            h = maxH
            w = (h * aspect).toInt()
        }
        setMeasuredDimension(w, h)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        renderer.setSize(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        renderer.draw(canvas, SystemClock.uptimeMillis())
        // ~30 FPS; görünmezken onDraw çağrılmaz, döngü kendiliğinden durur
        postInvalidateDelayed(33)
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == VISIBLE) invalidate()
    }
}
