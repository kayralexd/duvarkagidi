package com.duvarkagidi.canli.scene.paris

import android.graphics.Color
import android.graphics.Path
import com.duvarkagidi.canli.scene.Glow
import com.duvarkagidi.canli.scene.SceneContext
import com.duvarkagidi.canli.scene.SkyPalette.Companion.lerpColor
import com.duvarkagidi.canli.scene.SkyPalette.Companion.withAlpha
import com.duvarkagidi.canli.scene.city.Boat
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

    private val land = Path()
    private val hill = Path()
    private val sacre = Path()
    private val walls = Path()
    private val roofs = Path()
    private val chimneys = Path()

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
        trees.add(w * 0.02f, height, md * 0.3f, false, FRONT_TREES)
        trees.add(w * 0.985f, height, md * 0.27f, false, FRONT_TREES)

        skyline.addPath(land); skyline.addPath(hill); skyline.addPath(sacre)
        skyline.addPath(walls); skyline.addPath(roofs); skyline.addPath(eiffel)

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
        val w = width; val md = minDim
        walls.reset(); roofs.reset(); chimneys.reset()
        val gapL = ex - eH * 0.28f
        val gapR = ex + eH * 0.28f
        var x = -md * 0.02f
        while (x < w) {
            val bw = md * (0.05f + rnd.nextFloat() * 0.04f)
            if (x + bw > gapL && x < gapR) { x = gapR; continue }
            val wallH = hy(0.026f + rnd.nextFloat() * 0.014f)
            val roofH = hy(0.011f + rnd.nextFloat() * 0.004f)
            val wt = bankY - wallH
            walls.addRect(x, wt, x + bw, bankY + 1f, Path.Direction.CW)
            val inset = bw * 0.07f
            roofs.moveTo(x, wt); roofs.lineTo(x + inset, wt - roofH)
            roofs.lineTo(x + bw - inset, wt - roofH); roofs.lineTo(x + bw, wt); roofs.close()
            // Bacalar
            var cx = x + bw * 0.15f
            while (cx < x + bw * 0.85f) {
                if (rnd.nextFloat() < 0.6f) chimneys.addRect(cx, wt - roofH - md * 0.006f, cx + md * 0.005f, wt - roofH + 1f, Path.Direction.CW)
                cx += bw * 0.22f
            }
            windows.addGrid(x, wt + hy(0.003f), x + bw, bankY - hy(0.004f), md * 0.009f, hy(0.0075f), rnd, 0.6f)
            x += bw + md * 0.002f
        }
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
        for (i in 0 until n) {
            val cx = -ov + pier + aw / 2 + i * (aw + pier)
            CityShapes.addHalfEllipse(arches, cx, waterLineY + 1f, aw / 2, (waterLineY - deckTop) * 0.7f)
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
        fill.color = pal.shade(HILL, 0.36f); canvas.drawPath(hill, fill)
        fill.color = lerpColor(pal.shade(SACRE, 0.34f), FLOOD_WHITE, lit * 0.6f); canvas.drawPath(sacre, fill)
        drawEiffelBody(c)
        fill.color = pal.shade(LAND, 0.3f); canvas.drawPath(land, fill)
        fill.color = pal.shade(WALL, 0.28f); canvas.drawPath(walls, fill)
        fill.color = pal.shade(ZINC, 0.28f); canvas.drawPath(roofs, fill)
        if (c.frost > 0f) {
            fill.color = withAlpha(c.frostColor, c.frost * 0.5f); canvas.drawPath(roofs, fill)
        }
        fill.color = pal.shade(CHIMNEY, 0.28f); canvas.drawPath(chimneys, fill)
        windows.draw(c, withAlpha(pal.shade(WINDOW_DARK, 0.28f), 0.35f))
        c.fog(0)
    }

    override fun drawBackMoving1(c: SceneContext) {
        gulls.draw(c, minDim)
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

    private companion object {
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
        val CHIMNEY = 0xFFB0705A.toInt()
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
