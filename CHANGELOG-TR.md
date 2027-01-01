# Sürüm notları / Release notes (TR)

Bu fork (burakhank6078/TheCarLauncherTRTW), LazarC11/TheCarLauncher projesinin VW Golf 7 (MQB) ve TW
platformlu (Allwinner A133) head unit için uyarlanmış halidir. Her yayında yeni özellikler bu dosyanın
en üstüne eklenir; GitHub sürüm sayfası bu en üst bölümü gösterir.

## Yayın sonrası kontrol listesi
1. `git fetch upstream && git merge upstream/main`
2. `powershell -ExecutionPolicy Bypass -File tools/check-translations.ps1` — eksik Türkçe metinleri listeler
3. Eksikleri `app/src/main/java/com/thecarlauncher/mib/Tr.java` içine ekle
4. Aşağıya yeni sürümün bültenini (yeni özellikler + düzeltmeler) Türkçe yaz
5. Commit

---

## 1 Ocak 2027 – v2.13
**v2.13: gösterge ekranı (MFD) tanısı**

Derlendi ve birim testlerinden geçti; **araçta henüz denenmedi**.

- Yeni sayfa **Gösterge ekranı (MFD) tanısı** (Canbus test senaryosunun hemen üstünde): ünitenin bildirdiği etkin kaynak, aracın şarkı
  adını destekleyip desteklemediği ve son 10 kaynak değişikliği. Yalnızca sorar, hiçbir şeyi değiştirmez.
- Amaç: radyo dışında MFD'de neden "Audio off" ya da "Track 1" yazdığını bulmak. Bu sürüm sorunu kendi başına düzeltmez.

**English**
- New page "Instrument display check": the source the unit reports, whether the car takes song text, and the last source changes. Read only;
  it is there to find out why the instrument display says "Audio off" or "Track 1". **Not tried in the car yet.**

---

## 1 Ocak 2027 – v2.12
**v2.12: farlara göre parlaklık ayarlanabilir**

Derlendi ve birim testlerinden geçti; **araçta henüz denenmedi**. Ayarlara dokunulmazsa davranış öncekiyle aynı.

- Ayarlar → Ekran → **Farlara göre parlaklık**:
  - **Açık / kapalı**: kapalıyken farlar ne olursa olsun tek parlaklık kullanılır.
  - **Farlar yanınca bekle** ve **Farlar sönünce bekle**: hemen, 2, 4, 10, 20 veya 60 saniye (ayrı ayrı).
  - **Geçiş süresi**: hemen, 1, 3 veya 5 saniyede yumuşak geçiş.
  - **Farlar şu an**: launcher'ın farları nasıl gördüğü (açık / kapalı / bilinmiyor).
- Parlaklık artık %5'lik adımlarla değişir.
- Ünitenin kendi aydınlatması kullanılırken geçişi ünite yapar; bekleme ve geçiş süresi yalnızca launcher'ın karartmasında geçerlidir.

**English**
- Setup → Screen → Brightness by the headlights: on or off (one brightness), separate waiting times for the headlights coming on and
  going off, a gradual change, and what the launcher knows of the headlights. Steps of 5 %. Defaults as before. **Not tried in the car yet.**

---

## 26 Aralık 2026 – v2.11
**v2.11: "Telefonunuzu unutmayın"**

Derlendi ve birim testlerinden geçti; **araçta henüz denenmedi**.

- Kontak kapanınca MIB 3'teki gibi **"Telefonunuzu unutmayın"** penceresi; yolculuk özeti (mesafe, süre, hız, tüketim, sürüş puanı) aynı
  pencerede altında. Kısa yolculukta özet yoksa yalnızca hatırlatma görünür.
- Ayarlar → Araç → **Telefon hatırlatması**: Her zaman / Telefon bağlıysa / Kapalı.

**English**
- When the ignition goes off: "Don't forget your phone", as on MIB 3, with the trip summary below it in the same pop-up. Setup → Vehicle →
  Phone reminder: always, if a phone is connected, or off. **Not tried in the car yet.**

---

## 26 Aralık 2026 – v2.10
**v2.10: akü ve triger kaydı; v2 serisi ana dalda**

