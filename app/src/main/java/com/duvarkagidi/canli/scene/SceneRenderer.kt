package com.duvarkagidi.canli.scene

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.duvarkagidi.canli.astro.SunCalc
import com.duvarkagidi.canli.scene.SkyPalette.Companion.clamp01
import com.duvarkagidi.canli.scene.SkyPalette.Companion.lerpColor
import com.duvarkagidi.canli.scene.SkyPalette.Companion.multiply
import com.duvarkagidi.canli.scene.SkyPalette.Companion.withAlpha
import com.duvarkagidi.canli.scene.effects.CloudLayer
import com.duvarkagidi.canli.scene.effects.FogLayer
import com.duvarkagidi.canli.scene.effects.Precipitation
import com.duvarkagidi.canli.scene.effects.BannerFlight
import com.duvarkagidi.canli.scene.effects.LensCleaner
import com.duvarkagidi.canli.scene.effects.SkyEvents
import com.duvarkagidi.canli.scene.cappadocia.CappadociaScene
import com.duvarkagidi.canli.scene.istanbul.IstanbulScene
import com.duvarkagidi.canli.scene.paris.ParisScene
import com.duvarkagidi.canli.scene.london.LondonScene
import com.duvarkagidi.canli.scene.newyork.NewYorkScene
import com.duvarkagidi.canli.scene.nature.NatureScene
import com.duvarkagidi.canli.scene.tropical.TropicalScene
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/**
 * Tüm sahnelerde ortak olan katmanları çizer ve sahneye özgü kısmı Scenery'ye bırakır:
 * gökyüzü, yıldızlar, ay, güneş, bulutlar, [sahne arkası], su ve yansımalar,
 * [sahne önü], yağış, okunabilirlik için üst/alt koyulaştırma.
 *
 * draw() içinde nesne oluşturulmaz (sahne değişimi hariç). Gradyanlar yalnızca
 * renkleri değiştiğinde, en fazla saniyede 10 kez yeniden kurulur.
 */
class SceneRenderer(private val state: SceneState) {

    /**
     * Statik katman önbelleği; platform kendi uygulamasını verir (masaüstünde DesktopBackCache,
     * Android duvar kâğıdında BitmapCache). Null = önbelleksiz çizim.
     */
    interface BackCache {
        fun draw(ctx: SceneContext, w: Int, h: Int, key: String, drawFn: () -> Unit)
        fun invalidate()
    }
    var backCache: BackCache? = null
    var frontCache: BackCache? = null
    /** Sudaki yansımanın hareketsiz kısmı (su şeritleri bunu kaydırarak basar) */
    var reflectionCache: BackCache? = null

    private val astro = SunCalc()
    private val pal = SkyPalette()
    private val blend = WeatherBlend()
    private val clouds = CloudLayer()
    private val fogLayer = FogLayer()
    private val precip = Precipitation()
    private val events = SkyEvents()
    private val lensCleaner = LensCleaner()
    private val banner = BannerFlight()
    private var surpriseSeen = state.surpriseRequests
    private var surpriseStep = 0
    private val ctx = SceneContext(pal, blend)

    private var sceneId = state.sceneId
    private var sc: Scenery = createScenery(sceneId)
    private var sizeW = 0
    private var sizeH = 0
    private var ready = false

    // Zaman
    private var lastUptime = -1L
    private var t = 0f
    private var snowCover = 0f
    private var lastShaderMs = 0L
    private var nowMs = 0L
    private var fogColor = 0
    // Gök cisimleri saniyede bir hesaplanır (her karede gerekmez)
    private var astroMs = 0L
    private var astroLat = Double.NaN
    private var astroLon = Double.NaN

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val skyPaint = Paint()
    private val lakePaint = Paint()
    private val scrimTop = Paint()
    private val scrimBottom = Paint()

    private val moonPath = Path()
    private val moonRect = RectF()
    private val skyColors = IntArray(3)
    private val skyStops = floatArrayOf(0f, 0.55f, 1f)
    private var lastSky0 = 0; private var lastSky1 = 0; private var lastSky2 = 0

