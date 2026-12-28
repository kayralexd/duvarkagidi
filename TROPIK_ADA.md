# Tropik Ada — Sahne Düzeni (v2)

Tarih: 2026-12-28

---

## Genel Yerleşim

Ekran üçe ayrılır: gökyüzü (üst ~%38), su (orta), kumsal+ön plan (alt ~%38).

| Alan | Ekranın kaçta kaçı (portrait) |
|------|-------------------------------|
| Ufuk çizgisi (`horizonY`) | height × 0.38 |
| Suyun alt kenarı (`waterBottom`) | height × 0.62 |
| Yatay modda | 0.36 / 0.60 (daha geniş kumsal) |

---

## Su Renk Katmanı

12 yatay şerit, `horizonY`'den `waterBottom`'a:
- Üst: koyu mavi `rgb(10, 60, 120)`, düşük alpha
- Alt: parlak türkuaz `rgb(90, 225, 215)`, yüksek alpha
- Gündüz overlay alpha ≈ 0.55, gece ≈ 0.35

---

## Statik Arka Plan

- **Uzak ada**: sağ üst köşe; küçük palmiye silueti ile.

---

## Iskele (Orta)

- Başlangıç: `width × 0.45`, bitiş: `width × 0.72`
- `pierY`: ufuktan itibaren suyun %6'sı kadar aşağıda (su yüzeyine yakın)
- Sonunda mini deniz feneri + bağlı küçük kayık
- Stilt derinliği düzeltildi: `(waterBottom - pierY) + minDim × 0.015`
- Gece: büyük ışık halesi (`minDim × 0.12`)

---

## Bungalovlar (Sağ Kumsal)

- Konumlar: `width × [0.62, 0.78, 0.88]`
- **Su üstünde değil**, kumsal üstünde kısa ahşap ayaklar üzerinde
- Portrait: 2 bungalov, yatay: 3 bungalov
- **Çatı**: sazdan, 3 katmanlı (kalın görünüm); çatı alt kenarı tam duvar tepesinde
- Veranda + merdiven + kapı + pencere
- Gece: pencere halesi `minDim × 0.18`, veranda feneri `minDim × 0.15`
- Su üzerinde sıcak turuncu şerit yansıma

---

## Sol Palmiyeler + Hamak

- 2 büyük palmiye: `width × 0.14` ve `width × 0.27`
- 9 yaprak (dönüşümlü iki yeşil ton), tırtıklı kenar dokusu
- Aralarında sallanan hamak (sabit konum hesaplı)
- Gece: yaprak uçlarında ışık zinciri noktaları

---

## Şemsiye + Şezlonglar (Ön Plan Merkez-Sol)

- Şemsiye merkezi: `width × 0.38`, büyük hasır kubbe (`umR = minDim × 0.095`)
- Alt kenarında saçak (fringe) çizgileri
- 2 şezlong (v1'in 2.5×'i): koyu ahşap iskelet, beyaz-türkuaz çizgili minder, yastık
- Yanda küçük masa + hindistan cevizi içeceği
- Şemsiye, şezlong ve bungalov altlarında yarı saydam kum gölgesi

---

## Olaylar (Events)

| ID | Olay | Süre |
|----|------|------|
| 1 | Yunus somurtası (sağdan sola, zirve ~90° dönüş, 2. yunus 0.4s gecikmeli) | 3.5 s |
| 2 | Zıplayan balık | 2.2 s |
| 3 | Balık sürüsü (12 balık) | 10 s |
| 4 | Kaplumbağa | 16 s |
| 5 | Yengeç (kumsal) | 5.5 s |
| 6 | Yelkenli + martılar | 26 s |

---

## Gece Modu

- Bungalov pencere ışığı + veranda fenerı + iskele feneri: büyük Glow halesi
- Palmiye yaprak uçlarında sarı ışık zinciri noktaları
- Su üzerinde bungalov aydınlatmasının sıcak turuncu şerit yansıması
- Su renk şeritleri gece versiyonuna geçer (koyu mavi-yeşil)

---

## Notlar

- Kar/kırağı efekti yok (tropik sahne)
- `splitBack = true` → statik arka plan önbelleklenir
- Konumlar `updateEvents()`'ta güncellenir, `draw*` içinde değil
