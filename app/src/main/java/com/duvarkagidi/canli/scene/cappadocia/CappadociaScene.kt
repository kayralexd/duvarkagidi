package com.duvarkagidi.canli.scene.cappadocia

import android.graphics.Path
import com.duvarkagidi.canli.scene.QuadChain
import com.duvarkagidi.canli.scene.SceneContext
import com.duvarkagidi.canli.scene.Scenery
import com.duvarkagidi.canli.scene.SkyPalette.Companion.clamp01
import com.duvarkagidi.canli.scene.SkyPalette.Companion.lerpColor
import com.duvarkagidi.canli.scene.SkyPalette.Companion.smooth
import com.duvarkagidi.canli.scene.SkyPalette.Companion.withAlpha
import com.duvarkagidi.canli.scene.city.TreeRow
import com.duvarkagidi.canli.scene.city.WindowLights
import java.util.Random
import kotlin.math.exp
import kotlin.math.sin

/**
 * Kapadokya: uzakta karlı Erciyes, düz tepeli platolar, katmanlı tüf vadisi,
 * başlıklı peri bacaları ve oyma pencereli kaya evler (gece yanar).
 * Sabahları sakin havada sıcak hava balonları yerden yükselip süzülür;
 * öğleye doğru ya da rüzgâr, yağış, sis olunca iner. Su yok.
 */
class CappadociaScene : Scenery() {
    override val hasStaticBack = true  // drawBack: peri bacaları + pal.shade + pencere ışığı; c.fog(0) sis=0'da atlanır
    override val hasWater = false

    private val erciyes = Path()
    private val erciyesSnow = Path()
    private val plateau = Path()
    private val valley = Path()
    private val valleyRidge = Path()
    private val strata = Path()
    private val midBodies = Path()
    private val midShade = Path()
    private val midCaps = Path()
    private val front = Path()
    private val frontRidge = Path()
    private val frontBodies = Path()
    private val frontShade = Path()
    private val frontCaps = Path()
    private val doors = Path()
    private val caveWindows = WindowLights(4)
    private val trees = TreeRow()

    private val plateauChain = QuadChain(12)
    private val valleyChain = QuadChain(16)
    private val frontChain = QuadChain(8)
    private var frontTopY = 0f

    // Balon birim şekilleri (zarf yüksekliği ~1, ağız y=0.6, sepet altta)
    private val envelope = Path()
    private val gores = Path()
    private val band = Path()
    private val envShade = Path()
    private val basket = Path()
    private val ropes = Path()

    private val bx = FloatArray(BALLOONS)
    private val bFloatY = FloatArray(BALLOONS)
    private val bSize = FloatArray(BALLOONS)
    private val bPhase = FloatArray(BALLOONS)
    private val bLift = FloatArray(BALLOONS)
    private val bOrder = FloatArray(BALLOONS)   // görünme sırası eşiği 0..1
    private var groundY = 0f
    private var shown = 0f
    private var drift = 1f

    private fun hy(f: Float) = height * f * (if (portrait) 1f else 0.9f)

    override fun buildScene() {
        val h = height
        horizonY = h * (if (portrait) 0.60f else 0.62f)
        waterBottom = h * (if (portrait) 0.86f else 0.88f)
        skyTopY = h * (if (portrait) 0.11f else 0.13f)
        val rnd = Random(1985L)

        buildErciyes()
        sunBaseY = horizonY - hy(0.035f)
        buildPlateau(rnd)
        buildValley(rnd)
        buildFront(rnd)
        buildBalloonShapes()
        placeBalloons(rnd)
        mountainTopY = minOf(erciyesPeakY, sunBaseY) - minDim * 0.02f
    }

    private var erciyesPeakY = 0f

