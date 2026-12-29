package com.duvarkagidi.canli.scene.london

import android.graphics.Path
import com.duvarkagidi.canli.scene.Glow
import com.duvarkagidi.canli.scene.SceneContext
import com.duvarkagidi.canli.scene.SkyPalette.Companion.lerpColor
import com.duvarkagidi.canli.scene.SkyPalette.Companion.withAlpha
import com.duvarkagidi.canli.scene.city.CityDetail
import com.duvarkagidi.canli.scene.city.CityShapes
import com.duvarkagidi.canli.scene.effects.Pigeon
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Thames kıyısı: kırmızı telefon kulübesi, saray muhafızı, yanında kuyruk sallayan corgi. */
class LondonProps {
    private val box = Path(); private val dark = Path(); private val glass = Path(); private val sign = Path(); private val boxShade = Path()
    private val hat = Path(); private val face = Path(); private val tunic = Path(); private val legs = Path(); private val white = Path(); private val gold = Path(); private val manShade = Path()
    private val dog = Path(); private val dogWhite = Path(); private val dogEar = Path(); private val tail = Path()
    private val glow = Glow(0xFFFFE0A0.toInt()); private val pigeon = Pigeon()
    private var bx = 0f; private var gx = 0f; private var y = 0f; private var s = 1f

