package com.duvarkagidi.canli.scene.paris

import android.graphics.Color
import android.graphics.Path
import com.duvarkagidi.canli.scene.Glow
import com.duvarkagidi.canli.scene.SceneContext
import com.duvarkagidi.canli.scene.SkyPalette.Companion.lerpColor
import com.duvarkagidi.canli.scene.SkyPalette.Companion.withAlpha
import com.duvarkagidi.canli.scene.city.Boat
import com.duvarkagidi.canli.scene.city.CityDetail
import com.duvarkagidi.canli.scene.city.Grove
import com.duvarkagidi.canli.scene.city.HouseRow
import com.duvarkagidi.canli.scene.effects.Fireworks
import com.duvarkagidi.canli.scene.effects.HotAirBalloon
import com.duvarkagidi.canli.scene.effects.Surprise
import com.duvarkagidi.canli.scene.city.CityScene
import com.duvarkagidi.canli.scene.city.CityShapes
import java.util.Random
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Paris, Seine kıyısından: karşıda Eiffel Kulesi (gece altın ışıklı; her saat başı
 * 5 dakika ışıltı, tepede dönen fener), mansart çatılı Haussmann binaları,
 * tepede Sacré-Cœur. Önde kemerli taş köprü, altında tur teknesi.
 */
class ParisScene : CityScene() {
    override val waterTint: Int = Color.rgb(204, 214, 204)
    override val seed = 1889L
    override val skylineColor = STONE_FAR
    override val groundColor = QUAY
    override val metalColor = METAL

    private val hull = Path()
    private val stripe = Path()
    private val roof = Path()
    private val glass = Path()
    override val boat = Boat(arrayOf(hull, stripe, roof, glass), intArrayOf(HULL, WHITE, WHITE, GLASS), 3)

    override val surprise = Surprise(floatArrayOf(55f, 18f, Fireworks.DURATION), intArrayOf(Surprise.DAY, Surprise.DAY, Surprise.NIGHT), 1889L)
    private val balloon = HotAirBalloon(0xFFE9E2D2.toInt(), 0xFFC8443A.toInt())
    private val props = ParisProps()

    private val farRow = HouseRow(PARIS_TONES, ZINC)
    private val nearRow = HouseRow(PARIS_TONES, ZINC_D)
    private val quayTrees = Grove()
    private val hillGrove = Grove()
    private val quayStone = Path(); private val quayLine = Path()
    private val monuments = Path(); private val monDark = Path(); private val dome = Path(); private val domeShade = Path(); private val monShade = Path()
    private val eiffelShade = Path()
    private val archRing = Path(); private val pierLight = Path(); private val pierShade = Path()

    private val land = Path()
    private val hill = Path()
    private val sacre = Path()
    private val walls = Path()

    // Eiffel
    private val eiffel = Path()
    private val lattice = FloatArray(LATTICE_STEPS * 16)
    private var latticeCount = 0
    private var ex = 0f
    private var eBase = 0f
    private var eH = 0f
    private var topX = 0f
    private var topY = 0f
    private val sparkX = FloatArray(SPARKS)
    private val sparkY = FloatArray(SPARKS)
    private val sparkPhase = FloatArray(SPARKS)
    private val sparkSpeed = FloatArray(SPARKS)
    private val beam = Path()

    // Köprü
    private val bridge = Path()
    private val parapet = Path()
    private val lampPosts = Path()
    private var waterLineY = 0f
    private val lampX = FloatArray(LAMPS)
    private var lampY = 0f
    private val lampGlow = Glow(LAMP)