    private var bodyX = 0f
    private var bodyY = 0f

    // Profiling (her perfInterval karede bir loglanır; varsayılan 300)
    var perfInterval: Int = 300
    private var perfCount = 0
    private val perfNs = LongArray(5)  // [güncelleme, gökyüzü, arka, orta, efekt]

    init {
        ctx.fogDrawer = { layer -> fogLayer.draw(ctx.canvas, layer, blend.fog, fogColor, nowMs) }
    }

    fun setSize(w: Int, h: Int) {
        sizeW = w; sizeH = h
        rebuild()
    }

    private fun createScenery(id: SceneId): Scenery = when (id) {
        SceneId.NATURE -> NatureScene()
        SceneId.ISTANBUL -> IstanbulScene()
        SceneId.NEW_YORK -> NewYorkScene()
        SceneId.LONDON -> LondonScene()
        SceneId.PARIS -> ParisScene()
        SceneId.CAPPADOCIA -> CappadociaScene()
        SceneId.TROPICAL -> TropicalScene()
    }

    private fun rebuild() {
        if (sizeW <= 0 || sizeH <= 0) return
        sc.build(sizeW, sizeH)
        val hh = sc.height
        scrimTop.shader = LinearGradient(0f, 0f, 0f, hh * 0.14f,
            0x55000000, 0x00000000, Shader.TileMode.CLAMP)
        scrimBottom.shader = LinearGradient(0f, hh * 0.80f, 0f, hh,
            0x00000000, 0x66000000, Shader.TileMode.CLAMP)
        clouds.build(sc)
        fogLayer.build(sc)
        precip.build(sc)
        lastSky0 = 0; lastSky1 = 0; lastSky2 = 0
        backCache?.invalidate(); frontCache?.invalidate(); reflectionCache?.invalidate()
        ready = true
    }

