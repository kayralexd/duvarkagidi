package com.duvarkagidi.canli.scene.city

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.duvarkagidi.canli.scene.Glow
import com.duvarkagidi.canli.scene.SceneContext
import com.duvarkagidi.canli.scene.Scenery
import com.duvarkagidi.canli.scene.SkyPalette.Companion.clamp01
import com.duvarkagidi.canli.scene.SkyPalette.Companion.lerpColor
import com.duvarkagidi.canli.scene.SkyPalette.Companion.multiply
import com.duvarkagidi.canli.scene.SkyPalette.Companion.withAlpha
import java.util.Random
import kotlin.math.sin

/** Şehir sahnelerinin ortak parçaları: şekiller, pencereler, sahil, tekne, martılar, ağaçlar. */
object CityShapes {
    private val oval = RectF()

    /** Üst yarım daire (kubbe). */
    fun addHalfDisc(p: Path, cx: Float, baseY: Float, r: Float) = addHalfEllipse(p, cx, baseY, r, r)

    /** Üst yarım elips (basık kubbe). */
    fun addHalfEllipse(p: Path, cx: Float, baseY: Float, rx: Float, ry: Float) {
        oval.set(cx - rx, baseY - ry, cx + rx, baseY + ry)
        p.moveTo(cx - rx, baseY)
        p.arcTo(oval, 180f, 180f, false)
        p.close()
    }

    /** Sivri kemer (gotik açıklık): dikdörtgen gövde + iki eğriyle sivri tepe. */
    fun addPointedArch(p: Path, l: Float, r: Float, top: Float, bottom: Float) {
        val w = r - l
        val spring = top + w * 0.75f
        p.moveTo(l, bottom)
        p.lineTo(l, spring)
        p.quadTo(l, top + w * 0.15f, (l + r) / 2, top)
        p.quadTo(r, top + w * 0.15f, r, spring)
        p.lineTo(r, bottom)
        p.close()
    }

    fun addTriangle(p: Path, x0: Float, y0: Float, x1: Float, y1: Float, x2: Float, y2: Float) {
        p.moveTo(x0, y0); p.lineTo(x1, y1); p.lineTo(x2, y2); p.close()
    }

    /** Birim servi, yuvarlak ağaç ve gövde: yükseklik 1, taban y=0. */
    fun buildTrees(cypress: Path, round: Path, trunk: Path) {
        cypress.reset(); round.reset(); trunk.reset()
        cypress.moveTo(0f, -1f)
        cypress.quadTo(0.14f, -0.62f, 0.09f, -0.06f)
        cypress.lineTo(-0.09f, -0.06f)
        cypress.quadTo(-0.14f, -0.62f, 0f, -1f)
        cypress.close()
        round.addCircle(0f, -0.66f, 0.3f, Path.Direction.CW)
        round.addCircle(-0.2f, -0.5f, 0.22f, Path.Direction.CW)
        round.addCircle(0.21f, -0.52f, 0.22f, Path.Direction.CW)
        trunk.addRect(-0.03f, -0.32f, 0.03f, 0.01f, Path.Direction.CW)
    }
}

/**
 * Gece pencereleri: binlerce pencere birkaç "kova"ya dağıtılır, her kova
 * akşam farklı bir eşikte yanar. Böylece kare başına yalnızca birkaç çizim yapılır.
 */
class WindowLights(private val buckets: Int = 6) {
    private val paths = Array(buckets) { Path() }
    private val thr = FloatArray(buckets) { 0.05f + 0.85f * it / (buckets - 1f) }

    fun reset() { for (p in paths) p.reset() }

    fun add(l: Float, t: Float, r: Float, b: Float, rnd: Random) {
        paths[rnd.nextInt(buckets)].addRect(l, t, r, b, Path.Direction.CW)
    }

