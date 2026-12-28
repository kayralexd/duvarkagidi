# Canlı Manzara — CLAUDE.md

Proje bağlamı ve teknik hafıza. Bu dosya Claude Code oturumları arasında sürekliliği sağlar.

---

## Projenin amacı

Saate, gerçek hava durumuna ve seçilen şehrin konumuna göre değişen canlı manzara:
- **Android** (8.0+): canlı duvar kâğıdı servisi
- **Masaüstü** (Windows/macOS/Linux): pencerede canlı sahne, isteğe bağlı masaüstü arka planı güncelleme

Tüm görseller kod ile çizilir; resim dosyası veya oyun motoru yoktur. Çizim kütüphanesi Android'de `android.graphics`, masaüstünde Skiko (Skia JVM binding).

---

## Klasör yapısı

```
app/                       Android uygulaması
  src/main/java/com/duvarkagidi/canli/
    MainActivity.kt          Ana ayar ekranı (canlı duvar kâğıdı seçimi, şehir, hava, sahne)
    SceneWallpaperService.kt Canlı duvar kâğıdı servisi
    astro/SunCalc.kt         Güneş/ay açısı ve evre hesabı (suncalc algoritması)
    data/
      City.kt + OpenMeteo.kt Open-Meteo istemcisi (şehir arama + hava verisi)
      CityList.kt            Yerleşik 81 Türkiye ili + ~80 dünya şehri (internet gerektirmez)
      DeviceLocation.kt      GPS/ağ konum alımı (yaklaşık konum izni)
    scene/                   Sahne motoru (Android + masaüstü ortaktır)
      SceneRenderer.kt       Tüm sahneler için ortak katman yönetimi
      SceneState.kt          Sahne girdileri (konum, hava, saat, sahneId)
      SceneId.kt             6 sahne: NATURE, ISTANBUL, NEW_YORK, LONDON, PARIS, CAPPADOCIA
      SkyPalette.kt          Gün rengi hesabı (sabah/öğle/akşam/gece geçişleri)
      WeatherBlend.kt        Hava efekti karışımı (bulut/yağmur/kar/sis yoğunlukları)
      Glow.kt                Işık halesi (Glow) yardımcısı
      effects/               Bulut, sis, yağış, gök olayları (şimşek, kayan yıldız)
      nature/, istanbul/, newyork/, london/, paris/, cappadocia/  Sahneye özgü çizim
    settings/
      AppSettings.kt         SharedPreferences sarmalayıcısı
      SceneConfig.kt         Ayarları SceneState'e aktarır
      TestSettings.kt        Test ekranı ayarları
      WeatherUpdater.kt      30 dk'da bir arka planda hava verisi çeker
    ui/
      CityActivity.kt        Şehir seçme (yerel filtre + çevrimiçi arama)
      SceneActivity.kt       Sahne seçme (canlı önizleme kartları)
      TestActivity.kt        Test ekranı (saat/hava elle ayar)
      PreviewView.kt         Küçük canlı önizleme view'u

desktop/                   Masaüstü uygulaması (JVM + Skiko)
  build.gradle.kts           Ortak sahne kodu app/ kaynaklarından dahil edilir
  src/main/kotlin/
    android/graphics/        android.graphics API'sinin Skia üstündeki karşılığı
    com/duvarkagidi/canli/desktop/
      Main.kt                Swing penceresi, animasyon döngüsü, şehir/sahne/hava UI
      DesktopSettings.kt     Java Preferences ile kalıcı ayarlar
      Platform.kt            OS tespiti, masaüstü arka planı değiştirme, otomatik başlatma
      Preview.kt             Geliştirme aracı: tüm sahneleri JPEG'e döker
      IconArt.kt             Uygulama ikonu (kod ile çizilir)

.github/workflows/build.yml  CI: Android APK + Windows/macOS/Linux paketleme
```

---

## Sahneler

