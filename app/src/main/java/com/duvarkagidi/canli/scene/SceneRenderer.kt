package com.duvarkagidi.canli.scene

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.duvarkagidi.canli.astro.SunCalc
import com.duvarkagidi.canli.scene.effects.CloudLayer
import com.duvarkagidi.canli.scene.effects.FogLayer
import com.duvarkagidi.canli.scene.effects.Precipitation
import com.duvarkagidi.canli.scene.effects.SkyEvents
import com.duvarkagidi.canli.scene.SkyPalette.Companion.clamp01
import com.duvarkagidi.canli.scene.SkyPalette.Companion.lerpColor
import com.duvarkagidi.canli.scene.SkyPalette.Companion.multiply
import com.duvarkagidi.canli.scene.SkyPalette.Companion.withAlpha
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/**
 * Katmanları arkadan öne çizer:
 * gökyüzü, yıldızlar, ay, güneş, uzak dağlar, orta dağlar, göl (yansımalarla),
 * kıyı tepeleri, zemin, ağaçlar, ev, ön plan; en önde yağış.
 * Hava efektleri effects/ altındaki sınıflarda, geçişler WeatherBlend'de.
 *
 * draw() içinde nesne oluşturulmaz. Gradyanlar yalnızca renkleri
 * değiştiğinde (gerçek zamanda birkaç saniyede bir) yeniden kurulur.
 */
class SceneRenderer(private val state: SceneState) {
    private val land = Landscape()
    private val astro = SunCalc()
    private val pal = SkyPalette()
    private val blend = WeatherBlend()
    private val clouds = CloudLayer()
    private val fogLayer = FogLayer()
    private val precip = Precipitation()
    private val events = SkyEvents()
    private var ready = false

    // Zaman
    private var lastUptime = -1L
    private var t = 0f          // animasyon saati (sn)
    private var snowCover = 0f  // kar yağdıkça yavaşça beyazlaşan zemin
    private var lastShaderMs = 0L

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val skyPaint = Paint()
    private val lakePaint = Paint()
    private val scrimTop = Paint()
    private val scrimBottom = Paint()
    private val windowGlow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val groundGlow = Paint(Paint.ANTI_ALIAS_FLAG)

    private val moonPath = Path()
    private val moonRect = RectF()
    private val skyColors = IntArray(3)
    private val skyStops = floatArrayOf(0f, 0.55f, 1f)
    private var lastSky0 = 0; private var lastSky1 = 0; private var lastSky2 = 0

    // Gök cisimlerinin ekran konumu (placeBody yazar)
    private var bodyX = 0f
    private var bodyY = 0f

    fun setSize(w: Int, h: Int) {
        land.build(w, h)
        val hh = land.height
        scrimTop.shader = LinearGradient(0f, 0f, 0f, hh * 0.14f,
            0x55000000, 0x00000000, Shader.TileMode.CLAMP)
        scrimBottom.shader = LinearGradient(0f, hh * 0.80f, 0f, hh,
            0x00000000, 0x66000000, Shader.TileMode.CLAMP)
        buildGlows()
        clouds.build(land)
        fogLayer.build(land)
        precip.build(land)
        lastSky0 = 0; lastSky1 = 0; lastSky2 = 0
        ready = true
    }