    override fun buildCity(rnd: Random) {
        val w = width; val hz = horizonY; val md = minDim
        buildBoat()
        val bankY = hz - hy(0.012f)
        land.reset()
        land.addRect(-2f, bankY, w + 2f, hz + 1f, Path.Direction.CW)

        buildEiffel(rnd, bankY)
        buildMontmartre(bankY)
        buildBuildings(rnd, bankY)
        // Eiffel'in önünde ağaçlar (Champ de Mars / Trocadéro)
        val tn = 7
        for (i in 0 until tn) {
            val x = ex + (i - (tn - 1) / 2f) * eH * 0.075f
            trees.add(x, bankY + hy(0.004f), md * (0.04f + rnd.nextFloat() * 0.015f), false, 1)
        }
        trees.add(w * 0.02f, height * 0.99f, md * 0.38f, false, FRONT_TREES)
        trees.add(w * 0.985f, height * 0.995f, md * 0.34f, false, FRONT_TREES)
        props.build(w * (if (portrait) 0.24f else 0.215f), w * (if (portrait) 0.78f else 0.775f), waterBottom + (height - waterBottom) * (if (portrait) 0.32f else 0.46f), md)

        skyline.addPath(land); skyline.addPath(hill); skyline.addPath(sacre)
        skyline.addPath(walls); skyline.addPath(monuments); skyline.addPath(dome); skyline.addPath(eiffel)

        buildBridge()
        boat.place(this, hz + (waterBottom - hz) * 0.74f, md * 0.42f, 60f, 0.3f)
        mountainTopY = minOf(eBase - eH * 1.04f, hz - hy(0.2f)) - md * 0.02f
    }

    private fun buildBoat() {
        for (p in arrayOf(hull, stripe, roof, glass)) p.reset()
        hull.moveTo(-0.5f, -0.07f); hull.lineTo(-0.45f, 0f); hull.lineTo(0.48f, 0f); hull.lineTo(0.5f, -0.07f); hull.close()
        stripe.addRect(-0.48f, -0.07f, 0.49f, -0.056f, Path.Direction.CW)
        roof.addRect(-0.37f, -0.148f, 0.42f, -0.132f, Path.Direction.CW)
        glass.moveTo(-0.38f, -0.07f); glass.lineTo(-0.34f, -0.132f); glass.lineTo(0.41f, -0.132f); glass.lineTo(0.42f, -0.07f); glass.close()
    }

    /** Kule profilinin yarı genişliği (f: 0 taban, 1 tepe). */
    private fun hw(f: Float): Float = eH * 0.2f * (1f - f).coerceAtLeast(0f).pow(2.3f) + eH * 0.008f

    private fun yAt(f: Float) = eBase - eH * f

