# Canlı Duvar Kâğıdı: Claude Code Görev Planı

## Görev
Android için canlı duvar kâğıdı uygulaması yap. Manzara; saate, güneşin konumuna ve hava durumuna göre değişsin, gerçek atmosfer hissi versin. Tüm kodu, çizimleri ve animasyonları sen yap. Ben kod yazmayacağım, sadece APK'yı deneyip geri bildirim vereceğim.

## Teknik kararlar
- Kotlin, `WallpaperService`, Canvas (`lockHardwareCanvas`), minSdk 26.
- Oyun motoru ve ağır kütüphane yok.
- Hazır görsel yok: her şey kodla çizilecek (Path, gradient, parçacık).
- Hava durumu: Open-Meteo (API anahtarı gerektirmez). Ücretsiz sürümü ticari kullanıma kapalıdır; yayınlamadan önce koşullarını kontrol et.
- Konum: ayarlarda şehir arama (Open-Meteo geocoding). İsteğe bağlı "Konumumu kullan" seçeneği: yalnızca yaklaşık konum izni istenir; izin verilmezse şehir seçimi aynen çalışır.
- Güneş konumu, gün doğumu ve batımı cihazda hesaplanacak.
- Derleme: Ben Android tablette Termux kullanıyorum. Önce ortamı kontrol et. APK yerelde sorunsuz derlenmiyorsa GitHub Actions ile derle ve bana indirme adımlarını anlat.

## Görsel tasarım
Sade, katmanlı, düz renkli illüstrasyon. Dikey ekran.
- Katmanlar (arkadan öne): gökyüzü, yıldızlar, güneş/ay, uzak bulutlar, uzak dağlar, yakın tepeler, göl, ön planda ağaçlar ve küçük bir ev.
- Gökyüzü renkleri güneş yüksekliğine göre yumuşak geçsin: gece, şafak, gündüz, altın saat, alacakaranlık.
- Güneş gerçek konumuna göre yay çizsin; gece ay çıksın.
- Dağlar, ağaçlar ve su da ışığa göre renk değiştirsin.
- Üstteki saat ve alttaki ikonlar okunabilir kalsın.
- Ev, göl ve dağlar ana ekran ikonlarının arkasında kaybolmasın; güneş ve ay ekranın üst yarısında görünsün.
- Tablet yan çevrilince (yatay ekran) de manzara düzgün dursun.

## Sıcaklık
- Sıcaklık görünüme yansısın: hava soğudukça renkler daha soğuk ve mavimsi olsun.
- 3°C altında yerde ve ağaçlarda hafif kırağı görünsün.
- Kar yalnızca gerçekten kar yağıyorsa yağsın (sadece soğuk diye kar yağmasın).

## Animasyonlar
- Bulutlar rüzgâr hızına göre kaysın, ağaçlar hafif sallansın.
- Yıldızlar kırpışsın, göl yansıması dalgalansın.
- Yağmur: damlalar ve göldeki halkalar. Kar: salınarak düşen taneler.
- Fırtına: seyrek, yumuşak şimşek (göz yormasın). Sis: kayan yarı saydam katmanlar.
- Akşam evin ışığı yansın, açık gecelerde arada yıldız kaysın.
- Hava değişimleri birkaç saniyelik geçişle olsun.

## Performans
- Sadece ekran görünürken çiz, en fazla 30 FPS. Ayarlardan akıcılık seçilebilir (30/20/12 kare/sn); pil tasarrufu modunda en fazla 12.
- Güneş/ay konumu saniyede bir hesaplanır.
- Çizim döngüsünde nesne oluşturma.
- Havayı 30-60 dakikada bir yenile; internet yoksa son veriyi, o da yoksa açık havayı kullan.

## Aşamalar
Her aşamanın sonunda APK ver ve onayımı bekle.
1. Boş canlı duvar kâğıdı kurulup çalışsın.
2. Manzara ve saate göre gökyüzü, güneş, ay.
3. **Test ekranı:** saat kaydırıcısı, hava durumu seçici, canlı önizleme.
4. Hava efektleri ve animasyonlar.
5. Gerçek hava verisi ve şehir seçimi.
6. **Sahne seçimi:** mevcut doğa manzarasının yanına İstanbul Boğazı, New York ve Londra sahneleri. Hepsinde saat ve hava efektleri çalışsın; ayarlardan küçük önizlemeyle seçilebilsin. Önce yalnızca İstanbul yapılır, onaylanırsa New York ve Londra'ya geçilir.
7. Pil ve performans iyileştirmesi, ikon, son rötuşlar. Ek sahneler: Paris (Eiffel ışıltısı) ve Kapadokya (peri bacaları, sabah balonları).

## Çalışma şekli
- Önce kısaca açıkla, sonra kodu yaz.
- Çizimi, hesaplamayı ve veri çekmeyi ayrı dosyalarda tut.
- Her aşamada git commit at.
- Hata olursa logu benden istemeden önce kendin kontrol etmeyi dene.
