# Canlı Manzara

Saate, gerçek havaya ve konumuna göre değişen bir Android canlı duvar kâğıdı.
Tüm görseller kodla çizilir; resim dosyası ya da oyun motoru yoktur.

## Özellikler

- **Gerçek gökyüzü:** güneş ve ay, seçtiğin şehrin konumuna ve saatine göre cihazda hesaplanır
  (gün doğumu, gün batımı, ayın evresi). Gece yıldızlar ve arada bir kayan yıldız.
- **Gerçek hava:** Open-Meteo'dan 30 dakikada bir otomatik güncellenir; bulut, yağmur, şimşekli fırtına,
  kar ve sis. Soğukta renkler maviye döner, 3 °C altında kırağı tutar.
- **Altı sahne:**
  - Doğa manzarası: göl, dağlar, çam ağaçları, akşam ışığı yanan ev
  - İstanbul Boğazı: Ayasofya, Sultanahmet, Galata, Kız Kulesi, Boğaz Köprüsü, vapur ve gemi
  - New York: Manhattan silüeti, Özgürlük Heykeli, Brooklyn Köprüsü
  - Londra: Big Ben (gerçek saati gösterir), London Eye, Tower Bridge
  - Paris: Eiffel Kulesi (gece her saat başı ışıltı), Sacré-Cœur, Seine üzerinde taş köprü
  - Kapadokya: peri bacaları, Erciyes, sabahları sakin havada yükselen sıcak hava balonları
- **Konum:** şehir arayarak seç ya da isteğe bağlı "Konumumu kullan" (yalnızca yaklaşık konum izni).
- **Pil dostu:** yalnızca ekran görünürken çizer; 30/20/12 kare/sn seçeneği, pil tasarrufu modunda kendiliğinden yavaşlar.
- **Test ekranı:** saati, tarihi, sıcaklığı, rüzgârı ve havayı elle değiştirip canlı önizleme.

## Kurulum

1. [Releases](../../releases/latest) sayfasından en son `CanliManzara-…apk` dosyasını telefonuna indir.
2. Dosyayı aç. Telefon bilinmeyen kaynaklardan yüklemeye izin istemek isterse izin ver.
3. Uygulamayı aç, şehrini seç ya da "Konumumu kullan"ı işaretle, sonra **Duvar kâğıdı olarak ayarla**'ya dokun.

Android 8.0 (API 26) ve üstü gerekir.

## Derleme

Kotlin, Android Gradle Plugin 8.7, Gradle 8.11, JDK 17.

```
gradle :app:assembleDebug
```

Her gönderimde GitHub Actions APK'yı derler. `v` ile başlayan bir etiket gönderildiğinde APK otomatik olarak Releases'e eklenir.

## Gizlilik

- Konum izni isteğe bağlıdır ve yalnızca yaklaşık konum istenir; koordinatlar ~1 km'ye yuvarlanır.
- Konum yalnızca hava verisi için Open-Meteo'ya gönderilir. Başka hiçbir yere veri gönderilmez, reklam ya da takip yoktur.

## Teşekkür

Hava verisi: [Open-Meteo.com](https://open-meteo.com/) (CC BY 4.0).
Güneş ve ay hesapları [suncalc](https://github.com/mourner/suncalc) temel alınarak yazılmıştır.

## Lisans

[MIT](LICENSE)