    private fun buildEiffel(rnd: Random, bankY: Float) {
        ex = width * (if (portrait) 0.36f else 0.32f)
        eBase = bankY + hy(0.002f)
        eH = hy(if (portrait) 0.40f else 0.43f)
        val f1 = 0.19f; val f2 = 0.38f; val fTop = 0.93f
        val outline = Path()
        val n = 26
        outline.moveTo(ex - hw(0f), eBase)
        for (i in 1..n) { val f = fTop * i / n; outline.lineTo(ex - hw(f), yAt(f)) }
        for (i in n downTo 0) { val f = fTop * i / n; outline.lineTo(ex + hw(f), yAt(f)) }
        outline.close()
        // Platformlar ve tepe kabini, anten
        outline.addRect(ex - hw(f1) * 1.12f, yAt(f1) - eH * 0.012f, ex + hw(f1) * 1.12f, yAt(f1) + eH * 0.008f, Path.Direction.CW)
        outline.addRect(ex - hw(f2) * 1.15f, yAt(f2) - eH * 0.009f, ex + hw(f2) * 1.15f, yAt(f2) + eH * 0.005f, Path.Direction.CW)
        outline.addRect(ex - eH * 0.014f, yAt(fTop) - eH * 0.03f, ex + eH * 0.014f, yAt(fTop) + eH * 0.004f, Path.Direction.CW)
        outline.addRect(ex - eH * 0.0035f, yAt(1.04f), ex + eH * 0.0035f, yAt(fTop) - eH * 0.029f, Path.Direction.CW)
        topX = ex; topY = yAt(fTop) - eH * 0.02f

        // Açıklıklar: alttaki büyük kemer ve iki kat arası dar boşluk
        val holes = Path()
        val archRx = hw(0f) * 0.6f
        val archRy = eH * 0.135f
        CityShapes.addHalfEllipse(holes, ex, eBase + 1f, archRx, archRy)
        val g0 = hw(f1) * 0.42f
        val gy0 = yAt(f1) + eH * 0.008f - eH * 0.02f
        val gy1 = yAt(f2) + eH * 0.01f
        holes.moveTo(ex - g0, gy0)
        holes.quadTo(ex - g0 * 0.55f, (gy0 + gy1) / 2, ex, gy1)
        holes.quadTo(ex + g0 * 0.55f, (gy0 + gy1) / 2, ex + g0, gy0)
        holes.close()
        eiffel.reset()
        eiffel.op(outline, holes, Path.Op.DIFFERENCE)
        // Sağ ayak ve gövdenin sağ yanı gölgede
        val right = Path()
        right.moveTo(ex + hw(0f) * 0.30f, eBase)
        for (i in 1..n) { val f = fTop * i / n; right.lineTo(ex + hw(f) * 0.18f, yAt(f)) }
        for (i in n downTo 0) { val f = fTop * i / n; right.lineTo(ex + hw(f), yAt(f)) }
        right.close()
        eiffelShade.reset(); eiffelShade.op(right, holes, Path.Op.DIFFERENCE)

        // Kafes: her iki yanda dış kenarla iç kenar arasında çaprazlar
        fun inner(f: Float): Float {
            val fy = f * eH
            return when {
                fy < archRy -> archRx * sqrt(1f - (fy / archRy) * (fy / archRy))
                f in f1..f2 -> g0 * ((f2 - f) / (f2 - f1)).coerceAtLeast(0f)
                else -> 0f
            }.coerceAtLeast(hw(f) * 0.12f)
        }
        latticeCount = 0
        for (side in 0..1) {
            val sg = if (side == 0) -1f else 1f
            for (k in 0 until LATTICE_STEPS) {
                val fa = 0.9f * k / LATTICE_STEPS
                val fb = 0.9f * (k + 1) / LATTICE_STEPS
                val i = latticeCount * 4
                lattice[i] = ex + sg * hw(fa); lattice[i + 1] = yAt(fa)
                lattice[i + 2] = ex + sg * inner(fb); lattice[i + 3] = yAt(fb)
                lattice[i + 4] = ex + sg * inner(fa); lattice[i + 5] = yAt(fa)
                lattice[i + 6] = ex + sg * hw(fb); lattice[i + 7] = yAt(fb)
                latticeCount += 2
            }
        }
        for (k in 0 until SPARKS) {
            val f = rnd.nextFloat() * 0.92f
            sparkY[k] = yAt(f)
            sparkX[k] = ex + (rnd.nextFloat() * 2f - 1f) * hw(f)
            sparkPhase[k] = rnd.nextFloat() * 6.283f
            sparkSpeed[k] = 3f + rnd.nextFloat() * 5f
        }
    }