    private fun buildErciyes() {
        val w = width
        val cx = w * (if (portrait) 0.70f else 0.74f)
        val half = w * (if (portrait) 0.42f else 0.30f)
        val baseY = horizonY - hy(0.02f)
        val peakY = horizonY - hy(if (portrait) 0.17f else 0.19f)
        erciyesPeakY = peakY
        erciyes.reset(); erciyesSnow.reset()
        erciyes.moveTo(cx - half, baseY)
        erciyes.quadTo(cx - half * 0.45f, baseY - (baseY - peakY) * 0.45f, cx - half * 0.12f, peakY + (baseY - peakY) * 0.06f)
        erciyes.lineTo(cx - half * 0.04f, peakY)
        erciyes.lineTo(cx + half * 0.03f, peakY + (baseY - peakY) * 0.03f)
        erciyes.lineTo(cx + half * 0.09f, peakY + (baseY - peakY) * 0.02f)
        erciyes.quadTo(cx + half * 0.5f, baseY - (baseY - peakY) * 0.4f, cx + half, baseY)
        erciyes.close()
        // Kar örtüsü: tepeden aşağı dişli bir çizgiyle
        val snowLine = peakY + (baseY - peakY) * 0.42f
        val teeth = Path()
        teeth.moveTo(cx - half, peakY - 10f)
        teeth.lineTo(cx + half, peakY - 10f)
        teeth.lineTo(cx + half, snowLine - (baseY - peakY) * 0.1f)
        var x = cx + half
        var k = 0
        while (x > cx - half) {
            val nx = x - half * 0.07f
            val dy = if (k % 2 == 0) (baseY - peakY) * 0.12f else -(baseY - peakY) * 0.04f
            teeth.lineTo((x + nx) / 2, snowLine + dy)
            x = nx; k++
        }
        teeth.lineTo(cx - half, snowLine)
        teeth.close()
        erciyesSnow.op(erciyes, teeth, Path.Op.INTERSECT)
    }

    /** Uzak düz tepeli platolar (mesa). */
    private fun buildPlateau(rnd: Random) {
        val w = width; val h = height
        val y0 = horizonY - hy(0.03f)
        plateauChain.start(-2f, y0 + hy(0.01f))
        var x = -2f
        var segs = 0
        while (x < w && segs < 11) {
            val step = w * (0.12f + rnd.nextFloat() * 0.1f)
            val top = y0 - hy(0.004f + rnd.nextFloat() * 0.022f)
            val nx = (x + step).coerceAtMost(w + 2f)
            plateauChain.quad(x + step * 0.08f, top, (x + nx) / 2, top)
            x = nx; segs++
            if (segs < 11) { plateauChain.quad(x - step * 0.08f, top, x, y0 + hy(0.004f)); segs++ }
        }
        plateau.reset()
        plateauChain.appendTo(plateau)
        plateau.lineTo(w + 2f, h); plateau.lineTo(-2f, h); plateau.close()
    }

    /** Katmanlı tüf vadisi ve üstündeki peri bacaları. */
    private fun buildValley(rnd: Random) {
        val w = width; val h = height
        val y0 = horizonY + hy(0.035f)
        valleyChain.start(-2f, y0)
        val n = 14
        for (i in 1..n) {
            val x = -2f + (w + 4f) * i / n
            val px = -2f + (w + 4f) * (i - 0.5f) / n
            val bump = hy(0.012f + rnd.nextFloat() * 0.03f)
            valleyChain.quad(px, y0 - bump * 1.6f, x, y0 - hy(rnd.nextFloat() * 0.012f))
        }
        valley.reset(); valleyRidge.reset()
        valleyChain.appendTo(valley)
        valley.lineTo(w + 2f, h); valley.lineTo(-2f, h); valley.close()
        valleyChain.appendTo(valleyRidge)

        // Katman çizgileri: vadi alanıyla kesişen ince yatay şeritler
        val bands = Path()
        var y = y0 - hy(0.04f)
        while (y < h * 0.86f) {
            val th = hy(0.003f + rnd.nextFloat() * 0.005f)
            bands.addRect(-2f, y, w + 2f, y + th, Path.Direction.CW)
            y += hy(0.012f + rnd.nextFloat() * 0.014f)
        }
        strata.reset()
        strata.op(valley, bands, Path.Op.INTERSECT)

        midBodies.reset(); midShade.reset(); midCaps.reset()
        val count = if (portrait) 11 else 15
        for (i in 0 until count) {
            val x = w * (i + 0.2f + rnd.nextFloat() * 0.6f) / count
            val base = valleyChain.yAt(x) + hy(0.012f)
            val ch = hy(0.05f + rnd.nextFloat() * 0.07f)
            val cw = ch * (0.32f + rnd.nextFloat() * 0.14f)
            addChimney(midBodies, midShade, midCaps, x, base, ch, cw)
            if (ch > hy(0.08f)) addCaveWindows(x, base, ch, cw, rnd, 2)
        }
        // Vadi duvarlarında oyma pencereler
        for (i in 0 until (if (portrait) 14 else 20)) {
            val x = rnd.nextFloat() * w
            val top = valleyChain.yAt(x) + hy(0.02f + rnd.nextFloat() * 0.05f)
            val s = minDim * 0.006f
            caveWindows.add(x, top, x + s, top + s * 1.3f, rnd)
        }
    }

