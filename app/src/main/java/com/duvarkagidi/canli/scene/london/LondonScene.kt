package com.duvarkagidi.canli.scene.london

import android.graphics.Color
import android.graphics.Path
import com.duvarkagidi.canli.scene.SceneContext
import com.duvarkagidi.canli.scene.SkyPalette.Companion.clamp01
import com.duvarkagidi.canli.scene.SkyPalette.Companion.lerpColor
import com.duvarkagidi.canli.scene.SkyPalette.Companion.multiply
import com.duvarkagidi.canli.scene.SkyPalette.Companion.withAlpha
import com.duvarkagidi.canli.scene.city.Boat
import com.duvarkagidi.canli.scene.city.CityScene
import com.duvarkagidi.canli.scene.city.CityShapes
import com.duvarkagidi.canli.scene.city.WindowLights
import java.util.Random
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Londra, Thames kıyısından: solda Parlamento ve Big Ben (saati şehrin yerel saatini gösterir),
 * yavaşça dönen London Eye, St Paul's, Gherkin ve Shard; önde mavi geçitli
 * Tower Bridge ve üstünden geçen kırmızı çift katlı otobüs. Suda nehir teknesi.
 */
class LondonScene : CityScene() {
    override val waterTint: Int = Color.rgb(214, 214, 198)
    override val seed = 1666L
    override val skylineColor = STONE_FAR
    override val groundColor = QUAY
    override val metalColor = METAL
    override val lampFractions = floatArrayOf(0.12f, 0.46f, 0.8f)

    private val clipHull = Path()
    private val clipStripe = Path()
    private val clipCabin = Path()
    private val clipWindows = Path()
    override val boat = Boat(arrayOf(clipHull, clipStripe, clipCabin, clipWindows),
        intArrayOf(CLIPPER_WHITE, CLIPPER_BLUE, CLIPPER_WHITE, CLIPPER_GLASS), 3)

    private val land = Path()
    private val buildings = Path()
    private val parliament = Path()
    private val bigBen = Path()
    private var clockX = 0f
    private var clockY = 0f
    private var clockR = 0f
    private val stPauls = Path()
    private val stPaulsDome = Path()
    private val gherkin = Path()
    private val shard = Path()
    private val shardFacet = Path()
    private var shardTipX = 0f
    private var shardTipY = 0f

    // London Eye
    private var eyeX = 0f
    private var eyeY = 0f
    private var eyeR = 0f
    private val eyeLegs = Path()
    private val spokes = FloatArray(SPOKES * 4)

    // Tower Bridge
    private val tbStone = Path()
    private val tbRoofs = Path()
    private val tbWindows = Path()
    private val tbBlue = Path()       // geçitler ve tabliye
    private val tbChains = Path()
    private val tbLines = FloatArray(LINES * 4)
    private var tbLineCount = 0
    private var bridgeWaterY = 0f
    private var deckTop = 0f
    private var busX = 0f
    private var busW = 0f
    private var busH = 0f
    private var busStart = 0f
    private var busEnd = 0f

    override fun buildCity(rnd: Random) {
        buildClipper()
        buildSkyline(rnd)
        buildTowerBridge()
        boat.place(this, horizonY + (waterBottom - horizonY) * 0.55f, minDim * 0.17f, 55f, 0.35f)
        trees.add(width * 0.02f, height, minDim * 0.30f, false, FRONT_TREES)
        trees.add(width * 0.985f, height, minDim * 0.28f, false, FRONT_TREES)
    }

    private fun buildClipper() {
        clipHull.reset(); clipStripe.reset(); clipCabin.reset(); clipWindows.reset()
        clipHull.moveTo(-0.46f, 0f); clipHull.lineTo(0.44f, 0f); clipHull.lineTo(0.54f, -0.1f)
        clipHull.lineTo(-0.5f, -0.1f); clipHull.close()
        clipStripe.addRect(-0.49f, -0.075f, 0.5f, -0.055f, Path.Direction.CW)
        clipCabin.moveTo(-0.38f, -0.1f); clipCabin.lineTo(-0.3f, -0.22f); clipCabin.lineTo(0.28f, -0.22f)
        clipCabin.lineTo(0.38f, -0.1f); clipCabin.close()
        clipWindows.addRect(-0.3f, -0.195f, 0.28f, -0.13f, Path.Direction.CW)
    }