    /** Montmartre tepesi ve Sacré-Cœur. */
    private fun buildMontmartre(bankY: Float) {
        val cx = width * (if (portrait) 0.80f else 0.78f)
        val rx = width * (if (portrait) 0.26f else 0.18f)
        val ry = hy(0.065f)
        hill.reset(); sacre.reset()
        CityShapes.addHalfEllipse(hill, cx, bankY + 1f, rx, ry)
        val top = bankY - ry
        val u = minDim * 0.012f
        sacre.addRect(cx - u * 2.6f, top - u * 1.6f, cx + u * 2.6f, top + u * 0.6f, Path.Direction.CW)
        // Ana kubbe: kasnak + yüksek kubbe + fener
        sacre.addRect(cx - u * 1.0f, top - u * 3.0f, cx + u * 1.0f, top - u * 1.5f, Path.Direction.CW)
        CityShapes.addHalfEllipse(sacre, cx, top - u * 2.9f, u * 1.1f, u * 1.7f)
        sacre.addRect(cx - u * 0.18f, top - u * 5.3f, cx + u * 0.18f, top - u * 4.5f, Path.Direction.CW)
        // Yan kubbeler
        for (s in floatArrayOf(-1f, 1f)) {
            val x = cx + s * u * 1.9f
            sacre.addRect(x - u * 0.45f, top - u * 2.2f, x + u * 0.45f, top - u * 1.5f, Path.Direction.CW)
            CityShapes.addHalfEllipse(sacre, x, top - u * 2.15f, u * 0.5f, u * 0.8f)
        }
        // Çan kulesi (arkada sağda)
        sacre.addRect(cx + u * 2.9f, top - u * 3.6f, cx + u * 3.5f, top + u * 0.4f, Path.Direction.CW)
        CityShapes.addHalfEllipse(sacre, cx + u * 3.2f, top - u * 3.55f, u * 0.32f, u * 0.6f)
    }

