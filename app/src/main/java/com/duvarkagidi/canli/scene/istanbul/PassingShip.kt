package com.duvarkagidi.canli.scene.istanbul

import android.graphics.Path
import com.duvarkagidi.canli.scene.SceneContext
import com.duvarkagidi.canli.scene.Scenery
import com.duvarkagidi.canli.scene.SkyPalette.Companion.lerpColor
import com.duvarkagidi.canli.scene.SkyPalette.Companion.withAlpha
import java.util.Random

/**
 * Boğaz'dan geçen yük gemisi: ufukta küçük başlar, köprünün altından geçerek
 * bize doğru yaklaşır ve büyür (perspektif), sonra sahilin arkasında kaybolur.
 */
class PassingShip {
    private val hull = Path()
    private val boot = Path()
    private val containersA = Path()
    private val containersB = Path()
    private val containersC = Path()
    private val house = Path()
    private val funnel = Path()
    private val windows = Path()
    private val paths = arrayOf(hull, boot, containersA, containersB, containersC, house, funnel, windows)
    private val colors = intArrayOf(HULL, BOOT, BOX_A, BOX_B, BOX_C, HOUSE, FUNNEL, WINDOW)

    private val rand = Random(1936L)
    private var width = 1f
    private var md = 1f
    private var horizonY = 0f
    private var endY = 0f
    private var p = 0.25f
    private var wait = 0f

    /** Su çizgisi */
    var y = 0f; private set
    private var x = 0f
    private var len = 0f
    val visible get() = wait <= 0f

    fun build(sc: Scenery) {
        width = sc.width; md = sc.minDim
        horizonY = sc.horizonY
        endY = sc.waterBottom + md * 0.06f
        buildShape()
        p = 0.25f
        wait = 0f
        place()
    }

    /** Birim gemi: boy 1, su çizgisi y=0, pruva solda. */
    private fun buildShape() {
        for (q in paths) q.reset()
        hull.moveTo(-0.5f, -0.09f); hull.lineTo(-0.44f, 0f); hull.lineTo(0.47f, 0f); hull.lineTo(0.5f, -0.09f); hull.close()
        boot.addRect(-0.455f, -0.022f, 0.475f, 0f, Path.Direction.CW)
        var cx = -0.36f
        var k = 0
        while (cx < 0.26f) {
            val target = when (k % 3) { 0 -> containersA; 1 -> containersB; else -> containersC }
            val stack = 1 + (k * 7 % 3)
            target.addRect(cx, -0.09f - 0.035f * stack, cx + 0.052f, -0.089f, Path.Direction.CW)
            cx += 0.056f; k++
        }
        house.addRect(0.3f, -0.24f, 0.44f, -0.089f, Path.Direction.CW)
        funnel.addRect(0.38f, -0.3f, 0.42f, -0.239f, Path.Direction.CW)
        for (i in 0 until 3) windows.addRect(0.315f + i * 0.04f, -0.225f, 0.34f + i * 0.04f, -0.205f, Path.Direction.CW)
    }

    private fun place() {
        // Perspektif: başta yavaş (uzakta), yaklaştıkça hızlı
        y = horizonY + (endY - horizonY) * p * p
        x = width * (0.62f - 0.24f * p)
        val depth = (y - horizonY) / (endY - horizonY)
        len = md * (0.025f + 0.42f * depth)
    }

    fun update(c: SceneContext) {
        if (wait > 0f) {
            wait -= c.dt
            if (wait <= 0f) p = 0f
        } else {
            p += c.dt / DURATION
            if (p >= 1f) { wait = 20f + rand.nextFloat() * 25f; p = 1f }
        }
        place()
    }

    fun draw(c: SceneContext) {
        if (!visible) return
        val canvas = c.canvas
        val depth = (y - horizonY) / (endY - horizonY)
        val haze = 0.35f * (1f - depth)
        canvas.save()
        canvas.translate(x, y)
        canvas.scale(len, len)
        for (i in paths.indices) {
            val base = c.pal.shade(colors[i], haze)
            c.fill.color = if (paths[i] === windows) lerpColor(base, WINDOW_LIT, c.nightLit) else base
            canvas.drawPath(paths[i], c.fill)
        }
        canvas.restore()
        // Gece seyir fenerleri: pruvada beyaz, köprü üstünde kırmızı
        if (c.nightLit > 0.02f) {
            val r = (len * 0.012f).coerceAtLeast(1f)
            c.fill.color = withAlpha(0xFFFFF6E0.toInt(), c.nightLit)
            canvas.drawCircle(x - len * 0.44f, y - len * 0.13f, r, c.fill)
            c.fill.color = withAlpha(0xFFFF4A3A.toInt(), c.nightLit)
            canvas.drawCircle(x + len * 0.4f, y - len * 0.31f, r, c.fill)
        }
    }

    /** Soluk yansıma, yalnızca suda (renderer suya kırpar). */
    fun drawReflection(c: SceneContext) {
        if (!visible) return
        val canvas = c.canvas
        canvas.save()
        canvas.translate(x, y)
        canvas.scale(len, -len)
        c.fill.color = withAlpha(c.pal.shade(HULL, 0.2f), 0.22f)
        canvas.drawPath(hull, c.fill)
        canvas.drawPath(house, c.fill)
        canvas.drawPath(containersA, c.fill)
        canvas.drawPath(containersB, c.fill)
        canvas.drawPath(containersC, c.fill)
        canvas.restore()
    }

    private companion object {
        const val DURATION = 70f
        val HULL = 0xFF2B2F36.toInt()
        val BOOT = 0xFFA33A2E.toInt()
        val BOX_A = 0xFFC0503A.toInt()
        val BOX_B = 0xFF3F6E9E.toInt()
        val BOX_C = 0xFFD9A441.toInt()
        val HOUSE = 0xFFEDEDE8.toInt()
        val FUNNEL = 0xFF2B2F36.toInt()
        val WINDOW = 0xFF3A4450.toInt()
        val WINDOW_LIT = 0xFFFFD27E.toInt()
    }
}