    private fun buildSkyline(rnd: Random) {
        val w = width; val hz = horizonY; val md = minDim
        land.reset(); buildings.reset()
        land.addRect(0f, hz - hy(0.006f), w, hz + 2f, Path.Direction.CW)
        var x = 0f
        while (x < w) {
            val bw = md * (0.02f + rnd.nextFloat() * 0.03f)
            val bh = hy(0.012f + rnd.nextFloat() * rnd.nextFloat() * 0.05f)
            buildings.addRect(x, hz - bh, x + bw, hz, Path.Direction.CW)
            windows.addGrid(x, hz - bh, x + bw, hz - hy(0.006f), md * 0.009f, hy(0.008f), rnd, 0.45f)
            x += bw * (0.85f + rnd.nextFloat() * 0.3f)
        }

        // Parlamento: uzun gotik gövde, sık sivri uçlar, Victoria Kulesi
        parliament.reset()
        val pr = w * 0.17f
        parliament.addRect(0f, hz - hy(0.035f), pr, hz, Path.Direction.CW)
        x = md * 0.004f
        while (x < pr) {
            CityShapes.addTriangle(parliament, x - md * 0.0025f, hz - hy(0.034f), x, hz - hy(0.048f), x + md * 0.0025f, hz - hy(0.034f))
            x += md * 0.012f
        }
        val vx = w * 0.035f
        parliament.addRect(vx - md * 0.016f, hz - hy(0.12f), vx + md * 0.016f, hz, Path.Direction.CW)
        for (s in floatArrayOf(-1f, 1f)) {
            val tx = vx + s * md * 0.014f
            CityShapes.addTriangle(parliament, tx - md * 0.003f, hz - hy(0.12f), tx, hz - hy(0.138f), tx + md * 0.003f, hz - hy(0.12f))
        }
        windows.addGrid(0f, hz - hy(0.03f), pr, hz - hy(0.006f), md * 0.008f, hy(0.008f), rnd, 0.7f)

        // Big Ben (Elizabeth Kulesi)
        val bx = w * 0.19f
        val bw2 = md * 0.026f
        bigBen.reset()
        bigBen.addRect(bx - bw2 / 2, hz - hy(0.13f), bx + bw2 / 2, hz, Path.Direction.CW)
        bigBen.addRect(bx - bw2 * 0.64f, hz - hy(0.162f), bx + bw2 * 0.64f, hz - hy(0.129f), Path.Direction.CW)
        bigBen.addRect(bx - bw2 * 0.55f, hz - hy(0.183f), bx + bw2 * 0.55f, hz - hy(0.161f), Path.Direction.CW)
        CityShapes.addTriangle(bigBen, bx - bw2 * 0.58f, hz - hy(0.182f), bx, hz - hy(0.232f), bx + bw2 * 0.58f, hz - hy(0.182f))
        for (s in floatArrayOf(-1f, 1f)) {
            val tx = bx + s * bw2 * 0.52f
            CityShapes.addTriangle(bigBen, tx - md * 0.002f, hz - hy(0.182f), tx, hz - hy(0.195f), tx + md * 0.002f, hz - hy(0.182f))
        }
        bigBen.addRect(bx - md * 0.0008f, hz - hy(0.245f), bx + md * 0.0008f, hz - hy(0.23f), Path.Direction.CW)
        clockX = bx; clockY = hz - hy(0.1455f); clockR = md * 0.0105f

        // London Eye
        eyeR = md * 0.14f
        eyeX = w * 0.40f
        eyeY = hz - hy(0.008f) - eyeR
        eyeLegs.reset()
        val legW = md * 0.004f
        for (s in floatArrayOf(-1f, 1f)) {
            val fx = eyeX + s * eyeR * 0.38f
            eyeLegs.moveTo(eyeX - legW, eyeY); eyeLegs.lineTo(eyeX + legW, eyeY)
            eyeLegs.lineTo(fx + legW * 1.5f, hz); eyeLegs.lineTo(fx - legW * 1.5f, hz); eyeLegs.close()
        }
        eyeLegs.addRect(eyeX - eyeR * 0.5f, hz - hy(0.006f), eyeX + eyeR * 0.5f, hz, Path.Direction.CW)

        // St Paul's: kubbe, fener ve iki batı kulesi
        val sx = w * 0.6f
        stPauls.reset(); stPaulsDome.reset()
        stPauls.addRect(sx - md * 0.032f, hz - hy(0.03f), sx + md * 0.032f, hz, Path.Direction.CW)
        stPauls.addRect(sx - md * 0.019f, hz - hy(0.05f), sx + md * 0.019f, hz - hy(0.029f), Path.Direction.CW)
        for (s in floatArrayOf(-1f, 1f)) {
            val tx = sx + s * md * 0.027f
            stPauls.addRect(tx - md * 0.005f, hz - hy(0.05f), tx + md * 0.005f, hz - hy(0.029f), Path.Direction.CW)
            CityShapes.addHalfDisc(stPaulsDome, tx, hz - hy(0.05f), md * 0.005f)
        }
        CityShapes.addHalfEllipse(stPaulsDome, sx, hz - hy(0.0495f), md * 0.017f, hy(0.026f))
        stPaulsDome.addRect(sx - md * 0.0028f, hz - hy(0.088f), sx + md * 0.0028f, hz - hy(0.074f), Path.Direction.CW)
        stPaulsDome.addRect(sx - md * 0.0008f, hz - hy(0.097f), sx + md * 0.0008f, hz - hy(0.087f), Path.Direction.CW)

        // Gherkin: mermi biçimi
        val gx = w * 0.7f
        gherkin.reset()
        gherkin.addRect(gx - md * 0.013f, hz - hy(0.07f), gx + md * 0.013f, hz, Path.Direction.CW)
        CityShapes.addHalfEllipse(gherkin, gx, hz - hy(0.0695f), md * 0.013f, hy(0.035f))
        windows.addGrid(gx - md * 0.012f, hz - hy(0.09f), gx + md * 0.012f, hz - hy(0.006f), md * 0.006f, hy(0.007f), rnd, 0.6f)

        // Shard: ince cam piramit, kırık uç
        val shx = w * 0.79f
        shard.reset(); shardFacet.reset()
        shardTipX = shx; shardTipY = hz - hy(0.31f)
        shard.moveTo(shx - md * 0.032f, hz); shard.lineTo(shx - md * 0.004f, hz - hy(0.30f))
        shard.lineTo(shx, hz - hy(0.285f)); shard.lineTo(shx + md * 0.003f, shardTipY)
        shard.lineTo(shx + md * 0.032f, hz); shard.close()
        shardFacet.moveTo(shx - md * 0.032f, hz); shardFacet.lineTo(shx - md * 0.004f, hz - hy(0.30f))
        shardFacet.lineTo(shx - md * 0.001f, hz - hy(0.29f)); shardFacet.lineTo(shx - md * 0.006f, hz); shardFacet.close()
        windows.addGrid(shx - md * 0.02f, hz - hy(0.18f), shx + md * 0.02f, hz - hy(0.006f), md * 0.007f, hy(0.008f), rnd, 0.55f)

        skyline.addPath(land); skyline.addPath(buildings); skyline.addPath(parliament); skyline.addPath(bigBen)
        skyline.addPath(stPauls); skyline.addPath(stPaulsDome); skyline.addPath(gherkin); skyline.addPath(shard)
        skyline.addCircle(eyeX, eyeY, eyeR, Path.Direction.CW)
        skyline.addCircle(eyeX, eyeY, eyeR * 0.93f, Path.Direction.CCW)
        mountainTopY = minOf(shardTipY, eyeY - eyeR, hz - hy(0.245f))
    }

