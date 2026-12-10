package com.duvarkagidi.canli.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import java.util.Locale
import kotlin.math.roundToLong

/**
 * Yaklaşık cihaz konumu (yalnızca ACCESS_COARSE_LOCATION). Google servisleri gerekmez.
 * Koordinatlar ~1 km'ye yuvarlanır.
 */
object DeviceLocation {
    private const val MAX_AGE_MS = 60 * 60_000L
    private const val TIMEOUT_MS = 20_000L

    fun hasPermission(ctx: Context) =
        ctx.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    /** Konumu bulur; sonuç ana iş parçacığında döner (bulunamazsa null). */
    @SuppressLint("MissingPermission")
    fun request(ctx: Context, callback: (Location?) -> Unit) {
        if (!hasPermission(ctx)) { callback(null); return }
        val lm = ctx.getSystemService(LocationManager::class.java)
        if (lm == null) { callback(null); return }
        val providers = lm.getProviders(true)
        if (providers.isEmpty()) { callback(null); return }

        // Önce yakın zamanda bilinen konum
        val recent = providers.mapNotNull { p -> try { lm.getLastKnownLocation(p) } catch (_: Exception) { null } }
            .filter { System.currentTimeMillis() - it.time < MAX_AGE_MS }
            .maxByOrNull { it.time }
        if (recent != null) { callback(recent); return }

        val provider = when {
            LocationManager.NETWORK_PROVIDER in providers -> LocationManager.NETWORK_PROVIDER
            Build.VERSION.SDK_INT >= 31 && LocationManager.FUSED_PROVIDER in providers -> LocationManager.FUSED_PROVIDER
            else -> providers.first()
        }
        val main = Handler(Looper.getMainLooper())
        var done = false
        fun finish(loc: Location?) { if (!done) { done = true; callback(loc) } }
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                lm.getCurrentLocation(provider, null, ctx.mainExecutor) { finish(it) }
            } else {
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) { lm.removeUpdates(this); finish(location) }
                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(p: String?, s: Int, e: android.os.Bundle?) {}
                    override fun onProviderEnabled(p: String) {}
                    override fun onProviderDisabled(p: String) {}
                }
                @Suppress("DEPRECATION")
                lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                main.postDelayed({ lm.removeUpdates(listener) }, TIMEOUT_MS)
            }
        } catch (_: Exception) {
            finish(null)
            return
        }
        main.postDelayed({ finish(null) }, TIMEOUT_MS)
    }

    /** ~1 km hassasiyete yuvarla. */
    fun round(v: Double) = (v * 100.0).roundToLong() / 100.0

    /** Koordinattan yer adı (arka planda çağrılmalı). Bulunamazsa null. */
    fun placeName(ctx: Context, lat: Double, lon: Double): City? {
        if (!Geocoder.isPresent()) return null
        return try {
            @Suppress("DEPRECATION")
            val a = Geocoder(ctx, Locale("tr", "TR")).getFromLocation(lat, lon, 1)?.firstOrNull() ?: return null
            val name = a.locality ?: a.subAdminArea ?: a.adminArea ?: return null
            City(name, a.adminArea ?: "", a.countryName ?: "", lat, lon, "")
        } catch (_: Exception) {
            null
        }
    }
}
