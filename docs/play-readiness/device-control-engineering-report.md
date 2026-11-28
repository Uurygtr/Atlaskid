# AtlasKid cihaz kontrolü — mühendislik raporu

Tarih: 16 Eylül 2026. Çalışma mevcut `C:\Users\deniz\OneDrive\Desktop\Atlaskid` içinde yapıldı; klon oluşturulmadı. Durum: **derlenen ve otomatik testleri geçen kontrol önizlemesi; production-ready veya fiziksel cihaz kabulü tamamlanmış sürüm değildir.**

## 1. Root cause'lar

- Canlı ret testinde iki farklı panel sürecinin aynı 8765 portunu dinlediği bulundu. Windows üzerinde HTTPServer'ın SO_REUSEADDR davranışı, açık panel ile tableti alan servis arasında durum ayrışmasına yol açıyordu. `ExclusiveHTTPServer` ile port yeniden kullanımı kapatıldı ve Windows SO_EXCLUSIVEADDRUSE eklendi. İki eski panel kapatılıp tek panel başlatıldı; dinleyici tek PID olarak doğrulandı. Bu düzeltme PC tarafındadır; yeni APK gerektirmez.

- APK normal Android uygulamasıydı; immersive görünüm/Back engelleme gerçek kiosk yetkisi sağlamıyordu. Device Owner + yönetilen lock task kurulumu eksikti.
- Eski cihaz komutları kalıcı cihaz/açılış/istek bağlamı ve doğrulanmış sonuç yerine basit işlem adları kullanıyordu. “Komut gönderildi” ile “cihazda uygulandı” ayrılmıyordu.
- Oturum durumu farklı boolean alanlarından, eğitim ödülü de istemci beyanından türetiliyordu. Yeniden bağlanma/başlatma için merkezi kurallar gerekliydi.
- PC demo hareketleri ve gerçek tablet komutları aynı arayüzden erişilebiliyordu. Önceki testler gerçek bağlantı bileşenini oluşturabilmişti.
- Android lint eski Java ekranında üç `setOrientation(1)` kullanımı ve özel Usage Access iznini işaretledi. Sabitler düzeltildi; yalnızca Usage Access bildirimi, kullanıcı tarafından Settings/AppOps üzerinden verilmesi açıklanarak dar kapsamlı işaretlendi. Lint genel olarak kapatılmadı.

## 2. Değiştirilen dosyalar

Bu çalışmanın ana dosyaları (önceden var olan diğer kaydedilmemiş çalışmalar korunmuştur):

| Alan | Dosyalar |
|---|---|
| Android yapılandırma | `android_app/app/build.gradle`, `android_app/app/src/main/AndroidManifest.xml`, `android_app/app/src/main/res/xml/device_admin.xml` |
| Android kontrol | `AtlasAdminReceiver.java`, `DeviceControl.java`, `SessionGate.java`, `ChildStateMachine.java`, `CommandVerifier.java`, `ControlSetup.kt` |
| Android mevcut akış | `BootReceiver.java`, `ScreenTimeService.java`, `LanClient.java`, `ComposeMainActivity.kt`, `EducationMode.kt`, `ParentAuth.java`, `MainActivity.java` |
| PC/servis | `parent_console/control_protocol.py`, `reward_engine.py`, `lan_bridge.py`, `gui.py`, `tray.py`, `tablet_analysis.py` |
| Test ve bağımlılıklar | `tests/conftest.py`, `test_control_protocol.py`, `test_android_core.py`, `tests/java/ControlCoreTest.java`, `test_panel.py`, `test_family.py`, `test_simulation.py`, `requirements.txt`, `requirements-dev.txt` |
| Kanıt ve kontrol | Bu rapor, `device-control-manual-test.md`, `work/control-tests.xml`, Android lint raporu |

Android sınıf adları, aksi belirtilmedikçe `android_app/app/src/main/java/com/atlaskid/app/` altındadır. Repo durumunda birçok dosya hâlâ untracked; bu rapor bir Git commit/push yapıldığı anlamına gelmez.

## 3. Backend endpoint/event'leri