    private fun buildTowerBridge() {
        val w = width; val hz = horizonY; val md = minDim
        bridgeWaterY = hz + hy(0.045f)
        val tw = md * 0.052f
        val bodyTop = hz - hy(0.095f)
        val x1 = w * 0.62f
        val x2 = w * 0.88f
        deckTop = bridgeWaterY - hy(0.024f)
        val deckH = hy(0.006f)
        tbStone.reset(); tbRoofs.reset(); tbWindows.reset(); tbBlue.reset(); tbChains.reset()
        tbLineCount = 0

        for (x in floatArrayOf(x1, x2)) {
            tbStone.addRect(x - tw / 2, bodyTop, x + tw / 2, bridgeWaterY, Path.Direction.CW)
            tbStone.addRect(x - tw * 0.75f, bridgeWaterY - hy(0.01f), x + tw * 0.75f, bridgeWaterY + hy(0.004f), Path.Direction.CW)
            // Piramit çatı ve köşe kuleleri
            CityShapes.addTriangle(tbRoofs, x - tw * 0.42f, bodyTop, x, bodyTop - hy(0.05f), x + tw * 0.42f, bodyTop)
            tbRoofs.addRect(x - md * 0.001f, bodyTop - hy(0.06f), x + md * 0.001f, bodyTop - hy(0.048f), Path.Direction.CW)
            for (s in floatArrayOf(-1f, 1f)) {
                val tx = x + s * tw * 0.42f
                tbStone.addRect(tx - tw * 0.09f, bodyTop - hy(0.012f), tx + tw * 0.09f, bodyTop + hy(0.01f), Path.Direction.CW)
                CityShapes.addTriangle(tbRoofs, tx - tw * 0.1f, bodyTop - hy(0.012f), tx, bodyTop - hy(0.03f), tx + tw * 0.1f, bodyTop - hy(0.012f))
            }
            // Gotik pencereler ve yolun geçtiği kemer
            for (row in 0 until 3) for (col in -1..1 step 2) {
                val wx = x + col * tw * 0.2f
                val wy = bodyTop + hy(0.012f) + row * hy(0.022f)
                CityShapes.addPointedArch(tbWindows, wx - tw * 0.06f, wx + tw * 0.06f, wy, wy + hy(0.014f))
            }
            CityShapes.addPointedArch(tbWindows, x - tw * 0.22f, x + tw * 0.22f, deckTop - hy(0.03f), deckTop)
        }
        // Üst geçitler (iki bar) ve kafes
        val y1 = bodyTop + hy(0.012f)
        val y2 = y1 + hy(0.016f)
        val barH = hy(0.005f)
        tbBlue.addRect(x1 + tw / 2, y1, x2 - tw / 2, y1 + barH, Path.Direction.CW)
        tbBlue.addRect(x1 + tw / 2, y2, x2 - tw / 2, y2 + barH, Path.Direction.CW)
        var lx = x1 + tw / 2
        var up = true
        val step = (x2 - x1 - tw) / 12f
        while (lx < x2 - tw / 2 - 1f) {
            addLine(lx, if (up) y1 + barH else y2, lx + step, if (up) y2 else y1 + barH)
            lx += step; up = !up
        }
        // Tabliye
        tbBlue.addRect(w * 0.38f, deckTop, w * 1.05f, deckTop + deckH, Path.Direction.CW)
        // Yan açıklıkların asma zincirleri ve askıları
        val attach = bodyTop + hy(0.03f)
        val xl = w * 0.40f; val xr = w * 1.1f
        tbChains.moveTo(x1 - tw / 2, attach)
        tbChains.quadTo((x1 + xl) / 2, deckTop + hy(0.004f), xl, deckTop - hy(0.012f))
        tbChains.moveTo(x2 + tw / 2, attach)
        tbChains.quadTo((x2 + xr) / 2, deckTop + hy(0.004f), xr, deckTop - hy(0.012f))
        for (i in 1..6) {
            for (side in 0..1) {
                val x0 = if (side == 0) x1 - tw / 2 else x2 + tw / 2
                val xe = if (side == 0) xl else xr
                val u = i / 7f
                val m = 1 - u
                val cx = (x0 + xe) / 2
                val px = m * m * x0 + 2 * m * u * cx + u * u * xe
                val py = m * m * attach + 2 * m * u * (deckTop + hy(0.004f)) + u * u * (deckTop - hy(0.012f))
                addLine(px, py, px, deckTop)
            }
        }
        busW = md * 0.032f
        busH = md * 0.022f
        busStart = w * 0.38f
        busEnd = w * 1.04f
        busX = w * 0.5f
    }

