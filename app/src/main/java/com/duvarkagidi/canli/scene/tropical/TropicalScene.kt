package com.duvarkagidi.canli.scene.tropical

import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import com.duvarkagidi.canli.scene.Glow
import com.duvarkagidi.canli.scene.SceneContext
import com.duvarkagidi.canli.scene.Scenery
import com.duvarkagidi.canli.scene.SkyPalette.Companion.clamp01
import com.duvarkagidi.canli.scene.SkyPalette.Companion.lerpColor
import com.duvarkagidi.canli.scene.SkyPalette.Companion.multiply
import com.duvarkagidi.canli.scene.SkyPalette.Companion.smooth
import com.duvarkagidi.canli.scene.SkyPalette.Companion.withAlpha
import com.duvarkagidi.canli.scene.city.Gulls
import java.util.Random
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Tropik Ada: beyaz kumsal, turkuaz deniz, kumsalda saz çatılı bungalovlar, tek iskele,
 * palmiyeler arasında hamak, saz şemsiye altında iki şezlong.
 * Ara sıra: takla atan yunus, zıplayan balık, balık sürüsü, kaplumbağa, yengeç.
 * Çizimde nesne oluşturulmaz; deniz gradyanı yalnızca rengi değişince yenilenir.
 */
class TropicalScene : Scenery() {
    // splitBack yok: uzaktaki adacık birkaç şekil, tam ekran resim basmaktan ucuz

    // ── Deniz ve kumsal ───────────────────────────────────────────────────────
    private val seaPaint = Paint()
    private val seaColors = IntArray(3)
    private val seaStops = floatArrayOf(0f, 0.45f, 1f)
    private var seaKey0 = 0; private var seaKey1 = 0; private var seaKey2 = 0
    private val beach = Path()
    private val wetSand = Path()
    private val dunes = Path()
    private val wash = Path()       // kıyıya gelip çekilen su (her karede yeniden doldurulur)
    private val washEdge = Path()

    // ── Uzak adacık ───────────────────────────────────────────────────────────
    private val islet = Path()
    private val islet2 = Path()
    private var isletX = 0f

    // ── İskele ve kayık ───────────────────────────────────────────────────────
    private val pierDeck = Path()
    private val pierSide = Path()
    private val pierPlanks = Path()
    private val pierPosts = Path()
    private var pierTipX = 0f; private var pierTipY = 0f
    private var boatX = 0f; private var boatY = 0f
    private val boatHull = Path()
    private val boatRim = Path()

    // ── Palmiye (birim şekil, tepe y = -1) ────────────────────────────────────
    private val trunk = Path()
    private val trunkRings = Path()
    private val frondsDark = Path()
    private val frondsLight = Path()
    private val coconuts = Path()
    private val palmX = FloatArray(4)
    private val palmY = FloatArray(4)
    private val palmH = FloatArray(4)
    private val palmLean = FloatArray(4)
    private val hammock = Path()
    private val rope = Path()

    // ── Bungalov (birim genişlik 1, taban y = 0) ──────────────────────────────
    private var bungCount = 3
    private val bungX = FloatArray(3)
    private val bungY = FloatArray(3)
    private val bungW = FloatArray(3)
    private val bLegs = Path(); private val bFloor = Path(); private val bWall = Path()
    private val bWallShade = Path(); private val bDoor = Path(); private val bWindow = Path()
    private val bFrame = Path(); private val bPosts = Path(); private val bSteps = Path()
    private val bRoof = Path(); private val bRoofShade = Path(); private val bFringe = Path()
    private val bush = Path(); private val bushLight = Path()

    // ── Kumsal eşyaları (birim: minDim) ───────────────────────────────────────
    private var loungeY = 0f
    private val loungeX = FloatArray(2)
    private val lFrame = Path(); private val lCushion = Path(); private val lStripes = Path(); private val lPillow = Path()
    private var umbX = 0f; private var umbY = 0f
    private val uPole = Path(); private val uTop = Path(); private val uShade = Path(); private val uFringe = Path(); private val uLines = Path()
    private val table = Path(); private val coco = Path(); private val cocoTop = Path(); private val straw = Path(); private val flower = Path()
    private val starfish = Path(); private val shells = Path()

    private val lampGlow = Glow(LAMP)
    private val gulls = Gulls()

    // ── Canlılar ──────────────────────────────────────────────────────────────
    private val rnd = Random(20261228L)
    private var nextEventIn = 25f
    private var currentEvent = EVENT_NONE
    private var lastEvent = EVENT_NONE
    private var eventP = 0f
    private var evX = 0f; private var evY = 0f; private var evDir = 1f; private var evCount = 1
    private val dolphin = Path(); private val dolphinBelly = Path()
    private val fish = Path()
    private val turtleShell = Path(); private val turtleSkin = Path()
    private val crabBody = Path(); private val crabLegs = Path()
    private val sailHull = Path(); private val sail = Path()
    private var sailX = 0f; private var sailY = 0f

    /** Kıyı çizgisi (kıvrımlı). */
    private fun shoreY(x: Float): Float {
        val u = x / width
        return waterBottom - minDim * 0.040f + minDim * (0.020f * sin(u * 5.2f + 0.6f) + 0.009f * sin(u * 12.5f + 2f))
    }

    // ══ Kurulum ═══════════════════════════════════════════════════════════════

    override fun buildScene() {
        val md = minDim
        horizonY = height * (if (portrait) 0.47f else 0.42f)
        waterBottom = height * (if (portrait) 0.68f else 0.66f)
        skyTopY = height * (if (portrait) 0.13f else 0.12f)
        sunBaseY = horizonY - height * 0.01f
        mountainTopY = horizonY - height * 0.10f

        buildShore(md)
        buildIslet(md)
        buildPier(md)
        buildPalm()
        buildBungalow()
        buildFurniture()
        buildCreatures()

        // Palmiyeler: 0-1 önde (hamak), 2-3 bungalovların arkasında
        if (portrait) {
            palmX[0] = width * 0.05f; palmX[1] = width * 0.40f
            palmY[0] = height * 0.755f; palmY[1] = height * 0.735f
            palmH[0] = md * 0.66f; palmH[1] = md * 0.50f
            palmX[2] = width * 0.60f; palmX[3] = width * 0.97f
            palmY[2] = height * 0.715f; palmY[3] = height * 0.735f
            palmH[2] = 0f; palmH[3] = md * 0.52f
            bungCount = 2
            bungX[0] = width * 0.68f; bungY[0] = height * 0.728f; bungW[0] = md * 0.21f
            bungX[1] = width * 0.89f; bungY[1] = height * 0.765f; bungW[1] = md * 0.27f
            umbX = width * 0.40f; umbY = height * 0.850f
        } else {
            palmX[0] = width * 0.055f; palmX[1] = width * 0.245f
            palmY[0] = height * 0.780f; palmY[1] = height * 0.725f
            palmH[0] = md * 0.52f; palmH[1] = md * 0.40f
            palmX[2] = width * 0.735f; palmX[3] = width * 0.975f
            palmY[2] = height * 0.690f; palmY[3] = height * 0.735f
            palmH[2] = md * 0.29f; palmH[3] = md * 0.44f
            bungCount = 3
            bungX[0] = width * 0.675f; bungY[0] = height * 0.695f; bungW[0] = md * 0.135f
            bungX[1] = width * 0.790f; bungY[1] = height * 0.735f; bungW[1] = md * 0.180f
            bungX[2] = width * 0.915f; bungY[2] = height * 0.800f; bungW[2] = md * 0.235f
            umbX = width * 0.385f; umbY = height * 0.800f
        }
        palmLean[0] = 0.16f; palmLean[1] = -0.13f; palmLean[2] = -0.10f; palmLean[3] = -0.14f
        loungeY = umbY + md * 0.018f
        loungeX[0] = umbX - md * 0.165f; loungeX[1] = umbX + md * 0.165f

        sailX = width * 0.30f
        sailY = horizonY + (waterBottom - horizonY) * 0.07f
        gulls.build(this, Random(20261209L))
        currentEvent = EVENT_NONE
        nextEventIn = 20f + rnd.nextFloat() * 20f
        seaKey0 = 0
    }