    /** Ön plan: yuvarlak tepeli zemin, büyük peri bacaları, kavaklar. */
    private fun buildFront(rnd: Random) {
        val w = width; val h = height
        frontTopY = h * (if (portrait) 0.80f else 0.82f)
        val y0 = frontTopY
        frontChain.start(-2f, y0 - hy(0.02f))
        frontChain.quad(w * 0.15f, y0 - hy(0.05f), w * 0.32f, y0 - hy(0.005f))
        frontChain.quad(w * 0.5f, y0 + hy(0.02f), w * 0.68f, y0 - hy(0.01f))
        frontChain.quad(w * 0.86f, y0 - hy(0.045f), w + 2f, y0 - hy(0.025f))
        front.reset(); frontRidge.reset()
        frontChain.appendTo(front)
        front.lineTo(w + 2f, h); front.lineTo(-2f, h); front.close()
        frontChain.appendTo(frontRidge)

        frontBodies.reset(); frontShade.reset(); frontCaps.reset(); doors.reset()
        // Kenarlarda iri peri bacaları (ortası açık kalsın, balonlar görünsün)
        val spots = if (portrait) floatArrayOf(0.07f, 0.19f, 0.83f, 0.95f) else floatArrayOf(0.05f, 0.14f, 0.22f, 0.8f, 0.9f)
        val heights = if (portrait) floatArrayOf(0.22f, 0.15f, 0.18f, 0.26f) else floatArrayOf(0.25f, 0.17f, 0.12f, 0.2f, 0.27f)
        for (i in spots.indices) {
            val x = w * spots[i]
            val base = frontChain.yAt(x) + hy(0.02f)
            val ch = hy(heights[i])
            val cw = ch * (0.36f + rnd.nextFloat() * 0.08f)
            addChimney(frontBodies, frontShade, frontCaps, x, base, ch, cw)
            addCaveWindows(x, base, ch, cw, rnd, 3)
            // Kapı
            val dw = cw * 0.13f
            doors.moveTo(x - dw, base - hy(0.002f))
            doors.lineTo(x - dw, base - ch * 0.12f)
            doors.quadTo(x, base - ch * 0.17f, x + dw, base - ch * 0.12f)
            doors.lineTo(x + dw, base - hy(0.002f))
            doors.close()
        }
        trees.reset()
        val treeX = if (portrait) floatArrayOf(0.3f, 0.36f, 0.62f, 0.7f) else floatArrayOf(0.3f, 0.35f, 0.62f, 0.67f, 0.72f)
        for ((i, f) in treeX.withIndex()) {
            val x = w * f
            trees.add(x, frontChain.yAt(x) + hy(0.008f), minDim * (0.09f + 0.03f * (i % 2)), true, 0)
        }
    }