    /** Bir cephe için pencere ızgarası (bazı pencereler boş bırakılır). */
    fun addGrid(l: Float, t: Float, r: Float, b: Float, cellW: Float, cellH: Float, rnd: Random, fill: Float = 0.8f) {
        val cols = ((r - l) / cellW).toInt()
        val rows = ((b - t) / cellH).toInt()
        if (cols < 1 || rows < 1) return
        val ox = l + ((r - l) - cols * cellW) / 2
        for (y in 0 until rows) for (x in 0 until cols) {
            if (rnd.nextFloat() > fill) continue
            val wl = ox + x * cellW + cellW * 0.22f
            val wt = t + y * cellH + cellH * 0.25f
            add(wl, wt, wl + cellW * 0.56f, wt + cellH * 0.5f, rnd)
        }
    }

    /** dark: gündüz pencere rengi (yarı saydam olabilir). */
    fun draw(c: SceneContext, dark: Int, lit: Int = WARM, alpha: Float = 1f) {
        for (i in 0 until buckets) {
            val on = clamp01((c.nightLit - thr[i]) * 4f)
            var col = lerpColor(dark, lit, on)
            if (alpha < 1f) col = withAlpha(col, Color.alpha(col) / 255f * alpha)
            if (Color.alpha(col) < 3) continue
            c.fill.color = col
            c.canvas.drawPath(paths[i], c.fill)
        }
    }

    companion object {
        val WARM = 0xFFFFD27E.toInt()
    }
}