    private fun buildShore(md: Float) {
        val n = 40
        beach.reset(); wetSand.reset()
        beach.moveTo(0f, shoreY(0f)); wetSand.moveTo(0f, shoreY(0f))
        for (i in 1..n) { val x = width * i / n; beach.lineTo(x, shoreY(x)); wetSand.lineTo(x, shoreY(x)) }
        beach.lineTo(width, height); beach.lineTo(0f, height); beach.close()
        for (i in n downTo 0) { val x = width * i / n; wetSand.lineTo(x, shoreY(x) + md * (0.034f + 0.006f * sin(x / width * 9f))) }
        wetSand.close()
        // Kumda yumuşak dalgalar
        dunes.reset()
        val r = Random(77L)
        val top = waterBottom + md * 0.05f
        for (i in 0 until 16) {
            val x = r.nextFloat() * width
            val y = top + (height - top) * r.nextFloat()
            val l = md * (0.05f + 0.09f * r.nextFloat())
            dunes.moveTo(x, y); dunes.quadTo(x + l * 0.5f, y - md * 0.008f, x + l, y)
        }
    }

    private fun buildIslet(md: Float) {
        isletX = width * (if (portrait) 0.20f else 0.47f)
        val w = md * 0.13f; val h = md * 0.012f
        islet.reset()
        islet.moveTo(isletX - w, horizonY)
        islet.quadTo(isletX, horizonY - h * 2.4f, isletX + w, horizonY); islet.close()
        islet2.reset()
        for (k in 0..4) islet2.addOval(isletX - w * 0.62f + k * w * 0.24f, horizonY - h * (2.6f - 0.35f * (k % 2)),
            isletX - w * 0.20f + k * w * 0.24f, horizonY - h * 0.4f, Path.Direction.CW)
    }

    private fun buildPier(md: Float) {
        // Kumsaldan denize, uzaklaştıkça daralan iskele
        val x0 = width * (if (portrait) 0.50f else 0.545f)
        val y0 = shoreY(x0) + md * 0.022f
        val x1 = x0 + md * (if (portrait) 0.13f else 0.17f)
        val y1 = horizonY + (waterBottom - horizonY) * 0.30f
        val w0 = md * 0.052f; val w1 = md * 0.024f
        val th0 = md * 0.013f; val th1 = md * 0.007f
        pierDeck.reset()
        pierDeck.moveTo(x0 - w0, y0); pierDeck.lineTo(x1 - w1, y1); pierDeck.lineTo(x1 + w1, y1); pierDeck.lineTo(x0 + w0, y0); pierDeck.close()
        pierSide.reset()
        pierSide.moveTo(x0 - w0, y0); pierSide.lineTo(x1 - w1, y1); pierSide.lineTo(x1 - w1, y1 + th1); pierSide.lineTo(x0 - w0, y0 + th0); pierSide.close()
        pierPlanks.reset(); pierPosts.reset()
        for (i in 1..13) {
            val k = 1f - (1f - i / 14f) * (1f - i / 14f)
            val cx = x0 + (x1 - x0) * k; val y = y0 + (y1 - y0) * k; val hw = w0 + (w1 - w0) * k
            pierPlanks.moveTo(cx - hw, y); pierPlanks.lineTo(cx + hw, y)
        }
        for (i in 0..3) {
            val k = 0.32f + i * 0.226f
            val cx = x0 + (x1 - x0) * k; val y = y0 + (y1 - y0) * k; val hw = w0 + (w1 - w0) * k
            val pw = md * (0.0062f - 0.0032f * k); val up = md * (0.034f - 0.016f * k); val dn = md * (0.036f - 0.014f * k)
            pierPosts.addRect(cx - hw - pw, y - up, cx - hw + pw, y + dn, Path.Direction.CW)
            pierPosts.addRect(cx + hw - pw, y - up, cx + hw + pw, y + dn * 0.7f, Path.Direction.CW)
        }
        pierTipX = x1 + w1; pierTipY = y1
        pierPosts.addRect(pierTipX - md * 0.003f, y1 - md * 0.062f, pierTipX + md * 0.003f, y1, Path.Direction.CW)
        boatX = x1 + md * (if (portrait) 0.12f else 0.135f); boatY = y1 + (waterBottom - horizonY) * 0.17f
        // Kayık: birim genişlik 1
        boatHull.reset()
        boatHull.moveTo(-0.5f, -0.10f); boatHull.quadTo(0f, 0.02f, 0.56f, -0.16f)
        boatHull.quadTo(0.42f, 0.13f, 0.26f, 0.15f); boatHull.lineTo(-0.32f, 0.15f); boatHull.quadTo(-0.46f, 0.12f, -0.5f, -0.10f); boatHull.close()
        boatRim.reset()
        boatRim.moveTo(-0.5f, -0.10f); boatRim.quadTo(0f, 0.02f, 0.56f, -0.16f)
        boatRim.moveTo(-0.12f, -0.03f); boatRim.lineTo(-0.10f, 0.03f)
    }

    private fun buildPalm() {
        trunk.reset()
        trunk.moveTo(-0.045f, 0.01f)
        trunk.cubicTo(-0.030f, -0.20f, -0.036f, -0.62f, -0.014f, -1f)
        trunk.lineTo(0.018f, -1f)
        trunk.cubicTo(0.010f, -0.62f, 0.022f, -0.20f, 0.045f, 0.01f)
        trunk.close()
        trunkRings.reset()
        for (i in 1..13) {
            val y = -0.07f * i
            trunkRings.moveTo(-0.031f + 0.009f * i / 13f, y); trunkRings.quadTo(-0.006f, y + 0.014f, 0.019f - 0.006f * i / 13f, y)
        }
        frondsDark.reset(); frondsLight.reset()
        val dark = floatArrayOf(-0.40f, -0.70f, 0.41f, -0.68f, -0.55f, -0.92f, 0.56f, -0.90f, 0.05f, -1.32f)
        val light = floatArrayOf(-0.50f, -1.12f, 0.50f, -1.10f, -0.32f, -1.28f, 0.33f, -1.27f, -0.24f, -0.68f, 0.22f, -0.66f)
        for (i in 0 until dark.size / 2) addFrond(frondsDark, dark[i * 2], dark[i * 2 + 1])
        for (i in 0 until light.size / 2) addFrond(frondsLight, light[i * 2], light[i * 2 + 1])
        coconuts.reset()
        coconuts.addCircle(-0.030f, -0.965f, 0.025f, Path.Direction.CW)
        coconuts.addCircle(0.030f, -0.960f, 0.025f, Path.Direction.CW)
        coconuts.addCircle(0.002f, -0.940f, 0.025f, Path.Direction.CW)
    }