    /** Peri bacası: incelen kavisli gövde, sağ yarısı gölgeli, tepesinde koyu bazalt başlık. */
    private fun addChimney(body: Path, shade: Path, cap: Path, x: Float, base: Float, ch: Float, cw: Float) {
        val top = base - ch
        val tw = cw * 0.13f
        body.moveTo(x - cw / 2, base)
        body.quadTo(x - cw * 0.26f, base - ch * 0.45f, x - tw, top)
        body.lineTo(x + tw, top)
        body.quadTo(x + cw * 0.26f, base - ch * 0.45f, x + cw / 2, base)
        body.close()
        shade.moveTo(x + cw * 0.06f, base)
        shade.lineTo(x + tw * 0.3f, top)
        shade.lineTo(x + tw, top)
        shade.quadTo(x + cw * 0.26f, base - ch * 0.45f, x + cw / 2, base)
        shade.close()
        // Başlık: hafif yassı, gövdeden geniş
        val capW = tw * 2.6f
        val capH = cw * 0.2f
        cap.addOval(x - capW, top - capH * 0.75f, x + capW, top + capH * 0.35f, Path.Direction.CW)
    }

    private fun addCaveWindows(x: Float, base: Float, ch: Float, cw: Float, rnd: Random, n: Int) {
        val s = (cw * 0.09f).coerceAtLeast(minDim * 0.004f)
        for (k in 0 until n) {
            val f = 0.3f + 0.5f * (k + rnd.nextFloat() * 0.5f) / n
            val halfAt = cw * 0.5f * (1f - f * 0.8f)
            val wx = x + (rnd.nextFloat() - 0.6f) * halfAt
            val wy = base - ch * f
            caveWindows.add(wx - s / 2, wy, wx + s / 2, wy + s * 1.35f, rnd)
        }
    }

    private fun buildBalloonShapes() {
        envelope.reset(); gores.reset(); band.reset(); envShade.reset(); basket.reset(); ropes.reset()
        envelope.moveTo(-0.13f, 0.58f)
        envelope.cubicTo(-0.30f, 0.40f, -0.47f, 0.15f, -0.47f, -0.08f)
        envelope.cubicTo(-0.47f, -0.38f, -0.26f, -0.52f, 0f, -0.52f)
        envelope.cubicTo(0.26f, -0.52f, 0.47f, -0.38f, 0.47f, -0.08f)
        envelope.cubicTo(0.47f, 0.15f, 0.30f, 0.40f, 0.13f, 0.58f)
        envelope.close()
        val ovals = Path()
        for (k in -2..2) {
            if (k % 2 == 0) continue
            val cx = k * 0.17f
            ovals.addOval(cx - 0.075f, -0.56f, cx + 0.075f, 0.62f, Path.Direction.CW)
        }
        ovals.addOval(-0.035f, -0.56f, 0.035f, 0.62f, Path.Direction.CW)
        gores.op(envelope, ovals, Path.Op.INTERSECT)
        val strip = Path()
        strip.addRect(-0.6f, 0.02f, 0.6f, 0.11f, Path.Direction.CW)
        band.op(envelope, strip, Path.Op.INTERSECT)
        val lit = Path()
        lit.addOval(-0.62f, -0.6f, 0.3f, 0.6f, Path.Direction.CW)
        envShade.op(envelope, lit, Path.Op.DIFFERENCE)
        basket.addRect(-0.065f, 0.72f, 0.065f, 0.82f, Path.Direction.CW)
        ropes.moveTo(-0.12f, 0.59f); ropes.lineTo(-0.06f, 0.72f)
        ropes.moveTo(0.12f, 0.59f); ropes.lineTo(0.06f, 0.72f)
        ropes.moveTo(-0.04f, 0.6f); ropes.lineTo(-0.02f, 0.72f)
        ropes.moveTo(0.04f, 0.6f); ropes.lineTo(0.02f, 0.72f)
    }

    private fun placeBalloons(rnd: Random) {
        val w = width
        groundY = frontTopY + minDim * 0.2f
        for (i in 0 until BALLOONS) {
            val depth = (i + 0.5f) / BALLOONS          // 0 uzak/küçük, 1 yakın/büyük (çizim sırası)
            bSize[i] = minDim * (0.035f + 0.11f * depth * depth)
            bx[i] = rnd.nextFloat() * w
            // Uzaktakiler ufka yakın, yakındakiler gökyüzünde yüksekte
            val near = horizonY - hy(0.05f + rnd.nextFloat() * 0.08f)
            val high = height * (0.2f + rnd.nextFloat() * 0.2f)
            bFloatY[i] = near + (high - near) * depth
            bPhase[i] = rnd.nextFloat() * 6.283f
            bOrder[i] = rnd.nextFloat()
        }
        // Başlangıçta mevcut duruma hazır olsun diye update ilk karede hızla oturtur
        shown = -1f
    }