    fun draw(canvas: Canvas, uptimeMs: Long) {
        if (!ready) return
        // Kare süresi (uzun aralardan sonra sıçrama olmasın diye sınırlı)
        val dt = if (lastUptime < 0) 0f else ((uptimeMs - lastUptime) / 1000f).coerceIn(0f, 0.1f)
        lastUptime = uptimeMs
        t = (uptimeMs % 3_600_000L) / 1000f

        blend.update(state.weather, state.windKmh, dt)
        astro.update(state.currentTimeMs(), state.latitude, state.longitude)
        val sunAlt = Math.toDegrees(astro.sunAltitude).toFloat()
        val moonAlt = Math.toDegrees(astro.moonAltitude).toFloat()
        val overcast = blend.overcast
        val moonLight = clamp01(moonAlt / 10f) * astro.moonFraction.toFloat() * (1f - overcast)
        pal.compute(sunAlt, state.temperatureC, moonLight, overcast, blend.fog)
        updateShaders(uptimeMs)

        // Animasyonları ilerlet
        val windPx = land.minDim * (0.003f + blend.wind * 0.0006f)
        clouds.update(dt, windPx)
        fogLayer.update(dt, windPx)
        precip.update(dt, t, blend.rain, blend.snow, blend.wind)
        val clearNight = pal.starAlpha > 0.5f && blend.cloudCover < 0.3f
        events.update(dt, blend.storm, blend.rain, clearNight, land)
        snowCover = if (dt == 0f) blend.snow else snowCover + (blend.snow - snowCover) * (1f - exp(-dt / 12f))

        val w = land.width
        val h = land.height
        val skyVis = 1f - overcast * 0.92f

        // Gökyüzü
        canvas.drawRect(0f, 0f, w, h, skyPaint)
        drawStars(canvas)
        events.drawShootingStar(canvas, land, pal.starAlpha)
        if (moonAlt > -3f) drawMoon(canvas, moonAlt, skyVis)
        if (sunAlt > -4f) drawSun(canvas, sunAlt, skyVis)
        clouds.draw(canvas, pal, blend.cloudCover, overcast, farLayer = true)
        clouds.draw(canvas, pal, blend.cloudCover, overcast, farLayer = false)
        events.drawSkyFlash(canvas, land)

        // Dağlar
        val fogColor = lerpColor(pal.skyHorizon, multiply(FOG, pal.light), 0.5f)
        fill.color = pal.shade(FAR, 0.45f)
        canvas.drawPath(land.farMountains, fill)
        fogLayer.draw(canvas, 0, blend.fog, fogColor, uptimeMs)
        fill.color = pal.shade(MID, 0.25f)
        canvas.drawPath(land.midMountains, fill)

        drawLake(canvas, sunAlt, moonAlt, skyVis)
        fogLayer.draw(canvas, 1, blend.fog, fogColor, uptimeMs)

        val frost = maxOf(pal.frost, snowCover * 0.85f)
        val frostColor = multiply(FROST, pal.light)
        val frostStroke = land.minDim * 0.005f
        val sway = 0.010f + blend.wind * 0.0009f
        val lean = blend.wind * 0.0005f

        // Kıyı tepeleri ve üstlerindeki uzak ağaçlar
        fill.color = pal.shade(HILL, 0.12f)
        canvas.drawPath(land.hills, fill)
        if (frost > 0f) drawFrostOver(canvas, land.hills, land.hillRidge, frostColor, frost, frostStroke)
        drawTrees(canvas, 0, pal.shade(HILL_TREE, 0.12f), pal.shade(HILL_TREE, 0.12f), frostColor, frost * 0.7f,
            sway * 0.4f, lean * 0.5f)

        // Zemin, kıyı ağaçları, ev
        fill.color = pal.shade(GROUND, 0f)
        canvas.drawPath(land.ground, fill)
        if (frost > 0f) drawFrostOver(canvas, land.ground, land.groundRidge, frostColor, frost, frostStroke)
        drawTrees(canvas, 1, pal.shade(TREE, 0.04f), pal.shade(TRUNK, 0.04f), frostColor, frost, sway, lean)
        drawHouse(canvas, sunAlt, frostColor, frost)
        fogLayer.draw(canvas, 2, blend.fog, fogColor, uptimeMs)

        // Ön plan
        fill.color = pal.shade(FRONT_GROUND, 0f)
        canvas.drawPath(land.frontGround, fill)
        if (frost > 0f) {
            fill.color = withAlpha(frostColor, frost * 0.22f)
            canvas.drawPath(land.frontGround, fill)
        }
        drawTrees(canvas, 2, pal.shade(FRONT_TREE, 0f), pal.shade(TRUNK, 0f), frostColor, frost, sway * 0.8f, lean)

        // Yağış en önde
        precip.drawRain(canvas, lerpColor(multiply(RAIN, pal.light), pal.skyHorizon, 0.2f), blend.rain)
        precip.drawSnow(canvas, lerpColor(multiply(SNOW, pal.light), SNOW, 0.25f), blend.snow)
        events.drawScreenFlash(canvas, land)

        // Saat ve ikonlar okunabilsin diye üstte ve altta hafif koyulaştırma
        canvas.drawRect(0f, 0f, w, h * 0.14f, scrimTop)
        canvas.drawRect(0f, h * 0.80f, w, h, scrimBottom)
    }