| ID | Etiket | Öne çıkan unsurlar |
|----|--------|-------------------|
| NATURE | Doğa manzarası | Göl, dağlar, çam ağaçları, ev pencere ışığı |
| ISTANBUL | İstanbul Boğazı | Ayasofya, Galata, Kız Kulesi, Boğaz Köprüsü, vapur/gemi |
| NEW_YORK | New York | Manhattan silüeti, Özgürlük Heykeli, Brooklyn Köprüsü |
| LONDON | Londra | Big Ben (gerçek saati gösterir), London Eye, Tower Bridge |
| PARIS | Paris | Eiffel Kulesi (gece saatte bir ışıltı), Sacré-Cœur, Seine |
| CAPPADOCIA | Kapadokya | Peri bacaları, sabah balonları, Erciyes |

Tren istasyonu sahnesi (StationScene) 07c9fa3 commitinde **kaldırıldı** — SceneId.kt ve SceneRenderer.kt'den çıkarıldı ama dosya depoda duruyor (silinmedi).

---

## Android — önemli detaylar

- `minSdk = 26` (Android 8.0), `targetSdk = 35`, `versionName = "0.8.1"`, `versionCode = 11`
- İmza: CI'da `SIGNING_KEYSTORE_B64` gizli ayarından alınan sabit debug anahtarı. Yoksa Android varsayılan debug anahtarı kullanılır. Keystore dosyası depoda **değil**.
- Duvar kâğıdı servisi: `SceneWallpaperService`, yalnızca ekran görünürken çizer.
- Hava verisi: `WeatherUpdater` arka planda 30 dakikada bir günceller; `AppSettings` SharedPreferences'ta saklar.
- Yaklaşık konum izni (`ACCESS_COARSE_LOCATION`), koordinatlar ~1 km yuvarlanır.

---

## Masaüstü — önemli detaylar

- Kotlin JVM, Skiko `0.9.47`, JDK 17.
- `android.graphics` paketi `desktop/src/main/kotlin/android/graphics/Graphics.kt` içinde Skia üstünde **yeniden tanımlanmış**. Ortak sahne kodu bu sayede derlenir.
- Ortak kaynak yolu: `desktop/build.gradle.kts` içinde `srcDir("../app/src/main/java")` ile `scene/`, `astro/`, `data/OpenMeteo.kt`, `data/WeatherCodes.kt`, `data/CityList.kt` dahil edilir.
- Animasyon döngüsü: `Swing Timer(33ms)` → `layer.repaint()`. **`needRender()` değil** — macOS Metal backend'inde `needRender()` display link ile senkronize olmaz, animasyon donuk görünür.
- Ayarlar: `java.util.prefs.Preferences` (Windows: kayıt defteri, macOS/Linux: kullanıcı klasörü).
- Masaüstü arka planı: Windows'ta JNA/user32, macOS'ta `osascript`, Linux'ta `gsettings`/`feh`.
- Otomatik başlatma: macOS'ta LaunchAgent plist, Windows'ta kayıt defteri Run anahtarı.
- macOS paketleme: `jpackage --type dmg`, sürüm numarası `0.` ile başlayamaz — CI'da `1.${VER#0.}` ile dönüştürülür.
- Windows kurulum dosyası: WiX 3 gerekir; CI'da `choco install wixtoolset` ile kurulur, başarısız olursa yalnızca zip yayımlanır.

---

## Ortak sahne motoru — nasıl çalışır

`SceneRenderer.draw(canvas, uptimeMs)` her karede çağrılır:
1. `WeatherBlend.update()` → bulut/yağmur/kar/sis yoğunluklarını yumuşatır
2. `SunCalc.update()` → güneş/ay açısı (saniyede bir)
3. `SkyPalette.compute()` → gökyüzü renkleri
4. Gökyüzü, yıldızlar, ay, güneş çizilir
5. `Scenery.drawBack()` → arka plan (binalar, dağlar)
6. Su ve yansımalar
7. `Scenery.drawFront()` → ön plan
8. Yağış, sis, fırtına efektleri
9. Üst/alt koyulaştırma scrimi

`uptimeMs` kaynağı: Android'de `SystemClock.uptimeMillis()` benzeri değer, masaüstünde `System.nanoTime() / 1_000_000L`.

---

## Şehir seçimi