    override fun update(c: SceneContext) {
        val b = c.blend
        // Sabah: gündoğumundan biraz önce ile öğleye kadar; sakin, kuru ve açık havada
        val hour = c.localMinutes / 60f
        val morning = smooth((c.sunAlt + 4f) / 4f) * smooth((10.5f - hour) / 1.5f) * (if (hour < 3f) 0f else 1f)
        val calm = clamp01(1f - (b.wind - 14f) / 10f) * (1f - b.rain) * (1f - b.storm) * (1f - b.snow) * (1f - b.fog * 0.8f)
        val target = morning * calm
        if (shown < 0f) {
            // İlk kare: balonlar beklemeden yerinde olsun (önizleme ve masaüstü arka planı için)
            shown = target
            for (i in 0 until BALLOONS) bLift[i] = if (shown > bOrder[i] * 0.95f + 0.03f) 1f else 0f
        } else {
            shown += (target - shown) * (1f - exp(-c.dt / 25f))
        }
        drift = 1f + b.wind * 0.05f
        for (i in 0 until BALLOONS) {
            val want = if (shown > bOrder[i] * 0.95f + 0.03f) 1f else 0f
            val rate = c.dt / (if (want > bLift[i]) 45f else 30f)
            bLift[i] = if (want > bLift[i]) (bLift[i] + rate).coerceAtMost(1f) else (bLift[i] - rate).coerceAtLeast(0f)
            if (bLift[i] <= 0f) continue
            bx[i] += minDim * 0.004f * drift * (0.5f + bSize[i] / minDim * 6f) * c.dt
            if (bx[i] > width + bSize[i]) bx[i] = -bSize[i]
        }
    }

    override fun drawBack(c: SceneContext) {
        val canvas = c.canvas
        val pal = c.pal
        val fill = c.fill
        fill.color = pal.shade(MOUNTAIN, 0.5f); canvas.drawPath(erciyes, fill)
        fill.color = pal.shade(SNOW, 0.42f); canvas.drawPath(erciyesSnow, fill)
        fill.color = pal.shade(PLATEAU, 0.38f); canvas.drawPath(plateau, fill)
        c.fog(0)
        fill.color = pal.shade(TUFF, 0.18f); canvas.drawPath(valley, fill)
        fill.color = withAlpha(pal.shade(TUFF_PINK, 0.18f), 0.75f); canvas.drawPath(strata, fill)
        c.drawFrostOver(valley, valleyRidge, 0.8f, minDim * 0.006f)
        drawChimneys(c, midBodies, midShade, midCaps, 0.15f)
        caveWindows.draw(c, pal.shade(CAVE, 0.15f))
    }

    override fun drawReflection(c: SceneContext) {}

    override fun drawFront(c: SceneContext) {
        val canvas = c.canvas
        val pal = c.pal
        val fill = c.fill
        drawBalloons(c)
        c.fog(2)
        fill.color = pal.shade(GROUND, 0f); canvas.drawPath(front, fill)
        c.drawFrostOver(front, frontRidge, 1f, minDim * 0.008f)
        trees.draw(c, 0, 0f)
        drawChimneys(c, frontBodies, frontShade, frontCaps, 0f)
        fill.color = lerpColor(pal.shade(CAVE, 0f), WindowLights.WARM, c.nightLit * 0.8f)
        canvas.drawPath(doors, fill)
    }

    private fun drawChimneys(c: SceneContext, body: Path, shade: Path, cap: Path, haze: Float) {
        val canvas = c.canvas
        val fill = c.fill
        fill.color = c.pal.shade(TUFF_LIGHT, haze); canvas.drawPath(body, fill)
        fill.color = withAlpha(c.pal.shade(TUFF_SHADOW, haze), 0.8f); canvas.drawPath(shade, fill)
        fill.color = c.pal.shade(BASALT, haze); canvas.drawPath(cap, fill)
        if (c.frost > 0f) {
            fill.color = withAlpha(c.frostColor, c.frost * 0.7f); canvas.drawPath(cap, fill)
            fill.color = withAlpha(c.frostColor, c.frost * 0.15f); canvas.drawPath(body, fill)
        }
    }

