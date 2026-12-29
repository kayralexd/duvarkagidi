package com.duvarkagidi.canli.scene.city

import android.graphics.Path
import android.graphics.RectF
import com.duvarkagidi.canli.scene.SceneContext
import com.duvarkagidi.canli.scene.SkyPalette.Companion.lerpColor
import com.duvarkagidi.canli.scene.SkyPalette.Companion.withAlpha
import java.util.Random
import kotlin.math.cos
import kotlin.math.sin

/**
 * Şehirlere derinlik katan ayrıntılar. Işık hep soldan gelir: her yapının sağ yüzü
 * ve kubbelerin sağ yanı gölgelidir. Şekiller yalnızca kurulumda oluşturulur.
 */
object CityDetail {
    private val oval = RectF()
    val SHADE = 0xFF1B2540.toInt()

    /** Gölge rengi: gündüz belirgin, gece hafif. */
    fun shade(c: SceneContext, k: Float = 1f) =
        withAlpha(SHADE, k * (0.10f + 0.13f * c.pal.daylight) * (1f - 0.45f * c.blend.overcast))

    /** Bir cephenin sağ gölge şeridi. */
    fun rectShade(p: Path, l: Float, t: Float, r: Float, b: Float, f: Float = 0.34f) =
        p.addRect(r - (r - l) * f, t, r, b, Path.Direction.CW)

    /** Kubbenin sağındaki hilal gölge. */
    fun domeShade(p: Path, cx: Float, base: Float, rx: Float, ry: Float) {
        oval.set(cx - rx, base - ry, cx + rx, base + ry)
        p.moveTo(cx + rx * 0.17f, base - ry * 0.985f)
        p.arcTo(oval, -80f, 80f, false)
        p.lineTo(cx + rx * 0.48f, base)
        p.quadTo(cx + rx * 0.62f, base - ry * 0.62f, cx + rx * 0.17f, base - ry * 0.985f)
        p.close()
    }

    /** Kubbenin solundaki parlama. */
    fun domeLight(p: Path, cx: Float, base: Float, rx: Float, ry: Float) {
        p.moveTo(cx - rx * 0.72f, base - ry * 0.28f)
        p.quadTo(cx - rx * 0.62f, base - ry * 0.74f, cx - rx * 0.16f, base - ry * 0.88f)
        p.quadTo(cx - rx * 0.46f, base - ry * 0.62f, cx - rx * 0.52f, base - ry * 0.24f)
        p.close()
    }
}

/** Aynı derinlikteki bir sıra ev: renkli cepheler, kiremit çatılar, gölgeli yan yüzler, pencereler. */
class HouseRow(private val tones: IntArray, private val roofTone: Int) {
    private val walls = Array(tones.size) { Path() }
    private val roofs = Path()
    private val roofShade = Path()
    private val shade = Path()
    private val trim = Path()
    val windows = WindowLights(5)

    fun reset() { for (w in walls) w.reset(); roofs.reset(); roofShade.reset(); shade.reset(); trim.reset(); windows.reset() }

    /**
     * (l, base) sol alt köşe. roofH > 0 ise kırma çatı, değilse düz teras.
     * cols/rows: pencere sayısı; trimW > 0 ise kat silmesi ve cumba çizilir.
     */
    fun add(l: Float, base: Float, w: Float, h: Float, roofH: Float, cols: Int, rows: Int, rnd: Random, trimW: Float = 0f, down: Float = 0f,
            inset: Float = -1f, dormers: Int = 0) {
        val r = l + w; val t = base - h
        val wall = walls[rnd.nextInt(walls.size)]
        wall.addRect(l, t, r, base + down, Path.Direction.CW)
        CityDetail.rectShade(shade, l, t, r, base + down, 0.30f)
        if (roofH > 0f) {
            val o = w * 0.07f; val i = if (inset >= 0f) w * inset else w * (0.20f + rnd.nextFloat() * 0.08f)
            roofs.moveTo(l - o, t); roofs.lineTo(l + i, t - roofH); roofs.lineTo(r - i, t - roofH); roofs.lineTo(r + o, t); roofs.close()
            roofShade.moveTo(r - i, t - roofH); roofShade.lineTo(r + o, t); roofShade.lineTo(r - w * 0.30f, t); roofShade.close()
            // Çatı pencereleri (mansart)
            for (d in 0 until dormers) {
                val dx = l + w * (d + 0.5f) / dormers; val dw = minOf(w / dormers * 0.26f, roofH * 0.34f)
                trim.addRect(dx - dw, t - roofH * 0.72f, dx + dw, t - roofH * 0.08f, Path.Direction.CW)
                windows.add(dx - dw * 0.55f, t - roofH * 0.60f, dx + dw * 0.55f, t - roofH * 0.12f, rnd)
            }
            // Baca
            if (rnd.nextFloat() < 0.5f) { val bx = l + w * 0.34f; wall.addRect(bx, t - roofH * 1.45f, bx + w * 0.08f, t - roofH * 0.6f, Path.Direction.CW) }
        } else {
            trim.addRect(l - w * 0.03f, t - h * 0.035f, r + w * 0.03f, t, Path.Direction.CW)
            if (rnd.nextFloat() < 0.35f) wall.addRect(l + w * 0.55f, t - h * 0.10f, l + w * 0.80f, t, Path.Direction.CW)
        }
        if (cols > 0 && rows > 0) {
            val cw = w / cols; val rh = h / rows
            for (y in 0 until rows) for (x in 0 until cols) {
                if (rnd.nextFloat() < 0.08f) continue
                val wl = l + cw * (x + 0.27f); val wt = t + rh * (y + 0.26f)
                windows.add(wl, wt, wl + cw * 0.46f, wt + rh * 0.50f, rnd)
            }
            if (trimW > 0f) for (y in 1 until rows) trim.addRect(l, t + rh * y - trimW / 2, r, t + rh * y + trimW / 2, Path.Direction.CW)
        }
    }

