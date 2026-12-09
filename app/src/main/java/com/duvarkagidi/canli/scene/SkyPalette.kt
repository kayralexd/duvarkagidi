package com.duvarkagidi.canli.scene

import android.graphics.Color

/**
 * Güneş yüksekliğine ve sıcaklığa göre renk hesapları.
 * Yalnızca Int renkler döner; nesne oluşturmaz.
 */
class SkyPalette {
    // compute() sonrası dolan değerler
    var skyTop = 0; private set
    var skyMid = 0; private set
    var skyHorizon = 0; private set
    /** Sahnedeki ışığın rengi (çarpan olarak kullanılır). */
    var light = 0; private set
    /** 0 = gece karanlığı, 1 = tam gündüz */
    var daylight = 0f; private set
    /** Yıldızların görünürlüğü 0..1 */
    var starAlpha = 0f; private set
    /** Soğukluk 0..1 (renkleri maviye çeker) */
    var coldness = 0f; private set
    /** Kırağı yoğunluğu 0..1 (3°C altında başlar) */
    var frost = 0f; private set
    /** Sis yoğunluğu 0..1 (uzaktaki her şeyi puslandırır) */
    var fog = 0f; private set
    /** Güneş diskinin rengi (alçakta turuncu, yüksekte beyazımsı sarı) */
    var sunColor = 0; private set

    /**
     * moonLight: ayın gökte olup aydınlatma gücü (0..1).
     * overcast: kapalılık (gökyüzünü griye çeker, ışığı kısar). fog: sis.
     */
    fun compute(sunAltDeg: Float, temperatureC: Float, moonLight: Float, overcast: Float, fog: Float) {
        this.fog = fog
        coldness = clamp01((12f - temperatureC) / 22f)          // 12°C → 0, -10°C → 1
        frost = clamp01((3f - temperatureC) / 6f)               // 3°C → 0, -3°C → 1

        skyTop = coolTint(sample(SKY_TOP, sunAltDeg), coldness * 0.7f)
        skyMid = coolTint(sample(SKY_MID, sunAltDeg), coldness * 0.7f)
        skyHorizon = coolTint(sample(SKY_HORIZON, sunAltDeg), coldness * 0.6f)
        daylight = clamp01((sunAltDeg + 6f) / 16f)
        val night = sample(LIGHT, sunAltDeg)
        val lit = lerpColor(night, MOONLIGHT, clamp01(moonLight) * (1f - daylight) * 0.5f)
        light = coolTint(lit, coldness)
        sunColor = sample(SUN, sunAltDeg)

        if (overcast > 0.001f) {
            // Kapalı hava: gökyüzü griye döner ve kararır, ışık yumuşar
            val dark = 1f - overcast * 0.28f
            skyTop = lerpColor(skyTop, gray(skyTop, dark * 0.95f), overcast * 0.85f)
            skyMid = lerpColor(skyMid, gray(skyMid, dark), overcast * 0.85f)
            skyHorizon = lerpColor(skyHorizon, gray(skyHorizon, dark * 1.02f), overcast * 0.8f)
            light = lerpColor(light, gray(light, 0.78f), overcast * 0.7f)
            starAlpha *= 1f - overcast
        }
        if (fog > 0.001f) {
            // Sis: ufuk ve gökyüzünün alt kısmı açık griye
            skyHorizon = lerpColor(skyHorizon, gray(skyHorizon, 1.08f), fog * 0.6f)
            skyMid = lerpColor(skyMid, gray(skyMid, 1.04f), fog * 0.45f)
            starAlpha *= 1f - fog * 0.8f
        }

        starAlpha = clamp01((-sunAltDeg - 5f) / 9f)
    }

    /** Taban rengi ışıkla aydınlat, sonra uzaklık puslanmasıyla gökyüzüne karıştır. */
    fun shade(base: Int, haze: Float): Int {
        val lit = multiply(base, light)
        // Sis uzaktakileri daha çok örter, ön planı biraz
        val h = if (fog > 0f) haze + (1f - haze) * fog * (0.3f + haze * 1.2f).coerceAtMost(0.85f) else haze
        return lerpColor(lit, skyHorizon, h)
    }

    private fun sample(keys: IntArray, alt: Float): Int {
        // keys: [alt0, renk0, alt1, renk1, ...] artan yükseklik sırasıyla
        if (alt <= keys[0]) return keys[1]
        var i = 0
        while (i + 2 < keys.size) {
            val a0 = keys[i].toFloat()
            val a1 = keys[i + 2].toFloat()
            if (alt <= a1) {
                return lerpColor(keys[i + 1], keys[i + 3], smooth((alt - a0) / (a1 - a0)))
            }
            i += 2
        }
        return keys[keys.size - 1]
    }