    /** Pencere ve zemin ışığı: merkezden kenara doğru sıfıra inen yumuşak parıltı. */
    private fun buildGlows() {
        val win = land.houseWindow
        val s = land.houseSize
        val glowStops = floatArrayOf(0f, 0.18f, 0.42f, 0.7f, 1f)
        windowGlow.shader = RadialGradient(win.centerX(), win.centerY(), s * 0.85f,
            intArrayOf(
                withAlpha(WINDOW_LIT, 0.55f), withAlpha(WINDOW_LIT, 0.32f),
                withAlpha(WINDOW_LIT, 0.13f), withAlpha(WINDOW_LIT, 0.04f),
                withAlpha(WINDOW_LIT, 0f)
            ), glowStops, Shader.TileMode.CLAMP)

        // Zemindeki ışık: yatayda basık bir elips
        val gx = land.houseX + s * 0.2f
        val gy = land.houseBase + s * 0.04f
        val gr = s * 1.4f
        groundGlow.shader = RadialGradient(gx, gy, gr,
            intArrayOf(
                withAlpha(WINDOW_LIT, 0.30f), withAlpha(WINDOW_LIT, 0.16f),
                withAlpha(WINDOW_LIT, 0.06f), withAlpha(WINDOW_LIT, 0.015f),
                withAlpha(WINDOW_LIT, 0f)
            ), glowStops, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(Matrix().apply { setScale(1f, 0.22f, gx, gy) })
        }
        groundGlowX = gx; groundGlowY = gy; groundGlowR = gr
    }

    private var groundGlowX = 0f
    private var groundGlowY = 0f
    private var groundGlowR = 0f

    /** Gradyanları yalnızca renk değişince kur; geçişlerde en fazla saniyede 10 kez. */
    private fun updateShaders(nowMs: Long) {
        val c0 = pal.skyTop; val c1 = pal.skyMid; val c2 = pal.skyHorizon
        if (c0 == lastSky0 && c1 == lastSky1 && c2 == lastSky2) return
        if (lastSky0 != 0 && nowMs - lastShaderMs < 100) return
        lastShaderMs = nowMs
        lastSky0 = c0; lastSky1 = c1; lastSky2 = c2
        skyColors[0] = c0; skyColors[1] = c1; skyColors[2] = c2
        skyPaint.shader = LinearGradient(0f, 0f, 0f, land.horizonY,
            skyColors, skyStops, Shader.TileMode.CLAMP)
        // Su gökyüzünü ters yansıtır: ufka yakın kısım ufuk rengini, öne doğru gökyüzünün üstünü
        val lakeTop = multiply(lerpColor(c2, c1, 0.35f), WATER_SHADE_NEAR)
        val lakeBottom = multiply(lerpColor(c1, c0, 0.6f), WATER_SHADE_FAR)
        lakePaint.shader = LinearGradient(0f, land.horizonY, 0f, land.lakeBottom,
            lakeTop, lakeBottom, Shader.TileMode.CLAMP)
    }

    /** Azimut ve yükseklikten ekran konumu. Güneş ve ay üst yarıda bir yay çizer. */
    private fun placeBody(azimuth: Double, altDeg: Float) {
        // Bakış yönü ekvatora doğru: kuzey yarımkürede güney, güneyde kuzey. Pozitif = sağ.
        val rel = if (state.latitude >= 0) azimuth else wrapPi(azimuth - PI)
        val fx = (0.5 + 0.5 * rel / MAX_AZ).toFloat()
        bodyX = land.width * fx.coerceIn(0.08f, 0.92f)
        bodyY = if (altDeg >= 0f) {
            val frac = (altDeg / 70f).coerceAtMost(1f).pow(0.75f)
            land.sunBaseY + (land.skyTopY - land.sunBaseY) * frac
        } else {
            // Ufkun altında: dağların arkasına doğru iner
            land.sunBaseY + (-altDeg / 5f) * land.height * 0.05f
        }
    }