    fun draw(canvas: Canvas, uptimeMs: Long) {
        if (state.sceneId != sceneId) {
            sceneId = state.sceneId
            sc = createScenery(sceneId)
            rebuild()
        }
        if (!ready) return
        val p0 = System.nanoTime()

        val dt = if (lastUptime < 0) 0f else ((uptimeMs - lastUptime) / 1000f).coerceIn(0f, 0.1f)
        lastUptime = uptimeMs
        t = (uptimeMs % 3_600_000L) / 1000f
        nowMs = uptimeMs

        // Tropik Ada'da kar yağmaz: kar yerine yağmur, soğuk tonu ve kırağı yok
        val tropical = sceneId == SceneId.TROPICAL
        val weather = if (tropical && state.weather == Weather.SNOW) Weather.RAIN else state.weather
        blend.update(weather, state.windKmh, dt)
        val timeMs = state.currentTimeMs()
        if (abs(timeMs - astroMs) >= 1000L || astroLat != state.latitude || astroLon != state.longitude) {
            astro.update(timeMs, state.latitude, state.longitude)
            astroMs = timeMs; astroLat = state.latitude; astroLon = state.longitude
        }
        val sunAlt = Math.toDegrees(astro.sunAltitude).toFloat()
        val moonAlt = Math.toDegrees(astro.moonAltitude).toFloat()
        val overcast = blend.overcast
        val moonLight = clamp01(moonAlt / 10f) * astro.moonFraction.toFloat() * (1f - overcast)
        val tempC = if (tropical) state.temperatureC.coerceAtLeast(26f) else state.temperatureC
        pal.compute(sunAlt, tempC, moonLight, overcast, blend.fog)
        updateShaders(uptimeMs)

        // Animasyonları ilerlet
        val windPx = sc.minDim * (0.003f + blend.wind * 0.0006f)
        clouds.update(dt, windPx)
        fogLayer.update(dt, windPx)
        precip.update(dt, t, blend.rain, blend.snow, blend.wind)
        val clearNight = pal.starAlpha > 0.5f && blend.cloudCover < 0.3f
        events.update(dt, blend.storm, blend.rain, clearNight, sc)
        snowCover = if (dt == 0f) blend.snow else snowCover + (blend.snow - snowCover) * (1f - exp(-dt / 12f))
        fogColor = lerpColor(pal.skyHorizon, multiply(FOG, pal.light), 0.5f)

        // Sahneye verilecek kare bilgisi
        ctx.canvas = canvas
        ctx.t = t
        ctx.dt = dt
        ctx.sunAlt = sunAlt
        ctx.nightLit = clamp01((1.5f - sunAlt) / 6f)
        ctx.frost = maxOf(pal.frost, snowCover * 0.85f)
        ctx.frostColor = multiply(FROST, pal.light)
        ctx.sway = 0.010f + blend.wind * 0.0009f
        ctx.lean = blend.wind * 0.0005f
        ctx.nowMs = uptimeMs
        val local = timeMs + state.timeZone.getOffset(timeMs)
        ctx.localMinutes = ((local % 86_400_000L + 86_400_000L) % 86_400_000L) / 60_000f
        sc.update(ctx)

        val w = sc.width
        val h = sc.height
        // Kapalı havada güneş solar ama kaybolmaz
        val skyVis = clamp01(1f - (overcast - 0.12f) * 1.25f)
        val p1 = System.nanoTime(); perfNs[0] += p1 - p0

        // Gökyüzü
        canvas.drawRect(0f, 0f, w, h, skyPaint)
        drawStars(canvas)
        events.drawShootingStar(canvas, sc, pal.starAlpha)
        if (moonAlt > -3f) drawMoon(canvas, moonAlt, skyVis)
        if (sunAlt > -4f) drawSun(canvas, sunAlt, skyVis)
        clouds.draw(canvas, pal, blend.cloudCover, overcast, farLayer = true)
        clouds.draw(canvas, pal, blend.cloudCover, overcast, farLayer = false)
        if (sunAlt > -2f && blend.cloudCover > 0.3f) drawSunThrough(canvas, sunAlt)
        events.drawSkyFlash(canvas, sc)
        val p2 = System.nanoTime(); perfNs[1] += p2 - p1

        // Arka plan: sis sıfırken statik sahneler önbellekten çizilir
        val cacheKey = "${pal.skyTop}:${pal.light}:${pal.skyHorizon}:" +
                       "${(ctx.nightLit * 200).toInt()}:${(ctx.frost * 100).toInt()}:" +
                       "${(snowCover * 100).toInt()}"
        ctx.cacheKey = cacheKey
        val bc = backCache
        if (bc != null && blend.fog < 0.01f && (sc.hasStaticBack || sc.splitBack)) {
            if (sc.hasStaticBack) {
                bc.draw(ctx, w.toInt(), h.toInt(), cacheKey) { sc.drawBack(ctx) }
            } else {
                bc.draw(ctx, w.toInt(), h.toInt(), cacheKey) { sc.drawBackStatic1(ctx) }
                sc.drawBackMoving1(ctx)
            }
        } else {
            sc.drawBack(ctx)
        }
        banner.update(ctx, state.showDedication, w)
        banner.draw(ctx, sc)
        val p3 = System.nanoTime(); perfNs[2] += p3 - p2

        if (sc.hasWater) drawWater(canvas, sunAlt, moonAlt, skyVis)
        sc.drawOnWater(ctx)
        fogLayer.draw(canvas, 1, blend.fog, fogColor, uptimeMs)
        ctx.frontCache = frontCache
        sc.drawFront(ctx)
        val p4 = System.nanoTime(); perfNs[3] += p4 - p3

        // Yağış en önde
        precip.drawRain(canvas, lerpColor(multiply(RAIN, pal.light), pal.skyHorizon, 0.2f), blend.rain)
        precip.drawSnow(canvas, lerpColor(multiply(SNOW, pal.light), SNOW, 0.25f), blend.snow)
        events.drawScreenFlash(canvas, sc)

        // Saat ve ikonlar okunabilsin diye üstte ve altta hafif koyulaştırma
        canvas.drawRect(0f, 0f, w, h * 0.14f, scrimTop)
        canvas.drawRect(0f, h * 0.80f, w, h, scrimBottom)

        if (state.showDedication) drawDedication(canvas, w, h)

        if (state.surpriseRequests != surpriseSeen) { surpriseSeen = state.surpriseRequests; showNextSurprise(w, h) }
        // Sürpriz: nadiren biri çıkıp kamerayı siler
        lensCleaner.update(dt, w, h, sceneId)
        lensCleaner.draw(canvas, ctx)
        val p5 = System.nanoTime(); perfNs[4] += p5 - p4

        if (++perfCount >= perfInterval) {
            val n = perfInterval * 1_000L  // ns → µs / kare
            println("[perf/${sceneId.name}] güncelleme=${perfNs[0]/n}µs gökyüzü=${perfNs[1]/n}µs arka=${perfNs[2]/n}µs ön=${perfNs[3]/n}µs efekt=${perfNs[4]/n}µs")
            perfCount = 0; perfNs.fill(0L)
        }
    }