Mevcut taşıma **sertifika sabitlemeli HTTPS polling**; WebSocket kurulmuş gibi raporlanmıyor. Servis panel sürecinde 8765 üzerinde, yerel keşif 8766 üzerinde çalışıyor.

| İstek | Davranış |
|---|---|
| `POST /pair` | Süreli eşleştirme koduyla cihaz kimliği ve token |
| `POST /sync` | Protokol 3: boot/state/capabilities/approval_request/command_result; HMAC imzalı komut zarfı |
| `POST /tasks` | Görev kataloğu, ilerleme, son deneme durumu |
| `POST /attempts` | Cihaza/açılışa bağlı deneme ve sunucunun ürettiği sorular |
| `POST /attempts/submit` | Cevapları veya görev beyanını doğrulama, ebeveyn onay kuyruğu |

Ebeveyn işlemleri mevcut yerel `Bridge.decide`, `send_command`, `review_attempt` üzerinden yürür; internete açık yeni yönetici HTTP endpoint'i eklenmedi. Komutlar: approve/reject, pause_lock, limit_apps, screen_lock, reboot, shutdown (unsupported), gift_minutes, set_time, reward_grant ve mevcut internet/ekran işlemleri. Sonuçlar `SUCCESS`, `UNSUPPORTED`, `PERMISSION_REQUIRED`, `DEVICE_OWNER_REQUIRED`, `ERROR`.

## 4. Android servis/receiver/class'ları

`DeviceControl` yetkileri ve resmi DevicePolicyManager işlemlerini merkezileştirir. `AtlasAdminReceiver` cihaz yöneticisi bileşenidir. `SessionGate` kalıcı oturum ve monoton saatle süre takibini, `ChildStateMachine` saf geçiş kurallarını, `CommandVerifier` HMAC/scope/sıra doğrulamasını yönetir. `ControlSetup` şifreyle açılan ebeveyn ayarlarında yetki/allowlist alanıdır. Mevcut `BootReceiver`, foreground `ScreenTimeService`, VPN servisi ve `LanClient` bu yapıya bağlandı. Accessibility servisi eklenmedi.

## 5. Tablet state machine

Durumlar: BOOTING, WAITING_FOR_PARENT, APPROVED, CHILD_ACTIVE, TIME_EXPIRED, TASK_MODE, REWARD_PENDING, PAUSED_BY_PARENT, LOCKED_BY_PARENT, OFFLINE_LOCKED, ERROR.

Normal yol: boot → WAITING_FOR_PARENT → geçerli onay → APPROVED → CHILD_ACTIVE. Süre sıfır → TIME_EXPIRED → görev → TASK_MODE → REWARD_PENDING. Ebeveyn pause/lock ve bağlantı kaybı merkezi olaylarla uygulanır. UI uyumluluğu için `parent_approved` hâlâ saklanır ancak merkezi durumdan türetilir; bütün eski boolean'ların silindiği iddia edilmiyor.

**Ödül otomatik kilit açmaz.** Önceki ürün kuralını korumak için ödül süreyi artırır, ardından ayrı yerel/uzak ebeveyn onayı gerekir. LOCKED/PAUSED/OFFLINE durumundaki ödül bu kilidi kaldırmaz. Kullanıcının örnek reward → CHILD_SESSION yolu bu sürümde araya onay koyar.

## 6. Parent approval flow

Tablet isteği deviceId, profileId, bootId, requestId, timestamp, nonce, sessionType içerir. İstek 5 dakika, komut 60 saniye geçerli; saat sapması en fazla 30 saniye ileri tolere edilir. Uzak onay token ile HMAC-SHA256 imzalanır, TLS sertifikası sabitlenir. Tablet cihaz/açılış/istek/nonce/profil/tür ve artan sıra numarasını kontrol eder. Tüketilmiş istek ve komut makbuzu tekrar uygulamayı engeller. Protokol düşürme reddedilir.