    private fun drawStars(canvas: Canvas) {
        val a = pal.starAlpha
        if (a < 0.01f) return
        for (i in 0 until land.starCount) {
            val tw = 0.72f + 0.28f * sin(t * land.starSpeed[i] + land.starPhase[i])
            fill.color = withAlpha(STAR, a * land.starB[i] * tw)
            canvas.drawCircle(land.starX[i], land.starY[i], land.starR[i], fill)
        }
    }

    private fun drawSun(canvas: Canvas, sunAlt: Float, vis: Float) {
        placeBody(astro.sunAzimuth, sunAlt)
        val r = land.minDim * 0.045f
        val c = pal.sunColor
        fill.color = withAlpha(c, 0.08f * vis); canvas.drawCircle(bodyX, bodyY, r * 3.6f, fill)
        fill.color = withAlpha(c, 0.14f * vis); canvas.drawCircle(bodyX, bodyY, r * 2.3f, fill)
        fill.color = withAlpha(c, 0.28f * vis); canvas.drawCircle(bodyX, bodyY, r * 1.45f, fill)
        fill.color = withAlpha(c, vis); canvas.drawCircle(bodyX, bodyY, r, fill)
    }

    private fun drawMoon(canvas: Canvas, moonAlt: Float, skyVis: Float) {
        placeBody(astro.moonAzimuth, moonAlt)
        val r = land.minDim * 0.034f
        val day = pal.daylight
        val vis = (1f - day * 0.6f) * skyVis
        val night = (1f - day) * skyVis

        fill.color = withAlpha(MOON_GLOW, 0.10f * night * astro.moonFraction.toFloat())
        canvas.drawCircle(bodyX, bodyY, r * 2.8f, fill)
        // Karanlık kısım (yalnızca gece hafifçe seçilir)
        fill.color = withAlpha(MOON_DARK, 0.22f * night)
        canvas.drawCircle(bodyX, bodyY, r, fill)

        val k = astro.moonFraction.toFloat()
        if (k < 0.01f) return
        moonPath.reset()
        if (k > 0.99f) {
            moonPath.addCircle(0f, 0f, r, Path.Direction.CW)
        } else {
            // Aydınlık taraf sağda: yarım daire + terminatör yarım elipsi
            moonRect.set(-r, -r, r, r)
            moonPath.arcTo(moonRect, -90f, 180f, true)
            val rx = (r * abs(1f - 2f * k)).coerceAtLeast(0.5f)
            moonRect.set(-rx, -r, rx, r)
            if (k < 0.5f) moonPath.arcTo(moonRect, 90f, -180f) // hilal
            else moonPath.arcTo(moonRect, 90f, 180f)           // şişkin ay
            moonPath.close()
        }
        val waxing = astro.moonPhase < 0.5
        val flip = (!waxing) xor (state.latitude < 0)
        fill.color = withAlpha(MOON_LIT, vis)
        canvas.save()
        canvas.translate(bodyX, bodyY)
        if (flip) canvas.scale(-1f, 1f)
        canvas.drawPath(moonPath, fill)
        canvas.restore()
    }