    /** Test ekranı: her basışta sıradaki sürpriz (temizlikçi, sahnenin kendi sürprizleri, pankartlı uçak). */
    private fun showNextSurprise(w: Float, h: Float) {
        val sp = sc.surprise
        val own = if (sp == null) emptyList() else (0 until sp.count).filter { sp.fits(it, pal.daylight) }
        val k = surpriseStep++ % (own.size + 2)
        when {
            k == 0 -> lensCleaner.trigger(w, h, sceneId)
            k <= own.size -> sp!!.start(own[k - 1])
            else -> banner.trigger(ctx)
        }
    }

    private fun drawDedication(canvas: Canvas, w: Float, h: Float) {
        val navH = state.navBarHeightPx.toFloat()
        val textSize = if (state.dedicationTextSizePx > 0f) state.dedicationTextSizePx
                       else sc.minDim * 0.0475f
        val shadowScale = textSize / 15f
        fill.textSize = textSize
        fill.textAlign = Paint.Align.CENTER
        fill.isFakeBoldText = false

        val text = "Tu\u011f\u00e7e hocama"   // Tuğçe hocama; ğ=U+011F, ç=U+00E7
        val x = w / 2f
        val bottomPad = navH + textSize * 1.2f
        val y = h - bottomPad

        fill.color = withAlpha(0xFF000000.toInt(), 0.50f)
        canvas.drawText(text, x + shadowScale, y + shadowScale * 2f, fill)

        fill.color = withAlpha(0xFFFFFFFF.toInt(), 0.80f)
        canvas.drawText(text, x, y, fill)
    }

    /** Gradyanları yalnızca renk değişince kur; geçişlerde en fazla saniyede 10 kez. */
    private fun updateShaders(nowMs: Long) {
        val c0 = pal.skyTop; val c1 = pal.skyMid; val c2 = pal.skyHorizon
        if (c0 == lastSky0 && c1 == lastSky1 && c2 == lastSky2) return
        if (lastSky0 != 0 && nowMs - lastShaderMs < 100) return
        lastShaderMs = nowMs
        lastSky0 = c0; lastSky1 = c1; lastSky2 = c2
        skyColors[0] = c0; skyColors[1] = c1; skyColors[2] = c2
        skyPaint.shader = LinearGradient(0f, 0f, 0f, sc.horizonY,
            skyColors, skyStops, Shader.TileMode.CLAMP)
        // Su gökyüzünü ters yansıtır: ufka yakın kısım ufuk rengini, öne doğru gökyüzünün üstünü
        val tint = sc.waterTint
        val waterTop = multiply(multiply(lerpColor(c2, c1, 0.35f), WATER_SHADE_NEAR), tint)
        val waterBottom = multiply(multiply(lerpColor(c1, c0, 0.6f), WATER_SHADE_FAR), tint)
        lakePaint.shader = LinearGradient(0f, sc.horizonY, 0f, sc.waterBottom,
            waterTop, waterBottom, Shader.TileMode.CLAMP)
    }