    fun build(boxX: Float, guardX: Float, base: Float, md: Float) {
        bx = boxX; gx = guardX; y = base; s = md * 0.215f
        val cw = Path.Direction.CW
        for (p in arrayOf(box, dark, glass, sign, boxShade, hat, face, tunic, legs, white, gold, manShade, dog, dogWhite, dogEar, tail)) p.reset()
        // Kulübe
        box.addRect(-0.20f, -0.90f, 0.20f, 0f, cw); CityShapes.addHalfEllipse(box, 0f, -0.895f, 0.185f, 0.085f); box.addRect(-0.215f, -0.915f, 0.215f, -0.875f, cw)
        dark.addRect(-0.20f, -0.045f, 0.20f, 0f, cw); dark.addRect(-0.165f, -0.785f, 0.165f, -0.135f, cw)
        sign.addRect(-0.150f, -0.862f, 0.150f, -0.812f, cw)
        for (r in 0 until 6) { val t = -0.772f + r * 0.104f
            glass.addRect(-0.150f, t, -0.098f, t + 0.088f, cw); glass.addRect(-0.086f, t, 0.086f, t + 0.088f, cw); glass.addRect(0.098f, t, 0.150f, t + 0.088f, cw) }
        CityDetail.rectShade(boxShade, -0.20f, -0.90f, 0.20f, 0f, 0.20f); boxShade.addRect(-0.20f, -0.875f, 0.20f, -0.862f, cw)
        // Muhafız: ayı postu şapka, kırmızı ceket, beyaz kemer
        legs.addRect(-0.070f, -0.40f, -0.006f, -0.03f, cw); legs.addRect(0.006f, -0.40f, 0.070f, -0.03f, cw); legs.addRoundRect(-0.092f, -0.045f, -0.004f, 0f, 0.02f, 0.02f, cw); legs.addRoundRect(0.004f, -0.045f, 0.092f, 0f, 0.02f, 0.02f, cw)
        tunic.moveTo(-0.090f, -0.37f); tunic.lineTo(-0.082f, -0.52f); tunic.quadTo(-0.105f, -0.64f, -0.085f, -0.672f); tunic.quadTo(0f, -0.71f, 0.085f, -0.672f); tunic.quadTo(0.105f, -0.64f, 0.082f, -0.52f); tunic.lineTo(0.090f, -0.37f); tunic.close()
        for (o in intArrayOf(-1, 1)) { tunic.moveTo(o * 0.070f, -0.675f); tunic.quadTo(o * 0.125f, -0.665f, o * 0.128f, -0.60f); tunic.lineTo(o * 0.122f, -0.43f); tunic.lineTo(o * 0.088f, -0.43f); tunic.lineTo(o * 0.080f, -0.62f); tunic.close()
            white.addCircle(o * 0.105f, -0.415f, 0.022f, cw); gold.addRoundRect(minOf(o * 0.062f, o * 0.122f), -0.682f, maxOf(o * 0.062f, o * 0.122f), -0.662f, 0.008f, 0.008f, cw) }
        white.addRect(-0.084f, -0.505f, 0.084f, -0.478f, cw); gold.addRect(-0.014f, -0.508f, 0.014f, -0.475f, cw)
        for (i in 0 until 6) gold.addCircle(0f, -0.655f + i * 0.026f, 0.0068f, cw)
        face.addOval(-0.050f, -0.775f, 0.050f, -0.675f, cw)
        hat.moveTo(-0.078f, -0.752f); hat.cubicTo(-0.105f, -0.88f, -0.075f, -0.975f, 0f, -0.975f); hat.cubicTo(0.075f, -0.975f, 0.105f, -0.88f, 0.078f, -0.752f); hat.quadTo(0f, -0.785f, -0.078f, -0.752f); hat.close()
        CityDetail.rectShade(manShade, -0.082f, -0.67f, 0.082f, -0.37f, 0.34f); CityDetail.rectShade(manShade, 0.006f, -0.40f, 0.070f, -0.03f, 0.4f)
        manShade.moveTo(0.030f, -0.968f); manShade.cubicTo(0.085f, -0.95f, 0.100f, -0.87f, 0.078f, -0.752f); manShade.lineTo(0.036f, -0.768f); manShade.quadTo(0.060f, -0.87f, 0.030f, -0.968f); manShade.close()
        // Oturan corgi (yan, sola bakar)
        dog.moveTo(0.13f, 0f); dog.cubicTo(0.175f, -0.10f, 0.10f, -0.17f, 0.02f, -0.20f); dog.lineTo(-0.055f, -0.265f); dog.cubicTo(-0.10f, -0.24f, -0.075f, -0.10f, -0.055f, 0f); dog.close()
        dog.addOval(-0.115f, -0.335f, 0.025f, -0.205f, cw); dog.addOval(-0.165f, -0.285f, -0.06f, -0.220f, cw)
        dogEar.moveTo(-0.075f, -0.315f); dogEar.lineTo(-0.078f, -0.415f); dogEar.lineTo(-0.025f, -0.325f); dogEar.close(); dogEar.moveTo(-0.030f, -0.325f); dogEar.lineTo(0.004f, -0.412f); dogEar.lineTo(0.020f, -0.290f); dogEar.close()
        dogWhite.moveTo(-0.075f, -0.215f); dogWhite.cubicTo(-0.045f, -0.19f, -0.020f, -0.14f, -0.028f, 0f); dogWhite.lineTo(-0.078f, 0f); dogWhite.cubicTo(-0.082f, -0.08f, -0.095f, -0.15f, -0.075f, -0.215f); dogWhite.close()
        dogWhite.addOval(-0.168f, -0.272f, -0.085f, -0.220f, cw); dogWhite.addOval(-0.095f, -0.022f, -0.030f, 0.004f, cw); dogWhite.addOval(0.045f, -0.020f, 0.120f, 0.004f, cw)
        tail.moveTo(0.125f, -0.05f); tail.quadTo(0.215f, -0.075f, 0.215f, -0.145f); tail.quadTo(0.155f, -0.125f, 0.120f, -0.085f); tail.close()
    }