Yerel şifre doğrulamasında PBKDF2 korunur; 5 yanlış denemeden sonra 60 saniye bekleme, açık ebeveyn oturumunda 60 saniye yetki süresi vardır. Yerel şifre doğrulaması ayrı güvenilen ebeveyn yoludur. Bağlantı yokken verilen yerel onay da en fazla 30 saniyelik bağlantı toleransına tabidir; ardından OFFLINE_LOCKED. Uzak onay/ödül bağlantısız oluşturulmaz. PC kapalıyken sınırsız yerel oturum bu sürümün davranışı değildir.

## 7. Device Owner / kiosk durumu

Kod: yönetilen allowlist, gerçek LOCK_TASK_MODE_LOCKED denetimi, kalıcı HOME, uninstall engeli, status bar kısıtlaması, safe boot/factory reset/add user/apps control/create windows kısıtlamaları. Onay yokken allowlist sadece AtlasKid; aktif oturumda ebeveynin seçtiği uygulamalar eklenir. Android 11+ için başka görev içine allowlist dışı Activity başlatılması da kısıtlanır. Ekran kilidi kullanılabilsin diye KEYGUARD özelliği açık, Home/Recent/notification/global actions özellikleri kapalı tutulur.

Yeni APK bağlandıktan sonra fiziksel tablet **Device Owner olmadığını** bildirdi; `managed_enabled=false`, `lock_task_active=false`. Bu, cihazın capability raporudur; ayrıca ADB/dumpsys okuması yapılamadı. Normal APK yüklemek bu yetkiyi sağlamaz. Gerçek kiosk kurulmadan gezinme bypass'ının çözüldüğü söylenemez. Resmi davranış: [Android lock task mode](https://developer.android.com/work/dpc/dedicated-devices/lock-task-mode).

## 8. “Tüm uygulamaları sonlandır” gerçek davranışı

Yeni anlam: **AtlasKid dışında kullanımı engelle**. Sayaç durdurulur, allowlist AtlasKid'e daraltılır ve AtlasKid açılır. Süreçlere force-stop uygulanmaz. Device Owner/yönetilen mod eksikse doğru hata döner. SUCCESS yalnızca Android yönetilen lock task durumunu doğrularsa üretilir; paket silme, root veya gizli API yoktur.

## 9. “Tableti kapat” gerçek davranışı

