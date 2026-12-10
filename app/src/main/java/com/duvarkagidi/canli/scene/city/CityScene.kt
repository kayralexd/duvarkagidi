package com.duvarkagidi.canli.scene.city

import android.graphics.Path
import com.duvarkagidi.canli.scene.SceneContext
import com.duvarkagidi.canli.scene.Scenery
import com.duvarkagidi.canli.scene.SkyPalette.Companion.lerpColor
import com.duvarkagidi.canli.scene.SkyPalette.Companion.withAlpha
import java.util.Random

/**
 * Şehir sahnelerinin ortak iskeleti: karşı kıyıda bir silüet, suda tekne,
 * gökte martılar, önde lambalı sahil yolu. Alt sınıflar şehre özgü yapıları kurar.
 */
abstract class CityScene : Scenery() {
    /** Karşı kıyının tüm silüeti (sudaki yansıma için birleşik) */
    protected val skyline = Path()
    protected val windows = WindowLights()
    protected val promenade = Promenade()
    protected val gulls = Gulls()
    protected val trees = TreeRow()

    protected abstract val boat: Boat
    protected abstract val seed: Long
    protected abstract val skylineColor: Int
    protected abstract val groundColor: Int
    protected abstract val metalColor: Int
    protected open val lampFractions = floatArrayOf(0.14f, 0.5f, 0.86f)

    override fun buildScene() {
        horizonY = height * (if (portrait) 0.56f else 0.58f)
        waterBottom = height * (if (portrait) 0.85f else 0.87f)
        skyTopY = height * (if (portrait) 0.11f else 0.13f)
        sunBaseY = horizonY - height * 0.02f
        mountainTopY = horizonY - height * 0.2f
        skyline.reset(); windows.reset(); trees.reset()
        val rnd = Random(seed)
        buildCity(rnd)
        promenade.build(this, waterBottom - height * 0.008f, lampFractions, minDim * 0.2f)
        gulls.build(this, rnd)
    }

    /** Şehre özgü geometri. mountainTopY en yüksek yapının tepesine ayarlanmalı. */
    protected abstract fun buildCity(rnd: Random)

    /** Dikey ekranda verilen oran; yatayda ekran kısa olduğu için yükseklikler biraz kısılır. */
    protected fun hy(f: Float) = height * f * (if (portrait) 1f else 0.9f)

    override fun update(c: SceneContext) {
        boat.update(c)
        gulls.update(c, minDim)
        updateCity(c)
    }

    protected open fun updateCity(c: SceneContext) {}

    override fun drawReflection(c: SceneContext) {
        val canvas = c.canvas
        canvas.save()
        canvas.scale(1f, -1f, 0f, horizonY)
        val col = lerpColor(c.pal.shade(skylineColor, 0.3f), WindowLights.WARM, c.nightLit * 0.2f)
        c.fill.color = withAlpha(col, 0.45f)
        canvas.drawPath(skyline, c.fill)
        canvas.restore()
        drawExtraReflection(c)
        boat.drawReflection(c, 0.15f)
    }

    protected open fun drawExtraReflection(c: SceneContext) {}

    override fun drawFront(c: SceneContext) {
        c.fog(2)
        promenade.draw(c, groundColor, metalColor)
        trees.draw(c, FRONT_TREES, 0f)
    }

    companion object {
        const val FRONT_TREES = 9
    }
}