    /** Tepeden çıkıp kavisle sarkan, yaprakçıklı palmiye dalı. */
    private fun addFrond(p: Path, tx: Float, ty: Float) {
        val sx = 0f; val sy = -1f
        val cx = tx * 0.48f; val cy = minOf(-1f, ty) - 0.17f
        val n = 13
        // Bütün yaprakçıklar tek dış çizgide: her karede çizilen kenar sayısı yarıdan aza iner
        val qx = FloatArray(n + 1); val qy = FloatArray(n + 1); val nx = FloatArray(n + 1); val ny = FloatArray(n + 1)
        qx[0] = sx; qy[0] = sy
        for (i in 1..n) {
            val t = i / n.toFloat(); val a = (1 - t) * (1 - t); val b = 2 * t * (1 - t); val d = t * t
            qx[i] = a * sx + b * cx + d * tx; qy[i] = a * sy + b * cy + d * ty
            var dx = qx[i] - qx[i - 1]; var dy = qy[i] - qy[i - 1]
            val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1e-5f); dx /= len; dy /= len
            nx[i] = dx; ny[i] = dy
        }
        nx[0] = nx[1]; ny[0] = ny[1]
        val spine = 0.0045f
        fun side(i: Int, s: Int) = p.lineTo(qx[i] - ny[i] * s * spine, qy[i] + nx[i] * s * spine)
        // Uca doğru ve yerçekimiyle aşağı bakan yaprakçık ucu
        fun tip(i: Int, s: Int) {
            val l = 0.135f * sin(PI.toFloat() * (0.16f + 0.78f * i / n)) + 0.012f
            p.lineTo(qx[i] + nx[i] * l * 0.75f - ny[i] * s * l * 0.62f, qy[i] + ny[i] * l * 0.75f + nx[i] * s * l * 0.62f + l * 0.30f)
        }
        p.moveTo(sx, sy)
        for (i in 1..n) { side(i - 1, -1); tip(i, -1); side(i, -1) }
        for (i in n downTo 1) { side(i, 1); tip(i, 1); side(i - 1, 1) }
        p.close()
    }

    private fun buildBungalow() {
        val cw = Path.Direction.CW
        bLegs.reset(); bFloor.reset(); bWall.reset(); bWallShade.reset(); bDoor.reset(); bWindow.reset()
        bFrame.reset(); bPosts.reset(); bSteps.reset(); bRoof.reset(); bRoofShade.reset(); bFringe.reset()
        for (x in floatArrayOf(-0.46f, -0.18f, 0.14f, 0.43f)) bLegs.addRect(x, -0.12f, x + 0.035f, 0.01f, cw)
        bFloor.addRect(-0.54f, -0.150f, 0.54f, -0.105f, cw)
        bWall.addRect(-0.41f, -0.64f, 0.41f, -0.15f, cw)
        bWallShade.addRect(-0.41f, -0.64f, 0.41f, -0.53f, cw)
        bDoor.addRect(-0.30f, -0.50f, -0.08f, -0.15f, cw)
        bWindow.addRect(0.07f, -0.47f, 0.31f, -0.28f, cw)
        bFrame.addRect(0.045f, -0.495f, 0.335f, -0.47f, cw); bFrame.addRect(0.045f, -0.28f, 0.335f, -0.255f, cw)
        bFrame.addRect(0.045f, -0.495f, 0.07f, -0.255f, cw); bFrame.addRect(0.31f, -0.495f, 0.335f, -0.255f, cw)
        bFrame.addRect(0.18f, -0.47f, 0.198f, -0.28f, cw)
        for (x in floatArrayOf(-0.52f, 0.49f)) bPosts.addRect(x, -0.64f, x + 0.03f, -0.15f, cw)
        // Veranda korkuluğu (kapının önü açık)
        bPosts.addRect(-0.02f, -0.275f, 0.52f, -0.253f, cw)
        for (i in 0..6) bPosts.addRect(0.03f + i * 0.075f, -0.265f, 0.043f + i * 0.075f, -0.15f, cw)
        for (i in 0..2) bSteps.addRect(-0.33f - i * 0.015f, -0.105f + i * 0.038f, -0.05f + i * 0.015f, -0.080f + i * 0.038f, cw)
        // Kalın saz çatı: duvarın üstüne biner, arada boşluk kalmaz
        bRoof.moveTo(-0.68f, -0.57f); bRoof.quadTo(-0.34f, -0.76f, -0.13f, -1.08f)
        bRoof.quadTo(0f, -1.14f, 0.13f, -1.08f); bRoof.quadTo(0.34f, -0.76f, 0.68f, -0.57f)
        bRoof.quadTo(0f, -0.52f, -0.68f, -0.57f); bRoof.close()
        bRoofShade.moveTo(0.13f, -1.08f); bRoofShade.quadTo(0.34f, -0.76f, 0.68f, -0.57f)
        bRoofShade.quadTo(0.42f, -0.545f, 0.20f, -0.54f); bRoofShade.quadTo(0.17f, -0.82f, 0.02f, -1.10f); bRoofShade.close()
        for (i in 0..26) {
            val u = i / 26f; val x = -0.66f + u * 1.32f
            val yb = -0.565f + 0.028f * (1f - (2f * u - 1f) * (2f * u - 1f))
            bFringe.moveTo(x, yb - 0.02f); bFringe.lineTo(x + (u - 0.5f) * 0.03f, yb + 0.034f)
        }
        for (k in 1..3) {
            val y = -0.60f - k * 0.115f; val hw = 0.56f - k * 0.125f
            bFringe.moveTo(-hw, y); bFringe.quadTo(0f, y + 0.05f, hw, y)
        }
        bush.reset(); bushLight.reset()
        val r = Random(5L)
        for (i in 0 until 9) {
            val x = -0.8f + i * 0.2f; val h = 0.18f + r.nextFloat() * 0.16f
            bush.addOval(x - 0.17f, -h, x + 0.17f, h * 0.35f, cw)
            if (i % 2 == 0) bushLight.addOval(x - 0.11f, -h * 0.92f, x + 0.08f, -h * 0.25f, cw)
        }
    }

    private fun buildFurniture() {
        val cw = Path.Direction.CW
        // Şezlong (uzunluk ~0.23 minDim, sırtlık solda, taban y = 0)
        lFrame.reset(); lCushion.reset(); lStripes.reset(); lPillow.reset()
        lFrame.addRect(-0.050f, -0.047f, 0.120f, -0.036f, cw)
        for (x in floatArrayOf(-0.040f, 0.098f)) lFrame.addRect(x, -0.040f, x + 0.010f, 0.002f, cw)
        lFrame.moveTo(-0.050f, -0.036f); lFrame.lineTo(-0.112f, -0.100f); lFrame.lineTo(-0.104f, -0.108f); lFrame.lineTo(-0.036f, -0.040f); lFrame.close()
        lFrame.moveTo(-0.088f, -0.080f); lFrame.lineTo(-0.082f, -0.084f); lFrame.lineTo(-0.070f, 0.002f); lFrame.lineTo(-0.079f, 0.002f); lFrame.close()
        // Minder: oturma + sırt
        lCushion.moveTo(-0.046f, -0.047f); lCushion.lineTo(0.121f, -0.047f); lCushion.quadTo(0.128f, -0.058f, 0.119f, -0.067f)
        lCushion.lineTo(-0.038f, -0.067f); lCushion.lineTo(-0.098f, -0.130f); lCushion.quadTo(-0.110f, -0.128f, -0.111f, -0.113f); lCushion.close()
        for (i in 0..3) { val x = -0.018f + i * 0.036f; lStripes.addRect(x, -0.067f, x + 0.018f, -0.047f, cw) }
        for (i in 0..1) {
            val a = 0.16f + i * 0.34f; val b = a + 0.17f
            fun bx(t: Float) = -0.046f - 0.065f * t
            fun by(t: Float) = -0.047f - 0.066f * t
            fun tx(t: Float) = -0.038f - 0.060f * t
            fun ty(t: Float) = -0.067f - 0.063f * t
            lStripes.moveTo(bx(a), by(a)); lStripes.lineTo(bx(b), by(b)); lStripes.lineTo(tx(b), ty(b)); lStripes.lineTo(tx(a), ty(a)); lStripes.close()
        }
        lPillow.moveTo(-0.109f, -0.128f); lPillow.quadTo(-0.098f, -0.146f, -0.084f, -0.136f)
        lPillow.lineTo(-0.066f, -0.112f); lPillow.quadTo(-0.068f, -0.100f, -0.080f, -0.104f); lPillow.close()

        // Saz şemsiye (taban y = 0)
        uPole.reset(); uTop.reset(); uShade.reset(); uFringe.reset(); uLines.reset()
        uPole.addRect(-0.006f, -0.335f, 0.006f, 0.004f, cw)
        uTop.moveTo(-0.215f, -0.262f); uTop.cubicTo(-0.165f, -0.335f, -0.070f, -0.372f, 0f, -0.398f)
        uTop.cubicTo(0.070f, -0.372f, 0.165f, -0.335f, 0.215f, -0.262f); uTop.quadTo(0f, -0.292f, -0.215f, -0.262f); uTop.close()
        uShade.moveTo(0f, -0.398f); uShade.cubicTo(0.070f, -0.372f, 0.165f, -0.335f, 0.215f, -0.262f); uShade.quadTo(0.150f, -0.272f, 0.085f, -0.275f); uShade.quadTo(0.060f, -0.345f, 0f, -0.398f); uShade.close()
        for (i in 0..30) {
            val u = i / 30f * 2f - 1f; val x = u * 0.213f; val y = -0.277f + 0.015f * u * u
            uFringe.moveTo(x, y - 0.006f); uFringe.lineTo(x + u * 0.006f, y + 0.017f + 0.004f * (i % 2))
        }
        for (i in -3..3) { val u = i / 3.6f; uLines.moveTo(0f, -0.394f); uLines.quadTo(u * 0.13f, -0.352f, u * 0.205f, -0.278f + 0.012f * u * u) }

        // Küçük masa ve pipetli hindistan cevizi
        table.reset(); coco.reset(); cocoTop.reset(); straw.reset(); flower.reset()
        table.addOval(-0.040f, -0.062f, 0.040f, -0.048f, cw)
        for (x in floatArrayOf(-0.026f, 0.020f)) table.addRect(x, -0.055f, x + 0.006f, 0.004f, cw)
        coco.addOval(-0.021f, -0.094f, 0.021f, -0.054f, cw)
        cocoTop.addOval(-0.015f, -0.095f, 0.015f, -0.085f, cw)
        straw.moveTo(0.003f, -0.089f); straw.lineTo(0.013f, -0.123f); straw.lineTo(0.024f, -0.127f)
        for (k in 0..4) { val a = k * 1.2566f; flower.addCircle(-0.012f + cos(a) * 0.0058f, -0.096f + sin(a) * 0.0058f, 0.0050f, cw) }

        // Deniz yıldızı ve kabuklar (birim 1)
        starfish.reset(); shells.reset()
        for (k in 0..9) {
            val a = (k * 36f - 90f) * (PI / 180.0).toFloat(); val r = if (k % 2 == 0) 1f else 0.42f
            if (k == 0) starfish.moveTo(cos(a) * r, sin(a) * r) else starfish.lineTo(cos(a) * r, sin(a) * r)
        }
        starfish.close()
        shells.moveTo(-0.8f, 0.35f); shells.quadTo(-0.8f, -0.7f, 0f, -0.75f); shells.quadTo(0.8f, -0.7f, 0.8f, 0.35f); shells.quadTo(0f, 0.75f, -0.8f, 0.35f); shells.close()
    }

    private fun buildCreatures() {
        val cw = Path.Direction.CW
        // Yunus: burun +x yönünde, uzunluk ~1
        dolphin.reset(); dolphinBelly.reset()
        dolphin.moveTo(0.56f, 0.030f)
        dolphin.quadTo(0.47f, -0.005f, 0.41f, -0.030f); dolphin.cubicTo(0.33f, -0.135f, 0.10f, -0.150f, -0.02f, -0.130f)
        dolphin.quadTo(-0.08f, -0.235f, -0.19f, -0.250f); dolphin.quadTo(-0.14f, -0.170f, -0.15f, -0.105f)
        dolphin.cubicTo(-0.28f, -0.070f, -0.38f, -0.030f, -0.44f, -0.010f)
        dolphin.quadTo(-0.52f, -0.100f, -0.62f, -0.105f); dolphin.quadTo(-0.55f, -0.020f, -0.545f, 0.015f)
        dolphin.quadTo(-0.57f, 0.070f, -0.63f, 0.110f); dolphin.quadTo(-0.50f, 0.100f, -0.43f, 0.030f)
        dolphin.cubicTo(-0.28f, 0.070f, -0.08f, 0.125f, 0.10f, 0.115f)
        dolphin.quadTo(0.06f, 0.200f, -0.02f, 0.225f); dolphin.quadTo(0.14f, 0.215f, 0.20f, 0.105f)
        dolphin.quadTo(0.38f, 0.085f, 0.56f, 0.045f); dolphin.close()
        dolphinBelly.moveTo(0.50f, 0.045f); dolphinBelly.cubicTo(0.30f, 0.040f, 0.05f, 0.060f, -0.30f, 0.050f)
        dolphinBelly.cubicTo(-0.10f, 0.115f, 0.10f, 0.115f, 0.20f, 0.100f); dolphinBelly.quadTo(0.38f, 0.080f, 0.50f, 0.045f); dolphinBelly.close()

        fish.reset()
        fish.moveTo(0.5f, 0f); fish.quadTo(0.15f, -0.30f, -0.25f, -0.05f); fish.lineTo(-0.52f, -0.24f); fish.lineTo(-0.44f, 0f)
        fish.lineTo(-0.52f, 0.24f); fish.lineTo(-0.25f, 0.05f); fish.quadTo(0.15f, 0.30f, 0.5f, 0f); fish.close()

        turtleShell.reset(); turtleSkin.reset()
        turtleShell.addOval(-0.36f, -0.24f, 0.32f, 0.24f, cw)
        turtleSkin.addOval(0.27f, -0.10f, 0.52f, 0.10f, cw)
        turtleSkin.moveTo(0.20f, -0.14f); turtleSkin.quadTo(0.24f, -0.42f, 0.00f, -0.50f); turtleSkin.quadTo(0.04f, -0.30f, 0.04f, -0.18f); turtleSkin.close()
        turtleSkin.moveTo(0.20f, 0.14f); turtleSkin.quadTo(0.24f, 0.42f, 0.00f, 0.50f); turtleSkin.quadTo(0.04f, 0.30f, 0.04f, 0.18f); turtleSkin.close()
        turtleSkin.addOval(-0.46f, -0.28f, -0.24f, -0.12f, cw); turtleSkin.addOval(-0.46f, 0.12f, -0.24f, 0.28f, cw)

        crabBody.reset(); crabLegs.reset()
        crabBody.addOval(-0.36f, -0.42f, 0.36f, 0.02f, cw)
        for (s in intArrayOf(-1, 1)) {
            crabBody.addOval(s * 0.60f - 0.13f, -0.72f, s * 0.60f + 0.13f, -0.46f, cw)
            crabBody.addCircle(s * 0.12f, -0.50f, 0.06f, cw)
            crabLegs.moveTo(s * 0.30f, -0.28f); crabLegs.lineTo(s * 0.56f, -0.52f)
            for (l in 0..2) { crabLegs.moveTo(s * (0.22f + l * 0.04f), -0.08f); crabLegs.lineTo(s * (0.44f + l * 0.08f), -0.10f + l * 0.05f); crabLegs.lineTo(s * (0.50f + l * 0.08f), 0.16f) }
        }
        sailHull.reset(); sail.reset()
        sailHull.moveTo(-0.5f, 0f); sailHull.lineTo(0.56f, -0.03f); sailHull.quadTo(0.42f, 0.17f, 0.24f, 0.17f); sailHull.lineTo(-0.36f, 0.17f); sailHull.close()
        sail.moveTo(0.02f, -1.25f); sail.quadTo(-0.30f, -0.55f, -0.44f, -0.10f); sail.lineTo(0.02f, -0.10f); sail.close()
        sail.moveTo(0.07f, -1.05f); sail.quadTo(0.34f, -0.55f, 0.48f, -0.12f); sail.lineTo(0.07f, -0.12f); sail.close()
    }

    // ══ Güncelleme ════════════════════════════════════════════════════════════

    override fun update(c: SceneContext) {
        gulls.update(c, minDim)
        sailX += minDim * 0.006f * c.dt
        if (sailX > width * 1.5f) sailX = -width * 0.2f
        updateSea(c)
        if (currentEvent == EVENT_NONE) {
            nextEventIn -= c.dt
            if (nextEventIn <= 0f) startEvent(c)
        } else {
            eventP += c.dt / EVENT_DUR[currentEvent]
            if (eventP >= 1f) {
                lastEvent = currentEvent; currentEvent = EVENT_NONE; eventP = 0f
                nextEventIn = 20f + rnd.nextFloat() * 40f
            }
        }
    }

    private fun startEvent(c: SceneContext) {
        val storm = c.blend.storm > 0.4f
        if (storm && lastEvent == EVENT_TURTLE) { nextEventIn = 20f; return }
        var e: Int
        do { e = 1 + rnd.nextInt(5) } while (e == lastEvent || (storm && e != EVENT_TURTLE))
        currentEvent = e; eventP = 0f
        evDir = if (rnd.nextBoolean()) 1f else -1f
        val sea = waterBottom - horizonY
        when (e) {
            EVENT_DOLPHIN -> { evX = width * (if (portrait) 0.56f else 0.555f + rnd.nextFloat() * 0.03f); evY = horizonY + sea * (if (portrait) 0.24f else 0.23f); evCount = if (rnd.nextFloat() < 0.45f) 2 else 1 }
            EVENT_FISH_JUMP -> { evX = width * (if (portrait) 0.52f else 0.52f + rnd.nextFloat() * 0.04f); evY = horizonY + sea * (if (portrait) 0.30f else 0.42f) }
            EVENT_FISH_SCHOOL -> evY = horizonY + sea * 0.66f
            EVENT_TURTLE -> evY = horizonY + sea * 0.56f
            EVENT_CRAB -> { evX = width * (if (portrait) 0.80f else 0.72f); evY = height * (if (portrait) 0.86f else 0.86f) }
        }
    }

    /** Güneş alçakken 1: deniz ve kum gökyüzünün sıcak rengini alır. */
    private fun warm(c: SceneContext) = clamp01((11f - c.sunAlt) / 9f) * clamp01((c.sunAlt + 9f) / 6f) * (1f - c.blend.overcast * 0.7f)
    private fun night(c: SceneContext) = 1f - c.pal.daylight

    /** Gölgeleme; gece tamamen kararmasın diye ay ışığı tabanı eklenir. */
    private fun col(c: SceneContext, base: Int, haze: Float = 0f): Int =
        lerpColor(c.pal.shade(base, haze), multiply(base, NIGHT_LIFT), night(c) * 0.60f)

    private fun updateSea(c: SceneContext) {
        val w = warm(c)
        val a = lerpColor(lerpColor(col(c, SEA_DEEP), c.pal.skyHorizon, 0.12f), c.pal.skyHorizon, w * 0.72f)
        val b = lerpColor(col(c, SEA_MID), lerpColor(c.pal.skyMid, c.pal.skyHorizon, 0.45f), w * 0.86f)
        val d = lerpColor(col(c, SEA_SHALLOW), lerpColor(c.pal.skyMid, FOAM, 0.16f), w * 0.82f)
        val k0 = a and 0xFFFCFCFC.toInt(); val k1 = b and 0xFFFCFCFC.toInt(); val k2 = d and 0xFFFCFCFC.toInt()
        if (k0 == seaKey0 && k1 == seaKey1 && k2 == seaKey2) return
        seaKey0 = k0; seaKey1 = k1; seaKey2 = k2
        seaColors[0] = a; seaColors[1] = b; seaColors[2] = d
        seaPaint.shader = LinearGradient(0f, horizonY, 0f, waterBottom - minDim * 0.02f, seaColors, seaStops, Shader.TileMode.CLAMP)
    }

    // ══ Çizim ═════════════════════════════════════════════════════════════════

    private fun f(c: SceneContext, p: Path, color: Int) { c.fill.color = color; c.canvas.drawPath(p, c.fill) }
    private fun s(c: SceneContext, p: Path, color: Int, w: Float) { c.stroke.color = color; c.stroke.strokeWidth = w; c.canvas.drawPath(p, c.stroke) }
    private fun shadow(c: SceneContext, x: Float, y: Float, rx: Float, ry: Float, a: Float = 1f) {
        val k = a * (0.16f + 0.10f * c.pal.daylight) * (1f - 0.4f * c.blend.overcast)
        c.fill.color = withAlpha(SHADOW, k * 0.5f); c.canvas.drawOval(x - rx, y - ry, x + rx, y + ry, c.fill)
        c.fill.color = withAlpha(SHADOW, k * 0.6f); c.canvas.drawOval(x - rx * 0.8f, y - ry * 0.7f, x + rx * 0.8f, y + ry * 0.7f, c.fill)
    }

    override fun drawBackStatic1(c: SceneContext) {
        f(c, islet, col(c, SAND, 0.30f))
        f(c, islet2, col(c, LEAF_DARK, 0.38f))
        c.fog(0)
    }

    override fun drawBackMoving1(c: SceneContext) { gulls.draw(c, minDim) }

    override fun drawReflection(c: SceneContext) {
        val canvas = c.canvas
        // Deniz (ufukta koyu, kıyıda turkuaz); ortak su yüzeyinin üstünü örter
        canvas.drawRect(-minDim * 0.1f, horizonY, width + minDim * 0.1f, waterBottom, seaPaint)
        // Uzak adacığın ve iskele fenerinin yansıması
        canvas.save(); canvas.scale(1f, -1f, 0f, horizonY)
        f(c, islet2, withAlpha(col(c, LEAF_DARK, 0.38f), 0.30f)); canvas.restore()
        if (c.nightLit > 0.05f) {
            for (k in 0..4) {
                val y = pierTipY + (waterBottom - horizonY) * (0.10f + 0.10f * k); val hw = minDim * (0.010f + 0.004f * k)
                c.fill.color = withAlpha(LAMP, c.nightLit * (0.42f - 0.07f * k))
                canvas.drawOval(pierTipX - hw, y - minDim * 0.0035f, pierTipX + hw, y + minDim * 0.0035f, c.fill)
            }
        }
    }

    override fun drawOnWater(c: SceneContext) {
        val canvas = c.canvas; val md = minDim
        // Yelkenli
        if (sailX > -md * 0.1f && sailX < width + md * 0.1f) {
            canvas.save(); canvas.translate(sailX, sailY + sin(c.t * 0.9f) * md * 0.001f); canvas.scale(md * 0.055f, md * 0.055f)
            f(c, sail, col(c, SAIL, 0.12f)); f(c, sailHull, col(c, WOOD_DARK, 0.12f)); canvas.restore()
        }
        drawSwells(c)
        drawWaterEvents(c)
        // Kayık
        canvas.save(); canvas.translate(boatX, boatY + sin(c.t * 1.1f) * md * 0.0025f); canvas.rotate(sin(c.t * 0.8f) * 1.6f)
        canvas.scale(md * 0.105f, md * 0.105f)
        c.fill.color = withAlpha(SHADOW, 0.18f); canvas.drawOval(-0.46f, 0.08f, 0.44f, 0.24f, c.fill)
        f(c, boatHull, col(c, BOAT)); s(c, boatRim, col(c, CUSHION), 0.045f); canvas.restore()
        // İskele
        c.fill.color = withAlpha(SHADOW, 0.16f)
        canvas.save(); canvas.translate(-md * 0.012f, md * 0.024f); canvas.drawPath(pierDeck, c.fill); canvas.restore()
        f(c, pierPosts, col(c, WOOD_DARK)); f(c, pierSide, col(c, WOOD_DARK)); f(c, pierDeck, col(c, WOOD))
        s(c, pierPlanks, withAlpha(col(c, WOOD_DARK), 0.55f), (md * 0.0016f).coerceAtLeast(1f))
        val ly = pierTipY - md * 0.066f
        c.fill.color = lerpColor(col(c, CUSHION), LAMP, c.nightLit); canvas.drawCircle(pierTipX, ly, md * 0.0075f, c.fill)
        lampGlow.draw(c, pierTipX, ly, md * 0.11f, c.nightLit)
    }

    /** Suyun üstünde ağır ağır kıyıya gelen açık renkli dalga çizgileri. */
    private fun drawSwells(c: SceneContext) {
        val sea = waterBottom - minDim * 0.05f - horizonY
        val lw = (minDim * 0.0022f).coerceAtLeast(1f)
        for (k in 0 until 9) {
            val p = ((k / 9f + c.t * 0.010f) % 1f); val q = p * p * 0.86f + 0.08f
            val y = horizonY + sea * q
            val len = width * (0.05f + 0.09f * q)
            val x = ((k * 0.377f + 0.06f) % 1f) * width - len * 0.5f + sin(c.t * 0.3f + k) * minDim * 0.01f
            c.fill.color = withAlpha(FOAM, 0.30f * sin(p * PI.toFloat()) * (0.35f + 0.65f * c.pal.daylight))
            c.canvas.drawOval(x, y - lw, x + len, y + lw, c.fill)
        }
    }

    private fun splash(c: SceneContext, x: Float, y: Float, p: Float, size: Float) {
        if (p <= 0f || p >= 1f) return
        c.fill.color = withAlpha(col(c, FOAM), (1f - p) * 0.9f)
        for (i in -4..4) {
            val h = size * (1f - i * i / 26f)
            val px = x + i * size * 0.17f * (0.5f + p); val py = y - h * 4f * p * (1f - p) * 0.9f
            c.canvas.drawCircle(px, py, size * 0.075f * (1f - 0.5f * p), c.fill)
        }
        c.stroke.color = withAlpha(col(c, FOAM), (1f - p) * 0.7f); c.stroke.strokeWidth = size * 0.05f
        c.canvas.drawOval(x - size * (0.3f + p), y - size * 0.11f * (0.4f + p), x + size * (0.3f + p), y + size * 0.11f * (0.4f + p), c.stroke)
    }

    private fun drawWaterEvents(c: SceneContext) {
        val canvas = c.canvas; val md = minDim
        when (currentEvent) {
            EVENT_DOLPHIN -> for (i in 0 until evCount) {
                // Sudan çık, havada tam takla at, burun önde dal
                val p = (eventP * EVENT_DUR[EVENT_DOLPHIN] - 0.3f - i * 1.0f) / 2.1f
                val size = md * (if (i == 0) 0.115f else 0.098f)
                val ox = evX - evDir * i * md * 0.09f; val oy = evY + i * md * 0.018f
                val reach = md * 0.30f; val high = md * 0.20f
                if (p > 0f && p < 1f) {
                    val x = ox + evDir * reach * (p - 0.5f); val y = oy + size * 0.35f - (high + size * 0.35f) * 4f * p * (1f - p)
                    val slope = atan2(-(high * 4f) * (1f - 2f * p), reach) * 180f / PI.toFloat()
                    canvas.save(); canvas.clipRect(0f, 0f, width, oy)
                    canvas.translate(x, y); canvas.scale(evDir * size, size)
                    canvas.rotate(slope - 360f * smooth((p - 0.15f) / 0.7f))
                    f(c, dolphin, col(c, DOLPHIN)); f(c, dolphinBelly, col(c, DOLPHIN_BELLY))
                    c.fill.color = SHADOW; canvas.drawCircle(0.36f, -0.022f, 0.014f, c.fill)
                    canvas.restore()
                }
                splash(c, ox - evDir * reach * 0.45f, oy, (p - 0.02f) / 0.42f, size * 0.75f)
                splash(c, ox + evDir * reach * 0.45f, oy, (p - 0.90f) / 0.42f, size)
            }
            EVENT_FISH_JUMP -> for (i in 0..2) {
                val p = (eventP * EVENT_DUR[EVENT_FISH_JUMP] - i * 0.45f) / 1.1f
                val ox = evX + evDir * i * md * 0.055f; val reach = md * 0.075f; val high = md * (0.065f - 0.010f * i); val size = md * 0.030f
                if (p > 0f && p < 1f) {
                    val slope = atan2(-(high * 4f) * (1f - 2f * p), reach) * 180f / PI.toFloat()
                    canvas.save(); canvas.clipRect(0f, 0f, width, evY)
                    canvas.translate(ox + evDir * reach * (p - 0.5f), evY + size * 0.2f - (high + size * 0.2f) * 4f * p * (1f - p))
                    canvas.scale(evDir * size, size); canvas.rotate(slope); f(c, fish, col(c, FISH[i])); canvas.restore()
                }
                splash(c, ox + evDir * reach * 0.5f, evY, (p - 0.92f) / 0.5f, size * 0.7f)
            }
            EVENT_FISH_SCHOOL -> {
                val vis = 0.62f * clamp01(minOf(eventP, 1f - eventP) / 0.08f)
                val lead = if (evDir > 0) -0.12f + 1.24f * eventP else 1.12f - 1.24f * eventP
                for (i in 0 until 12) {
                    val x = width * lead - evDir * md * (0.030f * (i / 3) + 0.010f * (i % 3))
                    val y = evY + md * (0.014f * (i % 3 - 1)) + sin(c.t * 2f + i) * md * 0.003f
                    canvas.save(); canvas.translate(x, y); canvas.scale(evDir * md * 0.021f, md * 0.021f)
                    canvas.rotate(sin(c.t * 5f + i) * 6f); f(c, fish, withAlpha(col(c, FISH[i % 3]), vis)); canvas.restore()
                }
            }
            EVENT_TURTLE -> {
                val x = width * (if (evDir > 0) -0.08f + 0.68f * eventP else 0.60f - 0.68f * eventP)
                val vis = 0.72f * clamp01(minOf(eventP, 1f - eventP) / 0.08f)
                canvas.save(); canvas.translate(x, evY + sin(c.t * 0.9f) * md * 0.004f); canvas.scale(evDir * md * 0.075f, md * 0.052f)
                canvas.rotate(sin(c.t * 1.3f) * 4f)
                f(c, turtleSkin, withAlpha(col(c, TURTLE_SKIN), vis)); f(c, turtleShell, withAlpha(col(c, TURTLE), vis)); canvas.restore()
            }
        }
    }

    override fun drawFront(c: SceneContext) {
        val md = minDim
        val sand = lerpColor(col(c, SAND), c.pal.skyHorizon, warm(c) * 0.22f)
        f(c, beach, sand)
        f(c, wetSand, withAlpha(col(c, SAND_WET), 0.55f))
        s(c, dunes, withAlpha(col(c, SAND_WET), 0.40f), md * 0.0026f)
        drawWash(c)
        drawPalm(c, 2); drawPalm(c, 3)
        c.fog(2)
        val fc = c.frontCache
        if (fc != null && !portrait && c.blend.fog < 0.01f) {
            val key = "${c.cacheKey}:${(c.blend.overcast * 50).toInt()}:${(c.pal.daylight * 100).toInt()}"
            fc.draw(c, width.toInt(), height.toInt(), key) {
                drawPierFoot(c)
                for (i in 0 until bungCount) drawBungalow(c, bungX[i], bungY[i], bungW[i])
                drawLoungeArea(c)
                drawSmallThings(c)
            }
            drawPalm(c, 1); drawPalm(c, 0); drawHammock(c)
            if (currentEvent == EVENT_CRAB) drawCrab(c)
        } else {
            drawPierFoot(c)
            for (i in 0 until bungCount) drawBungalow(c, bungX[i], bungY[i], bungW[i])
            drawPalm(c, 1); drawPalm(c, 0); drawHammock(c)
            drawLoungeArea(c)
            drawSmallThings(c)
            if (currentEvent == EVENT_CRAB) drawCrab(c)
        }
    }

    /** İskelenin kumdaki ucu suyun üstünde değil kumun üstünde görünsün. */
    private fun drawPierFoot(c: SceneContext) {
        f(c, pierSide, col(c, WOOD_DARK)); f(c, pierDeck, col(c, WOOD))
        s(c, pierPlanks, withAlpha(col(c, WOOD_DARK), 0.55f), (minDim * 0.0016f).coerceAtLeast(1f))
    }

    private fun drawWash(c: SceneContext) {
        val md = minDim; val n = 28
        val run = 0.5f + 0.5f * sin(c.t * 0.55f)
        wash.reset(); washEdge.reset()
        wash.moveTo(-md * 0.02f, shoreY(0f) - md * 0.012f)
        for (i in 0..n) { val x = width * i / n; wash.lineTo(x, shoreY(x) - md * 0.012f) }
        for (i in n downTo 0) {
            val x = width * i / n
            val y = shoreY(x) + md * (0.004f + 0.024f * run) + md * 0.0045f * sin(x / md * 9f + c.t * 0.35f)
            wash.lineTo(x, y)
            if (i == n) washEdge.moveTo(x, y) else washEdge.lineTo(x, y)
        }
        wash.close()
        f(c, wash, withAlpha(lerpColor(seaColors[2], col(c, FOAM), 0.34f), 0.88f - 0.22f * run))
        val foam = lerpColor(col(c, FOAM), c.pal.skyHorizon, warm(c) * 0.25f)
        s(c, washEdge, withAlpha(foam, 0.95f - 0.35f * run), md * 0.0062f)
        canvasFoamLine(c, foam)
    }

    /** Biraz açıkta ikinci köpük çizgisi. */
    private fun canvasFoamLine(c: SceneContext, foam: Int) {
        val md = minDim; val n = 28; val off = 0.030f + 0.010f * sin(c.t * 0.55f + 2.2f)
        washEdge.reset()
        for (i in 0..n) {
            val x = width * i / n; val y = shoreY(x) - md * off + md * 0.004f * sin(x / md * 11f - c.t * 0.5f)
            if (i == 0) washEdge.moveTo(x, y) else washEdge.lineTo(x, y)
        }
        s(c, washEdge, withAlpha(foam, 0.42f), md * 0.0036f)
    }

    private fun swayK(c: SceneContext, i: Int) = sin(c.t * (1.0f + i * 0.08f) + i * 1.7f) * c.sway * 1.1f + palmLean[i] + c.lean

    private fun drawPalm(c: SceneContext, i: Int) {
        val canvas = c.canvas; val h = palmH[i]
        if (h <= 0f) return
        shadow(c, palmX[i] + h * 0.05f, palmY[i] + h * 0.006f, h * 0.15f, h * 0.022f)
        canvas.save(); canvas.translate(palmX[i], palmY[i]); canvas.scale(h, h); canvas.skew(-swayK(c, i), 0f)
        val back = if (i >= 2) 0.06f else 0f
        f(c, frondsDark, col(c, LEAF_DARK, back))
        f(c, trunk, col(c, TRUNK, back)); s(c, trunkRings, withAlpha(col(c, WOOD_DARK, back), 0.45f), 0.007f)
        f(c, coconuts, col(c, COCONUT, back))
        f(c, frondsLight, col(c, LEAF, back))
        canvas.restore()
    }

    private fun drawHammock(c: SceneContext) {
        val md = minDim
        // Bağlantı noktaları gövdeyle birlikte sallanır
        val a = 0.40f; val b = 0.44f
        val x1 = palmX[0] + palmH[0] * (a * swayK(c, 0) + 0.012f); val y1 = palmY[0] - palmH[0] * a
        val x2 = palmX[1] + palmH[1] * (b * swayK(c, 1) - 0.022f); val y2 = palmY[1] - palmH[1] * b
        val sw = sin(c.t * 0.9f) * md * 0.006f
        val span = x2 - x1
        val lx = x1 + span * 0.20f; val rx = x2 - span * 0.20f; val sag = md * 0.115f
        val ly = y1 + (y2 - y1) * 0.2f + md * 0.045f; val ry = y1 + (y2 - y1) * 0.8f + md * 0.045f
        shadow(c, (x1 + x2) / 2 + sw, maxOf(palmY[0], palmY[1]) - md * 0.004f, span * 0.30f, md * 0.010f, 0.8f)
        rope.reset()
        for (k in 0..2) { rope.moveTo(x1, y1); rope.lineTo(lx + sw, ly - md * 0.008f + k * md * 0.009f); rope.moveTo(x2, y2); rope.lineTo(rx + sw, ry - md * 0.008f + k * md * 0.009f) }
        s(c, rope, col(c, ROPE), md * 0.0026f)
        val mx = (lx + rx) / 2 + sw * 1.6f; val my = (ly + ry) / 2 + sag
        hammock.reset()
        hammock.moveTo(lx + sw, ly - md * 0.010f); hammock.quadTo(mx, my - md * 0.030f, rx + sw, ry - md * 0.010f)
        hammock.lineTo(rx + sw, ry + md * 0.012f); hammock.quadTo(mx, my + md * 0.030f, lx + sw, ly + md * 0.012f); hammock.close()
        f(c, hammock, col(c, HAMMOCK))
        rope.reset()
        for (k in -1..1) { rope.moveTo(lx + sw, ly + k * md * 0.005f); rope.quadTo(mx, my + k * md * 0.016f, rx + sw, ry + k * md * 0.005f) }
        s(c, rope, col(c, CUSHION), md * 0.0038f)

        // Gece: iki palmiye arasında ışık zinciri
        if (c.nightLit > 0.03f) {
            val tx1 = palmX[0] + palmH[0] * 0.86f * swayK(c, 0); val ty1 = palmY[0] - palmH[0] * 0.86f
            val tx2 = palmX[1] + palmH[1] * 0.90f * swayK(c, 1); val ty2 = palmY[1] - palmH[1] * 0.90f
            val cx = (tx1 + tx2) / 2; val cy = maxOf(ty1, ty2) + md * 0.10f
            rope.reset(); rope.moveTo(tx1, ty1); rope.quadTo(cx, cy, tx2, ty2)
            s(c, rope, withAlpha(ROPE, 0.5f * c.nightLit), md * 0.0018f)
            for (k in 1..10) {
                val t = k / 11f; val u = 1 - t
                val x = u * u * tx1 + 2 * u * t * cx + t * t * tx2; val y = u * u * ty1 + 2 * u * t * cy + t * t * ty2 + md * 0.006f
                val tw = c.nightLit * (0.82f + 0.18f * sin(c.t * 1.6f + k * 2.1f))
                lampGlow.draw(c, x, y, md * 0.034f, tw)
                c.fill.color = withAlpha(BULB[k % 3], tw); c.canvas.drawCircle(x, y, md * 0.0048f, c.fill)
            }
        }
    }

    private fun drawBungalow(c: SceneContext, x: Float, y: Float, w: Float) {
        val canvas = c.canvas
        canvas.save(); canvas.translate(x, y); canvas.scale(w, w)
        f(c, bush, col(c, LEAF_DARK, 0.04f)); f(c, bushLight, col(c, LEAF, 0.04f))
        shadow(c, 0.04f, 0.015f, 0.72f, 0.060f, 1.2f)
        f(c, bLegs, col(c, WOOD_DARK)); f(c, bSteps, col(c, WOOD)); f(c, bFloor, col(c, WOOD))
        f(c, bWall, col(c, WALL)); f(c, bWallShade, withAlpha(col(c, WOOD_DARK), 0.28f))
        f(c, bDoor, lerpColor(col(c, DOOR), WINDOW_LIT, c.nightLit * 0.55f))
        f(c, bWindow, lerpColor(col(c, GLASS), WINDOW_LIT, c.nightLit)); f(c, bFrame, col(c, WOOD_DARK))
        f(c, bPosts, col(c, WOOD))
        f(c, bRoof, col(c, THATCH)); f(c, bRoofShade, withAlpha(col(c, THATCH_DARK), 0.55f))
        s(c, bFringe, withAlpha(col(c, THATCH_DARK), 0.80f), 0.016f)
        // Verandada asılı fener
        c.fill.color = lerpColor(col(c, WOOD_DARK), LAMP, c.nightLit); canvas.drawCircle(-0.40f, -0.455f, 0.028f, c.fill)
        if (c.nightLit > 0.03f) {
            lampGlow.draw(c, -0.40f, -0.455f, 0.42f, c.nightLit)
            lampGlow.draw(c, 0.19f, -0.37f, 0.50f, c.nightLit * 0.65f)
        }
        canvas.restore()
    }

    private fun drawLoungeArea(c: SceneContext) {
        val canvas = c.canvas; val md = minDim
        shadow(c, umbX + md * 0.012f, umbY + md * 0.012f, md * 0.255f, md * 0.036f, 1.1f)
        canvas.save(); canvas.translate(umbX, umbY); canvas.scale(md, md)
        canvas.save(); canvas.scale(0.82f, 0.86f); f(c, uPole, col(c, WOOD_DARK)); canvas.restore()
        canvas.save(); canvas.translate(0.005f, 0.018f)
        f(c, table, col(c, WOOD)); f(c, coco, col(c, COCONUT)); f(c, cocoTop, col(c, CUSHION))
        s(c, straw, col(c, CORAL), 0.0042f); f(c, flower, col(c, PINK)); canvas.restore()
        canvas.save(); canvas.scale(0.82f, 0.86f)
        f(c, uTop, col(c, THATCH)); f(c, uShade, withAlpha(col(c, THATCH_DARK), 0.50f))
        s(c, uLines, withAlpha(col(c, THATCH_DARK), 0.55f), 0.0026f); s(c, uFringe, col(c, THATCH_DARK), 0.0040f)
        canvas.restore(); canvas.restore()
        for (i in 0..1) {
            canvas.save(); canvas.translate(loungeX[i], loungeY); canvas.scale(if (i == 0) md else -md, md)
            shadow(c, 0.004f, 0.004f, 0.130f, 0.012f, 1.3f)
            f(c, lFrame, col(c, WOOD_DARK)); f(c, lCushion, col(c, CUSHION)); f(c, lStripes, col(c, AQUA)); f(c, lPillow, col(c, CORAL))
            canvas.restore()
        }
    }

    private fun thing(c: SceneContext, p: Path, x: Float, y: Float, r: Float, rot: Float, color: Int) {
        shadow(c, x + r * 0.12f, y + r * 0.35f, r * 1.05f, r * 0.55f, 0.8f)
        c.canvas.save(); c.canvas.translate(x, y); c.canvas.scale(r, r * 0.72f); c.canvas.rotate(rot); f(c, p, color); c.canvas.restore()
    }

    private fun drawSmallThings(c: SceneContext) {
        val md = minDim; val y = height * (if (portrait) 0.905f else 0.885f)
        thing(c, starfish, width * 0.16f, y, md * 0.021f, 12f, col(c, CORAL))
        thing(c, shells, width * (if (portrait) 0.74f else 0.665f), y - md * 0.030f, md * 0.013f, -14f, col(c, SHELL))
        thing(c, shells, width * (if (portrait) 0.81f else 0.690f), y - md * 0.008f, md * 0.010f, 24f, col(c, PINK))
        thing(c, starfish, width * (if (portrait) 0.90f else 0.840f), y + md * 0.012f, md * 0.015f, 40f, col(c, AMBER))
    }

    private fun drawCrab(c: SceneContext) {
        val canvas = c.canvas; val md = minDim
        val vis = clamp01(minOf(eventP, 1f - eventP) / 0.10f)
        // Yan yan yürür, arada durur
        val walk = eventP + 0.028f * sin(eventP * 6.283f * 3f)
        val x = evX + evDir * md * 0.20f * (walk - 0.5f); val step = sin(c.t * 14f) * md * 0.0014f
        shadow(c, x, evY + md * 0.003f, md * 0.022f, md * 0.005f, vis)
        canvas.save(); canvas.translate(x, evY + step); canvas.scale(md * 0.036f, md * 0.036f)
        s(c, crabLegs, withAlpha(col(c, CRAB), vis), 0.07f); f(c, crabBody, withAlpha(col(c, CRAB), vis))
        c.fill.color = withAlpha(SHADOW, vis)
        canvas.drawCircle(-0.12f, -0.52f, 0.03f, c.fill); canvas.drawCircle(0.12f, -0.52f, 0.03f, c.fill)
        canvas.restore()
    }

    private companion object {
        val SEA_DEEP = Color.rgb(28, 112, 178)
        val SEA_MID = Color.rgb(34, 172, 200)
        val SEA_SHALLOW = Color.rgb(112, 232, 218)
        val NIGHT_LIFT = Color.rgb(84, 102, 152)
        val FOAM = Color.rgb(250, 254, 255)
        val SAND = Color.rgb(252, 240, 214)
        val SAND_WET = Color.rgb(222, 198, 156)
        val SHADOW = Color.rgb(40, 34, 48)
        val WOOD = Color.rgb(186, 134, 82)
        val WOOD_DARK = Color.rgb(112, 74, 44)
        val TRUNK = Color.rgb(166, 124, 82)
        val LEAF = Color.rgb(74, 172, 76)
        val LEAF_DARK = Color.rgb(34, 116, 66)
        val COCONUT = Color.rgb(122, 80, 46)
        val WALL = Color.rgb(255, 246, 228)
        val DOOR = Color.rgb(48, 142, 146)
        val GLASS = Color.rgb(120, 176, 200)
        val WINDOW_LIT = Color.rgb(255, 212, 128)
        val THATCH = Color.rgb(214, 170, 96)
        val THATCH_DARK = Color.rgb(156, 112, 54)
        val CUSHION = Color.rgb(255, 253, 248)
        val AQUA = Color.rgb(40, 188, 192)
        val CORAL = Color.rgb(250, 112, 92)
        val PINK = Color.rgb(250, 152, 176)
        val AMBER = Color.rgb(248, 170, 84)
        val SHELL = Color.rgb(246, 214, 190)
        val HAMMOCK = Color.rgb(240, 118, 92)
        val ROPE = Color.rgb(196, 168, 126)
        val BOAT = Color.rgb(232, 92, 78)
        val SAIL = Color.rgb(255, 252, 244)
        val LAMP = Color.rgb(255, 208, 122)
        val BULB = intArrayOf(Color.rgb(255, 224, 150), Color.rgb(255, 188, 128), Color.rgb(255, 240, 196))
        val DOLPHIN = Color.rgb(84, 124, 160)
        val DOLPHIN_BELLY = Color.rgb(206, 224, 236)
        val FISH = intArrayOf(Color.rgb(255, 178, 60), Color.rgb(252, 116, 92), Color.rgb(255, 226, 96))
        val TURTLE = Color.rgb(74, 112, 62)
        val TURTLE_SKIN = Color.rgb(122, 152, 88)
        val CRAB = Color.rgb(232, 84, 56)

        const val EVENT_NONE = 0
        const val EVENT_DOLPHIN = 1
        const val EVENT_FISH_JUMP = 2
        const val EVENT_FISH_SCHOOL = 3
        const val EVENT_TURTLE = 4
        const val EVENT_CRAB = 5
        val EVENT_DUR = floatArrayOf(1f, 4.4f, 2.8f, 16f, 34f, 9f)
    }
}
