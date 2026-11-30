# AtlasKid

AtlasKid, çocukların öğrenme etkinliklerini ve ekran süresini ebeveynleriyle birlikte yönetmesi için geliştirilen bir uygulama ailesidir. Android çocuk uygulaması, Windows ve Android ebeveyn arayüzleri ile yerel aile bağlantısı içerir.

> **Geliştirme durumu — 30 Kasım 2026:** Ürün geliştirme ve manuel kabul testi aşamasındadır. **0.6.0-alpha nihai kabulü verilmemiştir.** Bileşen sürümleri birbirinden bağımsızdır; aşağıdaki bilgiler mağazaya yayın veya üretime hazır olma beyanı değildir.

## Projede neler var?

| Bileşen | Konum | Durum |
| --- | --- | --- |
| Android Child | [`android_app/`](android_app/) | Fiziksel tablette denenmiş çocuk uygulaması; kilitli mod, Akademi ve aile iletişimi geliştirmeleri içerir. Gradle sürümü `0.5.15-dev.1`. |
| Windows Parent | [`windows_parent/`](windows_parent/) | React arayüzü ve pywebview tabanlı yerel Windows önizlemesi. Ebeveyn yönetimi için gerçek yerel aile bağlantısını kullanır. |
| Android Parent | [`android_parent/`](android_parent/) | Ebeveyn uygulaması ve emülatör üzerinden yerel aile bağlantısı. Gradle sürümü `0.1.3-dev.1`. |
| iOS Parent | [`ios_parent/`](ios_parent/) | SwiftUI kaynak çalışması; macOS/Xcode derlemesi ve fiziksel cihaz kabulü doğrulanmamıştır. |
| Akademi içeriği | [`academy/`](academy/) | Görevler, soru üreticileri ve sürümlenmiş 2. sınıf içerik paketi. |
| Yerel servis ve alan mantığı | [`parent_console/`](parent_console/) | Cihaz eşleştirme, TLS bağlantısı, ebeveyn yönetimi, öğrenme ve ödül işlemleri. |

## Öğrenme ve ekran süresi

- Çocuk Akademi'de atanmış etkinlikleri açabilir; ebeveynler görevleri ve uygun sonuçları inceleyebilir. Öğrenme ödülleri, ebeveynin tanımladığı günlük kullanım kurallarını aşmak için kullanılmaz.
- 2. sınıf paketi **600 test ve 6.000 soru** içerir. Mevcut uygulamada biçimi desteklenen **439 test** kullanılabilir; görsel veya süreli gösterim gerektiren **161 test** henüz etkin değildir. İçeriklerin pedagojik ve dil incelemesi tamamlanmış sayılmamalıdır.
- Bekleme ekranında sınıf düzeyine göre **300 keşif kartı** ve bunlara bağlı **128 farklı paket görseli** bulunur. Kartlar karıştırılmış sırayla gösterilir.
- Günlük toplam bütçe ile tek oturum süresi ayrı kavramlardır. Kullanım onayı, yönetilen cihaz ve kurtarma koşulları merkezi güvenlik kontrollerine bağlıdır.
- `5ad0452`, iki dakikalık fiziksel oturum denemesi için korunan `CORE_SESSION_VERIFIED` referansıdır. Bu referans bütün özellikler veya sonraki APK'lar için otomatik kabul anlamına gelmez.

İçerik ekleme, görev atama ve test akışı için [Akademi geliştirici rehberine](docs/AKADEMI_GELISTIRICI_REHBERI_TR.md) bakın.

## Güvenlik ve bilinen sınırlamalar

- Eşleştirilmiş aile iletişimi yerel ağ ve TLS kullanır. Aile verilerini, özel anahtarları, sertifikaları ve eşleştirme bilgilerini Git'e eklemeyin.
- Device Owner, ADB ve çevrimdışı ebeveyn kurtarması korunmalıdır. APK güncellemesinde mevcut imza uyumluluğu ve ilgili kurtarma kanıtı kontrol edilmeli; güvenlik engelleri atlatılmamalıdır.
- İnternet filtrelemesi DNS temellidir; şifreli DNS, doğrudan IP ve önbellek gibi yolların tamamında engelleme garanti edilmez. Ebeveynin zorunlu tuttuğu koruma kullanılamıyorsa bu durum sessizce atlanmamalıdır. Web alan adı engeli ile uygulama engeli ayrı özelliklerdir.
- Görüşme ve konum özellikleri cihaz izni, açık kullanım göstergeleri ve mevcut aile ayarlarıyla çalışır. Tek bir başarılı deneme tüm cihaz ve ağ koşullarının doğrulandığı anlamına gelmez.
- Üçüncü taraf uygulamaları topluca zorla sonlandırma uygulanmış değildir. Samsung Knox üzerinden olası çözüm için uygun SDK/lisans ve cihaz üstünde doğrulama gerekir.
- Google Play ve Apple App Store yayın koşulları, uygulamaların gerçek davranışı ve hedef kitlesi üzerinden ayrıca değerlendirilmelidir.