    /** Krem cepheli, mavi-gri mansart çatılı Haussmann blokları (Eiffel'in önü boş). */
    private fun buildBuildings(rnd: Random, bankY: Float) {
        val w = width; val md = minDim; val cw = Path.Direction.CW
        walls.reset(); farRow.reset(); nearRow.reset(); quayTrees.reset(); hillGrove.reset()
        monuments.reset(); monDark.reset(); dome.reset(); domeShade.reset(); monShade.reset(); quayStone.reset(); quayLine.reset()
        val gapL = ex - eH * 0.30f; val gapR = ex + eH * 0.30f
        // Arka sıra: puslu damlar
        var x = -md * 0.02f
        while (x < w) {
            val bw = md * (0.035f + rnd.nextFloat() * 0.025f)
            if (x + bw > gapL && x < gapR) { x = gapR; continue }
            val hh = hy(0.036f + rnd.nextFloat() * 0.012f)
            farRow.add(x, bankY, bw, hh, hy(0.010f), 5, 3, rnd, inset = 0.10f)
            walls.addRect(x, bankY - hh, x + bw, bankY + 1f, cw); x += bw
        }
        // Ön sıra: balkonlu, mansart çatılı Haussmann blokları
        x = -md * 0.03f
        while (x < w) {
            val bw = md * (0.058f + rnd.nextFloat() * 0.030f)
            if (x + bw > gapL && x < gapR) { x = gapR; continue }
            val cols = (bw / (md * 0.0098f)).toInt().coerceIn(4, 9); val hh = hy(0.027f + rnd.nextFloat() * 0.007f)
            nearRow.add(x, bankY, bw * 0.985f, hh, hy(0.0125f), cols, 4, rnd, hy(0.0011f), inset = 0.055f, dormers = (cols + 1) / 2)
            x += bw
        }
        // Notre-Dame
        val nx = w * (if (portrait) 0.625f else 0.545f); val u = md * 0.0165f
        monuments.addRect(nx - u * 1.7f, bankY - u * 2.6f, nx + u * 1.7f, bankY, cw)
        for (q in floatArrayOf(-1f, 1f)) { val tx = nx + q * u * 1.12f
            monuments.addRect(tx - u * 0.58f, bankY - u * 4.4f, tx + u * 0.58f, bankY - u * 2.5f, cw)
            for (o in floatArrayOf(-0.24f, 0.24f)) CityShapes.addPointedArch(monDark, tx + (o - 0.13f) * u, tx + (o + 0.13f) * u, bankY - u * 4.0f, bankY - u * 2.8f)
            CityDetail.rectShade(monShade, tx - u * 0.58f, bankY - u * 4.4f, tx + u * 0.58f, bankY - u * 2.5f, 0.3f)
            CityShapes.addPointedArch(monDark, tx - u * 0.28f, tx + u * 0.28f, bankY - u * 1.05f, bankY) }
        CityShapes.addPointedArch(monDark, nx - u * 0.30f, nx + u * 0.30f, bankY - u * 1.15f, bankY); monDark.addCircle(nx, bankY - u * 1.85f, u * 0.42f, cw)
        CityShapes.addTriangle(monuments, nx - u * 0.14f, bankY - u * 2.5f, nx, bankY - u * 5.6f, nx + u * 0.14f, bankY - u * 2.5f)
        // Invalides'in altın kubbesi
        val ix = w * (if (portrait) 0.10f else 0.115f); val v = md * 0.018f
        monuments.addRect(ix - v * 1.35f, bankY - v * 2.4f, ix + v * 1.35f, bankY, cw); monuments.addRect(ix - v * 0.92f, bankY - v * 3.5f, ix + v * 0.92f, bankY - v * 2.3f, cw)
        for (q in -2..2) monDark.addRect(ix + q * v * 0.34f - v * 0.07f, bankY - v * 3.25f, ix + q * v * 0.34f + v * 0.07f, bankY - v * 2.65f, cw)
        CityShapes.addHalfEllipse(dome, ix, bankY - v * 3.45f, v * 0.90f, v * 1.25f); dome.addRect(ix - v * 0.16f, bankY - v * 5.2f, ix + v * 0.16f, bankY - v * 4.6f, cw)
        CityShapes.addTriangle(dome, ix - v * 0.16f, bankY - v * 5.2f, ix, bankY - v * 6.2f, ix + v * 0.16f, bankY - v * 5.2f)
        CityDetail.domeShade(domeShade, ix, bankY - v * 3.45f, v * 0.90f, v * 1.25f); CityDetail.rectShade(monShade, ix - v * 0.92f, bankY - v * 3.5f, ix + v * 0.92f, bankY - v * 2.4f, 0.3f)
        // Montmartre'ın yeşilliği
        val hcx = w * (if (portrait) 0.80f else 0.78f); val hrx = w * (if (portrait) 0.26f else 0.18f); val hry = hy(0.065f)
        for (i in 0 until 44) { val q = -0.95f + 1.9f * rnd.nextFloat(); val top = bankY - hry * sqrt(1f - q * q); hillGrove.clump(hcx + q * hrx, top + (bankY - top) * rnd.nextFloat() * 0.6f + md * 0.006f, md * (0.008f + rnd.nextFloat() * 0.005f), rnd) }
        // Rıhtım duvarı ve kenarındaki ağaç sırası
        quayStone.addRect(-2f, bankY - hy(0.002f), w + 2f, horizonY + 1f, cw)
        quayLine.addRect(-2f, bankY + hy(0.004f), w + 2f, bankY + hy(0.0052f), cw)
        x = md * 0.01f; while (x < w) { if (rnd.nextFloat() < 0.86f) quayTrees.clump(x, bankY + hy(0.001f), md * (0.0095f + rnd.nextFloat() * 0.003f), rnd); x += md * 0.0235f }
    }