    fun draw(c: SceneContext, haze: Float, dayWindow: Float = 0.55f) {
        val k = c.canvas; val f = c.fill; val lit = c.nightLit
        for (i in tones.indices) { f.color = lerpColor(c.pal.shade(tones[i], haze), NIGHT_WARM, lit * 0.10f); k.drawPath(walls[i], f) }
        f.color = c.pal.shade(roofTone, haze); k.drawPath(roofs, f)
        if (c.frost > 0f) { f.color = withAlpha(c.frostColor, c.frost * 0.55f); k.drawPath(roofs, f) }
        f.color = withAlpha(c.pal.shade(0xFFFFFFFF.toInt(), haze), 0.55f); k.drawPath(trim, f)
        f.color = CityDetail.shade(c, 1f - haze); k.drawPath(shade, f); k.drawPath(roofShade, f)
        windows.draw(c, withAlpha(c.pal.shade(GLASS, haze), dayWindow))
    }

    private companion object {
        val GLASS = 0xFF3C4A5C.toInt(); val NIGHT_WARM = 0xFFE0A868.toInt()
    }
}

/** Ağaç öbekleri: koyu taban, orta ton ve ışık alan üst; uzaktan orman/koru dokusu verir. */
class Grove {
    private val dark = Path(); private val mid = Path(); private val light = Path()
    fun reset() { dark.reset(); mid.reset(); light.reset() }

    fun clump(x: Float, base: Float, r: Float, rnd: Random) {
        val h = r * (1.0f + rnd.nextFloat() * 0.5f)
        dark.addOval(x - r, base - h * 1.25f, x + r, base + r * 0.15f, Path.Direction.CW)
        dark.addCircle(x - r * 0.55f, base - h * 0.45f, r * 0.60f, Path.Direction.CW)
        dark.addCircle(x + r * 0.55f, base - h * 0.50f, r * 0.62f, Path.Direction.CW)
        mid.addCircle(x - r * 0.28f, base - h * 0.88f, r * 0.62f, Path.Direction.CW)
        mid.addCircle(x + r * 0.22f, base - h * 0.62f, r * 0.42f, Path.Direction.CW)
        light.addCircle(x - r * 0.40f, base - h * 1.06f, r * 0.33f, Path.Direction.CW)
    }

    /** İnce uzun servi. */
    fun cypress(x: Float, base: Float, h: Float) {
        val w = h * 0.13f
        dark.moveTo(x, base - h); dark.quadTo(x + w * 1.5f, base - h * 0.45f, x + w * 0.8f, base); dark.lineTo(x - w * 0.8f, base)
        dark.quadTo(x - w * 1.5f, base - h * 0.45f, x, base - h); dark.close()
    }

    fun draw(c: SceneContext, haze: Float) {
        val f = c.fill
        f.color = c.pal.shade(DARK, haze); c.canvas.drawPath(dark, f)
        f.color = c.pal.shade(MID, haze); c.canvas.drawPath(mid, f)
        f.color = c.pal.shade(LIGHT, haze); c.canvas.drawPath(light, f)
        if (c.frost > 0f) { f.color = withAlpha(c.frostColor, c.frost * 0.4f); c.canvas.drawPath(mid, f); c.canvas.drawPath(light, f) }
    }