    private fun drawBalloons(c: SceneContext) {
        val canvas = c.canvas
        val pal = c.pal
        val fill = c.fill
        val dark = 1f - pal.daylight
        for (i in 0 until BALLOONS) {
            val lift = bLift[i]
            if (lift <= 0f) continue
            val s = bSize[i]
            val y = groundY + (bFloatY[i] - groundY) * smooth(lift) + sin(c.t * 0.12f + bPhase[i]) * s * 0.25f
            val haze = 0.35f * (1f - i / (BALLOONS - 1f))
            val ci = (i * 3) % COLORS_A.size
            canvas.save()
            canvas.translate(bx[i], y)
            canvas.scale(s, s)
            canvas.rotate(sin(c.t * 0.3f + bPhase[i]) * 2f)
            fill.color = pal.shade(COLORS_A[ci], haze); canvas.drawPath(envelope, fill)
            fill.color = pal.shade(COLORS_B[ci], haze); canvas.drawPath(gores, fill)
            fill.color = pal.shade(COLORS_B[(ci + 2) % COLORS_B.size], haze); canvas.drawPath(band, fill)
            fill.color = withAlpha(0xFF000000.toInt(), 0.16f); canvas.drawPath(envShade, fill)
            c.stroke.color = pal.shade(ROPE, haze); c.stroke.strokeWidth = 0.012f
            canvas.drawPath(ropes, c.stroke)
            fill.color = pal.shade(BASKET, haze); canvas.drawPath(basket, fill)
            // Brülör: yükselirken sık, süzülürken arada bir yanar
            val cycle = (c.t * 0.09f + bPhase[i]) % 1f
            val burning = (lift < 1f && cycle < 0.45f) || cycle < 0.12f
            if (burning) {
                val flick = 0.75f + 0.25f * sin(c.t * 23f + i)
                fill.color = withAlpha(FLAME_GLOW, (0.18f + 0.35f * dark) * flick)
                canvas.drawOval(-0.3f, 0.1f, 0.3f, 0.66f, fill)
                fill.color = withAlpha(FLAME, flick)
                canvas.drawOval(-0.035f, 0.56f, 0.035f, 0.7f, fill)
            }
            canvas.restore()
        }
    }

    private companion object {
        const val BALLOONS = 11
        val MOUNTAIN = 0xFF8E8FA3.toInt()
        val SNOW = 0xFFF4F6FA.toInt()
        val PLATEAU = 0xFFC9AE90.toInt()
        val TUFF = 0xFFE3C6A2.toInt()
        val TUFF_PINK = 0xFFD9A98F.toInt()
        val TUFF_LIGHT = 0xFFEED6B6.toInt()
        val TUFF_SHADOW = 0xFFC79E7E.toInt()
        val BASALT = 0xFF5E4C45.toInt()
        val GROUND = 0xFFB89E74.toInt()
        val CAVE = 0xFF4E3B31.toInt()
        val ROPE = 0xFF4A3C30.toInt()
        val BASKET = 0xFF7A5634.toInt()
        val FLAME = 0xFFFFD27A.toInt()
        val FLAME_GLOW = 0xFFFF9A3C.toInt()
        val COLORS_A = intArrayOf(
            0xFFD93B30.toInt(), 0xFF2F6FD0.toInt(), 0xFF2E9E5B.toInt(), 0xFF8A4FC4.toInt(),
            0xFFF08A24.toInt(), 0xFF1F9AA6.toInt(), 0xFFE0559A.toInt(), 0xFFF2C230.toInt()
        )
        val COLORS_B = intArrayOf(
            0xFFF6D04D.toInt(), 0xFFF3F3F0.toInt(), 0xFFF29B38.toInt(), 0xFFF6D04D.toInt(),
            0xFFC8322B.toInt(), 0xFFF3F3F0.toInt(), 0xFF3F6FD0.toInt(), 0xFF2E9E5B.toInt()
        )
    }
}