    companion object {
        // Yükseklik (derece) → renk anahtarları: gece, şafak/alacakaranlık, altın saat, gündüz
        private val SKY_TOP = intArrayOf(
            -18, 0xFF070B1E.toInt(),
            -10, 0xFF0F1638.toInt(),
            -5, 0xFF26306A.toInt(),
            -1, 0xFF3A4A8C.toInt(),
            4, 0xFF4F78B8.toInt(),
            12, 0xFF4A8ED6.toInt(),
            35, 0xFF3C85D8.toInt()
        )
        private val SKY_MID = intArrayOf(
            -18, 0xFF0D1430.toInt(),
            -10, 0xFF1E2350.toInt(),
            -5, 0xFF5A4580.toInt(),
            -1, 0xFFB46A86.toInt(),
            4, 0xFFC99A9A.toInt(),
            12, 0xFF84B6E4.toInt(),
            35, 0xFF79B4E8.toInt()
        )
        private val SKY_HORIZON = intArrayOf(
            -18, 0xFF141B38.toInt(),
            -10, 0xFF2E2C5A.toInt(),
            -5, 0xFFB0627A.toInt(),
            -1, 0xFFF08A5A.toInt(),
            4, 0xFFFFB46E.toInt(),
            12, 0xFFF4DDB8.toInt(),
            35, 0xFFCBE6F6.toInt()
        )
        private val LIGHT = intArrayOf(
            -16, 0xFF2A3560.toInt(),
            -8, 0xFF464A7C.toInt(),
            -3, 0xFF8A6C8E.toInt(),
            1, 0xFFD88A70.toInt(),
            6, 0xFFFFC08E.toInt(),
            15, 0xFFFFF0DC.toInt(),
            35, 0xFFFFFFFF.toInt()
        )
        private val MOONLIGHT = 0xFF5E6E9E.toInt()
        private val SUN = intArrayOf(
            -2, 0xFFFF6A3A.toInt(),
            4, 0xFFFF9A4A.toInt(),
            12, 0xFFFFD98A.toInt(),
            30, 0xFFFFF6DA.toInt()
        )

        fun clamp01(v: Float) = if (v < 0f) 0f else if (v > 1f) 1f else v
        fun smooth(t: Float): Float { val x = clamp01(t); return x * x * (3 - 2 * x) }

        fun lerpColor(a: Int, b: Int, t: Float): Int {
            val u = clamp01(t)
            return Color.argb(
                (Color.alpha(a) + (Color.alpha(b) - Color.alpha(a)) * u).toInt(),
                (Color.red(a) + (Color.red(b) - Color.red(a)) * u).toInt(),
                (Color.green(a) + (Color.green(b) - Color.green(a)) * u).toInt(),
                (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * u).toInt()
            )
        }

        fun multiply(a: Int, b: Int): Int = Color.argb(
            Color.alpha(a),
            Color.red(a) * Color.red(b) / 255,
            Color.green(a) * Color.green(b) / 255,
            Color.blue(a) * Color.blue(b) / 255
        )

        /** Soğuk hava tonu: kırmızıyı azalt, maviyi artır. */
        fun coolTint(c: Int, amount: Float): Int {
            if (amount <= 0f) return c
            val r = Color.red(c); val g = Color.green(c); val b = Color.blue(c)
            val tr = (r * 0.78f).toInt()
            val tg = (g * 0.94f + 6).toInt().coerceAtMost(255)
            val tb = (b * 1.08f + 22).toInt().coerceAtMost(255)
            return lerpColor(c, Color.argb(Color.alpha(c), tr, tg, tb), amount * 0.55f)
        }

        /** Rengin parlaklığını koruyarak hafif mavimsi griye çevir. */
        fun gray(c: Int, k: Float): Int {
            val l = (Color.red(c) * 0.3f + Color.green(c) * 0.59f + Color.blue(c) * 0.11f) * k
            return Color.argb(Color.alpha(c), (l * 0.96f).toInt().coerceIn(0, 255),
                (l * 0.99f).toInt().coerceIn(0, 255), (l * 1.05f).toInt().coerceIn(0, 255))
        }

        fun withAlpha(c: Int, a: Float): Int =
            (c and 0x00FFFFFF) or ((clamp01(a) * 255).toInt() shl 24)
    }
}