    fun draw(c: SceneContext) {
        val k = c.canvas; val f = c.fill; val lit = c.nightLit
        fun p(q: Path, col: Int) { f.color = c.pal.shade(col, 0f); k.drawPath(q, f) }
        k.save(); k.translate(bx, y); k.scale(s, s)
        f.color = CityDetail.shade(c, 1.1f); k.drawOval(-0.23f, -0.02f, 0.40f, 0.035f, f)
        p(box, RED); p(dark, RED_DARK); f.color = lerpColor(c.pal.shade(GLASS, 0f), LIT, lit * 0.9f); k.drawPath(glass, f)
        f.color = lerpColor(c.pal.shade(0xFFF6F1E2.toInt(), 0f), 0xFFFFF4D0.toInt(), lit); k.drawPath(sign, f)
        f.color = c.pal.shade(0xFF2A2A2E.toInt(), 0f); k.save(); k.translate(0f, -0.821f); k.scale(0.001f, 0.001f); f.textSize = 43f; f.textAlign = android.graphics.Paint.Align.CENTER; k.drawText("TELEPHONE", 0f, 0f, f); k.restore()
        f.color = CityDetail.shade(c, 1f); k.drawPath(boxShade, f)
        k.restore()
        glow.draw(c, bx, y - s * 0.5f, s * 0.8f, lit * 0.5f)
        k.save(); k.translate(gx, y); k.scale(s, s)
        f.color = CityDetail.shade(c, 1.1f); k.drawOval(-0.12f, -0.018f, 0.28f, 0.03f, f)
        p(legs, 0xFF25272E.toInt()); p(tunic, RED); p(white, 0xFFF5F2EA.toInt()); p(gold, 0xFFE3B04B.toInt()); p(face, 0xFFF0C39C.toInt()); p(hat, 0xFF23242A.toInt())
        // Kaşının altından bir sağa bir sola bakar; hiç gülmez
        val look = sin(c.t * 0.45f) * 0.007f; val shut = (c.t % 4.3f) < 0.13f
        f.color = c.pal.shade(0xFF2A2420.toInt(), 0f)
        for (o in intArrayOf(-1, 1)) if (shut) k.drawRect(o * 0.020f - 0.008f, -0.733f, o * 0.020f + 0.008f, -0.730f, f) else k.drawCircle(o * 0.020f + look, -0.732f, 0.0065f, f)
        k.drawRect(-0.013f, -0.697f, 0.013f, -0.6935f, f)
        f.color = CityDetail.shade(c, 1f); k.drawPath(manShade, f)
        // Corgi
        k.translate(-0.36f, 0.035f); f.color = CityDetail.shade(c, 1.1f); k.drawOval(-0.12f, -0.015f, 0.24f, 0.025f, f)
        k.save(); k.rotate(sin(c.t * 9f) * 14f * (if (sin(c.t * 0.35f) > -0.2f) 1f else 0f), 0.12f, -0.05f); p(tail, DOG); k.restore()
        p(dog, DOG); p(dogEar, 0xFFB9702F.toInt()); p(dogWhite, 0xFFFBF6EC.toInt())
        f.color = c.pal.shade(0xFF2A2420.toInt(), 0f); k.drawCircle(-0.082f, -0.283f, 0.0095f, f); k.drawOval(-0.176f, -0.268f, -0.154f, -0.250f, f)
        f.color = c.pal.shade(0xFFE8808A.toInt(), 0f); k.drawOval(-0.146f, -0.228f, -0.122f, -0.196f - 0.006f * sin(c.t * 7f), f)
        k.restore()
        pigeon.draw(c, bx + s * 0.62f, y + s * 0.20f, s * 0.14f, -1f, 0.3f)
    }

    private companion object {
        val RED = 0xFFC9282D.toInt(); val RED_DARK = 0xFF8F1B20.toInt(); val GLASS = 0xFFBFD3DB.toInt(); val LIT = 0xFFFFE6A8.toInt(); val DOG = 0xFFD98E45.toInt()
    }
}

/**
 * Tower Bridge'i açtıran kızıl yelkenli Thames mavnası: önce yandan görünür, köprünün
 * önünde döner, açılan kanatların arasından uzağa süzülür.
 */