    private fun drawLake(canvas: Canvas, sunAlt: Float, moonAlt: Float, skyVis: Float) {
        val w = land.width
        val top = land.horizonY
        val bottom = land.lakeBottom
        canvas.drawRect(0f, top, w, bottom, lakePaint)

        // Dağ ve tepe yansımaları: yatay şeritler halinde hafifçe kayarak dalgalanır
        val farC = withAlpha(pal.shade(FAR, 0.45f), 0.40f)
        val midC = withAlpha(pal.shade(MID, 0.25f), 0.50f)
        val hillC = withAlpha(pal.shade(HILL, 0.12f), 0.60f)
        val amp = land.minDim * (0.0018f + blend.wind * 0.00012f + blend.rain * 0.003f)
        val stripH = (bottom - top) / STRIPS
        for (k in 0 until STRIPS) {
            val y0 = top + k * stripH
            val depth = (k + 0.5f) / STRIPS
            val dx = sin(t * (1.1f + depth * 0.6f) + k * 0.9f) * amp * (0.4f + depth)
            canvas.save()
            canvas.clipRect(0f, y0, w, y0 + stripH + 1f)
            canvas.translate(dx, 0f)
            canvas.scale(1f, -1f, 0f, top)
            fill.color = farC; canvas.drawPath(land.farMountains, fill)
            fill.color = midC; canvas.drawPath(land.midMountains, fill)
            fill.color = hillC; canvas.drawPath(land.hills, fill)
            canvas.restore()
        }

        // Suyun üstünde kayan ince ışık çizgileri
        val lineC = withAlpha(pal.skyHorizon, 0.16f)
        val lh = (land.height * 0.0012f).coerceAtLeast(1f)
        fill.color = lineC
        for (k in 0 until 6) {
            val y = top + (bottom - top) * (0.12f + 0.15f * k)
            val len = w * (0.12f + 0.05f * (k % 3))
            val span = w + len
            val x = ((t * w * (0.010f + 0.004f * k) + k * w * 0.37f) % span) - len
            canvas.drawRect(x, y, x + len, y + lh, fill)
            val x2 = ((x + span * 0.5f) % span) - len * 0.3f
            canvas.drawRect(x2, y + lh * 3f, x2 + len * 0.6f, y + lh * 4f, fill)
        }

        // Güneş ya da ay ışığının sudaki izi
        if (sunAlt > -1f) {
            placeBody(astro.sunAzimuth, sunAlt)
            drawGlints(canvas, pal.sunColor, 0.35f * clamp01((sunAlt + 1f) / 3f) * skyVis, land.minDim * 0.05f)
        } else if (moonAlt > 0f && pal.daylight < 0.5f) {
            placeBody(astro.moonAzimuth, moonAlt)
            drawGlints(canvas, MOON_LIT, 0.22f * astro.moonFraction.toFloat() * (1f - pal.daylight * 2f) * skyVis,
                land.minDim * 0.035f)
        }

        // Yağmur halkaları
        precip.drawRipples(canvas, multiply(RIPPLE, pal.light))

        // Ufukta ince parlak su çizgisi
        fill.color = withAlpha(pal.skyHorizon, 0.55f)
        canvas.drawRect(0f, top, w, top + (land.height * 0.0016f).coerceAtLeast(1f), fill)
    }

    private fun drawGlints(canvas: Canvas, color: Int, alpha: Float, r: Float) {
        if (alpha <= 0.01f) return
        val top = land.horizonY
        val span = land.lakeBottom - top
        val th = (span * 0.025f).coerceAtLeast(2f)
        for (j in 0 until 7) {
            val y = top + span * (0.06f + 0.13f * j)
            val half = r * (0.6f + 0.25f * j) * (0.8f + 0.2f * sin(t * 2.7f + j * 1.7f))
            fill.color = withAlpha(color, alpha * (1f - j / 9f) * (0.75f + 0.25f * sin(t * 2.1f + j)))
            canvas.drawOval(bodyX - half, y - th, bodyX + half, y + th, fill)
        }
    }

    private fun drawFrostOver(canvas: Canvas, area: Path, ridge: Path, color: Int, frost: Float, width: Float) {
        fill.color = withAlpha(color, frost * 0.28f)
        canvas.drawPath(area, fill)
        stroke.color = withAlpha(color, frost * 0.65f)
        stroke.strokeWidth = width
        canvas.drawPath(ridge, stroke)
    }

    private fun drawTrees(
        canvas: Canvas, layer: Int, crown: Int, trunk: Int, frostColor: Int, frost: Float,
        sway: Float, lean: Float
    ) {
        val frostFill = withAlpha(frostColor, frost * 0.85f)
        for (i in 0 until land.treeCount) {
            if (land.treeLayer[i] != layer) continue
            val s = land.treeH[i]
            canvas.save()
            canvas.translate(land.treeX[i], land.treeBase[i])
            canvas.scale(s, s)
            // Hafif sallanma: taban sabit, tepe rüzgârla salınır (y yukarı negatif)
            val ph = land.treeX[i] * 0.013f + i * 0.7f
            val k = sin(t * (1.0f + (i % 5) * 0.08f) + ph) * sway + lean
            canvas.skew(-k, 0f)
            fill.color = trunk
            canvas.drawPath(land.pineTrunk, fill)
            fill.color = crown
            canvas.drawPath(land.pineCrown, fill)
            if (frost > 0f) {
                fill.color = frostFill
                canvas.drawPath(land.pineFrost, fill)
            }
            canvas.restore()
        }
    }