/** Ön planda sahil yolu: zemin, korkuluk ve akşam yanan sokak lambaları. */
class Promenade {
    private val ground = Path()
    private val joints = Path()
    private val curb = Path()
    private val slabs = Path()
    private val pool = Glow(0xFFFFD58A.toInt())
    private var poolY = 0f
    private var poolR = 0f
    private val rail = Path()
    private val poles = Path()
    private val heads = Path()
    private var lampCount = 0
    private val lampX = FloatArray(8)
    private val lampY = FloatArray(8)
    private var glowR = 0f
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG)
    var top = 0f; private set

    fun build(sc: Scenery, quayTop: Float, lampFractions: FloatArray, lampH: Float) {
        val w = sc.width; val h = sc.height; val md = sc.minDim
        top = quayTop
        ground.reset(); rail.reset(); poles.reset(); heads.reset()
        ground.addRect(0f, quayTop, w, h, Path.Direction.CW)
        // Taş döşeme: ufka doğru sıklaşan yatay derzler, kaçış noktasına giden dikey derzler
        joints.reset(); curb.reset(); slabs.reset()
        val curbH = md * 0.012f
        curb.addRect(0f, quayTop, w, quayTop + curbH, Path.Direction.CW)
        val gy = quayTop + curbH; val gh = h - gy; val vx = w * 0.5f; val vy = sc.horizonY - md * 0.15f
        val rows = 5; val seam = (md * 0.0016f).coerceAtLeast(1f)
        val rnd = Random(12L); var rowTop = gy
        for (r in 1..rows) {
            val q = r / rows.toFloat(); val rowBot = gy + gh * q * (0.45f + 0.55f * q)
            joints.addRect(0f, rowBot - seam / 2, w, rowBot + seam / 2, Path.Direction.CW)
            val step = md * 0.085f; var k = -40 + (r % 2) * 0.5f
            while (k < 40f) {
                val at = vx + k * step
                val x0 = vx + (at - vx) * (rowTop - vy) / (gy - vy); val x1 = vx + (at - vx) * (rowBot - vy) / (gy - vy)
                if (maxOf(x0, x1) > -md * 0.1f && minOf(x0, x1) < w + md * 0.1f) {
                    joints.moveTo(x0, rowTop); joints.lineTo(x0 + seam, rowTop); joints.lineTo(x1 + seam, rowBot); joints.lineTo(x1, rowBot); joints.close()
                    if (rnd.nextFloat() < 0.24f) {
                        val b0 = vx + (at + step - vx) * (rowTop - vy) / (gy - vy); val b1 = vx + (at + step - vx) * (rowBot - vy) / (gy - vy)
                        slabs.moveTo(x0, rowTop); slabs.lineTo(b0, rowTop); slabs.lineTo(b1, rowBot); slabs.lineTo(x1, rowBot); slabs.close()
                    }
                }
                k += 1f
            }
            rowTop = rowBot
        }
        // Korkuluk: üst ve orta bar, aralıklı dikmeler
        val railTop = quayTop - md * 0.035f
        val bar = (md * 0.004f).coerceAtLeast(2f)
        rail.addRect(0f, railTop, w, railTop + bar, Path.Direction.CW)
        rail.addRect(0f, railTop + md * 0.016f, w, railTop + md * 0.016f + bar * 0.7f, Path.Direction.CW)
        var x = md * 0.01f
        while (x < w) {
            rail.addRect(x, railTop, x + bar * 0.8f, quayTop, Path.Direction.CW)
            x += md * 0.035f
        }
        // Lambalar
        lampCount = lampFractions.size.coerceAtMost(8)
        val pw = md * 0.006f
        for (i in 0 until lampCount) {
            val lx = w * lampFractions[i]
            val ly = quayTop - lampH
            lampX[i] = lx; lampY[i] = ly
            poles.addRect(lx - pw / 2, ly, lx + pw / 2, quayTop, Path.Direction.CW)
            poles.addRect(lx - pw * 1.6f, quayTop - md * 0.012f, lx + pw * 1.6f, quayTop, Path.Direction.CW)
            heads.addRect(lx - md * 0.009f, ly - md * 0.022f, lx + md * 0.009f, ly, Path.Direction.CW)
            CityShapes.addTriangle(poles, lx - md * 0.013f, ly - md * 0.021f, lx, ly - md * 0.035f, lx + md * 0.013f, ly - md * 0.021f)
            lampY[i] = ly - md * 0.011f
        }
        glowR = md * 0.09f
        poolY = quayTop + (h - quayTop) * 0.34f; poolR = md * 0.17f
        glow.shader = RadialGradient(0f, 0f, 1f,
            intArrayOf(withAlpha(LAMP, 0.55f), withAlpha(LAMP, 0.22f), withAlpha(LAMP, 0.06f), withAlpha(LAMP, 0f)),
            floatArrayOf(0f, 0.25f, 0.6f, 1f), Shader.TileMode.CLAMP)
    }

    fun draw(c: SceneContext, groundBase: Int, metalBase: Int) {
        val canvas = c.canvas
        c.fill.color = c.pal.shade(groundBase, 0f)
        canvas.drawPath(ground, c.fill)
        c.fill.color = withAlpha(c.pal.shade(0xFFFFFFFF.toInt(), 0f), 0.07f); canvas.drawPath(slabs, c.fill)
        c.fill.color = withAlpha(CityDetail.SHADE, 0.22f); canvas.drawPath(joints, c.fill)
        c.fill.color = withAlpha(c.pal.shade(0xFFFFFFFF.toInt(), 0f), 0.26f); canvas.drawPath(curb, c.fill)
        // Lambaların taşa düşen ışığı
        if (c.nightLit > 0.01f) for (i in 0 until lampCount) {
            canvas.save(); canvas.translate(lampX[i], poolY); canvas.scale(1f, 0.30f)
            pool.draw(c, 0f, 0f, poolR, c.nightLit * 0.75f); canvas.restore()
        }
        if (c.frost > 0f) {
            c.fill.color = withAlpha(c.frostColor, c.frost * 0.3f)
            canvas.drawPath(ground, c.fill)
        }
        val metal = c.pal.shade(metalBase, 0f)
        c.fill.color = metal
        canvas.drawPath(rail, c.fill)
        canvas.drawPath(poles, c.fill)
        val lit = c.nightLit
        c.fill.color = lerpColor(metal, LAMP, lit)
        canvas.drawPath(heads, c.fill)
        if (lit > 0.01f) {
            glow.alpha = (lit * 255).toInt()
            for (i in 0 until lampCount) {
                canvas.save()
                canvas.translate(lampX[i], lampY[i])
                canvas.scale(glowR, glowR)
                canvas.drawCircle(0f, 0f, 1f, glow)
                canvas.restore()
            }
        }
    }

    private companion object {
        val LAMP = 0xFFFFD58A.toInt()
    }
}

