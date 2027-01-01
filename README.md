# TheCarLauncher TR (MibDroid)

**Türkçe** · [English](README-EN.md)

**VW Golf 7 (MQB) ve TW platformlu head unit'ler için Türkçe, VW MIB 2 görünümlü launcher.**

Bu depo, [LazarC11/TheCarLauncher](https://github.com/LazarC11/TheCarLauncher) projesinin bir
fork'udur ve proje sahibinin izniyle geliştirilmektedir. Orijinal proje fabrika bilgi-eğlence
sistemi görünümünde bir ana ekran uygulamasıdır; bu fork onu **TW (TopWay) tabanlı Android head
unit'e** ve **Golf 7 Canbus verisine** uyarlar, arayüzü **Türkçeleştirir**.

Uygulamanın cihazdaki adı ana projede olduğu gibi **MibDroid**'dir. Ana projenin README'si:
[README-upstream.md](README-upstream.md).

Kişisel, ticari olmayan bir hobi projesidir; hiçbir araç veya head unit üreticisiyle bağlantısı
yoktur ([Telif ve lisanslar](#telif-ve-lisanslar)).

## İçindekiler
- [Sürüm değişiklikleri](#sürüm-değişiklikleri)
- [Test edilen donanım](#test-edilen-donanım)
- [Bu fork'un eklediği özellikler](#bu-forkun-eklediği-özellikler)
- [Durum: neler çalışıyor, neler yolda](#durum-neler-çalışıyor-neler-yolda)
- [Başarısız denemeler ve tekrar denenecekler](#başarısız-denemeler-ve-tekrar-denenecekler)
- [Kurulum](#kurulum)
- [İlk ayarlar](#ilk-ayarlar)
- [Güvenlik: araca komut gönderme](#güvenlik-araca-komut-gönderme)
- [Sorun olursa: tanılama kaydı ve ekran görüntüsü](#sorun-olursa-tanılama-kaydı-ve-ekran-görüntüsü)
- [Derleme](#derleme)
- [Upstream ile birleştirme ve çeviri](#upstream-ile-birleştirme-ve-çeviri)
- [Ekran görüntüleri](#ekran-görüntüleri)
- [Telif ve lisanslar](#telif-ve-lisanslar)

## Sürüm değişiklikleri

Bu fork'un sürümleri v2'den itibaren ayrı numaralanır. Bütün ayrıntılar: [CHANGELOG-TR.md](CHANGELOG-TR.md).

| Sürüm | Tarih | Durum |
| --- | --- | --- |
| v2.13 | 1 Ocak 2027 | Gösterge ekranı (MFD) tanısı: etkin kaynak ve şarkı adı desteği; araçta denenecek |
| [v2.12 (build 84)](../../releases/tag/build-84) | 1 Ocak 2027 | **Ana dalda (`main`)**: Farlara göre parlaklık ayarlanabilir: aç/kapa, bekleme, yumuşak geçiş; araçta denenecek |
| [v2.11 (build 81)](../../releases/tag/build-81) | 26 Aralık 2026 | Kontak kapanınca "Telefonunuzu unutmayın" ve yolculuk özeti; araçta denenecek |
| [v2.10 (build 78)](../../releases/tag/build-78) | 26 Aralık 2026 | Akü ve triger değişim kaydı; öykünücüde komple test edildi |
| [v2.9 (build 76)](../../releases/tag/build-76) | 26 Aralık 2026 | Ambiyans şeridi build 60 haline döndü; ELM327 OBD-II ve DPF rafa kalktı |
| [v2.8 (build 75)](../../releases/tag/build-75) | 26 Aralık 2026 | Ambiyans şeridi: renk değişince parlama ve farları izleme; v2.9'da geri alındı |
| [v2.7 (build 74)](../../releases/tag/build-74) | 26 Aralık 2026 | Bluetooth müziğinde süre çubuğu, albüm kapağı araması; sonucu araçta görülecek |
| [v2.6 (build 73)](../../releases/tag/build-73) | 25 Aralık 2026 | Motor sayfası, hata kodları ve DPF sorgu denemesi (OBD-II adaptörü ile); araçta sonuç vermedi, v2.9'da kapatıldı |
| [v2.5 (build 72)](../../releases/tag/build-72) | 25 Aralık 2026 | Ünitenin kendi ses işlemcisi (kapalı gelir); araçta çalıştı |
| [v2.4 (build 71)](../../releases/tag/build-71) | 25 Aralık 2026 | v2 öncesindeki kararlılık: müzik tuşları ve radyo ayrıldı; araçta çalıştı |
| [v2.3 (build 70)](../../releases/tag/build-70) | 25 Aralık 2026 | Ünitenin kendi aydınlatması, Bluetooth kanalı; araçta denenecek |
| [v2.2 (build 69)](../../releases/tag/build-69) | 25 Aralık 2026 | Araç testindeki hataların düzeltmeleri; araçta denenecek |
| [v2.1 (build 68)](../../releases/tag/build-68) | 23 Aralık 2026 | Araçta denendi; hataları v2.2'de ele alındı |
| [v2 (build 67)](../../releases/tag/build-67) | 23 Aralık 2026 | Araçta denendi; hataları v2.2'de ele alındı |
| 4.5.0 ve öncesi | Ekim – Kasım 2026 | Eski taban |

**v2.13**
- **Gösterge ekranı (MFD) tanısı** sayfası (yalnızca okur).

**v2.12**
- **Farlara göre parlaklık** kapatılabilir; bekleme ve geçiş süresi ayarlanır (Ayarlar → Ekran).

**v2.11**
- Kontak kapanınca **"Telefonunuzu unutmayın"**, yolculuk özetiyle aynı pencerede.

**v2.10**
- Bakım sayfasında **akü değişim tarihi** ve **triger değişimi (km)**.

**v2.9**
- Ambiyans şeridi **v2 öncesi (build 60)** haline döndü.
- ELM327 OBD-II adaptörü, motor sayfaları ve DPF denemesi **kapatıldı**.

**v2.8 (ikisi de v2.9'da geri alındı)**
- Ambiyans şeridi renk değişince **parlamaz**; OBD verisi yoksa **farları** ünitenin gece modundan izler.
- OBD hata kodu ve DPF denemesi: bağlantı kontrolü düzeltildi; olmazsa adaptörün yanıtı ekranda görünür.

**v2.7**
- Bluetooth müziğinde **süre çubuğu** launcher tarafından sayılır; **albüm kapağı** araması internet gelince yeniden denenir, USB şarkılarında da yapılır.

**v2.6 (v2.9'da kapatıldı)**
- **Motor sayfası** ve **hata kodu okuma** (Araç ekranı, OBD-II adaptörü açıkken); yakıt türü ayarı; dizeller için **DPF sorgu denemesi**. Yalnızca okuma.

**v2.5**
- **Ünitenin ses işlemcisi** (Ayarlar → Medya, kapalı gelir): bas / orta / tiz, hazır sesler, balans, fader ve loudness ünitenin kendi çipinde, bütün kaynaklar için.

**v2.4**
- Önceki / sonraki tuşları, radyo launcher'dan açılmadıysa artık radyoda **istasyon araması başlatmaz**; açılışta üniteye daha az dokunulur.

**v2.3**
- **Ekran parlaklığı** ünitenin kendi gündüz / gece değerleriyle; ünite cevap vermezse görüntü karartılır.
- Fabrika Bluetooth uygulaması varken ünitenin Bluetooth kanalı açılmaz; telefonlar yine fabrika uygulamasından eşleştirilir.

**v2.2**
- Düzeltildi (araçta denenecek): Bluetooth ve USB müziğinin susması, ambiyans şeridinde bölge parlaklıkları, ekran parlaklığı.
- Farlar açık ve kapalıyken **ayrı ekran parlaklığı**; farları izleyen **şerit bölgesi** seçilebilir.
- Ayarlar başlıksız tek liste; medyada albüm adı yok. **Start-Stop ve konser salonu efekti kaldırıldı.**

**v2.1 (deneme; v2.2'de kaldırıldı)**
- **Start-Stop sayfası**: aracın bildirdiği durum görünür, ekrandan açılıp kapatılır.
- **Motor her çalıştığında kapat** (kapalı gelir): önce araca sorar, yalnızca Start-Stop açıksa tek bir kapatma komutu gönderir.

**v2**
- Uygulamanın tabanı ana projenin **4.21.2** sürümü oldu; bu fork'un araç özellikleri onun üzerine taşındı.
- Komut izni açıkken **radyo ve Bluetooth**, fabrika uygulaması açılmadan launcher'dan çalışır; telefonlar buradan eşleştirilir.
- **İnternet radyosu**, müzik videoları, tekrar ve karışık çalma, görünüm (skin) seçimi, açılış ekranı ve başlangıç bağlantıları.
- Ayarlanabilir **bakım aralıkları** ve hatırlatmalar, sınırsız MENU favorisi, kurulum yardımcısı, 26 dil.
- Düzeltildi: çalan müziğin Bluetooth'a geçince durması, uzun Araç durumu listesinin tuşların arkasına girmesi, yanlış yazılan
  "km/s" birimi.
- Yazılım güncelleme bu depoya bakar; cihaz raporları kimseye gönderilmez.

## Test edilen donanım

| | |
| --- | --- |
| Araç | VW Golf 7 (MQB) |
| Head unit | Allwinner A133 (`ceres-b6`), Android 10, TW platformu (`com.tw.*`) |
| Canbus | Hiworld Golf 7 kutusu (fabrika uygulaması: Araç ayarı `com.tw.car`) |
| Ambiyans şeridi | Raise LAMP&FRGN (Bluetooth LE) |

Aynı TW yazılımını kullanan başka head unit'lerde de çalışması beklenir; denenmemiştir.

## Bu fork'un eklediği özellikler

**Araç ve Canbus**
- **Araç durumu**: kapılar, bagaj, sürücü kemeri, akü voltajı ve farlar canlı gösterilir. Sayfanın altındaki
  üç tuş: **Bakım**, **Canlı veri** ve **Ortam**.
- **Gösterge paneli** (Araç → Canlı veri): hız, motor devri, akü voltajı, bu yolculuğun mesafesi, sürüş puanı ve
  dinlenme voltajı ortalaması.
- **Gezi sayfaları (Canbus)**: *Başlangıçtan beri*, *Yakıt aldıktan sonra*, *Uzun süreli*; aracın kendi verisiyle:
  mesafe, süre, ortalama hız, ortalama tüketim, seyir aralığı. Tüm sayfa arka plan resmi seçilebilir (1024×444 önerilir).
- **Yolculuk geçmişi**: CSV dışa aktarma, son 10 yolculuğun toplamı, aylık toplamlar ve son yolculuklar (mesafe, süre, tüketim, girilen yakıt fiyatına göre tutar,
  sürüş puanı). GPS ile arka planda da kaydedilir.
- **Akü geçmişi** (Araç → Akü geçmişi): kontak açıldıktan sonra ölçülen dinlenme voltajı, durum ve eğilim.
- **Kontak kapanınca yolculuk özeti** ve **sürüş puanı** (sert fren ve sert kalkış sayılır), MIB açılır penceresinde.
- **Uyarılar** (MIB açılır penceresi): sürüşte açık kapı / bagaj ve bağlanmamış sürücü kemeri; zayıf akü; şarj sorunu.
- **Bekleme saati**: kontak kapandıktan birkaç saniye sonra MIB ünitelerindeki gibi siyah ekranda büyük saat.
  Dokununca launcher döner.
- **Ekran parlaklığı**: farlar açık ve kapalıyken ayrı değer; ünite izin veriyorsa kendi aydınlatması, vermiyorsa görüntü karartma.
- **Aracın kendi ayarları** (Ayarlar, listenin altında): fabrikadaki "Araç ayarı" uygulamasının **Işıklar**,
  **Açma ve kapama** ve **Aynalar ve silecekler** sayfaları launcher içinden okunur ve (komut izni açıksa, onaydan sonra)
  değiştirilir.
- **Bakım sayfası**: kilometre, yağ ve bakım aralıkları, muayene tarihi, **akü değişim tarihi** ve **triger değişim kilometresi**.
- **Lastik basıncı sayfası** ve launcher içinden **lastik basıncı sıfırlama** (onaylı).
- **Otomatik gece haritası**: farlar yanınca harita gece görünümüne geçer.

**Medya, radyo, ışık**
- **Radyo**: fabrika radyonun tunerini aynalar ve kumanda eder: frekans, RDS adı, 18 hafıza × 3 sayfa, band tuşu,
  istasyon listesi, elle ayar, hafızaya kaydetme ve istasyon logoları. "Üniteye komut göndermeye izin ver"
  açıkken launcher radyoyu fabrika uygulamasını açmadan kendisi başlatır; kapalıyken ses fabrika radyodan çalar.
- **İnternet radyosu** ve ana projenin 4.21.2 sürümüne kadarki yenilikleri (ayrıntı: CHANGELOG-TR.md).
- **Bluetooth müzik**: şarkı bilgisi fabrika Bluetooth uygulamasının medya oturumundan gelir; sonraki / önceki /
  oynat-durdur tuşları fabrika uygulamasına gerçekten ulaşır; albüm kapağı internetten bulunur (kapatılabilir).
- **Ambiyans şeridi**: Raise LAMP&FRGN şeridi Bluetooth LE ile doğrudan launcher'dan kontrol edilir; **iki bölge**
  ayrı renk ve parlaklıkla sürülür. İsteğe bağlı **otomasyon**: kontak kapanınca
  (gecikmeyle) kararır, farlar yanıkken / sönükken ayrı seviye oranı alır.

**Genel**
- **Türkçe arayüz**: Ayarlar → Dil. MIB 2 görünümü aynen korunur; yalnızca metinler Türkçedir
  (sesli navigasyon ve sokak adları dahil). Çeviriler `mib/Tr.java` içindedir.
- **Uygulamalar** listesinde uzun basış menüsü (MENU'ye ekle, telefon / radyo uygulaması yap, bilgi, kaldır);
  **Telefon** karosu fabrika Bluetooth uygulamasını (`com.tw.bt`) açar.
- **Ayar yedeği**: ayarlar USB'ye tek dosya olarak kaydedilir ve geri yüklenir.
- **Tanılama kaydedici** ve **uygulama içi ekran görüntüsü** (aşağıda).

Ayrıntılı geçmiş: [CHANGELOG-TR.md](CHANGELOG-TR.md). Protokol notları: [docs/](docs/).

## Durum: neler çalışıyor, neler yolda

"Çalışıyor" yazanlar araçta görüldü.

| Özellik | Durum |
| --- | --- |
| Türkçe arayüz, MIB 2 görünümü | Çalışıyor |
| Medya (USB / Bluetooth), müzik tuşları | Çalışıyor (v2.4 sonrası araçta görüldü) |
| Bluetooth müziğinde süre çubuğu ve albüm kapağı | v2.7'de düzeltildi, sonucu araçta görülecek |
| Gezi sayfaları, yolculuk geçmişi, lastik basıncı | Çalışıyor |
| Radyo (fabrika tuneri) | Çalışıyor; fabrika radyonun logo veritabanı henüz okunmuyor |
| Ekran parlaklığı (farlara göre) | **Yeni** (v2.2), araçta denenecek |
| Ünitenin ses işlemcisi | Araçta çalıştı (v2.5, kapalı gelir) |
| Radyo, fabrika uygulaması açılmadan | Çalışıyor (v2.4 sonrası araçta görüldü) |
| Ambiyans şeridi (BLE) | Build 60 hali (v2.9), araçta yeniden denenecek; telefonun Bluetooth'u kapalı olmalı |
| Akü ve triger değişim kaydı | **Yeni** (v2.10), araçta denenecek |
| Kontak kapanınca telefon hatırlatması | **Yeni** (v2.11), araçta denenecek |
| Kapı / kemer uyarısı | Çalışıyor |
| Kontak olayları: yolculuk özeti, akü uyarıları, bekleme saati, gösterge paneli | **Yeni**, araçta denenecek |
| Aracın kendi ayarları: okuma (Işıklar) | Çalışıyor |
| Aracın kendi ayarları: değiştirme, Açma ve kapama, Aynalar ve silecekler | **Yeni**, araçta denenecek |
| Birimler, Park ve manevra, Çok işlevli ekran, Sürücü asistanı sayfaları | **Yolda**: fabrika "Araç ayarı" uygulamasının APK dosyası gerekiyor |
| Sürüş modu / ESC ayarları | **Yolda**: araçtan kayıt gerekiyor |
| Navigasyon (OpenStreetMap) | Upstream'den, internet / çevrimdışı harita |
| Arama ekranı (rehber, arama kaydı) | **Yolda**; komut izni kapalıyken Telefon karosu fabrika Bluetooth uygulamasını açar |
| DPF, OBD-II hata kodları, su / yağ / dış sıcaklık | Kapalı: [Başarısız denemeler](#başarısız-denemeler-ve-tekrar-denenecekler) |

Upstream'in QF cihaza özel parçaları (Goodocom Bluetooth eşleştirme sayfaları, QF tuner) TW
cihazlarda gizlenir veya kullanılmaz.

## Başarısız denemeler ve tekrar denenecekler

Araçta sonuç vermediği için kapatılan, geri alınan ya da kaldırılan konular. Kodları git geçmişinde durur; OBD-II kodu uygulamanın
içinde de kapalı olarak bekler (`Elm327Link.AVAILABLE`).

| Konu | Ne oldu | Şu an | Tekrar denemek için gereken |
| --- | --- | --- | --- |
| **DPF değerleri** (kurum, kül, rejenerasyon) | Başka bir VAG dizelinin (Golf 7 GTD) sorgu numaraları denendi; 1.6 TDI CLHB'de ölçüm alınamadı (v2.6 – v2.8) | Kapalı (v2.9) | Adaptörün ham yanıtları; aynı adaptörle bu değerleri gösteren bir telefon uygulamasının sonucu; CLHB için doğru numaralar |
| **OBD-II hata kodu okuma** (ELM327) | "Araç cevap vermedi" sonucu alındı. Devir ve su sıcaklığı aynı adaptörden okunabildi, yani bağlantı vardı | Kapalı (v2.9) | "Adaptörün yanıtı" satırlarının ya da tanılama kaydının araçtan alınması |
| **Motor sayfası, su / yağ / dış sıcaklık** (ELM327) | Su sıcaklığı geldi, yağ ve dış sıcaklık gelmedi | Kapalı (v2.9) | OBD-II işi yeniden açılınca, aracın standart listede ne verdiğine bakılacak |
| **Ambiyans: iki bölgenin parlaklığı ayrı ayrı** | v2.2'de iki parlaklık komutu birlikte gönderildi; renk değişirken parlama yaptı | Build 60 hali (v2.9). Bilinen kusuru: bölgelerin parlaklığı farklıyken 2. bölge elle ayarlanamayabilir | Şeridin iki komuta tek tek verdiği tepkinin araçta görülmesi |
| **Ambiyans: farı izleyecek bölgeyi seçme** | 2. bölge seçiliyken şerit farları izlemedi; v2.8'deki düzeltme araçta denenmeden geri alındı | Kaldırıldı (v2.9). Build 60'ta far otomasyonu yalnızca 2. bölgeyi değiştiriyordu | Far bilgisinin launcher'a gelip gelmediğini gösteren kayıt |
| **Start-Stop'u launcher'dan kapatma** | v2.1'de denendi, araç testinden sonra istenmedi | Kaldırıldı (v2.2) | Şimdilik planlanmıyor |
| **Konser salonu efekti** | İstenmedi | Kaldırıldı (v2.2) | Planlanmıyor; yerine ünitenin ses işlemcisi var |

Launcher'ın düzeltemediği konular: ünitenin uzun süre kapalı kalınca **saatini kaybetmesi** ve **açılıştaki "android" ekranının uzun sürmesi**.
İkisi de launcher başlamadan önce olur. Bakılacak yerler: sürekli 12 V (B+) beslemesi, Android'in saat dilimi, ünitenin uyku ayarı.

## Kurulum

1. [Releases](../../releases) sayfasından istediğiniz sürümün **TheCarLauncher_tw.apk** dosyasını indirin
   (*Pre-release* yazanlar test sürümüdür). Sürümler otomatik derlenir (`build-N`).
2. USB belleğe koyup cihazda açın, gerekirse *Bilinmeyen kaynaklardan kurulum*a izin verin.
   Eskisinin üzerine kurulur, ayarlar korunur. Eski sürüme dönmek için uygulamayı kaldırmak gerekir ve ayarlar
   silinir; önce **Ayarlar → Ayar yedeği** ile yedek alın.
3. Home tuşuna basıp **MibDroid**'i seçin → *Her zaman*.

*Yazılım güncelleme* sayfası yalnızca `main` dalının sürümlerini önerir; test sürümleri elle kurulur.

Android 5.0 veya üzeri gerekir.

## İlk ayarlar

| Ayar | Nerede | Ne işe yarar |
| --- | --- | --- |
| Dil/Language → Türkçe | Ayarlar → Dil/Language | Arayüz dili |
| Yolculuk verilerini OBD'den al | Ayarlar → Araç | Gezi, araç durumu, uyarılar ve kontak olayları için araç verisini okur |
| Üniteye komut göndermeye izin ver | Ayarlar → Araç | Lastik sıfırlama, Bluetooth / radyo kumandası ve aracın kendi ayarlarını okuma-değiştirme için gerekir |
| Araç bildirimleri, Kontak kapalıyken saat ekranı | Ayarlar → Araç | Yolculuk özeti, akü uyarıları ve bekleme saati (ikisi de açık gelir) |
| Bildirim erişimi | Medya → Kaynak | Bluetooth şarkı bilgisi |
| Bluetooth (yakındaki cihazlar) / Konum | İlk açılışta istenir | Ambiyans şeridini aramak için |
| Ambiyans şeridi (Bluetooth LE) | Ayarlar | Telefonun Bluetooth'unu kapatıp şeridi arayın |

## Güvenlik: araca komut gönderme

Varsayılan olarak launcher araca ve üniteye **hiçbir şey göndermez**; yalnızca dinler. Bir şey gönderen her
özellik (lastik sıfırlama, Bluetooth tuşları, radyo kumandası, aracın ayar sayfalarını isteme ve değiştirme)
**"Üniteye komut göndermeye izin ver"** anahtarının arkasındadır ve fabrika uygulamasının kullandığı mesajların
aynısını kullanır. Aracın ayarlarını değiştirmeden önce launcher her açılışta bir kez onay sorar; izin verilen
değerleri fabrika uygulamasının listelerinden aldığı için yalnızca bilinen değerler gönderilir, değerleri
doğrulanmamış ayarlar salt okunur kalır.
Kritik ayarlar (ör. ESC) eklenirse ayrıca onay penceresi ile sorulacaktır.

## Sorun olursa: tanılama kaydı ve ekran görüntüsü

*Ayarlar → Tanılama kaydı*:

- **Tanılama kaydı**: açıkken sistem bilgisini, hataları, Canbus çerçevelerini, Bluetooth ve BLE
  olaylarını (konum olmadan) kaydeder. *Kaydı USB'ye aktar* ile dosyayı alın.
- **10 saniye sonra ekran görüntüsü**: dokunun, istediğiniz ekranı açın; 10 saniye sonra launcher
  penceresinin görüntüsü USB belleğe ya da İndirilenler klasörüne (`TheCarLauncher-screenshots`)
  kaydedilir. Sokak adı varsayılan olarak gizlenir. Harita ve video gibi ayrı yüzeyler görüntüye
  girmez.

## Derleme

```
./gradlew assembleTwRelease
```

JDK 17 ve Android SDK (API 34) gerekir. GitHub Actions her push'ta birim testlerini çalıştırır, APK üretir ve
sürüm olarak yayınlar. Sahte bir TW ünitesiyle yapılan öykünücü testi (`tools/emulator-test`) yalnızca istenince çalışır.

**İmza anahtarı:** CI, APK'yı GitHub secret'larındaki anahtarla imzalar (`SIGNING_KEYSTORE_BASE64`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`). Secret yoksa (fork, pull request ya da yerel derleme) `keystore/` altındaki anahtar kullanılır. Anahtar değişirse yeni sürüm eskisinin üzerine kurulamaz; önce Ayar yedeği alıp uygulamayı kaldırın.

## Upstream ile birleştirme ve çeviri

Türkçe metinler yalnızca `Tr.java` içindedir, İngilizce metne göre eşleşir; upstream'in `s("Sırpça", "English")`
çağrılarına dokunulmaz (birleştirme temiz kalsın). Her upstream sürümünden sonra:

```
powershell -ExecutionPolicy Bypass -File tools/check-translations.ps1
```

eksik çevirileri listeler; eklenir, bülten `CHANGELOG-TR.md` dosyasına yazılır. Ayrıntı: [CLAUDE.md](CLAUDE.md).

## Ekran görüntüleri

v2'nin 1024×600 öykünücü görüntüleri; değerler deneme verisidir, araçtan alınmamıştır. Alttaki Android tuşları öykünücüye aittir.

| | |
| --- | --- |
| ![MENU](docs/screenshots/tr/menu.png) | ![Araç durumu](docs/screenshots/tr/arac-durumu.png) |
| ![Gösterge paneli](docs/screenshots/tr/gosterge-paneli.png) | ![Yolculuk özeti](docs/screenshots/tr/yolculuk-ozeti.png) |
| ![Bekleme saati](docs/screenshots/tr/bekleme-saati.png) | ![Aracın kendi ayarları: Işıklar](docs/screenshots/tr/arac-ayarlari.png) |

Ana projenin İngilizce görüntüleri [README-upstream.md](README-upstream.md) içindedir.

## Telif ve lisanslar

Simge, döşeme ve araç resimleri proje sahibi tarafından bu kişisel, ticari olmayan launcher için
sağlanmıştır; sahiplerinin malıdır. Tüm markalar sahiplerine aittir. Yazı tipi Source Sans 3 (SIL OFL),
harita ve veri kaynakları ve diğer lisanslar için bkz. [README-upstream.md](README-upstream.md#artwork-and-licences)
ile `NOTICE` ve `licenses/` klasörü.