- **Android**: `CityActivity` — `CityList.search()` ile anlık yerel filtre; "Çevrimiçi ara" butonu `OpenMeteo.searchCity()` çağırır, yerel + online sonuçlar birleştirilir.
- **Masaüstü**: `Main.chooseCity()` aynı mantıkla, Swing `JDialog` içinde.
- `CityList.kt`: 81 Türkiye ili + ~80 büyük dünya şehri. `normalize()` fonksiyonu NFD + Türkçe İ/ı dönüşümü yapar (`İ.lowercase()` JVM'de `i\u0307` döndürdüğü için özel işlem gerekir).

---

## Derleme

**GitHub Actions ile yapılır** — Termux'ta Java/Android SDK yoktur, `./gradlew` çalışmaz.

```
# CI tetiklemek için:
git push                        # master'a push → android + 3 masaüstü job
gh run list --limit 5           # son çalıştırmalar
gh run watch <run-id>           # canlı izle
gh run view <run-id> --log      # hata ayıklama
```

Sürüm çıkmak için: `git tag v0.x.y && git push origin v0.x.y` → Releases otomatik oluşur.

**Araçlar** (Termux'ta çalışanlar): `git`, `gh` (GitHub CLI).

**Komut yazım kuralı**: Çalışma dizini zaten `~/duvarkagidi`; komutlara `cd ~/duvarkagidi &&` ekleme. `git -C` ve `$(...)` subshell kullanma. Düz `git add`, `git commit -m`, `git push`, `gh run ...` yaz.

---

## Geçmişte alınan kararlar

| Karar | Neden |
|-------|-------|
| Ortak sahne kodu `app/` altında, masaüstü `srcDir` ile dahil eder | Kod tekrarını önler; masaüstüne özgü dosya yalnızca `desktop/` altında |
| `android.graphics` Skia üstünde yeniden tanımlandı | Kotlin Multiplatform yerine daha az altyapı; sahne kodu değişmez |
| Open-Meteo (API anahtarsız) | Ücretsiz, ticari sürüm hariç. Üretim kullanımında lisans kontrol edilmeli |
| Yaklaşık konum izni (`COARSE`) | Gizlilik; koordinatlar ~1 km yuvarlanır, yalnızca hava için kullanılır |
| Sabit debug keystore (CI gizlisi) | Güncelleme kurulumu için APK imzası sabit kalmalı; production için ayrı anahtar gerekir |
| `needRender()` korundu (macOS animasyon) | `repaint()` denemesi geri alındı — gerekçe kanıtlanmadı, Mac donanımı yok |
| WiX kurulumu `continue-on-error: true` | WiX yoksa zip yayımlanır, CI başarısız sayılmaz |
| macOS sürüm: `1.${VER#0.}` | `jpackage` `0.x.y` formatını kabul etmez |

---

## Bilinen sorunlar / notlar

- **Mac animasyon — araştırılıyor**: Program *penceresi* animasyonu `needRender()` ile çalışıyor görünüyor. Kullanıcıya donuk gelen kısım *masaüstü arka planı* (intervalBox'ta seçilen sürede kaydedilen sabit JPEG); bu bir animasyon değil. Canlı masaüstü arka planı için NSWindow kCGDesktopWindowLevel yaklaşımı planlanıyor (bkz. aşağıdaki plan başlığı).
- **StationScene.kt** silinmedi, sadece referansı kaldırıldı. Dosya `app/src/.../scene/station/` altında duruyor; ileride temizlenebilir.
- **Hava verisi saat dilimi**: Konum ile seçilen şehrin timezone'u hava verisinden öğrenilir; ilk açılışta timezone boş kalabilir.
- **Masaüstü arka plan — Linux**: `gsettings` (GNOME), `plasma-apply-wallpaperimage` (KDE), `feh` sırayla denenir; desteklenmeyen masaüstü ortamlarında çalışmaz.
- **CityList dünya şehirleri Türkçe isimli**: "Londra", "Şanghay" vb. Çevrimiçi arama ile gelen Open-Meteo sonuçları İngilizce olabilir; label karşılaştırması `name + country` bazlıdır.

---

## Versiyon

`appVersion` iki yerde tutulur: `app/build.gradle.kts` (`versionName`) ve `desktop/build.gradle.kts` (`appVersion`). Sürüm artırımında ikisi de güncellenmeli.