    private fun drawHouse(canvas: Canvas, sunAlt: Float, frostColor: Int, frost: Float) {
        // Akşam olunca pencere yanar
        val lit = clamp01((1.5f - sunAlt) / 6f)
        val s = land.houseSize
        val win = land.houseWindow

        if (lit > 0f) {
            // Zemine düşen sıcak ışık (kenarlara doğru yumuşakça söner)
            groundGlow.alpha = (lit * 255).toInt()
            canvas.drawRect(groundGlowX - groundGlowR, groundGlowY - groundGlowR * 0.22f,
                groundGlowX + groundGlowR, groundGlowY + groundGlowR * 0.22f, groundGlow)
        }
        fill.color = pal.shade(CHIMNEY, 0.03f); canvas.drawRect(land.houseChimney, fill)
        fill.color = pal.shade(WALL, 0.03f); canvas.drawRect(land.houseBody, fill)
        fill.color = pal.shade(ROOF, 0.03f); canvas.drawPath(land.houseRoof, fill)
        if (frost > 0f) {
            fill.color = withAlpha(frostColor, frost * 0.45f)
            canvas.drawPath(land.houseRoof, fill)
        }
        fill.color = pal.shade(DOOR, 0.03f); canvas.drawRect(land.houseDoor, fill)
        fill.color = lerpColor(pal.shade(WINDOW_DARK, 0.03f), WINDOW_LIT, lit)
        canvas.drawRect(win, fill)
        // Pencere kayıtı
        fill.color = pal.shade(WALL_DARK, 0.03f)
        val bar = s * 0.025f
        canvas.drawRect(win.centerX() - bar, win.top, win.centerX() + bar, win.bottom, fill)
        canvas.drawRect(win.left, win.centerY() - bar, win.right, win.centerY() + bar, fill)
        if (lit > 0f) {
            // Pencereden taşan yumuşak parıltı: keskin kenar yok
            windowGlow.alpha = (lit * 255).toInt()
            canvas.drawCircle(win.centerX(), win.centerY(), s * 0.85f, windowGlow)
        }
    }

    private companion object {
        val MAX_AZ = Math.toRadians(115.0)

        fun wrapPi(a: Double): Double {
            var x = a
            while (x > PI) x -= 2 * PI
            while (x < -PI) x += 2 * PI
            return x
        }

        // Gündüz taban renkleri (ışık ve pus bunları değiştirir)
        val FAR = 0xFF8297B8.toInt()
        val MID = 0xFF5F7E92.toInt()
        val HILL = 0xFF5C8A5C.toInt()
        val HILL_TREE = 0xFF3E6A4A.toInt()
        val GROUND = 0xFF6F9C4E.toInt()
        val FRONT_GROUND = 0xFF4B7A3E.toInt()
        val TREE = 0xFF2E5E3C.toInt()
        val FRONT_TREE = 0xFF22492F.toInt()
        val TRUNK = 0xFF5C4232.toInt()
        val WALL = 0xFFC9A27A.toInt()
        val WALL_DARK = 0xFF7A5A40.toInt()
        val ROOF = 0xFF8E4A3A.toInt()
        val CHIMNEY = 0xFF77402F.toInt()
        val DOOR = 0xFF5E3B2A.toInt()
        val WINDOW_DARK = 0xFF34404E.toInt()
        val WINDOW_LIT = 0xFFFFC870.toInt()
        val FROST = 0xFFEAF3FF.toInt()
        val FOG = 0xFFD9DEE4.toInt()
        val RAIN = 0xFFC8D4E2.toInt()
        val SNOW = 0xFFF8FBFF.toInt()
        val RIPPLE = 0xFFDCE6F0.toInt()
        const val STRIPS = 10
        val STAR = 0xFFF4F6FF.toInt()
        val MOON_LIT = 0xFFF3EEDC.toInt()
        val MOON_DARK = 0xFF8C98B8.toInt()
        val MOON_GLOW = 0xFFDDE6FF.toInt()
        val WATER_SHADE_NEAR = Color.rgb(215, 222, 230)
        val WATER_SHADE_FAR = Color.rgb(165, 178, 195)
    }
}