    /** Beş kemerli taş köprü; kemerlerin ayakları suda. */
    private fun buildBridge() {
        val w = width; val md = minDim
        waterLineY = horizonY + (waterBottom - horizonY) * 0.42f
        val deckTop = waterLineY - hy(0.05f)
        val ov = w * 0.06f
        val n = 5
        val pier = w * 0.045f
        val aw = (w + 2 * ov - (n + 1) * pier) / n
        val body = Path()
        body.addRect(-ov, deckTop, w + ov, waterLineY, Path.Direction.CW)
        val arches = Path()
        archRing.reset(); pierLight.reset(); pierShade.reset()
        for (i in 0 until n) {
            val cx = -ov + pier + aw / 2 + i * (aw + pier)
            CityShapes.addHalfEllipse(arches, cx, waterLineY + 1f, aw / 2, (waterLineY - deckTop) * 0.7f)
            CityShapes.addHalfEllipse(archRing, cx, waterLineY, aw / 2 + md * 0.002f, (waterLineY - deckTop) * 0.7f + md * 0.002f)
        }
        // Ayaklarda yuvarlak mahmuzlar: solu aydınlık, sağı gölgeli
        for (i in 0..n) {
            val px = -ov + pier / 2 + i * (aw + pier); val hw = pier * 0.36f; val pt = deckTop + (waterLineY - deckTop) * 0.30f
            pierLight.addRect(px - hw, pt, px + hw, waterLineY + md * 0.004f, Path.Direction.CW); CityShapes.addHalfEllipse(pierLight, px, pt + 1f, hw, hw * 0.7f)
            pierShade.addRect(px + hw * 0.25f, pt - hw * 0.4f, px + hw, waterLineY + md * 0.004f, Path.Direction.CW)
        }
        bridge.reset()
        bridge.op(body, arches, Path.Op.DIFFERENCE)
        parapet.reset(); lampPosts.reset()
        val ph = hy(0.009f)
        parapet.addRect(-2f, deckTop - ph, w + 2f, deckTop, Path.Direction.CW)
        parapet.addRect(-2f, deckTop + hy(0.004f), w + 2f, deckTop + hy(0.0065f), Path.Direction.CW)
        lampY = deckTop - ph - md * 0.05f
        for (i in 0 until LAMPS) {
            val x = w * (i + 0.5f) / LAMPS
            lampX[i] = x
            lampPosts.addRect(x - md * 0.0025f, lampY, x + md * 0.0025f, deckTop - ph, Path.Direction.CW)
            lampPosts.addRect(x - md * 0.008f, deckTop - ph - md * 0.008f, x + md * 0.008f, deckTop - ph, Path.Direction.CW)
            lampPosts.addRect(x - md * 0.006f, lampY - md * 0.014f, x + md * 0.006f, lampY, Path.Direction.CW)
        }
        lampY -= md * 0.007f
    }

    override val splitBack = true

    override fun drawBackStatic1(c: SceneContext) {
        val canvas = c.canvas
        val pal = c.pal
        val fill = c.fill
        val lit = c.nightLit
        drawCityGlow(c)
        fill.color = pal.shade(HILL, 0.36f); canvas.drawPath(hill, fill)
        hillGrove.draw(c, 0.36f)
        fill.color = lerpColor(pal.shade(SACRE, 0.34f), FLOOD_WHITE, lit * 0.6f); canvas.drawPath(sacre, fill)
        drawEiffelBody(c)
        farRow.draw(c, 0.40f, 0.35f)
        fill.color = lerpColor(pal.shade(WALL, 0.27f), FLOOD_WARM, lit * 0.60f); canvas.drawPath(monuments, fill)
        fill.color = lerpColor(pal.shade(WINDOW_DARK, 0.30f), FLOOD_WHITE, lit * 0.35f); canvas.drawPath(monDark, fill)
        fill.color = CityDetail.shade(c, 0.8f); canvas.drawPath(monShade, fill)
        fill.color = lerpColor(pal.shade(GOLD, 0.16f), GOLD_LIGHT, lit * 0.7f); canvas.drawPath(dome, fill)
        fill.color = CityDetail.shade(c, 0.9f); canvas.drawPath(domeShade, fill)
        nearRow.draw(c, 0.25f, 0.55f)
        fill.color = pal.shade(STONE, 0.24f); canvas.drawPath(quayStone, fill)
        fill.color = pal.shade(STONE_DARK, 0.24f); canvas.drawPath(quayLine, fill)
        quayTrees.draw(c, 0.22f)
        c.fog(0)
    }

