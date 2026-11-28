# Atlaskid

Ebeveyn kontrolü ve öğrenme ödül sistemi — Android çocuk uygulaması, Windows ebeveyn paneli ve panele gömülü yerel bağlantı servisi.

## Güncel yönetilen cihaz önizlemesi — 16 Eylül 2026

Fiziksel tablet için `Panel.cmd` kullanılır. Bağımlılıklar `requirements.txt`, geliştirme araçları `requirements-dev.txt` içindedir. Aşağıdaki CLI bölümü eski PC simülasyonunu anlatır; fiziksel cihaz kontrolünün yerine geçmez.

- [Device Owner hazırlık raporu, A–O](docs/play-readiness/device-owner-readiness-report.md)
- [Manuel kurulum ve 19 adımlı gerçek cihaz kabul listesi](docs/play-readiness/device-owner-acceptance.md)
- APK: `android_app/app/build/outputs/apk/debug/app-debug.apk`, `0.4.0-managed-preview`, debug.

83 Python testi, 5 alt test ve 10 Android JVM testi geçti. Derleme başarılı; Android lint 0 hata / 53 uyarı. Device Owner sonrası fiziksel kiosk kabulü yapılmadı. Bu bir Google Play yayın onayı veya production-ready beyanı değildir.

## Çalıştırma

Python 3.10 veya üzeri gerekir. Ek paket gerekmez.

Windows'ta `Baslat.cmd` dosyasına çift tıklayın. Alternatif olarak proje klasöründe:

```powershell
python -m parent_console
```

Cihaz 60 dakika süreyle, kilitli ve simüle internet açık olarak başlar. `unlock` sayacı başlatır. Sayaç gerçek geçen zamana göre, komut beklenirken de çalışır. `status` güncel durumu gösterir; ekran sürekli yenilenmez.

| Komut | İşlev |
| --- | --- |
| status | Kalan süre, kilit ve internet durumu |
| unlock | Süre varsa cihazı aç ve sayacı başlat |
| lock | Kilitle ve süre tüketimini durdur |
| bonus | 15 dakika ekle |
| bonus 5 | 5 dakika ekle |
| internet on | Simüle interneti aç |
| internet off | Simüle interneti kapat |
| events | Oturum olaylarını göster |
| help | Komut yardımı |
| exit | Çıkış (Ctrl+C de kullanılabilir) |

Süre sıfırda otomatik kilitlenir. Bonus eklemek kilidi açmaz; ardından `unlock` gerekir. İnternetin kapanması süre tüketimini durdurmaz.

Hızlı deneme için `python -m parent_console --minutes 0.1` ile başlayıp `unlock` yazın. Altı saniye sonra `status` ile otomatik kilidi kontrol edin.

Olaylar UTC zamanlarıyla `logs/events.log` dosyasına JSON satırları olarak eklenir. Farklı konum için `--log yol` kullanılabilir. Yazma hatası olursa uyarı verilir ve olaylar bellekte korunur. Loglar Git tarafından yok sayılır. Her açılış yeni bir simülasyon başlatır; kalan süre ve cihaz durumu oturumlar arasında kaydedilmez.

## Test

```powershell
python -m unittest discover -s tests -v
```

## Yapı

- `parent_console/`: terminal arayüzü ve arka plan sayacı
- `mock_device/`: sahte cihaz davranışları
- `shared/`: ortak olay modeli
- `tests/`: davranış ve gerçek konsol süreci testleri
- `docs/`: kapsam ve kabul senaryosu
- `android_app/`: ilerisi için ayrılmış boş iskelet

Bu sürüm bilgisayarın gerçek internetini veya kilidini değiştirmez. Android Studio, ADB ve tablet entegrasyonu içermez.

## Düğmeli masaüstü paneli

`Panel.cmd` dosyasına çift tıklayın veya `python -m parent_console.gui` çalıştırın. Terminal simülasyonundan çıktıktan sonra paneli açın; iki arayüz ayrı simülasyon oturumlarıdır.

Panelde kalan süre otomatik güncellenir. Cihazı aç, Kilitle, +15 dakika ve internet düğmeleri ile kontrol edin. Süre dolunca otomatik kilitlenir. Olaylar pencerede ve `logs/panel.log` dosyasında tutulur. Pencere kapatılıp açıldığında yeni bir 60 dakikalık oturum başlar. Hızlı test: `python -m parent_console.gui --minutes 0.1`.

Panel Python ile gelen Tkinter kullanır. Tkinter içermeyen Python kurulumlarında Tcl/Tk bileşeni gerekir. Arayüz testleri pencere oluşturabilen bir masaüstü oturumu gerektirir.

## Örnek kullanım özeti

Panelin üstündeki **Kullanım özeti** düğmesi internet alan adlarını ve YouTube video başlığı/kanal/izlenen süre tablosunu açar. Tüm kayıtlar kurgusal demo verisidir; gerçek geçmiş toplanmaz. Ayrıntılar: `docs/usage-tracking.md`.

## Ebeveyn ve günlük rutinler

Panel ilk açılışta en az 8 karakterli ebeveyn şifresi oluşturmanızı ister. Çocuk uygulaması demo penceresinin X/Alt+F4 veya çıkış düğmesiyle kapatılması, görev yönetimi ve toplu cihaz işlemleri şifre ister. Ebeveyn panelinin kendisi normal kapanır. Windows Görev Yöneticisi, terminali kapatma, dosyaları değiştirme veya bilgisayarı kapatma engellenmez; bu bir işletim sistemi koruması değildir. Terminal sürümü şifreli değildir.

