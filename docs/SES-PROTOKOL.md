# Ünitenin ses işlemcisi: 0x101 (257)

Kaynak: fabrika ekolayzır uygulaması `com.tw.eq` (TW-ALL.20251126), yalnızca mesaj numaraları. **Bu araçta denenmedi.**

- Kanal: varsayılan `TWUtil()` (modül 0), kimlikler `257, 266`.
- `write(266, 255)`: ünite protokol dizesiyle cevap verir. Tire ile ayrılan 4. parçanın 4. karakteri ses çipidir: `A6939D` → **3 = PT2313** (bu ünite).
  Diğerleri: 6 Rohm, 7 AK7602, 8 AK7604, 9 SI47925, geri kalanı ASP3702. Bunların parametreleri farklıdır; launcher onlara hiçbir şey yazmaz.
- `write(257, 255)`: değerleri sorar. Cevap `byte[]`; her parametre kendi sırasındadır.
- `write(257, sıra, değer)`:

| Sıra | Anlam | Aralık |
| --- | --- | --- |
| 0 | Hazır ses: 0 kullanıcı, 1 normal, 2 caz, 3 pop, 4 klasik, 5 rock, 6 haberler, 7 kentsel, 8 tekno | 0–8 |
| 5 | Loudness | 0 kapalı, 2 açık |
| 6 | Fader (küçük = ön) | 0–18, orta 9 |
| 7 | Balans (küçük = sol) | 0–18, orta 9 |
| 11–22 | 60, 80, 100, 120, 500 Hz, 1, 1.5, 2, 7.5, 10, 12, 15 kHz bantları; yalnızca kullanıcı sesinde | 0–14, orta 7 |

Launcher (`media/UnitSound`) bas, orta ve tiz için bantları dörderli kullanır. PT2313 donanımda yalnızca bas ve tiz ayarına sahiptir; 12 bandın
gerçekte ne kadar etkili olduğu araçta dinlenerek anlaşılacak. Ön/arka ve sol/sağ yönleri de araçta doğrulanmalı.

**Gönderilmez:** aynı uygulamanın kullandığı `40730`, sistemde kabuk komutu çalıştırır; `257, 96` de kullanılmaz.