    /** Azimut ve yükseklikten ekran konumu. Güneş ve ay üst yarıda bir yay çizer. */
    private fun placeBody(azimuth: Double, altDeg: Float) {
        // Bakış yönü ekvatora doğru: kuzey yarımkürede güney, güneyde kuzey. Pozitif = sağ.
        val rel = if (state.latitude >= 0) azimuth else wrapPi(azimuth - PI)
        val fx = (0.5 + 0.5 * rel / MAX_AZ).toFloat()
        bodyX = sc.width * fx.coerceIn(0.08f, 0.92f)
        bodyY = if (altDeg >= 0f) {
            val frac = (altDeg / 70f).coerceAtMost(1f).pow(0.75f)
            sc.sunBaseY + (sc.skyTopY - sc.sunBaseY) * frac
        } else {
            sc.sunBaseY + (-altDeg / 5f) * sc.height * 0.05f
        }
    }

    private fun drawStars(canvas: Canvas) {
        val a = pal.starAlpha
        if (a < 0.01f) return
        for (i in 0 until sc.starCount) {
            val tw = 0.72f + 0.28f * sin(t * sc.starSpeed[i] + sc.starPhase[i])
            fill.color = withAlpha(STAR, a * sc.starB[i] * tw)
            canvas.drawCircle(sc.starX[i], sc.starY[i], sc.starR[i], fill)
        }
    }

    private fun drawSun(canvas: Canvas, sunAlt: Float, vis: Float) {
        placeBody(astro.sunAzimuth, sunAlt)
        val r = sc.minDim * 0.045f
        val c = pal.sunColor
        fill.color = withAlpha(c, 0.08f * vis); canvas.drawCircle(bodyX, bodyY, r * 3.6f, fill)
        fill.color = withAlpha(c, 0.14f * vis); canvas.drawCircle(bodyX, bodyY, r * 2.3f, fill)
        fill.color = withAlpha(c, 0.28f * vis); canvas.drawCircle(bodyX, bodyY, r * 1.45f, fill)
        fill.color = withAlpha(c, vis); canvas.drawCircle(bodyX, bodyY, r, fill)
    }

    /** Bulutların içinden süzülen güneş: önündeki bulut parlaklaşır. */
    private fun drawSunThrough(canvas: Canvas, sunAlt: Float) {
        placeBody(astro.sunAzimuth, sunAlt)
        val r = sc.minDim * 0.045f
        val k = clamp01((sunAlt + 2f) / 4f) * (1f - blend.storm * 0.8f) * (1f - blend.rain * 0.4f)
        val c = lerpColor(pal.sunColor, 0xFFFFFFFF.toInt(), 0.35f)
        fill.color = withAlpha(c, 0.05f * k); canvas.drawCircle(bodyX, bodyY, r * 4.2f, fill)
        fill.color = withAlpha(c, 0.07f * k); canvas.drawCircle(bodyX, bodyY, r * 2.7f, fill)
        fill.color = withAlpha(c, 0.10f * k); canvas.drawCircle(bodyX, bodyY, r * 1.6f, fill)
        fill.color = withAlpha(c, 0.20f * k); canvas.drawCircle(bodyX, bodyY, r, fill)
    }