Ayrıntılı doğrulama durumu ve açık işler: [Durum raporu](docs/DURUM_RAPORU_2026-11-30_TR.md) · [Proje durum geçmişi](docs/PROJECT_STATUS.md).

## Geliştirme ortamı

- Windows; Windows Parent için Microsoft Edge WebView2 çalışma ortamı.
- Python ortamı ve [`requirements.txt`](requirements.txt), [`requirements-dev.txt`](requirements-dev.txt), [`windows_parent/requirements.txt`](windows_parent/requirements.txt) bağımlılıkları.
- Node.js ve pnpm; Windows arayüzünün bağımlılık kilidi [`windows_parent/frontend/pnpm-lock.yaml`](windows_parent/frontend/pnpm-lock.yaml) içindedir.
- Android Studio, Android SDK ve **Java 21**. Android projeleri Gradle Wrapper kullanır; Child ve Parent `compileSdk 36` ile yapılandırılmıştır.
- iOS derlemesi için ayrıca macOS ve uygun Xcode ortamı gerekir; bu ortamda derleme doğrulanmamıştır.

### Windows Parent'ı derleme

Depo kökünden, bağımlılıkları kurulmuş yalıtılmış Python ortamında:

```powershell
python -m pip install -r requirements.txt -r windows_parent/requirements.txt -r requirements-build.txt
Push-Location windows_parent/frontend
pnpm install --frozen-lockfile
Pop-Location
.\scripts\build_modern_windows.ps1
```

Komut, frontend'i derler ve `work/modern-windows/AtlasKidModern/` altında imzasız geliştirme paketi oluşturur. Çalıştırılabilir dosya `AtlasKidModern.exe` adını taşır. Bu önizleme mevcut aile verilerini `%LOCALAPPDATA%\AtlasKid\data\lan` altında arar; gerekli aile ve TLS dosyaları yoksa yeni bir aileyi sessizce oluşturmak yerine açılışı durdurur. Aynı yerel servisi kullanan ikinci ebeveyn panelini eş zamanlı başlatmayın.

### Android uygulamalarını derleme

Java 21 ve Android SDK yollarını ortamınıza göre ayarladıktan sonra:

```powershell
Push-Location android_app
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
Pop-Location

Push-Location android_parent
.\gradlew.bat :app:assembleDebug
Pop-Location
```

Debug APK'lar ilgili projenin `app/build/outputs/apk/debug/` klasöründe oluşur. Bunlar yayın imzalı paket değildir. Fiziksel cihaza kurmadan önce imza uyumluluğunu, etkin test durumunu ve güvenli kurtarma koşullarını doğrulayın; uygulamayı kaldırarak veya veri silerek güncellemeyin.

### Python testleri

```powershell
python -m pip install -r requirements.txt -r requirements-dev.txt
python -m pytest -q
```

Derlemenin veya otomatik testlerin başarılı olması fiziksel cihazda uçtan uca kabul testi yerine geçmez.

## Repo düzeni ve eski prototip

`shared/` ortak modelleri, `tests/` otomatik testleri, `docs/` proje ve kabul belgelerini içerir. `mock_device/`, `Baslat.cmd`, `Panel.cmd` ve eski Tkinter/terminal akışları tarihsel PC prototipi veya simülasyonuyla ilgilidir; modern Windows Parent ile aynı uygulama olarak değerlendirilmemelidir.

Kişisel aile verileri ve yerel kurulum artefaktları Git geçmişinin yerine geçmez. Sürümlü kaynakları ve korunmuş `CORE_SESSION_VERIFIED` temelini değiştirmeden çalışma yürütün.
