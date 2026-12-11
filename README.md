# Canlı Manzara

Saate, gerçek havaya ve konumuna göre değişen canlı duvar kâğıdı: Android ve bilgisayar (Windows, macOS, Linux).
Tüm görseller kodla çizilir; resim dosyası ya da oyun motoru yoktur.

## Özellikler

- **Gerçek gökyüzü:** güneş ve ay, seçtiğin şehrin konumuna ve saatine göre cihazda hesaplanır
  (gün doğumu, gün batımı, ayın evresi). Gece yıldızlar ve arada bir kayan yıldız.
- **Gerçek hava:** Open-Meteo'dan 30 dakikada bir otomatik güncellenir; bulut, yağmur, şimşekli fırtına,
  kar ve sis. Soğukta renkler maviye döner, 3 °C altında kırağı tutar.
- **Yedi sahne:**
  - Doğa manzarası: göl, dağlar, çam ağaçları, akşam ışığı yanan ev
  - İstanbul Boğazı: Ayasofya, Sultanahmet, Galata, Kız Kulesi, Boğaz Köprüsü, vapur ve gemi
  - New York: Manhattan silüeti, Özgürlük Heykeli, Brooklyn Köprüsü
  - Londra: Big Ben (gerçek saati gösterir), London Eye, Tower Bridge
  - Paris: Eiffel Kulesi (gece her saat başı ışıltı), Sacré-Cœur, Seine üzerinde taş köprü
  - Kapadokya: peri bacaları, Erciyes, sabahları sakin havada yükselen sıcak hava balonları
  - Tren istasyonu: lombozlu eski lokomotif, tabelalı peron, farlarıyla gelip giden tren, karlı gecelerde ışık konileri
- **Konum:** şehir arayarak seç ya da isteğe bağlı "Konumumu kullan" (yalnızca yaklaşık konum izni).
- **Pil dostu:** yalnızca ekran görünürken çizer; 30/20/12 kare/sn seçeneği, pil tasarrufu modunda kendiliğinden yavaşlar.
- **Test ekranı:** saati, tarihi, sıcaklığı, rüzgârı ve havayı elle değiştirip canlı önizleme.

## Kurulum

Tüm dosyalar [Releases](../../releases/latest) sayfasında.

**Android (8.0 ve üstü)**
1. `CanliManzara-…-android.apk` dosyasını telefonuna indir ve aç (bilinmeyen kaynak izni isteyebilir).
2. Uygulamayı aç, şehrini seç ya da "Konumumu kullan"ı işaretle, sonra **Duvar kâğıdı olarak ayarla**'ya dokun.

**Bilgisayar**
- Windows 10/11: `…-windows-kurulum.exe` ile kur ya da `…-windows.zip`'i açıp `CanliManzara.exe`'yi çalıştır.
- macOS (Apple Silicon): `…-macos-apple-silicon.dmg`'yi aç, uygulamayı Uygulamalar'a sürükle. İlk açılışta sağ tık → Aç.
- Linux: `…-linux-amd64.deb` (Ubuntu/Debian) ya da `…-linux-x64.tar.gz`.

Uygulama pencerede canlı çalışır; F11 ya da çift tık tam ekran yapar. **Masaüstü arka planı olarak kullan** işaretlenirse
masaüstü arka planı seçilen aralıkla (1–30 dk) saate ve havaya göre yenilenir; pencere kapatılınca sistem tepsisinde çalışmaya devam eder.
**Bilgisayar açılınca başlat** ile oturum açılışında arka planda başlar.

Dosyalar imzalı olmadığından Windows SmartScreen ("Yine de çalıştır") ya da macOS Gatekeeper uyarısı görülebilir.

## Derleme

Kotlin, Android Gradle Plugin 8.7, Gradle 8.11, JDK 17.

```
gradle :app:assembleDebug                      # Android
gradle -PdesktopOnly :desktop:run              # Bilgisayar (Android SDK gerekmez)
gradle -PdesktopOnly :desktop:preview          # Tüm sahnelerin önizleme resimleri
```

Sahne çizim kodu iki sürümde ortaktır. Masaüstünde `android.graphics` sınıfları
[Skiko](https://github.com/JetBrains/skiko) (Skia) üstünde yeniden tanımlanır (`desktop/src/main/kotlin/android/graphics`).

Her gönderimde GitHub Actions APK'yı derler. `v` ile başlayan bir etiket gönderildiğinde APK otomatik olarak Releases'e eklenir.

## Gizlilik

- Konum izni isteğe bağlıdır ve yalnızca yaklaşık konum istenir; koordinatlar ~1 km'ye yuvarlanır.
- Konum yalnızca hava verisi için Open-Meteo'ya gönderilir. Başka hiçbir yere veri gönderilmez, reklam ya da takip yoktur.

## Teşekkür

Hava verisi: [Open-Meteo.com](https://open-meteo.com/) (CC BY 4.0).
Güneş ve ay hesapları [suncalc](https://github.com/mourner/suncalc) temel alınarak yazılmıştır.

## Lisans

[MIT](LICENSE)