class ThamesBarge {
    private val hull = Path(); private val sail = Path(); private val sail2 = Path(); private val mast = Path()
    private val sternHull = Path(); private val sternSail = Path(); private val sternMast = Path()
    init {
        val cw = Path.Direction.CW
        hull.moveTo(-0.50f, -0.10f); hull.lineTo(0.52f, -0.125f); hull.quadTo(0.47f, -0.02f, 0.42f, 0f); hull.lineTo(-0.44f, 0f); hull.close()
        mast.addRect(0.095f, -0.98f, 0.112f, -0.10f, cw); mast.addRect(-0.40f, -0.45f, -0.388f, -0.10f, cw); mast.moveTo(0.52f, -0.13f); mast.lineTo(0.70f, -0.19f); mast.lineTo(0.70f, -0.178f); mast.lineTo(0.52f, -0.11f); mast.close()
        sail.moveTo(0.090f, -0.70f); sail.lineTo(-0.30f, -0.90f); sail.quadTo(-0.26f, -0.50f, -0.32f, -0.17f); sail.quadTo(-0.10f, -0.13f, 0.090f, -0.17f); sail.close()
        sail2.moveTo(0.118f, -0.94f); sail2.quadTo(0.36f, -0.52f, 0.66f, -0.20f); sail2.quadTo(0.36f, -0.24f, 0.150f, -0.18f); sail2.close()
        sail2.moveTo(-0.405f, -0.44f); sail2.lineTo(-0.54f, -0.40f); sail2.lineTo(-0.52f, -0.16f); sail2.lineTo(-0.405f, -0.15f); sail2.close()
        sail2.moveTo(0.088f, -0.95f); sail2.lineTo(-0.27f, -0.905f); sail2.lineTo(0.088f, -0.72f); sail2.close()
        sternHull.moveTo(-0.17f, -0.13f); sternHull.quadTo(0f, -0.105f, 0.17f, -0.13f); sternHull.lineTo(0.13f, 0f); sternHull.lineTo(-0.13f, 0f); sternHull.close()
        sternMast.addRect(-0.008f, -0.98f, 0.008f, -0.10f, cw)
        sternSail.moveTo(-0.010f, -0.93f); sternSail.quadTo(0.24f, -0.72f, 0.30f, -0.22f); sternSail.quadTo(0.14f, -0.15f, -0.010f, -0.17f); sternSail.close()
        sternSail.moveTo(-0.014f, -0.88f); sternSail.quadTo(-0.10f, -0.50f, -0.12f, -0.18f); sternSail.lineTo(-0.014f, -0.18f); sternSail.close()
    }

    /** turn: 0 yandan, 1 arkadan görünüş. */
    fun draw(c: SceneContext, x: Float, y: Float, s: Float, turn: Float, dir: Float, haze: Float) {
        val k = c.canvas; val f = c.fill
        fun p(q: Path, col: Int, a: Float) { f.color = withAlpha(c.pal.shade(col, haze), a); k.drawPath(q, f) }
        val a = turn * PI.toFloat() / 2; val side = cos(a); val back = sin(a)
        for (m in 0..1) { // önce yansıma, sonra kendisi
            val al = if (m == 0) 0.28f else 1f
            k.save(); k.translate(x, y + sin(c.t * 1.1f) * s * 0.008f); k.rotate(sin(c.t * 0.8f) * 1.2f); k.scale(s, if (m == 0) -s else s)
            if (side > 0.35f) { k.scale(side * dir, 1f); p(mast, WOOD, al); p(sail, SAIL, al); p(sail2, SAIL_L, al); p(hull, HULL, al); if (m == 1) { f.color = c.pal.shade(0xFFF2E6C8.toInt(), haze); k.drawRect(-0.47f, -0.098f, 0.48f, -0.082f, f) } }
            else { k.scale(back, 1f); p(sternMast, WOOD, al); p(sternSail, SAIL, al); p(sternHull, HULL, al); if (m == 1) { f.color = c.pal.shade(0xFFF2E6C8.toInt(), haze); k.drawRect(-0.155f, -0.105f, 0.155f, -0.085f, f) } }
            k.restore()
        }
        f.color = withAlpha(c.pal.shade(0xFFFFFFFF.toInt(), haze), 0.35f)
        val hw = s * (0.52f * abs(side) + 0.18f * back); k.drawOval(x - hw * 1.15f, y - s * 0.012f, x + hw * 1.15f, y + s * 0.018f, f)
    }