/**
 * Suda karşıdan karşıya geçen tekne (vapur, su taksisi, nehir teknesi).
 * Birim şekiller: boy 1, su çizgisi y=0, yukarı negatif. [windowIndex] gece yanar.
 */
class Boat(private val paths: Array<Path>, private val colors: IntArray, private val windowIndex: Int) {
    private val rand = Random(99L)
    var x = 0f; private set
    private var y = 0f
    private var len = 0f
    private var speed = 0f
    private var wait = 0f
    private var bob = 0f
    private var width = 1f
    val visible get() = wait <= 0f

    fun place(sc: Scenery, y: Float, len: Float, secondsToCross: Float, startFraction: Float) {
        width = sc.width
        this.y = y; this.len = len
        speed = sc.width / secondsToCross
        x = sc.width * startFraction
        wait = 0f
    }

    fun update(c: SceneContext) {
        if (wait > 0f) {
            wait -= c.dt
            if (wait <= 0f) x = width + len
        } else {
            x -= speed * c.dt
            if (x < -len) wait = 8f + rand.nextFloat() * 14f
        }
        bob = sin(c.t * 1.3f) * len * 0.006f
    }

    fun draw(c: SceneContext, haze: Float) {
        if (!visible) return
        val canvas = c.canvas
        // Arkasında köpük izi
        c.fill.color = withAlpha(multiply(0xFFFFFFFF.toInt(), c.pal.light), 0.25f)
        canvas.drawOval(x + len * 0.45f, y - len * 0.012f, x + len * 1.1f, y + len * 0.012f, c.fill)
        canvas.save()
        canvas.translate(x, y + bob)
        canvas.scale(len, len)
        for (i in paths.indices) {
            c.fill.color = if (i == windowIndex) lerpColor(c.pal.shade(colors[i], haze), WindowLights.WARM, c.nightLit)
                else c.pal.shade(colors[i], haze)
            canvas.drawPath(paths[i], c.fill)
        }
        canvas.restore()
    }

    fun drawReflection(c: SceneContext, haze: Float) {
        if (!visible) return
        val canvas = c.canvas
        canvas.save()
        canvas.translate(x, y + bob)
        canvas.scale(len, -len)
        for (i in paths.indices) {
            c.fill.color = withAlpha(c.pal.shade(colors[i], haze), 0.3f)
            canvas.drawPath(paths[i], c.fill)
        }
        canvas.restore()
    }
}

/** Gündüz süzülen martılar; yağmurda, fırtınada ve siste görünmezler. */
class Gulls {
    private val n = 5
    private val gx = FloatArray(n)
    private val gy = FloatArray(n)
    private val gv = FloatArray(n)
    private val ph = FloatArray(n)
    private val gs = FloatArray(n)
    private val path = Path()
    private var alpha = 0f
    private var width = 1f

    fun build(sc: Scenery, rnd: Random) {
        width = sc.width
        for (i in 0 until n) {
            gx[i] = rnd.nextFloat() * sc.width
            gy[i] = sc.skyTopY + (sc.horizonY - sc.height * 0.12f - sc.skyTopY) * rnd.nextFloat()
            gv[i] = (if (rnd.nextBoolean()) 1f else -1f) * sc.minDim * (0.03f + rnd.nextFloat() * 0.03f)
            ph[i] = rnd.nextFloat() * 6.28f
            gs[i] = sc.minDim * (0.011f + rnd.nextFloat() * 0.01f)
        }
    }