    private fun addLine(x0: Float, y0: Float, x1: Float, y1: Float) {
        if (tbLineCount >= LINES) return
        val k = tbLineCount * 4
        tbLines[k] = x0; tbLines[k + 1] = y0; tbLines[k + 2] = x1; tbLines[k + 3] = y1
        tbLineCount++
    }

    override fun updateCity(c: SceneContext) {
        busX += minDim * 0.03f * c.dt
        if (busX > busEnd) busX = busStart
    }

    // ---------------- Çizim ----------------

    override val splitBack = true

    override fun drawBackStatic1(c: SceneContext) {
        val canvas = c.canvas
        val pal = c.pal
        val fill = c.fill
        val lit = c.nightLit
        fill.color = pal.shade(SHARD, 0.36f); canvas.drawPath(shard, fill)
        fill.color = pal.shade(SHARD_LIGHT, 0.36f); canvas.drawPath(shardFacet, fill)
        if (lit > 0.02f) {
            fill.color = withAlpha(0xFFFFFFFF.toInt(), lit * 0.8f)
            canvas.drawCircle(shardTipX, shardTipY + hy(0.012f), minDim * 0.004f, fill)
            fill.color = withAlpha(0xFFFFFFFF.toInt(), lit * 0.2f)
            canvas.drawCircle(shardTipX, shardTipY + hy(0.012f), minDim * 0.014f, fill)
        }
        fill.color = pal.shade(STONE_FAR, 0.34f); canvas.drawPath(buildings, fill)
        fill.color = pal.shade(LAND, 0.3f); canvas.drawPath(land, fill)
        fill.color = pal.shade(GHERKIN, 0.3f); canvas.drawPath(gherkin, fill)
        fill.color = lerpColor(pal.shade(ST_PAULS, 0.3f), FLOOD, lit * 0.55f); canvas.drawPath(stPauls, fill)
        fill.color = lerpColor(pal.shade(DOME, 0.3f), multiply(FLOOD, DOME_LIT), lit * 0.55f); canvas.drawPath(stPaulsDome, fill)
        if (c.frost > 0f) {
            fill.color = withAlpha(c.frostColor, c.frost * 0.5f)
            canvas.drawPath(stPaulsDome, fill)
        }
        windows.draw(c, withAlpha(pal.shade(WINDOW_DARK, 0.3f), 0.2f))
        // Parliament ve Big Ben gövdesi; saat kadranı+akrep drawBackMoving1'de üstüne çizilir
        fill.color = lerpColor(pal.shade(GOTHIC, 0.26f), FLOOD, lit * 0.6f); canvas.drawPath(parliament, fill)
        fill.color = lerpColor(pal.shade(GOTHIC, 0.24f), FLOOD, lit * 0.6f); canvas.drawPath(bigBen, fill)
        c.fog(0)
    }

