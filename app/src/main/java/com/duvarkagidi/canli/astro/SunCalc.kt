package com.duvarkagidi.canli.astro

import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.tan

/**
 * Güneş ve ay konumu, ay evresi, gün doğumu/batımı.
 * Tamamen cihazda hesaplanır (suncalc algoritmasının Kotlin uyarlaması).
 * suncalc: (c) 2011-2015, Vladimir Agafonkin, BSD-2-Clause lisansı. https://github.com/mourner/suncalc
 * Sonuçlar alanlara yazılır; çağrılarda nesne oluşturulmaz.
 *
 * Açılar radyandır. Azimut güneyden ölçülür, batıya doğru pozitiftir.
 */
class SunCalc {
    // update() sonrası dolan değerler
    var sunAltitude = 0.0; private set
    var sunAzimuth = 0.0; private set
    var moonAltitude = 0.0; private set
    var moonAzimuth = 0.0; private set
    /** Ayın aydınlık kısmı, 0..1 */
    var moonFraction = 0.0; private set
    /** Ay evresi: 0 yeni ay, 0.25 ilk dördün, 0.5 dolunay, 0.75 son dördün */
    var moonPhase = 0.0; private set

    // updateTimes() sonrası dolan değerler (epoch ms; kutup gecesi/gündüzünde NaN)
    var sunriseMs = Double.NaN; private set
    var sunsetMs = Double.NaN; private set
    var solarNoonMs = Double.NaN; private set

    // ara sonuçlar (nesne oluşturmamak için)
    private var ra = 0.0
    private var dec = 0.0
    private var dist = 0.0

    fun update(timeMs: Long, latDeg: Double, lonDeg: Double) {
        val lw = RAD * -lonDeg
        val phi = RAD * latDeg
        val d = toDays(timeMs)

        // Güneş
        sunCoords(d)
        val sunRa = ra
        val sunDec = dec
        var h = siderealTime(d, lw) - sunRa
        sunAzimuth = azimuth(h, phi, sunDec)
        sunAltitude = altitude(h, phi, sunDec)

        // Ay
        moonCoords(d)
        val moonRa = ra
        val moonDec = dec
        val moonDist = dist
        h = siderealTime(d, lw) - moonRa
        moonAzimuth = azimuth(h, phi, moonDec)
        val alt = altitude(h, phi, moonDec)
        moonAltitude = alt + astroRefraction(alt)

        // Ay evresi
        val phiAngle = acos(
            sin(sunDec) * sin(moonDec) + cos(sunDec) * cos(moonDec) * cos(sunRa - moonRa)
        )
        val inc = atan2(SUN_DIST * sin(phiAngle), moonDist - SUN_DIST * cos(phiAngle))
        val angle = atan2(
            cos(sunDec) * sin(sunRa - moonRa),
            sin(sunDec) * cos(moonDec) - cos(sunDec) * sin(moonDec) * cos(sunRa - moonRa)
        )
        moonFraction = (1 + cos(inc)) / 2
        moonPhase = 0.5 + 0.5 * inc * (if (angle < 0) -1 else 1) / PI
    }

    /** Verilen günün gün doğumu, batımı ve öğle vakti. */
    fun updateTimes(timeMs: Long, latDeg: Double, lonDeg: Double) {
        val lw = RAD * -lonDeg
        val phi = RAD * latDeg
        val d = toDays(timeMs)
        val n = round(d - J0 - lw / (2 * PI))
        val ds = approxTransit(0.0, lw, n)
        val m = solarMeanAnomaly(ds)
        val l = eclipticLongitude(m)
        val decl = declination(l, 0.0)
        val jNoon = solarTransitJ(ds, m, l)
        solarNoonMs = fromJulian(jNoon)

        val cosW = (sin(H0) - sin(phi) * sin(decl)) / (cos(phi) * cos(decl))
        if (cosW < -1 || cosW > 1) {
            sunriseMs = Double.NaN
            sunsetMs = Double.NaN
            return
        }
        val w = acos(cosW)
        val jSet = solarTransitJ(approxTransit(w, lw, n), m, l)
        val jRise = jNoon - (jSet - jNoon)
        sunriseMs = fromJulian(jRise)
        sunsetMs = fromJulian(jSet)
    }

    private fun sunCoords(d: Double) {
        val m = solarMeanAnomaly(d)
        val l = eclipticLongitude(m)
        dec = declination(l, 0.0)
        ra = rightAscension(l, 0.0)
    }

    private fun moonCoords(d: Double) {
        val l0 = RAD * (218.316 + 13.176396 * d)
        val m = RAD * (134.963 + 13.064993 * d)
        val f = RAD * (93.272 + 13.229350 * d)
        val l = l0 + RAD * 6.289 * sin(m)
        val b = RAD * 5.128 * sin(f)
        dist = 385001 - 20905 * cos(m)
        ra = rightAscension(l, b)
        dec = declination(l, b)
    }

    private companion object {
        const val RAD = PI / 180
        const val DAY_MS = 86_400_000.0
        const val J1970 = 2440588.0
        const val J2000 = 2451545.0
        const val J0 = 0.0009
        const val E = RAD * 23.4397
        const val SUN_DIST = 149_598_000.0
        const val H0 = -0.833 * RAD

        fun toDays(ms: Long) = ms / DAY_MS - 0.5 + J1970 - J2000
        fun fromJulian(j: Double) = (j + 0.5 - J1970) * DAY_MS

        fun rightAscension(l: Double, b: Double) =
            atan2(sin(l) * cos(E) - tan(b) * sin(E), cos(l))

        fun declination(l: Double, b: Double) =
            asin(sin(b) * cos(E) + cos(b) * sin(E) * sin(l))

        fun azimuth(h: Double, phi: Double, dec: Double) =
            atan2(sin(h), cos(h) * sin(phi) - tan(dec) * cos(phi))

        fun altitude(h: Double, phi: Double, dec: Double) =
            asin(sin(phi) * sin(dec) + cos(phi) * cos(dec) * cos(h))

        fun siderealTime(d: Double, lw: Double) = RAD * (280.16 + 360.9856235 * d) - lw

        fun astroRefraction(h: Double): Double {
            val hh = if (h < 0) 0.0 else h
            return 0.0002967 / tan(hh + 0.00312536 / (hh + 0.08901179))
        }

        fun solarMeanAnomaly(d: Double) = RAD * (357.5291 + 0.98560028 * d)

        fun eclipticLongitude(m: Double): Double {
            val c = RAD * (1.9148 * sin(m) + 0.02 * sin(2 * m) + 0.0003 * sin(3 * m))
            return m + c + RAD * 102.9372 + PI
        }

        fun approxTransit(ht: Double, lw: Double, n: Double) = J0 + (ht + lw) / (2 * PI) + n

        fun solarTransitJ(ds: Double, m: Double, l: Double) =
            J2000 + ds + 0.0053 * sin(m) - 0.0069 * sin(2 * l)
    }
}