    private companion object { val SAIL = 0xFFA8442E.toInt(); val SAIL_L = 0xFFC2583B.toInt(); val HULL = 0xFF2E3338.toInt(); val WOOD = 0xFF7A5434.toInt() }
}

/** Kırmızı, beyaz, mavi duman bırakarak geçen gösteri uçakları. */
class RedArrows {
    private val jet = Path()
    init {
        jet.moveTo(0.55f, 0f); jet.quadTo(0.30f, -0.09f, 0.05f, -0.10f); jet.lineTo(-0.28f, -0.06f); jet.lineTo(-0.46f, -0.24f); jet.lineTo(-0.55f, -0.24f); jet.lineTo(-0.47f, 0.0f)
        jet.quadTo(-0.10f, 0.09f, 0.20f, 0.06f); jet.close(); jet.moveTo(0.10f, 0.0f); jet.lineTo(-0.22f, 0.20f); jet.lineTo(-0.34f, 0.20f); jet.lineTo(-0.20f, 0.0f); jet.close()
    }
    fun draw(c: SceneContext, time: Float, dir: Float, width: Float, y0: Float, md: Float) {
        val k = c.canvas; val f = c.fill; val s = md * 0.026f; val v = (width + md * 0.4f) / 6.5f
        val lead = -md * 0.15f + v * time
        for (i in 0 until 7) { // V düzeni: 0 önde
            val row = (i + 1) / 2; val sgn = if (i % 2 == 0) 1f else -1f
            val jx = lead - row * s * 1.9f; val jy0 = row * sgn * s * 1.15f
            fun py(x: Float) = y0 + jy0 - md * 0.05f * sin((x / width).coerceIn(-0.2f, 1.2f) * 3.1416f)
            val col = c.pal.shade(SMOKE[i % 3], 0.05f)
            val n = 26; val seg = width * 1.15f / n; var x1 = jx - s * 0.5f
            for (q in 0 until n) {
                val x0 = x1 - seg; val age0 = (jx - x1) / v; val age1 = (jx - x0) / v; val al = 0.62f * (1f - q / n.toFloat()) * (1f - ((time - 7.5f) / 5f).coerceIn(0f, 1f))
                if (x1 < -5f) break
                if (al > 0.01f && x0 < width) { // duman zamanla genişler ve hafifçe çöker
                    val h1 = s * (0.10f + 0.11f * age0); val h0 = s * (0.10f + 0.11f * age1); val yy1 = py(x1) + s * 0.08f * age0; val yy0 = py(x0) + s * 0.08f * age1
                    smoke.reset(); fun mx(x: Float) = if (dir > 0) x else width - x
                    smoke.moveTo(mx(x1), yy1 - h1); smoke.lineTo(mx(x0), yy0 - h0); smoke.lineTo(mx(x0), yy0 + h0); smoke.lineTo(mx(x1), yy1 + h1); smoke.close()
                    f.color = withAlpha(col, al); k.drawPath(smoke, f)
                }
                x1 = x0
            }
            if (jx < width + s * 2) {
                k.save(); k.translate(if (dir > 0) jx else width - jx, py(jx)); k.scale(s * dir, s); k.rotate(-6f * cos((jx / width).coerceIn(0f, 1f) * 3.1416f))
                f.color = c.pal.shade(0xFFD3262C.toInt(), 0f); k.drawPath(jet, f); f.color = c.pal.shade(0xFFFFFFFF.toInt(), 0f); k.drawRect(-0.35f, -0.018f, 0.34f, 0.012f, f); k.restore()
            }
        }
    }
    private val smoke = Path()
    private companion object { val SMOKE = intArrayOf(0xFFF7F7F5.toInt(), 0xFFDE4A4E.toInt(), 0xFF4F7FD0.toInt()) }
}