    override fun drawBackMoving1(c: SceneContext) {
        gulls.draw(c, minDim)
        when (surprise.id) {
            BALLOON -> { val q = surprise.p; val d = surprise.dir
                balloon.draw(c, width * (if (d > 0) -0.10f + 1.2f * q else 1.10f - 1.2f * q), skyTopY + (horizonY - skyTopY) * (0.50f - 0.16f * sin(q * 3.1416f)) + minDim * 0.05f, minDim * 0.17f, 0.12f) }
            FLOCK -> drawFlock(c)
            FIREWORKS -> drawFireworks(c, 0.45f, 0.92f)
        }
        trees.draw(c, 1, 0.28f)   // arka plan ağaçları (c.sway ile sallanır)
        drawEiffelBeacon(c)
    }

    private fun drawEiffelBody(c: SceneContext) {
        val lit = c.nightLit
        val body = lerpColor(c.pal.shade(IRON, 0.3f), GOLD, lit * 0.9f)
        c.fill.color = body
        c.canvas.drawPath(eiffel, c.fill)
        c.stroke.color = lerpColor(c.pal.shade(IRON_DARK, 0.3f), GOLD_LIGHT, lit)
        c.stroke.strokeWidth = (minDim * 0.0012f).coerceAtLeast(1f)
        c.canvas.drawLines(lattice, 0, latticeCount * 4, c.stroke)
        c.fill.color = CityDetail.shade(c, 0.9f * (1f - lit * 0.5f)); c.canvas.drawPath(eiffelShade, c.fill)
    }

    private fun drawEiffelBeacon(c: SceneContext) {
        val lit = c.nightLit
        if (lit < 0.05f) return
        val canvas = c.canvas
        val fill = c.fill
        // Dönen fener: iki zıt ışın; bize dönükken tepede parlama
        val a = c.t * (6.2832f / 9f)
        val ca = cos(a)
        val len = width * 0.7f * ca
        val spread = minDim * 0.025f
        beam.reset()
        beam.moveTo(topX, topY)
        beam.lineTo(topX + len, topY - spread)
        beam.lineTo(topX + len, topY + spread)
        beam.close()
        beam.moveTo(topX, topY)
        beam.lineTo(topX - len, topY - spread)
        beam.lineTo(topX - len, topY + spread)
        beam.close()
        fill.color = withAlpha(BEACON, 0.13f * lit * (0.4f + 0.6f * abs(ca)))
        canvas.drawPath(beam, fill)
        fill.color = withAlpha(BEACON, lit * (0.25f + 0.6f * (1f - abs(ca))))
        canvas.drawCircle(topX, topY, minDim * (0.006f + 0.01f * (1f - abs(ca))), fill)
        // Her saat başı 5 dakika ışıltı
        if (lit > 0.5f && c.localMinutes % 60f < 5f) {
            val r = minDim * 0.0026f
            for (k in 0 until SPARKS) {
                val v = sin(c.t * sparkSpeed[k] + sparkPhase[k])
                if (v < 0.6f) continue
                fill.color = withAlpha(0xFFFFFFFF.toInt(), lit * (v - 0.6f) / 0.4f)
                canvas.drawCircle(sparkX[k], sparkY[k], r, fill)
            }
        }
    }

    private fun drawEiffel(c: SceneContext) {
        drawEiffelBody(c)
        drawEiffelBeacon(c)
    }

    override fun drawExtraReflection(c: SceneContext) {
        val canvas = c.canvas
        canvas.save()
        canvas.scale(1f, -1f, 0f, waterLineY)
        c.fill.color = withAlpha(c.pal.shade(STONE, 0.15f), 0.32f)
        canvas.drawPath(bridge, c.fill)
        canvas.restore()
        // Gece fenerlerin sudaki izi
        if (c.nightLit > 0.02f) {
            c.fill.color = withAlpha(LAMP, c.nightLit * 0.22f)
            val th = minDim * 0.004f
            for (i in 0 until LAMPS) {
                val y = waterLineY + (waterLineY - lampY) * 0.9f
                canvas.drawOval(lampX[i] - minDim * 0.012f, y - th * 6f, lampX[i] + minDim * 0.012f, y + th * 6f, c.fill)
            }
        }
    }