Ana arayüz **Ekranı kilitle** olarak değiştirildi; etkin DeviceAdmin gerektirir ve `lockNow()` kullanır. Kiosk güç kapatma değildir. Gerçek shutdown komutu `UNSUPPORTED` döner. Yetki penceresinde Device Owner varsa `reboot()` seçeneği sunulur. OEM/Knox shutdown entegrasyonu yapılmadı. Kaynak: [DevicePolicyManager resmi API](https://developer.android.com/reference/kotlin/android/app/admin/DevicePolicyManager).

## 10. Boot auto-start sonucu

BOOT_COMPLETED yeni bootId oluşturur, eski onayı iptal eder, foreground servisini başlatır; yönetilen cihazda HOME/Activity akışı AtlasKid'e döner. Uygulama yeniden açıldığında BOOT_COUNT da kontrol edilir. İşlem sırasında tamamlanmış süre ödülünün makbuzu açılışlar arasında korunur; eski yetkilendirme korunmaz. **Gerçek reboot/boot ekranı denenmedi.** Direct Boot, OEM pil politikaları ve sistem kilidi arkasındaki davranış kabul testindedir.

## 11. Home / Recent / gesture bypass test sonucu

Fiziksel Home/Recent/gesture, bildirim perdesi, quick settings, Settings deep link ve uninstall denemeleri **yapılmadı**. Otomatik JVM testi Android sistem gezinmesini doğrulamaz. Yönetilen API kodu ve derlemesi var; cihaz kabulü yok. Şifreli ebeveyn bakım modu 5 dakika süreyle lock task'tan çıkar; servis çalışır, süre dolunca yeniden kısıtlar. Yeniden başlatma ve uzak pause/lock bakım yetkisini iptal eder.

## 12. Task/reward sistemi

Task, Quiz, Question, Answer, Reward, ChildProgress, Attempt modelleri eklendi. SQLite WAL veritabanında denemeler, cevaplar, kararlar ve ödüller tutulur; attempt başına UNIQUE reward vardır. Matematikte 5 sorudan en az 4 doğru + ebeveyn onayı → 10 dakika; okuma → ebeveyn doğrulaması → 15 dakika; oda toplama → 10 dakika. Cevap anahtarı tablete gönderilmez. Aynı deneme tekrar gönderilince yeni ödül oluşmaz; yeniden bağlantı/servis yeniden başlatma/ödül sonrası tablet reboot senaryoları test edildi.

Yaş, zorluk ve dokuz kategori için alanlar hazırdır. Yaşa göre otomatik uyarlama, bütün kategorilerde gerçek içerik, ebeveynin yeni soru seti yazıp göndermesinin bu yeni motora tam aktarılması bu sürümün tamamlanmış kapsamı değildir. Mevcut demo alanları yeni motorun üretim kanıtı sayılmaz.

## 13. Test sonucu

Sonraki canlı ret testi düzeltmesi: **60 passed in 10.04s**. Yeni test gerçek ağ açmadan Windows exclusive bind seçeneğini ve reuse bayraklarını doğrular. Aşağıdaki 59-test bilgileri önceki APK teslimindeki sonuçlardır; güncel JUnit dosyası 60 testlik koşuya aittir.

`py -3.13 -m pytest tests -o addopts='' --junitxml=work/control-tests.xml`: **59 passed**. Bir test, Java 21 derleyicisiyle Android dışı state/verifier çekirdeğinde 21 assertion çalıştırır. Onay/ret, sahte veya süre aşmış istek, replay, reconnect, boot değişimi, offline state, süre bitimi, yanlış cevap, ödül tekrarları, cihaz yetki hatası ve HTTP handler doğrulaması kapsanır.

Varsayılan testler socket connect/connect_ex/bind/sendto kullanımını ve gerçek cihaz veri klasörünü reddeder; `ATLASKID_TEST_MODE` alt süreçlerde gerçek Bridge/server yolunu da engeller. Tk testleri sahte sunucu ve geçici Bridge kullanır. HTTP handler testi bellek içindedir; LAN portu açmaz. Bu çalışma içindeki testlerden fiziksel tablete komut gönderilmedi. Güvenlik sınırı test sürecinin kontrollü kodudur; keyfi harici program çalıştırmayı OS düzeyinde sandbox'layan bir ağ duvarı değildir.

Son tekrar: 59 test, 10.21 saniye; hata/başarısızlık/skip yok. JUnit XML mevcut 5 subtest kaydını da saydığı için toplamı 64 gösterir; bu fark ayrıca 5 bağımsız yeni test yazıldığı anlamına gelmez.

## 14. Android build sonucu

Java 21 / Gradle 8.7 / AGP 8.5.2; compile/target SDK 36, minSdk 26. `:app:assembleDebug :app:lintDebug --no-daemon` başarıyla çalıştırıldı. Lint: **0 hata, 46 uyarı**. Uyarılar arasında bilinçli senkron güvenlik kayıtları (SharedPreferences.commit), özel pinli TLS denetimi, yerelleştirme, eski bağımlılıklar ve çizim tahsisleri var. AGP'nin SDK36 için önerilen sürümden eski olması ve SDK XML sürüm uyarısı açık kalıyor; bağımlılık yükseltme doğrulaması gerekli.

APK debug imzalıdır: versionCode 3 / `0.3.0-control-preview`. Google Play release/AAB imzalama yapılmadı. Çıktı `android_app/app/build/outputs/apk/debug/app-debug.apk`; dağıtım kopyası `AtlasKid-managed-control.apk`. Son dosya hash'i yanındaki `.sha256` dosyasındadır.

Son build: BUILD SUCCESSFUL, 2m44s. `apksigner verify --verbose --print-certs` başarılı; APK Signature Scheme v2 doğrulandı, imzalayan Android Debug. APK SHA-256: `cab59356bbd4c52d8ebd42a4a5451180a15ae9f16e8d4fc32c9b901c782c7b8d`. Bu hash PC'deki dağıtım dosyasına aittir.

## 15. Gerçek ortamda doğrulananlar

- Son canlı ret testi: yeni istek panelde görüldü, araçla Reddet tıklandı. Tablet makbuzu `94e7eb32059b2dc5fadfff847f7e0bce`, SUCCESS; WAITING_FOR_PARENT, pending=false, approved=false, komut kuyruğu boş. Süre test öncesi ve sonrası **1.489.925 ms / 24:49** olarak sabit kaldı. Bu değer önceki turdaki 26:31 değil, bu test başlangıcında okunan güncel değerdir. Protokol3 ret artık fiziksel cihazda doğrulanmıştır.

- Windows paneli açılıyor; Onayla/Reddet alanı, yetki penceresi ve eski APK uyarısı görsel olarak kontrol edildi.
- Normal küçültme ve geri getirme denendi. Tepsiye gizleme daha önce aynı çalışma içinde denendi; servis gizleme sonrasında çalışmaya devam etti.
- Fiziksel tabletin mevcut protokol 2 uygulamasından panelde canlı süre/bağlantı bilgisi görüldü; örnek sayaç 27:46. Daha sonra çevrimdışı durum ve “son alınan süre” görünümü de gözlendi. Kesintinin fiziksel tablet tarafındaki sebebi doğrulanmadı.
- Canlı komut kuyruğu boştu. Eski uygulamaya yeni kontrol komutları gönderilmedi.
- Yeni `AtlasKid-managed-control.apk` fiziksel tabletin `Dahili depolama/Pictures` klasörüne MTP üzerinden kopyalandı; dosya adı ve 16.2 MB görünümü Explorer'da doğrulandı. Bu, Android kurulumunun veya cihaz üstünde hash doğrulamasının yapıldığı anlamına gelmez.
- Aktarımın ardından yeni uygulama protokol3 ile bağlandı: `WAITING_FOR_PARENT`, onay false, kalan 1.636.000 ms. Sayaç kendiliğinden başlamadı. Kullanım erişimi/VPN/bildirim/ekran kilidi yetkileri available raporlandı.
- Kullanıcı tabletten talep gönderdi; panelde pending ve etkin onay/ret düğmeleri görüldü. Panelde kullanıcı etkileşimiyle onay verildi; tablet CHILD_ACTIVE oldu, süre 27:16'dan aşağı inmeye başladı. Uzak onayın gerçek cihaz sonucu doğrulandı; ilk planlanan ret testi bu etkileşim nedeniyle yapılmadı.
- Sonraki canlı mola işleminde tablet PAUSED_BY_PARENT, approved=false, remaining_ms=1.591.315 ve DEVICE_OWNER_REQUIRED döndürdü. Mesaj: sayaç durdu, Android gezinmesi için Device Owner gerekli. Otomasyon aracı eşzamanlı kullanıcı girdisi nedeniyle iki tıklamayı engelledi; bu sonuçlar gerçek panel/tablet durumundan okundu, aracın bütün tıklamaları yaptığı iddia edilmiyor.
- Panel kontrolü devralındıktan sonra Ekranı kilitle düğmesine araçla basıldı: komut makbuzu `b556766634c0a463e4ddfa756fa3e8a9`, SUCCESS / “Android ekran kilidi uygulandı”; tablet LOCKED_BY_PARENT, onay false, kalan 1.591.315 ms, kuyruk boş. Bu gerçek cihaz API sonucudur; ekranın fiziksel görüntüsü için kullanıcı teyidi ayrıca istenmiştir.

## 16. Gerçek tablette henüz doğrulanmayanlar

Native Device Owner/lock task, ekran kilidinin gözle görülen etkisi, yeniden başlatma, tüm bypass hareketleri, izin verilen başka uygulamadan süre bitişinde geri dönüş, VPN ile kiosk birlikteliği, bildirimlerin kiosk altında görünmesi ve yeni reward teslimi. Yeni APK bağlantısı, gerçek onay/ret/mola ve ekran kilidi API sonuçları yukarıda doğrulanmıştır. ADB cihaz listesi boş; MTP depolama görünürlüğü ADB kontrol yetkisi değildir. Tepsi menüsünden gerçek yeni isteği onaylama/ret ve native bildirim gösterimi de yeni APK ile uçtan uca denenmedi. Bildirim balonu ayrı eylem düğmeleri içermez; Onayla/Reddet tepsi menüsünde ve paneldedir.

## 17. Manuel provisioning

Önce [fiziksel cihaz kabul listesi](device-control-manual-test.md) uygulanmalı. Bu çalışma factory reset veya `dpm set-device-owner` çalıştırmadı. Hesaplı/kurulu cihazda Device Owner kurulumu reset gerektirebilir; fotoğraflar, yerel dosyalar, uygulamalar ve hesap verileri silinebilir. Uygunluk kontrolünden sonra gerçek komut ve veri kaybı ayrı onaya sunulmalı. QR/kurumsal provisioning uygulaması henüz hazırlanmadı. Resmi kurulum yaklaşımı: [Dedicated devices cookbook](https://developer.android.com/work/dpc/dedicated-devices/cookbook).

## 18. Android/OEM sınırlamaları

Sıradan uygulama başka uygulamalara genel force-stop veya standart shutdown yapamaz. Device Owner kurulumu son kullanıcı izniyle açılan sıradan runtime permission değildir. Android 8'de çoklu uygulama ActivityOptions yolu desteklenmediğinden açık UNSUPPORTED sonucu verilir. Kiosk ve boot OEM/Android sürümünde test ister. Recovery/bootloader, donanımsal kurtarma, fiziksel reset ve root senaryolarında mutlak engel vaadi yoktur. Managed kurulum yolu Google Play'den normal indirmeyle aynı dağıtım modeli değildir.

## 19. Açık güvenlik/üretim riskleri

- Fiziksel Device Owner doğrulaması yok; şu anki normal APK ile OS gezinme güvenlik sınırı sağlanmış sayılmaz.
- Windows oturumu/panel erişimi güvenilen ebeveyn sınırıdır; çok kullanıcılı güçlü yönetici oturumu, rol tabanlı API, uzak mobil parent kimliği ve anahtar rotasyonu henüz yok.
- HMAC anahtarı eşleştirme token'ıdır; cihazı root/hook ile ele geçiren saldırgana karşı donanım attestation yok. İstemci kalan süresinin yetkisiz artışı reddedilir, fakat kullanım süresinin bütünü sunucuda bağımsız ölçülmez.
- Komut zarfı sıra/expiry içerir, finansal grant kayıtları atomiktir; gerçek DPM yan etkisi ile yerel makbuz yazımı arasında süreç ölümü penceresi vardır. Reboot yan etkisi kabul edildiği halde makbuz ağdan dönemeyebilir; UI sonucu buna göre yorumlanmalı.
- Yerel JSON cihaz kayıtları ile SQLite ödülleri tek dağıtık transaction değildir; çoklu sunucu süreci/bozuk disk senaryoları için ayrı sağlamlaştırma gerekir.
- Parola kurtarma, yönetimden güvenli çıkış/provisioning rollback, release imzası, Play FGS/VPN/çocuk verisi beyanları, veri saklama/silme ve 46 lint uyarısının release değerlendirmesi açık.

## 20. Sonraki en yüksek öncelikli 5 geliştirme

1. Yeni APK kurulumu → gerçek protokol3 onay/ret/ödül/bağlantı kesintisi kabul testleri.
2. Veri kaybı onayı gereken noktayı ayırarak Device Owner provisioning; Home/Recent/gesture/reboot/allowlist kabul matrisi.
3. Güvenli ebeveyn kimliği, cihaz/anahtar rotasyonu, denetlenebilir işlem günlüğü ve kurtarma/unenrollment akışı.
4. Ebeveynin özel soru/görev hazırlamasını yeni authoritative motora bağlama; yaşa uygun içerik ve profile-bound katalog.
5. SDK/AGP yükseltmesi, lint/performans temizliği, release signing/AAB ve Google Play izin/veri politikası incelemesi.