    override fun drawBackMoving1(c: SceneContext) {
        gulls.draw(c, minDim)
        drawEye(c)
        drawClock(c)
    }

    private fun drawEye(c: SceneContext) {
        val canvas = c.canvas
        val pal = c.pal
        val lit = c.nightLit
        val led = lerpColor(EYE_PINK, EYE_BLUE, 0.5f + 0.5f * sin(c.t * 0.3f))
        val frame = lerpColor(pal.shade(EYE_WHITE, 0.26f), led, lit * 0.85f)

        c.fill.color = pal.shade(EYE_WHITE, 0.28f)
        canvas.drawPath(eyeLegs, c.fill)

        // Jant, iç halka ve dönen teller (6 dakikada bir tur)
        val a0 = c.t * (2f * PI.toFloat() / 360f)
        for (k in 0 until SPOKES) {
            val a = a0 + k * (2f * PI.toFloat() / SPOKES)
            val i = k * 4
            spokes[i] = eyeX; spokes[i + 1] = eyeY
            spokes[i + 2] = eyeX + cos(a) * eyeR; spokes[i + 3] = eyeY + sin(a) * eyeR
        }
        c.stroke.color = withAlpha(frame, 0.8f)
        c.stroke.strokeWidth = (minDim * 0.0009f).coerceAtLeast(1f)
        canvas.drawLines(spokes, c.stroke)
        c.stroke.color = frame
        c.stroke.strokeWidth = (minDim * 0.0035f).coerceAtLeast(1.5f)
        canvas.drawCircle(eyeX, eyeY, eyeR, c.stroke)
        c.stroke.strokeWidth = (minDim * 0.0015f).coerceAtLeast(1f)
        canvas.drawCircle(eyeX, eyeY, eyeR * 0.93f, c.stroke)

        // Kapsüller jantın dışında
        val capW = minDim * 0.0065f
        val capH = minDim * 0.0045f
        c.fill.color = lerpColor(pal.shade(CAPSULE, 0.26f), CAPSULE_LIT, lit)
        for (k in 0 until CAPSULES) {
            val a = a0 + k * (2f * PI.toFloat() / CAPSULES)
            val px = eyeX + cos(a) * eyeR * 1.03f
            val py = eyeY + sin(a) * eyeR * 1.03f
            canvas.drawOval(px - capW, py - capH, px + capW, py + capH, c.fill)
        }
        c.fill.color = pal.shade(EYE_WHITE, 0.26f)
        canvas.drawCircle(eyeX, eyeY, minDim * 0.006f, c.fill)
    }