Günlük görevler bölümünde görev adı ve HH:MM saatiyle ekleyin, seçili görevi kaldırın veya bugün tamamlandı işaretleyin. Hatırlatıcılar isteğe bağlıdır; panel açıkken, yerel saatte her görev için günde bir kez gösterilir. Geçmiş saatte bekleyen görevler açılışta hatırlatılır. Onaylamak görevi tamamlamaz. Ebeveyn görev penceresini işiniz bitince kapatın.

Şifre PBKDF2-SHA256 ile tuzlanmış özet olarak, görevlerle birlikte Git dışında tutulan data/family.json dosyasında saklanır. Şifre kurtarma arayüzü henüz yoktur.

Tüm uygulamaları sonlandır kontrolü yalnızca sahte uygulama listesini temizler ve sahte cihazı kilitler. Tableti kapat yalnızca simüle cihazı kapatır; aynı düğmeyle simülasyon tekrar başlatılabilir. Gerçek tablet kapatma veya uygulama sonlandırma entegrasyonu yoktur.

Kullanım özetinde oyunlar için başlangıç/bitiş ve oynama süresi içeren ayrı DEMO sekmesi bulunur. Bu veriler gerçek oyun takibi değildir.

## Çocuk uygulamasından çıkış ve konum

**Çocuk uygulaması · DEMO** ayrı bir çocuk ekranı açar. X, Alt+F4 ve Uygulamadan çık aynı ebeveyn şifresini sorar; yanlış şifre veya iptal pencereyi açık bırakır. Doğru şifre çocuk ekranını kapatıp simülasyonu kilitler. Şifre uygulama içindeki kurulumda belirlenir; kodda ortak sabit şifre yoktur. Ebeveyn panelini kapatmak bütün PC demo sürecini kapatır; gerçek tablette bağımsız koruma henüz yoktur.

**Tablet konumu** ebeveyn şifresinden sonra açılır. Başlangıçta konum yoktur. Örnek konum göster düğmesi sabit, cihaza ait olmayan koordinat, kayıt zamanı ve doğruluk gösterir. Gerçek GPS veya ağ isteği yapılmaz. Gerçek tablet konumu ve tablette şifreli çıkış Android aşamasının gereksinimleridir; cihaz eşleştirme, görünür izinler ve işletim sistemi davranışları o aşamada doğrulanacaktır.

## Güncel panel erişimi ve canlı demo haritası

Ebeveyn paneli açılışı, görevler, konum ve toplu cihaz işlemleri artık şifre sormaz. Şifre yalnızca çocuk ekranının çıkışında doğrulanır. Henüz şifre belirlenmediyse çocuk ekranını ilk açarken bir defalık şifre oluşturulur.

Tablet konumu penceresi açılır açılmaz şematik haritada örnek tablet işaretçisi saniyede bir hareket eder; demo koordinatları ve güncelleme saati yenilenir. Harita gerçek coğrafi altlık değildir; yerler ve rota kurgusaldır. Sinyali kes düğmesi son örnek noktayı sabitler, Demoyu sürdür animasyonu başlatır. Gerçek GPS verisi veya harita servisi kullanılmaz. Bu bölüm önceki şifre/konum davranışı açıklamalarının yerine geçer.

## Google Play hazırlığı

[İzin akışı, veri politikası taslağı ve yayın kontrol listesi](docs/play-readiness/README.md). Durum: dokümantasyon hazır; Android uygulaması ve Google Play onayı henüz yok.

## Kalıcı 24 saatlik hak — güncel panel davranışı

Normal `python -m parent_console.gui` açılışı `data/device.json` kaydını kullanır. İlk başlangıçta 60 dakika verilir; bu başlangıçtan itibaren her 24 saatte hak 60 dakikaya yenilenir ve kilitli başlar. Eski süre/bonus birikmez. Takvim gece yarısı esas alınmaz. Paneli tekrar açmak hak vermez; süre, kilit, güç ve internet durumu saklanır.

Süre + / − düğmesi kalan süreye dakika ekler/çıkarır; eksi sonuç sıfıra indirilip kilitlenir. +15 dk düğmesi kalır. Görev yönetiminde Bugün tamamlandı ebeveyn onayıdır ve ödül dakikasını sorar. Aynı görev kimliği ve yerel gün için ödül bir kez verilir; tekrar açılış bunu sıfırlamaz. Görevin fiziksel olarak tamamlanması ebeveynin doğrulamasına dayanır; otomatik soru doğrulaması henüz yoktur.

Panel açıkken geçen zaman monotonik saatle ölçülür. Kilitliyken zaman tüketilmez. Kilit açıkken süreç kapanırsa tekrar açılışta aradaki zaman da düşülür; bu nedenle çıkmadan önce Kilitle kullanılabilir. Kayıt bozuksa yeni hak yaratılmaz; açılış hata verir. İkinci kalıcı panel aynı kaydı açamaz.

`--minutes 0.1` açıkça geçici deneme oturumudur; kalıcı hakkı değiştirmez. Terminal sürümü de geçici demodur. Üretim koruması değildir: yerel dosyaları silme/değiştirme, bilgisayar saatini ileri alma veya demo komutlarını kullanma PC prototipinde önlenmez. Güvenilir sunucu saati ve Android cihaz koruması henüz uygulanmadı. Önceki her açılışta yeni oturum açıklaması sadece geçici demolara aittir.

## Ebeveyn Analiz ve güçlendirilmiş yerel kayıt

Kullanım özeti artık **Ebeveyn Analiz** düğmesinden açılır; günlük/haftalık/aylık/yıllık grafikler ve DEMO/PC simülasyonu kaynak seçimi sunar. [Güncel güvenlik sınırları, saat davranışı ve analiz açıklaması](docs/security-and-analysis.md). Önceki düz JSON süre kaydı ilk açılışta yedeklenerek korumalı biçime taşınır.