    private fun drawMoon(canvas: Canvas, moonAlt: Float, skyVis: Float) {
        placeBody(astro.moonAzimuth, moonAlt)
        val r = sc.minDim * 0.034f
        val day = pal.daylight
        val vis = (1f - day * 0.6f) * skyVis
        val night = (1f - day) * skyVis

        fill.color = withAlpha(MOON_GLOW, 0.10f * night * astro.moonFraction.toFloat())
        canvas.drawCircle(bodyX, bodyY, r * 2.8f, fill)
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
            if (k < 0.5f) moonPath.arcTo(moonRect, 90f, -180f)
            else moonPath.arcTo(moonRect, 90f, 180f)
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

    private fun drawWater(canvas: Canvas, sunAlt: Float, moonAlt: Float, skyVis: Float) {
        val w = sc.width
        val top = sc.horizonY
        val bottom = sc.waterBottom
        canvas.drawRect(0f, top, w, bottom, lakePaint)

        // Yansımalar: yatay şeritler halinde hafifçe kayarak dalgalanır
        val amp = sc.minDim * (0.0018f + blend.wind * 0.00012f + blend.rain * 0.003f)
        val stripH = (bottom - top) / STRIPS
        val rc = if (sc.splitReflection && blend.fog < 0.01f) reflectionCache else null
        val reflectionKey = if (rc != null) "yansima:${ctx.cacheKey}" else ""
        for (k in 0 until STRIPS) {
            val y0 = top + k * stripH
            val depth = (k + 0.5f) / STRIPS
            val dx = sin(t * (1.1f + depth * 0.6f) + k * 0.9f) * amp * (0.4f + depth)
            canvas.save()
            canvas.clipRect(0f, y0, w, y0 + stripH + 1f)
            canvas.translate(dx, 0f)
            if (rc != null) {
                rc.draw(ctx, w.toInt(), sc.height.toInt(), reflectionKey) { sc.drawReflectionStatic(ctx) }
                sc.drawReflectionMoving(ctx)
            } else sc.drawReflection(ctx)
            canvas.restore()
        }

        // Suyun üstünde kayan ince ışık çizgileri
        val lh = (sc.height * 0.0012f).coerceAtLeast(1f)
        fill.color = withAlpha(pal.skyHorizon, 0.16f)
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
            drawGlints(canvas, pal.sunColor, 0.35f * clamp01((sunAlt + 1f) / 3f) * skyVis, sc.minDim * 0.05f)
        } else if (moonAlt > 0f && pal.daylight < 0.5f) {
            placeBody(astro.moonAzimuth, moonAlt)
            drawGlints(canvas, MOON_LIT, 0.22f * astro.moonFraction.toFloat() * (1f - pal.daylight * 2f) * skyVis,
                sc.minDim * 0.035f)
        }

        precip.drawRipples(canvas, multiply(RIPPLE, pal.light))

        // Ufukta ince parlak su çizgisi
        fill.color = withAlpha(pal.skyHorizon, 0.55f)
        canvas.drawRect(0f, top, w, top + (sc.height * 0.0016f).coerceAtLeast(1f), fill)
    }

    private fun drawGlints(canvas: Canvas, color: Int, alpha: Float, r: Float) {
        if (alpha <= 0.01f) return
        val top = sc.horizonY
        val span = sc.waterBottom - top
        val th = (span * 0.025f).coerceAtLeast(2f)
        for (j in 0 until 7) {
            val y = top + span * (0.06f + 0.13f * j)
            val half = r * (0.6f + 0.25f * j) * (0.8f + 0.2f * sin(t * 2.7f + j * 1.7f))
            fill.color = withAlpha(color, alpha * (1f - j / 9f) * (0.75f + 0.25f * sin(t * 2.1f + j)))
            canvas.drawOval(bodyX - half, y - th, bodyX + half, y + th, fill)
        }
    }

    private companion object {
        val MAX_AZ = Math.toRadians(115.0)
        const val STRIPS = 10

        fun wrapPi(a: Double): Double {
            var x = a
            while (x > PI) x -= 2 * PI
            while (x < -PI) x += 2 * PI
            return x
        }

        val FROST = 0xFFEAF3FF.toInt()
        val FOG = 0xFFD9DEE4.toInt()
        val RAIN = 0xFFC8D4E2.toInt()
        val SNOW = 0xFFF8FBFF.toInt()
        val RIPPLE = 0xFFDCE6F0.toInt()
        val STAR = 0xFFF4F6FF.toInt()
        val MOON_LIT = 0xFFF3EEDC.toInt()
        val MOON_DARK = 0xFF8C98B8.toInt()
        val MOON_GLOW = 0xFFDDE6FF.toInt()
        val WATER_SHADE_NEAR = Color.rgb(215, 222, 230)
        val WATER_SHADE_FAR = Color.rgb(165, 178, 195)
    }
}