    /** Big Ben'in kadranı: şehrin yerel saatini gösterir, gece içten aydınlanır. */
    private fun drawClock(c: SceneContext) {
        val canvas = c.canvas
        val lit = c.nightLit
        c.fill.color = lerpColor(c.pal.shade(CLOCK_FACE, 0.2f), CLOCK_LIT, lit)
        canvas.drawCircle(clockX, clockY, clockR, c.fill)
        val minutes = c.localMinutes
        val hourA = ((minutes / 60f) % 12f) / 12f * 2f * PI.toFloat() - PI.toFloat() / 2
        val minA = (minutes % 60f) / 60f * 2f * PI.toFloat() - PI.toFloat() / 2
        c.stroke.color = c.pal.shade(HANDS, 0.1f)
        c.stroke.strokeWidth = (clockR * 0.16f).coerceAtLeast(1f)
        canvas.drawLine(clockX, clockY, clockX + cos(hourA) * clockR * 0.55f, clockY + sin(hourA) * clockR * 0.55f, c.stroke)
        c.stroke.strokeWidth = (clockR * 0.1f).coerceAtLeast(1f)
        canvas.drawLine(clockX, clockY, clockX + cos(minA) * clockR * 0.85f, clockY + sin(minA) * clockR * 0.85f, c.stroke)
    }

    override fun drawExtraReflection(c: SceneContext) {
        val canvas = c.canvas
        canvas.save()
        canvas.scale(1f, -1f, 0f, bridgeWaterY)
        c.fill.color = withAlpha(c.pal.shade(TB_STONE, 0.15f), 0.35f)
        canvas.drawPath(tbStone, c.fill)
        canvas.drawPath(tbRoofs, c.fill)
        canvas.restore()
    }