    private companion object {
        val DARK = 0xFF3C5A41.toInt(); val MID = 0xFF547548.toInt(); val LIGHT = 0xFF76965A.toInt()
    }
}

/**
 * Ön plandaki büyük ağacın yaprakları: yüzlerce küçük yaprak öbeği üç tonda.
 * Birim ağaç: yükseklik 1, taban y = 0.
 */
class LeafCrown {
    private val trunk = Path(); private val trunkShade = Path()
    private val dark = Path(); private val mid = Path(); private val light = Path()

    init {
        trunk.moveTo(-0.045f, 0.02f); trunk.quadTo(-0.022f, -0.20f, -0.030f, -0.36f)
        trunk.lineTo(-0.16f, -0.52f); trunk.lineTo(-0.135f, -0.535f); trunk.lineTo(-0.010f, -0.42f); trunk.lineTo(0.005f, -0.60f); trunk.lineTo(0.030f, -0.60f)
        trunk.lineTo(0.028f, -0.41f); trunk.lineTo(0.150f, -0.54f); trunk.lineTo(0.172f, -0.522f); trunk.lineTo(0.040f, -0.34f)
        trunk.quadTo(0.026f, -0.18f, 0.050f, 0.02f); trunk.close()
        trunkShade.moveTo(0.012f, 0.02f); trunkShade.quadTo(0.004f, -0.20f, 0.014f, -0.38f); trunkShade.lineTo(0.040f, -0.34f); trunkShade.quadTo(0.026f, -0.18f, 0.050f, 0.02f); trunkShade.close()
        val r = Random(77L)
        // Taç: iç içe öbekler, her öbeğin kenarında küçük yapraklar
        val cx = floatArrayOf(0f, -0.21f, 0.21f, -0.10f, 0.12f, -0.29f, 0.29f, 0.00f, -0.17f, 0.17f)
        val cy = floatArrayOf(-0.68f, -0.60f, -0.59f, -0.82f, -0.83f, -0.47f, -0.46f, -0.52f, -0.42f, -0.43f)
        val cr = floatArrayOf(0.17f, 0.14f, 0.14f, 0.12f, 0.12f, 0.085f, 0.085f, 0.13f, 0.09f, 0.09f)
        for (i in cx.indices) {
            blob(dark, cx[i], cy[i], cr[i], 13, r)
            blob(mid, cx[i] - cr[i] * 0.12f, cy[i] - cr[i] * 0.16f, cr[i] * 0.80f, 12, r)
            // Işık: tek parça değil, üste serpilmiş küçük yapraklar
            for (k in 0 until 9) {
                val a = 3.0f + r.nextFloat() * 2.4f; val q = cr[i] * (0.15f + r.nextFloat() * 0.62f); val s = cr[i] * (0.10f + r.nextFloat() * 0.13f)
                light.addCircle(cx[i] - cr[i] * 0.10f + cos(a) * q, cy[i] - cr[i] * 0.08f + sin(a) * q, s, Path.Direction.CW)
            }
        }
    }

    private fun blob(p: Path, x: Float, y: Float, rad: Float, n: Int, r: Random) {
        p.addCircle(x, y, rad * 0.86f, Path.Direction.CW)
        for (k in 0 until n) {
            val a = 6.2832f * k / n + r.nextFloat() * 0.3f
            val q = rad * (0.78f + r.nextFloat() * 0.16f); val s = rad * (0.20f + r.nextFloat() * 0.13f)
            p.addCircle(x + cos(a) * q, y + sin(a) * q, s, Path.Direction.CW)
        }
    }

    fun draw(c: SceneContext, haze: Float) {
        val k = c.canvas; val f = c.fill
        f.color = c.pal.shade(TRUNK, haze); k.drawPath(trunk, f)
        f.color = CityDetail.shade(c, 1.4f); k.drawPath(trunkShade, f)
        f.color = c.pal.shade(DARK, haze); k.drawPath(dark, f)
        f.color = c.pal.shade(MID, haze); k.drawPath(mid, f)
        f.color = c.pal.shade(LIGHT, haze); k.drawPath(light, f)
        if (c.frost > 0f) { f.color = withAlpha(c.frostColor, c.frost * 0.45f); k.drawPath(light, f); k.drawPath(mid, f) }
    }

    private companion object {
        val TRUNK = 0xFF5C4232.toInt(); val DARK = 0xFF35552F.toInt(); val MID = 0xFF4E7339.toInt(); val LIGHT = 0xFF6F9449.toInt()
    }
}
