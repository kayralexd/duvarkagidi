package com.duvarkagidi.canli.scene.city

import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import com.duvarkagidi.canli.scene.SceneContext
import com.duvarkagidi.canli.scene.Scenery
import com.duvarkagidi.canli.scene.effects.Fireworks
import com.duvarkagidi.canli.scene.effects.Flock
import com.duvarkagidi.canli.scene.effects.Surprise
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

    private val streaks = Path()
    private val streakPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowPaint = Paint()

    /** Ara sıra çıkan sürprizler; hangileri olduğunu şehir belirler. */
    abstract override val surprise: Surprise
    protected val fireworks = Fireworks()
    protected val flock = Flock()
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
        // Gece: suya düşen ışık şeritleri ve şehrin ufuktaki sıcak ışıması
        streaks.reset()
        val sea = waterBottom - horizonY
        for (i in 0 until 34) {
            val x = width * ((i * 0.61803f + 0.11f) % 1f); val bw = minDim * (0.0025f + rnd.nextFloat() * 0.0045f)
            streaks.addRect(x, horizonY, x + bw, horizonY + sea * (0.16f + rnd.nextFloat() * 0.42f), Path.Direction.CW)
        }
        streakPaint.shader = LinearGradient(0f, horizonY, 0f, horizonY + sea * 0.6f, withAlpha(WindowLights.WARM, 0.42f), withAlpha(WindowLights.WARM, 0f), Shader.TileMode.CLAMP)
        glowPaint.shader = LinearGradient(0f, horizonY - minDim * 0.26f, 0f, horizonY, withAlpha(CITY_GLOW, 0f), withAlpha(CITY_GLOW, 0.40f), Shader.TileMode.CLAMP)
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
        surprise.update(c)
        updateCity(c)
    }

    protected open fun updateCity(c: SceneContext) {}

    override val splitReflection = true

    override fun drawReflectionStatic(c: SceneContext) {
        val canvas = c.canvas
        canvas.save()
        canvas.scale(1f, -1f, 0f, horizonY)
        val col = lerpColor(c.pal.shade(skylineColor, 0.3f), WindowLights.WARM, c.nightLit * 0.2f)
        c.fill.color = withAlpha(col, 0.45f)
        canvas.drawPath(skyline, c.fill)
        canvas.restore()
        if (c.nightLit > 0.02f) { streakPaint.alpha = (c.nightLit * 255).toInt(); canvas.drawPath(streaks, streakPaint) }
        drawExtraReflection(c)
    }

    override fun drawReflectionMoving(c: SceneContext) { boat.drawReflection(c, 0.15f) }

    protected fun drawFireworks(c: SceneContext, l: Float = 0.18f, r: Float = 0.82f) {
        fireworks.draw(c, surprise.time, (surprise.r * 1000).toInt(), width * l, width * r, maxOf(skyTopY * 1.2f, mountainTopY * 0.45f), maxOf(skyTopY * 1.5f, mountainTopY * 1.02f), horizonY, minDim * 0.16f)
    }

    protected fun drawFlock(c: SceneContext) {
        val p = surprise.p; val d = surprise.dir
        flock.draw(c, width * (if (d > 0) -0.25f + 1.5f * p else 1.25f - 1.5f * p), skyTopY + (mountainTopY - skyTopY) * (0.2f + 0.5f * surprise.r), minDim * 0.017f, d, 1f)
    }

    /** Gece şehrin üstündeki sıcak ışıma; silüetten önce çizilir. */
    protected fun drawCityGlow(c: SceneContext) {
        if (c.nightLit < 0.02f) return
        glowPaint.alpha = (c.nightLit * 255).toInt()
        c.canvas.drawRect(0f, horizonY - minDim * 0.26f, width, horizonY, glowPaint)
    }

    /** Yansımanın şehre özgü, hareketsiz kısmı. */
    protected open fun drawExtraReflection(c: SceneContext) {}

    override fun drawFront(c: SceneContext) {
        c.fog(2)
        promenade.draw(c, groundColor, metalColor)
        trees.draw(c, FRONT_TREES, 0f)
    }

    companion object {
        const val FRONT_TREES = 9
        private val CITY_GLOW = 0xFFE09A5A.toInt()
    }
}