    override fun drawOnWater(c: SceneContext) {
        val canvas = c.canvas
        val pal = c.pal
        val fill = c.fill
        val lit = c.nightLit

        // Tower Bridge
        val blue = lerpColor(pal.shade(TB_BLUE, 0.14f), TB_BLUE_LIT, lit * 0.6f)
        c.stroke.color = blue
        c.stroke.strokeWidth = (minDim * 0.0012f).coerceAtLeast(1f)
        canvas.drawLines(tbLines, 0, tbLineCount * 4, c.stroke)
        c.stroke.strokeWidth = (minDim * 0.005f).coerceAtLeast(1.5f)
        canvas.drawPath(tbChains, c.stroke)
        fill.color = blue
        canvas.drawPath(tbBlue, fill)
        fill.color = lerpColor(pal.shade(TB_STONE, 0.14f), FLOOD, lit * 0.6f)
        canvas.drawPath(tbStone, fill)
        fill.color = lerpColor(pal.shade(TB_ROOF, 0.14f), multiply(FLOOD, DOME_LIT), lit * 0.5f)
        canvas.drawPath(tbRoofs, fill)
        if (c.frost > 0f) {
            fill.color = withAlpha(c.frostColor, c.frost * 0.5f)
            canvas.drawPath(tbRoofs, fill)
        }
        fill.color = lerpColor(pal.shade(WINDOW_DARK, 0.14f), WindowLights.WARM, lit * 0.7f)
        canvas.drawPath(tbWindows, fill)

        // Kırmızı çift katlı otobüs; köprünün uçlarında yavaşça belirir/kaybolur
        val span = busEnd - busStart
        val fade = clamp01(minOf(busX - busStart, busEnd - busX) / (span * 0.06f))
        if (fade > 0.01f) {
            val bx = busX - busW / 2
            val by = deckTop - busH
            fill.color = withAlpha(pal.shade(BUS_RED, 0.12f), fade)
            canvas.drawRect(bx, by, bx + busW, deckTop, fill)
            fill.color = withAlpha(lerpColor(pal.shade(WINDOW_DARK, 0.12f), WindowLights.WARM, lit), fade)
            canvas.drawRect(bx + busW * 0.06f, by + busH * 0.12f, bx + busW * 0.94f, by + busH * 0.36f, fill)
            canvas.drawRect(bx + busW * 0.06f, by + busH * 0.52f, bx + busW * 0.94f, by + busH * 0.74f, fill)
        }

        boat.draw(c, 0.1f)
    }

    private companion object {
        const val SPOKES = 16
        const val CAPSULES = 32
        const val LINES = 40

        val STONE_FAR = 0xFFA9A396.toInt()
        val LAND = 0xFF6F7466.toInt()
        val GOTHIC = 0xFFD6C08E.toInt()
        val CLOCK_FACE = 0xFFF1EBD8.toInt()
        val CLOCK_LIT = 0xFFFFE9B0.toInt()
        val HANDS = 0xFF222222.toInt()
        val ST_PAULS = 0xFFD9D3C6.toInt()
        val DOME = 0xFF9AA2AA.toInt()
        val DOME_LIT = 0xFFC8CCD2.toInt()
        val GHERKIN = 0xFF5E7A86.toInt()
        val SHARD = 0xFF9CB4C8.toInt()
        val SHARD_LIGHT = 0xFFC6D6E4.toInt()
        val EYE_WHITE = 0xFFE8ECF0.toInt()
        val EYE_PINK = 0xFFFF7FC0.toInt()
        val EYE_BLUE = 0xFF7FAEFF.toInt()
        val CAPSULE = 0xFFD8E0E8.toInt()
        val CAPSULE_LIT = 0xFFF6F0FF.toInt()
        val TB_STONE = 0xFFD8CFBA.toInt()
        val TB_ROOF = 0xFF6F7C86.toInt()
        val TB_BLUE = 0xFF6E9FCF.toInt()
        val TB_BLUE_LIT = 0xFF8FC0FF.toInt()
        val BUS_RED = 0xFFD8262B.toInt()
        val CLIPPER_WHITE = 0xFFF2F2EE.toInt()
        val CLIPPER_BLUE = 0xFF2F4F86.toInt()
        val CLIPPER_GLASS = 0xFF2E3640.toInt()
        val QUAY = 0xFF5F5B55.toInt()
        val METAL = 0xFF2B2F35.toInt()
        val WINDOW_DARK = 0xFF3A4450.toInt()
        val FLOOD = 0xFFF0D2A0.toInt()
    }
}
