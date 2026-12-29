package com.duvarkagidi.canli.scene

/**
 * Sahneyi belirleyen girdiler. Şimdilik sabit varsayılanlar;
 * 3. aşamada test ekranı, 5. aşamada gerçek hava verisi bunları değiştirecek.
 */
class SceneState {
    /** Varsayılan konum: İstanbul (şehir seçimi 5. aşamada gelecek). */
    @Volatile var latitude = 41.01
    @Volatile var longitude = 28.98

    /** Hava sıcaklığı (°C). Veri gelene kadar ılık kabul edilir. */
    @Volatile var temperatureC = 15f

    /** Hava durumu (gerçek veri 5. aşamada). */
    @Volatile var weather = Weather.CLEAR

    /** Rüzgâr hızı (km/sa); bulutların ve ağaçların hareketini belirler. */
    @Volatile var windKmh = 10f

    /** Seçili şehrin saat dilimi (yerel saat gösterimi için) */
    @Volatile var timeZone: java.util.TimeZone = java.util.TimeZone.getDefault()

    /** Gösterilen sahne */
    @Volatile var sceneId = SceneId.NATURE

    /** Sabit bir zamanı göstermek için (test ekranı). -1 = gerçek zaman. */
    @Volatile var timeOverrideMs = -1L

    /** İthaf yazısı ("Tuğçe hocama") duvar kâğıdında gösterilsin mi */
    @Volatile var showDedication = true

    /** Navigation bar + dock yüksekliği (px); yazı bunun üstüne çizilir */
    @Volatile var navBarHeightPx = 0

    /** İthaf yazısı piksel boyutu; 0 = SceneRenderer varsayılanı */
    @Volatile var dedicationTextSizePx = 0f

    /** Test ekranındaki "Sürpriz göster" düğmesi bunu artırır; renderer sıradaki sürprizi başlatır */
    @Volatile var surpriseRequests = 0

    fun currentTimeMs(): Long =
        if (timeOverrideMs >= 0) timeOverrideMs else System.currentTimeMillis()
}