    override fun drawOnWater(c: SceneContext) {
        val canvas = c.canvas
        val pal = c.pal
        val fill = c.fill
        val lit = c.nightLit
        fill.color = lerpColor(pal.shade(STONE, 0.12f), FLOOD_WARM, lit * 0.35f)
        canvas.drawPath(bridge, fill)
        c.stroke.color = pal.shade(STONE_DARK, 0.10f); c.stroke.strokeWidth = minDim * 0.0045f; canvas.drawPath(archRing, c.stroke)
        fill.color = lerpColor(pal.shade(STONE_L, 0.10f), FLOOD_WARM, lit * 0.35f); canvas.drawPath(pierLight, fill)
        fill.color = CityDetail.shade(c, 1.1f); canvas.drawPath(pierShade, fill)
        fill.color = pal.shade(STONE_DARK, 0.12f)
        canvas.drawPath(parapet, fill)
        if (c.frost > 0f) {
            fill.color = withAlpha(c.frostColor, c.frost * 0.5f); canvas.drawPath(parapet, fill)
        }
        fill.color = pal.shade(METAL, 0.12f)
        canvas.drawPath(lampPosts, fill)
        if (lit > 0.02f) {
            for (i in 0 until LAMPS) {
                lampGlow.draw(c, lampX[i], lampY, minDim * 0.05f, lit)
                fill.color = withAlpha(LAMP, lit)
                canvas.drawCircle(lampX[i], lampY, minDim * 0.006f, fill)
            }
        }
        boat.draw(c, 0.1f)
    }

    override fun drawFront(c: SceneContext) {
        c.fog(2)
        promenade.draw(c, groundColor, metalColor)
        props.draw(c)
        trees.draw(c, FRONT_TREES, 0f)
    }

    private companion object {
        const val BALLOON = 0; const val FLOCK = 1; const val FIREWORKS = 2
        val PARIS_TONES = intArrayOf(0xFFEDE2CA.toInt(), 0xFFE6D6B6.toInt(), 0xFFF2EBDB.toInt(), 0xFFDDCDB0.toInt())
        val ZINC_D = 0xFF6C7A8B.toInt(); val STONE_L = 0xFFE9DFC8.toInt()
        const val LATTICE_STEPS = 24
        const val SPARKS = 90
        const val LAMPS = 6
        val STONE_FAR = 0xFFD8CCB4.toInt()
        val QUAY = 0xFFB9AE98.toInt()
        val METAL = 0xFF2F3833.toInt()
        val HULL = 0xFF263445.toInt()
        val WHITE = 0xFFF2F2EE.toInt()
        val GLASS = 0xFF3C4E5E.toInt()
        val LAND = 0xFF6F7C5C.toInt()
        val HILL = 0xFF7E8A68.toInt()
        val SACRE = 0xFFF3EFE6.toInt()
        val WALL = 0xFFE6D9BE.toInt()
        val ZINC = 0xFF7D8A99.toInt()
        val WINDOW_DARK = 0xFF46505C.toInt()
        val IRON = 0xFF7A6252.toInt()
        val IRON_DARK = 0xFF5A463A.toInt()
        val GOLD = 0xFFE3A548.toInt()
        val GOLD_LIGHT = 0xFFFFD98A.toInt()
        val BEACON = 0xFFFFF6DC.toInt()
        val STONE = 0xFFD9CDB3.toInt()
        val STONE_DARK = 0xFFBFB298.toInt()
        val LAMP = 0xFFFFD58A.toInt()
        val FLOOD_WHITE = 0xFFFFF1D8.toInt()
        val FLOOD_WARM = 0xFFE8B878.toInt()
    }
}