    fun update(c: SceneContext, minDim: Float) {
        val b = c.blend
        val want = if (c.pal.daylight > 0.35f && b.rain < 0.4f && b.storm < 0.2f && b.fog < 0.6f) 1f else 0f
        alpha += (want - alpha) * clamp01(c.dt / 2f)
        for (i in 0 until n) {
            gx[i] += gv[i] * c.dt
            gy[i] += sin(c.t * 0.4f + ph[i]) * minDim * 0.004f * c.dt
            val m = gs[i] * 2f
            if (gx[i] > width + m) gx[i] = -m else if (gx[i] < -m) gx[i] = width + m
        }
    }

    fun draw(c: SceneContext, minDim: Float) {
        if (alpha < 0.02f) return
        c.stroke.color = withAlpha(c.pal.shade(GULL, 0.1f), alpha * 0.9f)
        c.stroke.strokeWidth = (minDim * 0.0028f).coerceAtLeast(1.2f)
        for (i in 0 until n) {
            val s = gs[i]; val x = gx[i]; val y = gy[i]
            // Çoğunlukla süzülür, arada kanat çırpar
            val flap = 0.55f + 0.45f * sin(c.t * 5f + ph[i]) * (0.4f + 0.6f * clamp01(sin(c.t * 0.5f + ph[i])))
            path.reset()
            path.moveTo(x - s, y + s * (0.5f - flap) * 0.6f)
            path.quadTo(x - s * 0.45f, y - s * 0.6f * flap, x, y)
            path.quadTo(x + s * 0.45f, y - s * 0.6f * flap, x + s, y + s * (0.5f - flap) * 0.6f)
            c.canvas.drawPath(path, c.stroke)
        }
    }

    private companion object {
        val GULL = 0xFF4A4F57.toInt()
    }
}

/** Rüzgârda sallanan servi ve yuvarlak ağaçlar. */
class TreeRow {
    private val cypress = Path()
    private val round = Path()
    private val trunk = Path()
    private val crown = LeafCrown()
    private var count = 0
    private val tx = FloatArray(MAX)
    private val tb = FloatArray(MAX)
    private val th = FloatArray(MAX)
    private val isCypress = BooleanArray(MAX)
    private val layer = IntArray(MAX)

    fun reset() {
        CityShapes.buildTrees(cypress, round, trunk)
        count = 0
    }

    fun add(x: Float, base: Float, h: Float, cypressShape: Boolean, layerId: Int) {
        if (count >= MAX) return
        tx[count] = x; tb[count] = base; th[count] = h
        isCypress[count] = cypressShape; layer[count] = layerId
        count++
    }

    fun draw(c: SceneContext, layerId: Int, haze: Float) {
        val canvas = c.canvas
        for (i in 0 until count) {
            if (layer[i] != layerId) continue
            val cyp = isCypress[i]
            if (!cyp) {
                c.beginSway(tx[i], tb[i], th[i], tx[i] * 0.013f + i * 0.7f, c.sway * 0.7f, c.lean)
                crown.draw(c, haze); canvas.restore(); continue
            }
            c.beginSway(tx[i], tb[i], th[i], tx[i] * 0.013f + i * 0.7f, c.sway * (if (cyp) 0.6f else 1f), c.lean)
            c.fill.color = c.pal.shade(TRUNK, haze)
            canvas.drawPath(trunk, c.fill)
            c.fill.color = c.pal.shade(if (cyp) CYPRESS else LEAF, haze)
            canvas.drawPath(if (cyp) cypress else round, c.fill)
            if (c.frost > 0f) {
                c.fill.color = withAlpha(c.frostColor, c.frost * 0.3f)
                canvas.drawPath(if (cyp) cypress else round, c.fill)
            }
            canvas.restore()
        }
    }

    private companion object {
        const val MAX = 16
        val TRUNK = 0xFF5C4232.toInt()
        val CYPRESS = 0xFF2D4A36.toInt()
        val LEAF = 0xFF4F7240.toInt()
    }
}