Bu sürümle v2'den beri yapılanlar `main` dalına geçti. Öykünücüde komple test edildi (113 kontrol, build 60'ın üzerine kurulum, rastgele
dokunuş): hata, çökme ve donma yok. Araçta sonuç vermeyen ve tekrar denenecek konular README'de
["Başarısız denemeler ve tekrar denenecekler"](README.md#başarısız-denemeler-ve-tekrar-denenecekler) başlığı altında.

- Araç → **Bakım** sayfasında iki yeni satır: **Akü değişim tarihi** (yanında kaç aylık olduğu) ve **Triger değişimi** (km; kilometre
  girilmişse değişimden beri gidilen yol). Yalnızca kayıttır, uyarı vermez. Ayar yedeğine de girer.

**English**
- The v2 series is now on `main`; full test on the emulator without faults. What failed in the car and will be tried again is listed in the README.
- Vehicle → Service: the date the battery was replaced (with its age) and the odometer at the last timing belt change (with the distance
  driven since). Records only, no reminders.

---

## 26 Aralık 2026 – v2.9
**v2.9: eski ambiyans geri geldi, OBD rafa kalktı**

Derlendi ve birim testlerinden geçti; **araçta henüz denenmedi**.

- **Ambiyans şeridi** v2 öncesindeki son sürümün (build 60) haline döndü. Farları izleyecek bölgeyi seçme satırı kalktı.
- **ELM327 OBD-II adaptörü, motor sayfaları ve DPF denemesi** kapatıldı: menüde görünmez, bağlantı kurulmaz. Ünitenin kendi araç verisi
  (hız, devir, akü, kapılar, farlar) çalışmaya devam eder.

**English**
- The ambient strip works again as in build 60, the last one before v2; the choice of the zones that follow the headlights is gone.
- The ELM327 OBD-II adapter, the engine pages and the DPF test are laid aside: no menu entry, no connection. **Not tried in the car yet.**

---

## 26 Aralık 2026 – v2.8
**v2.8: ambiyans şeridi (araç testinde bulunanlar)**

Araç testinde Bluetooth müziği, USB, radyo ve ünitenin ses işlemcisi sorunsuz çalıştı. Aşağıdakiler derlendi ve birim testlerinden geçti;
**araçta henüz denenmedi**.

- **Renk değişince parlama:** launcher her renk değişiminde parlaklığı da yeniden gönderiyordu; bu komut 1. bölgeyi bir an 2. bölgenin
  parlaklığına çıkarıyordu. Artık yalnızca değişen ayar gönderilir. 2. bölgenin parlaklığı değişirken kısa bir parlama yine olabilir.
- **Farları izleme:** OBD verisi far bilgisini vermiyorsa ünitenin kendi gece modu kullanılır (ekran parlaklığında olduğu gibi).
- **OBD hata kodları ve DPF denemesi:** önce aracın o anda cevap verdiği kontrol edilir, bağlantı türü adaptörün sayısal cevabından da
  okunur, bazı kopya adaptörlerin farklı yazdığı cevaplar anlaşılır. Yine olmazsa sayfada **"Adaptörün yanıtı"** satırları çıkar. Yalnızca okuma yapılır.
- Ayarlar → Ambiyans şeridi sayfasında **"Farlar şu an"** ve **"Şeride şu an giden"** satırları.

**English**
- Ambient strip: a new colour no longer sends the levels again, which made Zone 1 flash; only what changed goes out.
- The strip follows the unit's own day / night mode when the OBD data has no headlight flag; the page shows what the headlights and the strip's
  levels are now.
- OBD-II fault codes and DPF test: the car is checked first, more copies of the adapter are understood, and its replies are shown when it
  still fails. **Not tried in the car yet.**

---

## 26 Aralık 2026 – v2.7
**v2.7: medya ekranında süre çubuğu ve albüm kapağı**

Ünitenin ses işlemcisi (v2.5) araçta denendi ve çalışıyor. Aşağıdaki düzeltmeler derlendi ve birim testlerinden geçti;
**araçta henüz denenmedi**.

- **Süre çubuğu (Bluetooth):** ünitenin Bluetooth uygulaması süreyi bildirmezse, hep aynı değeri verirse ya da önceki şarkınınkini
  bırakırsa launcher süreyi kendisi sayar; yeni şarkıda sıfırdan başlar, duraklatınca durur.
- Bildirilen uzunluk şarkıya uymuyorsa yanlış kalan süre yerine "--:--" görünür; saniye cinsinden gelen uzunluk doğru okunur.
- Ünitenin Bluetooth uygulaması birden çok oturum açtığında, son haber veren oturum hemen izlenir.
- **Albüm kapağı:** internet o an yoksa arama 10 dakika yerine 30 saniye sonra yeniden denenir. Kendi kapağı olmayan USB şarkılarında da
  (sanatçı adı varsa) kapak internetten aranır. Kapak araması için ünitenin internete bağlı olması gerekir.
- Tanılama kaydına, Bluetooth uygulamasının süre ve kapak için ne bildirdiği eklendi (şarkı adı yazılmaz).

**English**
- The unit's sound processor (v2.5) was tried in the car and works.
- Bluetooth songs: the launcher counts the time itself when the unit's Bluetooth app reports none, a stuck one or the last song's; a length that
  does not fit the song is no longer shown. Of several sessions of that app the one with the latest news is followed at once.
- Covers: a lookup that failed for lack of internet is repeated after 30 seconds; USB songs without a picture are looked up too.
  **Not tried in the car yet.**

---

## 25 Aralık 2026 – v2.6
**v2.6: motor sayfası ve DPF sorgu denemesi (OBD-II adaptörü ile)**

Kod derlendi ve birim testlerinden geçti; **araçta henüz denenmedi**. Yeni sayfalar yalnızca ELM327 adaptörü açıkken görünür; adaptör
kapalıyken launcher v2.5'teki gibi çalışır.

- **Yakıt türü** (Ayarlar → Araç → OBD-II adaptörü): Otomatik / Benzin / Dizel. Otomatikte araç yakıtını bildirirse o kullanılır.
- **Motor sayfası** (Araç ekranı): motorun soğuk / ısınıyor / sıcak durumu, su, yağ, egzoz ve emme havası sıcaklığı, turbo basıncı, motor
  yükü, yakıt seviyesi ve motor arıza lambası. Aracın vermediği değerde "–" görünür. Ek değerler yalnızca bu sayfa açıkken sorulur.
- **Motor kontrolü sayfası:** siz basınca kayıtlı hata kodlarını okur. Kod silme yoktur.
- **DPF sorgu denemesi** (yalnızca dizelde): başka VAG dizellerinden bilinen on okuma sorgusunu birer kez dener. Bu araçta doğrulanmadıkları
  için gram ya da yüzde gösterilmez; ham cevaplar ekranda ve tanılama kaydında yer alır. Asıl DPF sayfası bu sonuçlara göre yapılacak.
- Araca hiçbir şey yazılmaz, rejenerasyon başlatılmaz.

**English**
- With the ELM327 adapter on: a fuel type setting, an Engine page (warm-up state, temperatures, boost, load, warning lamp) and an Engine check
  page that reads the stored fault codes on a key press.
- For diesels, a test of ten particulate filter reads known from other VAG diesels. They are not confirmed for this car, so the raw answers are
  shown and recorded. Read only; nothing is cleared, written or started. **Not tried in the car yet.**

---

## 25 Aralık 2026 – v2.5
**v2.5: ünitenin kendi ses işlemcisi (kapalı gelir)**

Kod derlendi ve birim testlerinden geçti; **araçta henüz denenmedi**. v2.4'teki düzeltmelerin tamamını içerir.

- **Ayarlar → Medya → Ünitenin ses işlemcisi:** açılırsa ton ayarını Android yerine ünitenin kendi ses çipi (PT2313) yapar; bu yüzden
  radyo, Bluetooth ve USB dahil bütün kaynakları etkilemesi beklenir. Komutlar fabrika ekolayzır uygulamasındakilerle aynıdır.
- **Yeni ayarlar:** 9 hazır ses, balans, fader ve loudness. Bas / orta / tiz sayfasının görünümü aynıdır; bu modda −7 ile +7 arasında çalışır.
- **Güvenli tarafta:** kapalıyken ve açılışta üniteye hiçbir şey gönderilmez. Açıkken önce ünitedeki değerler okunur, yalnızca siz bir
  ayara dokununca komut gider. Ünite cevap vermezse ya da çipi farklıysa Android'in ton ayarı kullanılmaya devam eder.
- Çip ses ayarını yaparken Android'in ekolayzırı devre dışı kalır; ses iki kez işlenmez.
- "Üniteye komut göndermeye izin ver" açık olmalı.

**English**
- Setup → Media → The unit's sound processor (off by default): the tone is done by the unit's own sound chip (PT2313) with the messages of the
  factory equalizer, so it should reach every source. Adds nine presets, balance, fader and loudness; bass / mid / treble keep their page.
- Nothing is sent while it is off or at start-up. The unit is asked first and only changed on a key press; without an answer, or with another
  chip, Android's equalizer goes on as before. **Not tried in the car yet.**

---

## 25 Aralık 2026 – v2.4
**v2.4: v2 öncesindeki kararlılık**

v2 öncesi son sürüm (build 60) ile bugünkü kod karşılaştırıldı. Kod derlendi ve birim testlerinden geçti; **araçta henüz denenmedi**.

- **Önceki / sonraki tuşları:** v2'den beri ünite "kaynak radyo" dediğinde bu tuşlar radyoda istasyon araması başlatabiliyordu. Artık yalnızca
  radyo launcher'dan açıldıysa radyoya gider; fabrika uygulamasının ya da ünitenin açtığı radyoya v2 öncesindeki gibi karışılmaz.
- **USB müzik** başlarken üniteye "radyodan çık" komutu da yalnızca radyoyu launcher açtıysa gönderilir.
- **Açılış:** ünitenin radyo / aydınlatma kanalı açılışta kurulmaz; Radyo sayfası ya da Ayarlar → Ekran açılınca kurulur.

**English**
- Since v2 the previous / next keys could start a station search whenever the unit said its source is the radio. Now they reach the radio only
  when it was switched on in the launcher, and only then is the unit told to leave it for USB music.
- The unit's radio / backlight channel is no longer opened at start-up, only by the Radio page and Setup → Screen. **Not tried in the car yet.**

---

## 25 Aralık 2026 – v2.3
**v2.3: ünitenin kendi ekran aydınlatması ve Bluetooth kanalı**

Kod derlendi ve birim testlerinden geçti; **araçta henüz denenmedi**. v2.2'deki düzeltmelerin tamamını içerir.

- **Ekran parlaklığı (Ayarlar → Ekran):** launcher üniteye gündüz ve gece parlaklığını sorar (mesaj 516). Ünite cevap verirse artı / eksi
  tuşları doğrudan ünitenin aydınlatmasını değiştirir. Cevap gelmezse hiçbir şey yazılmaz ve v2.2'deki görüntü karartma sürer.
  Değişiklik tutmazsa launcher da karartmaya döner. "Üniteye komut göndermeye izin ver" açık olmalı.
- **Far bilgisi:** OBD verisi yoksa ekran parlaklığı için ünitenin kendi gece modu kullanılır.
- **Bluetooth:** fabrika Bluetooth uygulaması varken launcher ünitenin Bluetooth kanalını artık hiç açmaz. v2'den beri bu kanalı dinlemek
  mesajları fabrika uygulamasından alabiliyordu; "önceki şarkı" ve susan müzik sorununun en olası nedeni bu.
- **Telefon eşleştirme** bu yüzden yeniden fabrika uygulamasından yapılır (Ayarlar → Bluetooth ses → Fabrika Bluetooth uygulaması).
- Fabrika uygulamasının geride bıraktığı eski müzik oturumları artık yanıltmaz; en son değişen oturum izlenir.
- Kaynak: [rriley/car-launcher](https://github.com/rriley/car-launcher) projesinin T13 ünite notları; kodu kullanılmadı.

**English**
- Screen brightness: the unit is asked for its own day and night values (message 516) and, once it has answered, they are changed
  directly; without an answer the picture is darkened as in v2.2.
- The launcher no longer opens the unit's Bluetooth channel while the factory Bluetooth app is there, as listening takes that app's
  messages away. Phones are paired in the factory app again. **Not tried in the car yet.**

---

## 25 Aralık 2026 – v2.2
**v2.2: araç testinde bulunan hatalar**

Kod derlendi ve birim testlerinden geçti; düzeltmeler **araçta henüz denenmedi**.

**Düzeltilenler**
- **Bluetooth müzik ve USB'de sesin kesilmesi:** v2'den beri müzik tuşları ünitenin Bluetooth modülüne doğrudan gidiyor ve ses kaynağı
  da oradan değiştiriliyordu. Fabrika Bluetooth uygulaması varken müzik artık yeniden onun üzerinden yürür; v2 öncesindeki yol budur.
  Telefon arama ve eşleştirme launcher'da kalır. USB seçilince telefon duraklatılır ve kaynağı geri alamaz.
- **Kısılan ses:** başka bir uygulama sesi kısıp geri vermezse launcher'ın kendi müziği 20 saniye sonra eski seviyesine döner.
- **Direksiyon sonraki / önceki (USB müzik):** ünitenin tuş mesajı gelip Android'in medya tuşu gelmezse şarkıyı launcher değiştirir. OBD
  verisi açık olmalı. Bluetooth'ta tuşu fabrika uygulaması işler.
- **Ambiyans şeridi:** iki parlaklık komutu artık birlikte gönderilir. Araçtaki davranışa göre her komut tek bölgeye ulaşıyordu; bölge 1 bu
  yüzden farları izlemiyor, bölge 2 elle ayarlanamıyordu.
- **Ekran parlaklığı:** ünite Android'in parlaklık ayarını dikkate almıyor. Launcher artık görüntüyü kendisi karartır. %100 ünitenin kendi
  parlaklığıdır, daha parlak olmaz.

**Yenilikler ve değişenler**
- **Farlar açık ve kapalıyken ayrı parlaklık** (Ayarlar → Ekran); otomatik parlaklık satırı kalktı. Diğer uygulamaların da kararması için
  "Diğer uygulamaların üzerinde göster" izni gerekir. Geri görüş kamerası da kararabilir; en düşük değer bu yüzden %20'dir.
- **Farları izleyen bölgeler** (Ayarlar → Ambiyans şeridi): iki bölge, yalnızca 1 ya da yalnızca 2.
- **Ayarlar** başlıksız tek liste ve ana projedeki MIB sırasında; bu fork'un sayfaları en altta.
- Medyada **albüm adı** gösterilmez.

**Kaldırılanlar:** Start-Stop ve konser salonu efekti.

**English**
- Bluetooth music goes through the factory Bluetooth app again, as before v2: the direct route left the car without music, USB included.
- Both strip brightness commands are always sent, since each reached only one zone; choose which zones follow the headlights.
- Screen brightness darkens the picture itself, with separate values for the headlights on and off.
- Setup is one plain list in the original order; the album name, start-stop and the concert hall effect are gone.
- Steering wheel next / previous falls back to the unit's own key message for USB music. **Not tried in the car yet.**

---

## 23 Aralık 2026 – v2.1 (deneme)
**Start-Stop'u ekrandan ve otomatik kapatma: araçta henüz denenmedi**

- **Ayarlar → Aracın kendi ayarları → Start-Stop:** aracın bildirdiği durum görünür, dokununca açılır ya da kapanır.
- **Motor her çalıştığında kapat** (kapalı gelir): motor 5 saniye çalıştıktan sonra araca durumu sorar, yalnızca açıksa tek bir kapatma
  komutu gönderir ve sonucu yeniden sorar. Elle geri açarsanız karışmaz. Motor dururken komut göndermez.
- İkisi için de "Üniteye komut göndermeye izin ver", otomatik kapatma için ayrıca "Yolculuk verilerini OBD'den al" açık olmalı.
- Komut bilgisi, fabrika uygulamasının Golf 7 / Hiworld sürümünü (114) inceleyen
  [android-start-stop](https://github.com/lleirborras/android-start-stop) projesinden alındı; kodu kullanılmadı.
- Geri kalan her şey v2 ile aynı.

**English**
- **Start-stop page** (Setup → Car's own settings → Start-stop): shows the state the car reports and switches it from the screen.
- **Turn off at every engine start** (off by default): asks the car first and sends a single "off" only if start-stop is on.
- Experimental, **not tried in a car yet**. Everything else is the same as v2.

---

## 23 Aralık 2026 – v2
**v2: ana projenin 4.21.2 sürümüyle birleştirme**

Bu fork'un sürümleri artık ayrı numaralanıyor: bu sürümün adı **v2**.

Uygulamanın yeni tabanı ana projenin güncel sürümü; bu fork'un araç özelliklerinin tamamı üzerinde duruyor. Kod derlendi ve
birim testlerinden geçti, **araçta henüz denenmedi**. Uygulamanın adı ana projede olduğu gibi artık **MibDroid**.

**Test sonrası düzeltmeler**
- **Bluetooth:** telefonda müzik zaten çalarken Bluetooth'a geçince müzik artık durmuyor.
- **Araç durumu:** birkaç uyarı aynı anda gelince liste tuşların arkasında kalmıyor; sığmayan satırlar kaydırılarak görülür.
- Hız metinlerindeki yanlış "km/s" birimi düzeltildi.

**Ana projeden gelen yenilikler**
- **TW ünitede radyo ve Bluetooth, fabrika uygulaması açılmadan:** Ayarlar → Araç → "Üniteye komut göndermeye izin ver" açıkken Radyo
  ekranı radyoyu doğrudan başlatır; Bluetooth müzikte şarkı, süre ve tuşlar ünitenin modülünden gelir, telefonlar launcher'ın kendi
  sayfasından aranır, eşleştirilir ve bağlanır. İzin kapalıyken her şey eskisi gibidir: radyoyu ve telefonu fabrika uygulamaları yönetir.
- **İnternet radyosu** (Ayarlar → Radyo → Radyo kaynağı): ülke seçimi, arama ve kayıtlı istasyonlar.
- **Medya:** müzik videoları, müzik klasörü seçimi, tekrar ve karışık çalma tuşları, fabrika görünümlü Kaynak penceresi.
- **Fabrika MIB grafikleri**, görünüm (skin) seçimi, sayfa animasyonları ve açılış ekranı (resim ya da video).
- **MENU:** sınırsız favori, Favoriler klasörü, MIB tarzında uygulama simgeleri; Uygulamalar artık liste.
- **Başlangıç bağlantıları:** açılışta Bluetooth, Wi-Fi ve CarPlay / Android Auto. Kapalı gelir.
- **Bakım aralıkları** ayarlanabilir; yağ, bakım, muayene, lastik ve yakıt hatırlatmaları üst bantta gösterilir.
- Navigasyon tuşu için başka bir uygulama seçilebilir; ilk kurulumda **kurulum yardımcısı** açılır.
- TW ünitelerde USB okunurken ekranın donması giderildi.
- 26 dil. Türkçede önce bu fork'un `Tr.java` tablosu kullanılır; 247 yeni metin eklendi.

**Bu fork'a özel kararlar**
- **Yazılım güncelleme** ana projeye değil bu depoya bakar ve yalnızca `main` dalının sürümlerini önerir. Diğer dallar test sürümüdür.
- Cihaz raporu ve fabrika uygulamaları kimseye gönderilmez: derlemede gönderme anahtarı yok. Rapor yalnızca üniteye kaydedilir.
- Dış sıcaklık (hava durumu) kaldırılmış olarak kaldı.
- Ünitedeki tüm kayıtlı istasyonların üzerine yazan "otomatik kaydet" komutu engellendi.
- İndirilecek dosyanın adı artık **TheCarLauncher_tw.apk**.

**Araçta denenecekler:** komut izni açıkken radyonun açılıp kapanması; radyodan USB'ye ve Bluetooth'a geçiş; Bluetooth'ta şarkı adı ve
tuşlar; telefon eşleştirme; direksiyon tuşlarının istasyonu bir kez mi iki kez mi atlattığı.

**English**
- Now based on version 4.21.2 of the original project, with this fork's car features on top. **Not tried in the car yet.**
- With commands allowed, radio and Bluetooth work without opening the factory apps; phones are paired from the launcher.
- Internet radio, music videos, repeat and shuffle, skins, boot screen, start-up connections, adjustable service intervals,
  unlimited MENU favourites, setup assistant, 26 languages.
- Fixed: playing music stopped when Bluetooth was chosen; a long Vehicle status list ran behind the buttons; "km/s" in Turkish texts.
- Software update looks at this repository. Device reports are not sent to anyone.

## 5 Kasım 2026
**Akü geçmişi, son 10 yolculuk ve yakıt tüketiminin hafızada tutulması**
- **Araç → Akü geçmişi (yeni sayfa):** kontak açıldıktan birkaç saniye sonra, motor çalışmadan ölçülen dinlenme voltajı son 30 kayıt
  olarak tarihiyle listelenir. Üstte şu anki voltaj, akü durumu (iyi / orta / düşük / zayıf: son 5 ölçümün ortalaması 12,5 / 12,3 /
  12,0 V sınırlarına göre), son 5'in önceki 5'e göre farkı ve "düşüyor / sabit / yükseliyor" yazar. Sayfadan silinebilir.
- **Araç → Yolculuk geçmişi:** en üste **son 10 yolculuğun** toplamı eklendi: mesafe, süre, ortalama tüketim (km ağırlıklı; en iyi ve en
  kötü yolculuk parantez içinde) ve ortalama sürüş puanı. Her yolculuk satırı artık tüketimi de gösterir (yoksa "– l/100").
- **Yakıt tüketimi artık yolculuk sürerken hafızaya alınır:** aracın "başlangıçtan beri" ortalaması yolculuk boyunca not edilir ve
  yolculuk kaydıyla birlikte saklanır; araç sayacını sıfırlasa ya da launcher kapanıp açılsa bile tüketim kaybolmaz. Aracın sayacı
  bizim yolculuğumuzdan önce başlamışsa (5 dakikadan uzun duraklar yolculuğu böler ama araç sayacı sürer) yolculuğa düşen litre,
  iki ölçüm arasındaki farktan hesaplanır; yuvarlama hatası büyümesin diye yalnızca 10 km üstündeki farklar kullanılır. Aracın
  mesafesi bizimkiyle %30'dan fazla ayrışırsa tüketim yazılmaz.
- **Ambiyans şeridi kontağa ve farlara bağlanabiliyor (Ayarlar → Ambiyans şeridi → Otomasyon):** "Şeridi kontağa ve farlara bağla"
  açıkken kontak kapandıktan sonra (hemen / 30 sn / 1 dk / 3 dk) şerit kararır ve kontak açılınca geri gelir. Farlar yanıkken ve sönükken
  şerit, sizin ayarladığınız seviyenin ayrı birer oranını alır (örneğin gece %40, gündüz %100; "Dokunma" seçilirse o durumda karışmaz).
  Farların durumu 4 saniye kararlı kalınca değişir, uzun far flaşı ya da kısa tünel şeridi oynatmaz. Park lambası ile kısa far ayrı
  tetiklenemiyor: araç ikisi için tek bir bayrak gönderiyor (22 Ekim kaydında kısa far adımında hiçbir çerçeve değişmedi). Ayrım için
  tanılama kaydıyla park lambası, kısa far, uzun far sırasıyla ayrı işaretlenerek yeni bir kayıt gerekir. Bölge 1 / Bölge 2 ayarlarınız
  değişmez; yalnızca şeride giden seviye ölçeklenir. Yalnızca OBD verisiyle ve şerit bağlıyken çalışır, başka uygulama öndeyken de.
- **Aracın saatine dokunma (Ayarlar → Araç → "Aracın saatine dokunma"):** açık gelir. Açıkken araç kutusuna yalnızca launcher'ın bildiği
  komutlar gider (veri istekleri, ışık / açma-kapama / ayna-silecek ayar sayfaları, lastik sıfırlama, Bluetooth tuşları); başka hiçbir
  mesaj gönderilmez ve engellenen her deneme tanılama kaydına "blocked write" olarak yazılır. Launcher zaten hiçbir zaman saat
  göndermiyordu (araç saati çerçevesi 194 yalnızca okunur); bu kilit, ileride eklenecek bir komutun da saate değememesini
  güvenceye alır. Araçtaki saat sizden bağımsız değişiyorsa bunu ünitenin kendi saat eşitlemesi yapıyordur (ünite saati ile araç saati
  arasında 2 saatlik fark çoğu zaman saat dilimi farkıdır: Türkiye UTC+3, Almanya kışın UTC+1).
- **Konser salonu efekti (Ayarlar → Ses ve medya → Konser salonu):** Samsung SoundAlive'daki gibi salon sesi: salon yankısı ve daha geniş
  stereo görüntü. Dört kademe: Kapalı, Hafif (oda), Orta (orta salon), Konser salonu (büyük salon). Android'in kendi efektlerinden
  yapılır, bu yüzden **yalnızca launcher'ın kendi çaldığı müzikte** (USB ve yerel dosyalar) çalışır. **Bluetooth müzik ve radyo
  ünitenin çipi üzerinden gittiği için bu efekt onlara ulaşmaz**; Bluetooth için telefonun kendi ses ayarları gerekir. Kapalı başlar,
  önce Hafif'i deneyin: arabada yankı sesi bulandırabilir. Sayfa efektin oynatıcıda etkin olup olmadığını ya da ünitenin kabul
  etmediğini gösterir. Araçta denenmedi.
- **Bekleme ekranı: tuş, uzun basış ve elle açma (Ayarlar → Araç):** saat ekranı artık istenince de açılır. (1) Durum çubuğundaki saate
  **uzun basmak** hemen açar. (2) **"Bekleme tuşu"**: satıra dokunup ünitenin ya da direksiyonun bir tuşuna basın, launcher o tuşu öğrenir
  (Android tuş olayı ya da ünitenin kendi 0x201 tuş mesajı, hangisi gelirse). O tuşa basınca saat ekranı açılır, bir daha basınca
  kapanır; başka uygulama öndeyse launcher öne gelir. Geri, ana ekran, ses, medya ve arama tuşları (ve ünitenin 18, 19, 20, 21, 24, 25
  kodları) seçilemez, böylece öğrenme onların işini bozmaz. Güç tuşunu çoğu ünitede sistem kendisi alır ve uygulamaya hiç göndermez;
  gelmezse 20 saniye sonra "Hiçbir tuş gelmedi" der. Ünite tuşları için araç verisi (OBD) açık olmalı: tuş mesajları aynı kanaldan gelir.
  (3) "Saat ekranını şimdi göster" satırı deneme içindir. (4) **"Gece daha soluk saat ekranı"** (varsayılan kapalı, MIB görünümü
  korunur): farlar yanıkken yalnızca saati soluklaştırır; ekran parlaklığına yine dokunulmaz, bu ünitede ayarlanamıyor.
- **Yolculuk geçmişi CSV olarak dışa aktarılır (Araç → Yolculuk geçmişi → "Yolculukları dışa aktar (CSV)"):** her yolculuk bir satır
  (başlangıç, bitiş, süre, mesafe, ortalama ve en yüksek hız, tüketim, sert fren, sert kalkış, puan), en eski en üstte. Dosya
  `TheCarLauncher-yolculuklar.csv`, ayar yedeği gibi önce USB'ye, olmazsa İndirilenler'e yazılır. Launcher Türkçeyken Türkçe Excel'in
  beklediği biçimde (noktalı virgül ayracı, ondalık virgül), diğer dillerde virgül ve ondalık noktayla yazılır; Türkçe harfler doğru
  okunsun diye dosya BOM ile başlar. Bilinmeyen değerler (tüketim, olay sayısı) boş bırakılır.
- **OBD-II adaptörü (ELM327, klasik Bluetooth) — ilk sürüm, araçta denenmedi (Ayarlar → Navigasyon ve araç → OBD-II adaptörü):**
  OBD-II soketindeki ELM327 ile Canbus kutusunun vermediği değerler okunur: soğutma suyu, yağ, emme havası ve **dış sıcaklık**, yakıt
  seviyesi, motor yükü, gaz kelebeği, devir, hız ve akü voltajı (adaptörün kendi ölçümü). Değerler Canbus verisinin yanında **tek bir
  ortak depoya** (`Obd2Data`) yazılır; hız, devir ve voltajda Canbus kutusu sustuğunda adaptörün değeri kullanılır, böylece akü
  uyarıları ve motor çalışıyor algısı hangi kaynaktan geldiğini bilmeden aynı yerden okur. **Yalnızca okuma:** adaptöre yalnızca kendi
  ayar komutları (ATZ, ATE0, ATSP0…) ve Mode 01 anlık değer istekleri gider, kodda başka hiçbir komut gönderilemez (testle de sabit);
  araca hiçbir şey yazılmaz. Kontak kapalıyken bağlantı kapatılır ve sorgu durur, adaptör aküyü boşaltmasın. Araç hangi değerleri
  veriyorsa yalnızca onlar sorulur (adaptörden "desteklenenler" listesi okunur); araç vermiyorsa o satır görünmez. Adaptörü önce
  eşleştirmek gerekir (PIN genellikle 1234 / 0000): sayfada eşleşmiş cihazlar ve "Yeni cihaz ara" var; sayfa canlı değerleri de gösterir,
  yani aracınızda hangi sorguların cevap aldığını oradan görebilirsiniz.
- **Gösterge paneli ve durum çubuğu:** adaptör açıkken Araç → Canlı veri sayfasına üçüncü bir sıra (soğutma suyu, yağ, dış sıcaklık)
  eklenir; dış sıcaklık varsa MIB'deki gibi üst çubuğun sağında görünür (kaldırılan internet sıcaklığının yerine, bu sefer gerçek).
- **Dış sıcaklık kaldırıldı:** üst çubuğun sağındaki sıcaklık internetten (Open-Meteo) hava durumuyla dolduruluyordu; araç dış sıcaklık vermediği için
  bu araçtaki gerçek değeri göstermiyordu. Yazı, hava durumu isteği ve saklanan eski değerler kaldırıldı. Araçtan gerçek değer ancak
  OBD-II (ELM327) ile gelebilir.
- **Kontak olayları artık arka planda izleniyor:** yolculuğu kapatma, akü ölçümü ve uyarıların hesabı launcher'dan bağımsız kendi iş
  parçacığında saniyede bir yapılır; ön planda navigasyon gibi başka bir uygulama olsa da kontak kapanınca yolculuk o anda kapanır
  ve dinlenme voltajı kaydedilir. Gösterilecek bildirim (yolculuk özeti, akü / şarj uyarısı) sıraya alınır ve launcher ekrana
  geldiğinde (yarım saat içindeyse) tek tek gösterilir; üst üste binmezler. Bekleme saati yine yalnızca launcher içinde görünür.
  Hız, arka plandaki GPS dinleyicisinden gelir; o kapalıysa launcher'ın hızı kullanılır.
- **İmza anahtarı depodan çıkıyor (hazırlık):** derleme artık GitHub secret'larından gelen anahtarı kullanabilir
  (`SIGNING_KEYSTORE_BASE64`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`). Secret'lar tanımlanana kadar
  hiçbir şey değişmez: eski anahtarla imzalanmaya devam eder. Secret'lar eklendiğinde yeni sürüm yeni anahtarla imzalanır ve
  eski kurulumun üzerine kurulamaz: önce Ayarlar → Ayar yedeği ile yedek alın, uygulamayı kaldırıp yeni sürümü kurun.

## 4 Kasım 2026
**Aracın kendi ayarları artık değiştirilebiliyor + iki yeni sayfa**
- **Ayarlar → Navigasyon ve araç → Aracın kendi ayarları:** artık üç sayfa var: **Işıklar**, **Açma ve kapama** ve **Aynalar ve silecekler**.
  Değerler fabrikadaki "Araç ayarı" uygulaması gibi Canbus'tan okunur; araçta olmayan ayarlar soluk gösterilir.
- **Değiştirme:** bir kutuya dokunmak onu açıp kapatır, listeli ayarlara dokunmak değer menüsünü açar. Değişiklik, fabrika
  uygulamasının gönderdiği mesajla gönderilir (ışıklar 109, açma/kapama 111, ayna/silecek 110) ve yarım saniye sonra çerçeve yeniden
  istenip ekranda aracın gerçekte ne yaptığı gösterilir. Yalnızca "Üniteye komut göndermeye izin ver" açıkken çalışır; launcher her
  açılışta ilk değişiklikte bir kez onay sorar.
- **Işık sayfasındaki kilitli satırlar artık değiştirilebilir:** eve dönüş / çıkış ışığı süresi (0–30 sn), far menzili (0–6), şerit asistanı
  parlaklığı (1–5), trafik yönü ve ambiyans rengi (fabrikadaki gibi üç ayrı liste: 3, 10 ve 20 renkli set). Değerler fabrika uygulamasının
  listelerinden alındı. Yalnızca ana / ikinci ton rengi ve renk kombinasyonu şimdilik salt okunur: izin verilen renkler çerçevedeki bayraklara bağlı.
- **Araçta denenmeli:** önce zararsız bir ayarı (örneğin "Aynalar ve silecekler → Geri vitesteyken aşağı indir") açıp kapatın ve
  fabrika uygulamasında aynı değerin değiştiğini kontrol edin.

## 30 Ekim 2026
**Kontak olayları: yolculuk özeti, akü uyarıları, bekleme saati, gösterge paneli**
- **Yolculuk özeti:** kontak kapanınca yolculuk hemen kapanır (eskiden 5 dakika beklenirdi) ve MIB tarzı pencerede özetlenir:
  mesafe ve süre, ortalama / en yüksek hız, ortalama tüketim ve girdiğiniz yakıt fiyatına göre yaklaşık yakıt tutarı, sürüş puanı.
- **Sürüş puanı:** sert frenleme (3 m/s² üzeri) ve sert kalkış (2,5 m/s² üzeri) GPS hızından sayılır; mesafeye göre 0–100 puan.
  Puan yolculuk geçmişindeki her satırda ve Araç → Gösterge paneli'nde (devam eden yolculuk) görünür.
- **Akü uyarıları:** kontak açık, motor kapalıyken voltaj 12,0 V altına inerse "Akü zayıf"; sürüşte 90 saniyeden uzun 12,4 V altında
  kalırsa "Şarj sorunu olabilir" uyarısı çıkar. Kontak açıldıktan birkaç saniye sonra ölçülen dinlenme voltajı son 30 kayıt olarak saklanır.
- **Bekleme saati:** kontak kapandıktan 8 saniye sonra MIB ünitelerindeki gibi siyah ekranda büyük saat ve tarih gösterilir
  (ekran yanması olmasın diye her dakika birkaç piksel kayar). Dokununca launcher geri gelir. Ekran parlaklığı değiştirilmez.
- **Araç → Gösterge paneli (Araç durumu sayfasının altındaki "Canlı veri" tuşuyla da açılır; yanında Servis ve Ortam aydınlatması tuşları var):** hız, motor devri, akü voltajı, bu yolculuğun mesafesi, sürüş puanı ve son 5 dinlenme voltajı ortalaması.
- **Ayarlar → Araç:** "Araç bildirimleri" ve "Kontak kapalıyken saat ekranı" anahtarları (ikisi de açık gelir).
- Hepsi OBD verisi ister ("Yolculuk verilerini OBD'den al"); bildirimler ve saat yalnızca launcher ekrandayken görünür.

## 28 Ekim 2026
**Aracın kendi ayarları (salt okunur, ilk sayfa: ışıklar)**
- **Ayarlar → Navigasyon ve araç → Aracın kendi ayarları → Işıklar:** fabrikadaki "Araç ayarı" uygulamasının ışık sayfası
  (27 ayar) launcher'ın Ayarlar'ında okunur: yağmurda otomatik far, şerit değiştirme sinyali, gündüz farları, far açılma
  zamanı, eve dönüş / çıkış ışığı, trafik yönü, far menzili, gösterge, kapı, ayak boşluğu, tavan ve ön ortam aydınlatması,
  ortam rengi, ton, ana ve ikinci renk ile pencere / orta konsol / kapı girişi / ayak bölgesi parlaklığı. Değerler, fabrika
  uygulamasının yaptığı gibi Canbus üzerinden aracın 102, 103 ve 104 numaralı çerçevelerinden okunur (komut izni açık
  olmalı: çerçeve istemek de üniteye bir mesajdır). Aracın olmayan ayarları "bu araçta yok" notuyla gösterilir.
- **İstekler artık aralıklı ve tekrarsız:** ilk araç denemesinde yalnızca ilk çerçeve (104) geldi, ışık sayfası "Araç verisi
  bekleniyor…" diye takılı kaldı. Üç çerçeve arka arkaya isteniyordu ve eksik çerçeve varken sayfa her yenilendiğinde yeniden
  isteniyordu. Artık fabrika uygulaması gibi 60 ms arayla istenir, eksik kalan 1,5 saniye sonra bir kez daha istenir, bir tur
  sürerken (10 sn) yenisi başlamaz ve 4 saniye sonra hâlâ eksik varsa sayfa bunu açıkça yazar (araçta bu ayarlar olmayabilir).
- **Işık sayfası artık "bekleniyor"da takılmaz:** araçtan bazı çerçeveler hiç gelmezse (aracınızda ambiyans aydınlatma yoksa
  gelmeyebilir) sayfa her yenilemede yeniden istemiyordu ama durumu da "bekleniyor"a çeviriyordu. Artık istek sayfaya her
  girişte bir kez gider; 4 saniye sonra eksik varsa "Araç verinin tamamını göndermedi" yazısı kalır, gelenler okunmaya devam eder.
- **Şimdilik yalnızca gösterim.** Değerlerin araçta doğru çıktığı görülünce değiştirme açılacak; her ayarın yazma anahtarı
  (komut 109) fabrika kodundan çıkarılıp tabloda duruyor, hiçbir şey gönderilmiyor.

**Ayarlar düzeni**
- **Ayarlar tek listede, MIB bölüm başlıklarıyla:** önceki sürümde 6 satıra indirilen liste çok sade bulunduğu için geri
  alındı. Tüm sayfalar yine tek listede; araya **Görünüm** (Ekran, Ambiyans, Ambiyans şeridi, Dil, Birimler, Saat ve tarih),
  **Ses ve medya** (Ses, Medya, Radyo, Bluetooth ses, Telefon ve radyo uygulamaları), **Navigasyon ve araç** (Navigasyon, Araç,
  Aracın kendi ayarları), **Bağlantılar** (Wi-Fi, Hotspot, App-Connect) ve **Sistem** (Ayar yedeği, Android sistem, Sistem
  bilgileri, Tanılama kaydı) başlıkları girdi. Başka ekranlardan açılan kısayollar eskisi gibi çalışır.

**Telefon**
- **Telefon karosu ayarlara gitmez:** telefon uygulaması seçilmemişse ve ünitede Android çevirici yoksa MENU'deki Telefon karosu
  Ayarlar'ı açıyordu. Artık önce seçilen uygulama, yoksa fabrika Bluetooth uygulaması (com.tw.bt, ünitenin telefon ekranı)
  açılır; o da yoksa eski davranış sürer.

**Uygulamalar**
- **Uzun basış menüsü ekranın ortasında:** Uygulamalar'da bir simgeye uzun basınca açılan menü (MENU'ye ekle, telefon / radyo
  uygulaması yap, uygulama bilgisi, kaldır) artık simgenin yanına asılı Android menüsü değil; ortada, MIB açılır pencere
  görünümünde (siyah panel, beyaz çerçeve, başlıkta uygulamanın adı). "Kaldır" satırı kırmızı yazılır, ekranın altında
  ulaşılması zor kalmaz; panelin dışına dokunmak kapatır.

**Sürüş uyarısı ve direksiyon tuşları**
- **Kapı / kemer uyarısı MIB açılır penceresi gibi:** üst çubuğun altındaki metin şeridi kalktı. Resim biraz kararır, ortada
  siyah, beyaz çerçeveli bir panel hafifçe büyüyerek yükselir: uyarı üçgeni, "Dikkat" başlığı, altında mavi çizgi, satırlar ve
  "Tamam" tuşu (telefon bağlanırken çıkan MIB pencereleri gibi). Yalnızca panel dokunuş alır, harita ve tuşlar kullanılabilir
  kalır; "Tamam" ya da panele dokunmak uyarıyı kapatır. Ayarlar → Araç → "Uyarıyı dene" ile görülür.
- **Radyo kanalı sadeleştirildi:** launcher'ın radyo kanalı artık yalnızca kaynak, tuner ve RDS mesajlarına abone olur;
  fabrika radyonun abone olduğu tuş yolu (0x201) ve radyo tuş mesajları (0x9E00/0x9E01) bırakıldı. Direksiyon "sonraki /
  önceki" tuşlarının ara sıra gitmesi için bulabildiğim tek launcher kaynaklı olasılık buydu; yine de sebebi kesin değil: tuş
  kaybolunca tanılama kaydını alın (0x201 satırları tuşun ünitenin ucuna gelip gelmediğini gösterir).

**Ambiyans şeridi (LAMP&FRGN)**
- **İki bölge ayrı ayarlanır:** LAMP&FRGN uygulamasındaki "Bölge 1" ve "Bölge 2" artık Ambiyans ekranından ayrı renk ve ayrı
  parlaklıkla sürülür. Şerit açıksa renk çubuğunun yanında üç ayrı tuş çıkar: **Hepsi, 1 ve 2**; seçili olan vurgu
  renginde yazılır ve üstteki değer satırı da hangi bölgede olduğunuzu söyler. Seçim, ekran yeniden kurulsa da (Bölge 1 ya da
  Hepsi'nin rengi değişince ekran yenilenir) korunur; önceden tuş her yenilemede "Hepsi"ne dönüyor ve ikinci değişiklik iki
  bölgeyi birden karıştırıyordu. Bir bölge seçiliyken renk ve parlaklık (güneş tuşu) yalnızca o bölgeyi değiştirir; "Hepsi" seçilip bir şey seçilince iki bölge yine birlikte gider.
  **Ekranın kendi rengi (MIB vurgu rengi) Hepsi'yi ve Bölge 1'i izler, Bölge 2'ye hiç bakmaz**; Bölge 2 yalnızca şeridi
  değiştirir. Hangi bölgenin ayak aydınlatması, hangisinin şerit olduğunu dokunup görerek anlayın.
  Komut biçimleri uygulamanın kodundan okundu (iki bölge: renk `8D 01 00 R1G1B1 R2G2B2`, parlaklık `8D 00 40 L1 L2`).
- **Renkler şeritte solmuyor:** paletteki pastel renkler (buz mavisi, lavanta, gül…) ekran için seçilmişti; LED şeritte sıfır
  olmayan her kanal beyaz katar, bu yüzden bu renkler soluk çıkıyor ve kısılınca beyaza dönüyordu. Renk artık şeride tam
  doygunlukta gönderiliyor (en koyu kanal 0, en açık kanal 255, ton aynı); gri, gümüş, sıcak ve soğuk beyaz olduğu gibi
  kalır. Ayarlar → Ambiyans şeridi → "Şerit için canlı renkler" ile kapatılabilir.

**Radyo (araç kaydına göre düzeltmeler)**
- **Radyo kendiliğinden açılır:** Radyo karosuna basınca, ünite başka bir kaynaktaysa (müzik, Bluetooth, radyo durmuşsa) fabrika
  radyo uygulaması kısaca başlatılır, ünite radyoya geçince launcher yeniden öne alınır; radyo ekranı açık kalır. Ünitenin hangi
  kaynakta olduğunu söylemesi ve komut izni gerekir; 20 saniyede en çok bir kez denenir; 5 saniyede geçmezse fabrika uygulaması
  ekranda kalır. Ayarlar → Radyo → "Radyoyu otomatik aç" ile kapatılabilir.
- **Arama yönü düzeltildi:** ekrandaki "sonraki" oku artık bir sonraki istasyona gider (öncekinde ters çalışıyordu).
- **Açılışta frekans görünür:** ünite, frekansı yalnızca değişince bildiriyordu; radyo ekranı açılınca artık tuner
  durumu da istenir.
- **Hafıza kareleri:** ünite bantta 18 hafıza tutar (6'lı üç sayfa). Kareler ünitenin o anki bandındaki slotlara bağlandı.
  Ünite listeyi kendiliğinden vermediği için kareler, hafızaya gidildikçe (kare ya da direksiyon tuşuyla) ya da buradan
  kaydedildikçe dolar. Sayfa, seçili hafızanın sayfasını izler.
- **Radyo ekranı fabrikadaki düzene yaklaştı:** üstte büyük frekans, altında küçük istasyon adı (önceden ad, frekansın yerini
  alıyordu); hafıza karelerinin içinde frekans, altında ad; alt çubuk dolu: **band tuşu** (FM1 / FM2 / AM, dokununca sıradaki
  banda geçer), **İstasyonlar** ve **Elle**. İstasyonlar listesi, ünitenin ad gönderdiği istasyonlardan kendiliğinden dolar
  (FM ve AM için ayrı, en çok 80'er, uygulama kapansa da kalır); satıra dokununca o istasyona gider. Ünite kendi listesini
  vermediği için "listeyi güncelle" taraması henüz yok.
- **Elle ayar geri geldi:** alt çubuktaki "Elle / Manual" tuşu ve frekans ölçeği açıldı; ölçeği bırakınca ünite o frekansa
  gider (fabrika uygulamasının frekans çubuğunun komutu). Yalnızca FM; komut izni ve etkin radyo kaynağı gerekir. İstasyon
  listesi tuşu ünitede yine yok.
- **İstasyon logoları Türkçe adlarla da bulunur:** arama, Türkçe harfleri ve aksanları sadeleştirir ("TRT Türkü" ile RDS'teki
  "TRTTURKU" artık aynı sayılır); boşluksuz RDS adları için ilk üç harfle ikinci bir arama yapılır. Türkiye ve Kıbrıs kanalları
  öne alınır. Logolar yine bir kez inip ünitede kalır.
- **Kaydedilen kareye RDS adı da gelir:** bir istasyonu hafızaya kaydedince ya da bir hafızaya gidince ad, frekanstan birkaç
  saniye sonra geliyor; kare o zamana kadar yalnızca frekansı bilip adı hiç almıyordu. Ad artık sonradan gelse de aynı
  frekansı tutan, adsız tüm karelere işlenir (ünitede aynı istasyon iki slotta da olabiliyor).
- **Logo eşleşmesi gevşetildi, bulanık olanlar yine elenir:** "TRT Radyo Haber", "TRT Haber Radyo" ve RDS'teki "TRTHABER"
  artık aynı istasyon sayılır ("radyo", "radio", "fm", "canlı" sözcükleri eşleşmede yok sayılır). Logo, karedeki logo kutusuna
  sığdırılırken yaklaşık %15'ten fazla büyütülecekse kullanılmaz (32 px'lik ikon bulanık olur, 64 px'lik olur); geniş ama büyük
  logolar (TRT Haber yazısı gibi) kabul edilir. PNG, JPEG'den önce denenir (JPEG çoğu zaman fotoğraf ya da kapak resmi);
  sonraki adaylar denenir, hiçbiri uygun değilse karede yalnızca ad kalır. Veritabanında hiç logosu olmayan istasyonlarda
  (TRT Türkü gibi) internetten logo bulunamaz; fabrika radyonun kendi logoları için hazırlık aşağıda.
- **Fabrika radyonun kendi logoları için hazırlık:** fabrika radyo, logoyu RDS PI koduna ve frekansa göre ünitenin kendi
  veritabanından alıyor (`radio_data.txt` + `RadioLogo.zip`). Tanılama kaydı artık bu dosyaların bu ünitede olup olmadığını
  `SYS radiologo` satırlarıyla yazar; kayıt gelince fabrikanın logoları okunacak.
- **İstasyon adı titremesi giderildi:** RDS adı ("A HABER") ara sıra bozuk harfle geliyordu ("A HABEa"); ad artık iki kez
  üst üste görülmeden değişmez.
- **Hafızaya kaydetme:** bir hafıza karesine uzun basınca çalan istasyon ünitenin kendi hafızasına
  kaydedilir (fabrika uygulamasındaki uzun basışın aynısı). Komut izni açık ve radyo etkin kaynak olmalı; değilse ne eksik
  olduğunu söyleyen bir uyarı çıkar.

**Araç durumu**
- **Şasi numarası (VIN) araç durumu sayfasından kaldırıldı.** Araçtan artık istenmez; önceki sürümlerin ünitede bıraktığı kopya
  uygulama açılınca silinir.
- **Bagaj açık** uyarısı: kapı satırlarına ve sürüş uyarısına eklendi (tek denemeyle bulundu).
- **Akü voltajı** artık doğrudan araç çerçevesinden de okunur; motorun çalıştığı, rölantide devir gelmese de 13 V ve üzeri
  şarj voltajından anlaşılır (kemer uyarısı bu yüzden rölantide de çalışır).

---

## 26 Ekim 2026
**Günlük kullanım**
- **Otomatik gece haritası:** Ayarlar → Navigasyon → "Otomatik gece haritası (farlara göre)". Farlar yanınca (4 sn kararlı)
  harita gece görünümüne, sönünce gündüz görünümüne geçer; kısa far yakıp söndürmeler haritayı oynatmaz. "Yolculuk
  verilerini OBD'den al" açık olmalı. Ekran parlaklığına dokunulmaz.
- **Ayar yedeği:** Ayarlar → Ayar yedeği: ayarlar USB'ye (yoksa İndirilenler'e) tek dosya (`TheCarLauncher-ayarlar.txt`)
  olarak kaydedilir ve yeniden kurulumdan sonra geri yüklenir. Resimler, çevrimdışı haritalar, yolculuk geçmişi, araç
  verileri, **komut gönderme izni ve harita anahtarı dahil değildir** (güvenlik için bunlar her ünitede elle açılır).
  USB işlemleri arka planda yapılır.
- **Yolculuk geçmişi:** Araç → yeni sayfa "Yolculuk geçmişi". Hız 5 km/s'i (GPS) geçince yolculuk başlar, 5 dakika durunca
  biter (kısa park manevraları sayılmaz). Bu ay ve geçen ayın toplamı (sayı, km, süre, tüketim, girilen yakıt fiyatına göre
  maliyet) ve son 10 yolculuk listelenir; tüketim, aracın "başlangıçtan beri" değeri mesafeyle uyuşuyorsa eklenir. Son 400
  yolculuk saklanır, sayfadan silinebilir. Kayıt kendi GPS dinleyicisiyle yapılır (başka uygulama öndeyken de), ancak
  yalnızca ünite GPS'i arka plandaki uygulamalara veriyorsa çalışır; Ayarlar → Araç → "Yolculuk geçmişi" ile kapatılabilir.
  Süre ölçümü ünitenin saat sıçramalarından etkilenmez.
- Otomatik gece haritası açıkken OBD verisi kapalıysa ayarlar sayfası bunu söyler.

**Sürüş uyarısı**
- **Kapı ve kemer uyarısı:** araç giderken (GPS hızı 5 km/s üstü) bir kapı açıksa ya da (10 km/s üstü, motor çalışırken)
  sürücü kemeri takılı değilse üst çubuğun altında yazılı bir uyarı çıkar (ör. "Sürücü kapısı açık"). 8 sn sonra kendiliğinden
  kapanır, dokununca kapanır, sorun sürerse dakikada bir tekrar eder, durum değişirse hemen yeniden çıkar. Üst çubuk
  (geri oku, saat) uyarı sırasında da kullanılabilir. Ayarlar → Araç'ta açılıp kapatılır ve "Uyarıyı dene" ile örnek gösterilir.
  Çalışması için "Yolculuk verilerini OBD'den al" açık olmalı. Uyarı yalnızca launcher ekrandayken görünür (başka bir
  uygulamanın üstüne çıkmaz). Kapı bilgisi eskiyse (2 dakikadan eski) giderken güvenilmez; komut izni açıksa araca yeniden sorulur.
- Motorun çalıştığı artık yalnızca devirden değil, şarj voltajından da anlaşılır (motor kapalıyken eski devir değeri
  kalsa bile yanlış kemer ya da akü uyarısı çıkmaz).
- Tanılama kaydı ses yongası özelliklerini de yazar.
- **Radyo ekranı fabrika tunerine bağlandı (ilk sürüm, araçta denenmedi):** TW ünitelerde Radyo ekranı artık fabrika radyo
  uygulamasının tunerini aynalar ve uzaktan kumanda eder: frekans (FM MHz, AM kHz), RDS istasyon adı ve metni, hafıza
  sırası; oklarla sonraki/önceki istasyon, hafıza karelerine dokununca o hafızaya geçiş (üç sayfa = FM1, FM2, AM).
  Ses fabrika radyo uygulamasından çalmaya devam eder; launcher kaynağı değiştirmez, bu yüzden radyo etkin kaynak
  değilse ekran "Radyo etkin kaynak değil (radyo uygulamasını açın)" der. Kumanda için "Üniteye komut göndermeye izin ver"
  açık olmalı. Doğrudan frekans girme, istasyon listesi/tarama ve hafızaya kaydetme henüz yok. Alanların doğruluğu
  R grubu kaydıyla kesinleşecek.
- **Radyo ve telefon testi hazırlığı:** kayıt açıkken (uygulama o şekilde başlatılmışsa) fabrika radyo uygulaması gibi
  tuner (modül 1) ayrı bir kanalla dinlenir; frekans, band, istasyon adı ve hafıza kayda düşer. Test senaryosuna P ve R
  grupları eklendi; fabrikanın radyo protokolü `docs/RADIO-PROTOKOL.md` dosyasında.
  **Telefon kanalı** (Bluetooth modülü, modül 8) yalnızca Ayarlar → Tanılama kaydı → Canbus test senaryosu sayfasındaki
  "Telefon kanalını dinle" anahtarı açıksa dinlenir; isim ve numaralar kayda yalnızca biçim olarak yazılır. **Dikkat:** bu
  kanal fabrikanın Bluetooth uygulamasıyla aynı bağlantıyı kullanır ve Bluetooth'u bozabilir; yalnızca telefon testi için
  açın, o sırada arama beklemeyin, Bluetooth çalışmazsa üniteyi yeniden başlatın. Kanallar kayıt kapanınca kapatılır;
  açılırken uygulama çökerse bir daha açılmaz.

## 22 Ekim 2026
**Araç durumu sayfası canlandı**
- Araç → Araç durumu sayfasında aracın o anki hali görünür: **açık kapı uyarıları** (sürücü, yolcu, arka sol, arka sağ),
  **sürücü emniyet kemeri** (yalnızca motor çalışırken), **anlık akü voltajı** (motor kapalıyken 11,8 V altı, çalışırken
  13 V altı ya da 15 V üstü uyarı verir), farlar açıksa bilgi satırı ve **şasi numarası**.
- Canlı satırlar için Ayarlar → Araç → "Yolculuk verilerini OBD'den al" açık olmalı; şasi numarasını ilk okumada almak için
  "Üniteye komut göndermeye izin ver" de açık olmalı (sonra kaydedilir).
- Bagaj kapağı ve yolcu kemeri henüz yok; bunların çerçevesi bir sonraki testte aranacak.
- **Telefon testi hazırlığı**: tanılama kaydı açıkken (uygulama o şekilde başlatılmışsa) fabrika Bluetooth uygulamasının
  telefon mesajları da dinlenir; kayda isim ve numara yazılmaz, yalnızca biçimleri (`#` rakam, `a` harf). Test senaryosuna
  P grubu eklendi. Şasi numarası artık yedeğe girmeyen bir dosyada saklanır.
- Canbus test kaydından çözülen çerçeveler `docs/CANBUS-CERCEVELER.md` dosyasında.

## 21 Ekim 2026
**Araç verileri**
- Gezi sayfaları (*Başlangıçtan beri*, *Yakıt aldıktan sonra*, *Uzun süreli*) artık aracın Canbus
  çerçevelerinden doluyor: mesafe, süre, ortalama hız, ortalama tüketim, seyir aralığı.
  Ayarlar → Araç → "Gezi verilerini OBD'den al" açık olmalı. Geçersiz değerler `---` görünür,
  15 dakikadan eski değerler gizlenir.

- **Bakım bilgisi araçtan**: Araç → Bakım sayfasının üstünde aracın kendi "Bakım" ve "Yağ bakımı" hatırlatması
  (kalan gün ve km, gecikmişse "gecikti") gösterilir. Okuma için "Üniteye komut göndermeye izin ver" açık olmalı;
  elle girilen kilometre, yağ ve muayene kayıtları olduğu gibi durur.
- **Canbus test senaryosu**: Ayarlar → Tanılama kaydı → Canbus test senaryosu; her adıma dokununca kayda saat işareti
  düşer (`docs/CANBUS-TEST-SENARYOSU.md`).

**Ambiyans şeridi (Raise LAMP&FRGN, Bluetooth LE)**
- Daha hızlı arama, arama sonunda neden bulunamadığını anlatan uyarı (şerit telefona bağlıyken görünmez).
- Bağlantı takılması düzeltildi; birden fazla bağlantı nesnesi artık temizleniyor.
- Ambiyans ekranındaki güneş tuşu **%100'den %1'e** parlaklık listesi açar (1, 2, 3, 4, 5, 7, 10, 20 … 100).
  Ekranın kendi parlaklığına dokunulmaz.
- BLE durum metinleri Türkçe.
- **Otomatik yeniden bağlanma**: şerit kapalıysa ya da menzil dışındaysa launcher 5 sn, 10 sn ... en çok 1 dk
  aralıkla yeniden dener; 25 sn içinde yanıt gelmeyen bağlantı bırakılıp tekrar denenir.

**Bluetooth ve medya**
- TW cihazlarda *Ayarlar → Bluetooth* fabrika Bluetooth uygulamasını açar; yalnızca QF cihazlara ait
  eşleştirme sayfaları gizlendi.
- Bluetooth müzikte albüm kapağı sanatçı ve şarkı adıyla internetten bulunur (Ayarlar'dan kapatılabilir).

**Araçlar ve belgeler**
- Ayarlar → Tanılama kaydı: **10 saniye sonra ekran görüntüsü** (USB veya İndirilenler, sokak adı
  varsayılan olarak gizlenir). README için gerçek cihaz görüntüleri bununla alınır.
- GitHub sürüm sayfası artık bu dosyanın en yeni bölümünü sürüm notu olarak gösterir.
- README fork'a göre yeniden yazıldı; upstream'in README'si `README-upstream.md` olarak duruyor.

**Kalite**
- Üç kod incelemesi turunda bulunan hatalar düzeltildi (çökme, iş parçacığı, bağlantı yarışları).
- QF cihazlara ait arka plan işleri (Goodocom, QF yayınları, MCU radyo dinleyici) TW cihazda artık
  başlatılmıyor.
- Birim testler (çerçeve çözümü, BLE mesaj çerçevesi) ve çeviri denetimi GitHub derlemesinde çalışıyor.

## 20 Ekim 2026
- **Bluetooth medya tuşları** (sonraki, önceki, oynat/durdur) artık fabrika Bluetooth uygulamasına gerçekten
  ulaşıyor (TWUtil üzerinden). Ayarlar → Araç → "Üniteye komut göndermeye izin ver" açık olmalı.
- **Lastik basıncı sıfırlama** launcher içinden (onaylı, aynı anahtarla).
- Aracın bilgi servisi (voltaj, devir, seyir aralığı …) okunur ve tanılama kaydına yazılır.
- **Ambiyans şeridi (BLE)**: ilk sürüm; renk ve seviye şeride gönderilir.
- **Türk bayrağı** resmi bayrak oranlarıyla yeniden çizildi.
- Fabrika MIB 2 terimleri (Muayene, Başlayın vb.) düzeltildi.

## 19 Ekim 2026
- **Lastik basıncı sayfası** (Araç → sağ ok).
- **MIB 2 gezi sayfaları**: tüm sayfa arka plan resmi (1024×444 önerilir), fabrika düzeni.
- **Tanılama kaydedici**: Ayarlar → Tanılama kaydı; kaydı USB'ye aktarır.

## 17 Ekim 2026
- Ayarlar → Araç'tan fabrika **Araç ayarı** uygulamasını açma.
- TW platformu için salt okunur Canbus dinleyici.
- Çeviri denetim betiği (`tools/check-translations.ps1`).

## İlk sürüm (17 Ekim 2026)
- Ayarlar → Dil bölümüne **Türkçe** eklendi (bayrak, sesli navigasyon, sokak adları dahil).
- Arayüz VW MIB 2 görünümünü korur; yalnızca metinler Türkçeleşti.
