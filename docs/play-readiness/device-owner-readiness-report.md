# AtlasKid — Device Owner hazırlık raporu

Tarih: 16 Eylül 2026. Mevcut `C:\Users\deniz\OneDrive\Desktop\Atlaskid` üzerinde çalışıldı; klon oluşturulmadı. Sonuç: **kontrollü Device Owner kurulumu ve kabul testi için yazılım paketi hazır; production/Google Play yayını hazır değil.** Bu rapordaki “uygulandı” kodu, “test edildi” belirtilen otomatik ortamı anlatır. Fiziksel doğrulama ayrıca belirtilmiştir.

## A. SYSTEM ARCHITECTURE

| Bileşen | Mevcut yapı / değişiklik |
| --- | --- |
| Android | Kotlin/Compose + Java kontrol katmanı. Child UI, foreground kontrol servisi, oturum ve politika motoru ayrıldı. |
| Backend | Python `Bridge`, panele gömülü HTTPS 8765, cihaz kapsamlı doğrulama ve komut kuyruğu. |
| Parent panel | Windows Tkinter; Genel bakış, Analiz, Uygulamalar, Siteler, Görevler, Çocuklar, Cihazlar, Ayarlar. Eski paneldeki görev/analiz girişleri gerçek yönetim ekranına bağlandı. |
| Realtime | Yeni kimlik doğrulamalı `/events` uzun beklemeli değişiklik kanalı. Değişiklikte hemen uyanır; 5 saniyelik heartbeat yedektir. WebSocket değildir. Yeniden bağlantıda imzalı politika snapshot'ı gelir. |
| Database | Eşleştirme için mevcut atomik JSON; görev/ödül ve yeni yönetim için SQLite WAL. Migration 1/2: profil, politika, envanter, ham olay, günlük/saatlik özetler. Mevcut tablolar/veriler silinmedi. |

Bulunan ve düzeltilen başlıca nedenler: onay sonrası UI/kontrol servisi sınırı belirsizdi; politika, envanter ve olaylar ortak veri modeline bağlı değildi; eski panel görev düğmesi analize gidiyordu; tekrar gelen komut/ödül için oturum bağlamı gerekiyordu. Gece yarısını aşan haftalık saat kuralı önceki gün hesabıyla düzeltildi. Windows testlerinde açık SQLite bağlantıları geçici dosya temizliğini engelliyordu; kaynak kapanışı düzeltildi. Gradle wrapper dosyaları üretildi. TLS el sıkışmasının dinleyiciyi durdurmaması için bağlantı başına zaman aşımı ve gecikmeli el sıkışması eklendi.

## B. DEVICE OWNER

```text
Package: com.atlaskid.app
Receiver: com.atlaskid.app/.AtlasAdminReceiver
ADB command: adb shell dpm set-device-owner com.atlaskid.app/.AtlasAdminReceiver
Status: READY FOR DEVICE OWNER PROVISIONING — ayrılmış test cihazında kontrollü kabul için
Production release: NOT READY
```

Paket ve receiver manifest/kod/APK üzerinden doğrulandı. DeviceAdminReceiver, BIND_DEVICE_ADMIN, device_admin.xml, DevicePolicyManager, HOME recovery, Lock Task allowlist/features, uygulama askıya alma ve yetenek raporlama kodda mevcut. Device Owner atama komutu **çalıştırılmadı**. Cihaz sıfırlanmadı, hesabı silinmedi. Gerçek OEM kabulü aşağıdaki L/M maddelerinde bekliyor.

## C. PARENT APPROVAL

İstek cihaz/profil/request/nonce/boot/session/zaman/expiry bağlamı taşır. HMAC doğrulanmış komut cihaz, boot, sıra, süre sonu ve tekrar uygulanma kontrolünden geçer. Başka profil kimliği ve eski açılış komutları reddedilir. Parent'ın mola sonrası doğrudan açması yeni `unlock_session` üretir; eski onay tekrar kullanılmaz. Mevcut PIN doğrulaması korunur. Bağlantısı olmayan cihaz yeni yerel/uzak onay veya ödül üretmez.

Merkezi state'ler: BOOTING, WAITING_FOR_PARENT, APPROVAL_PENDING, APPROVED, CHILD_ACTIVE, TIME_EXPIRED, TASK_MODE, REWARD_PENDING, PAUSED_BY_PARENT, LOCKED_BY_PARENT, OFFLINE_LOCKED, ERROR. Yeni boot onayı sıfırlar. Devam eden oturum için 30 saniyelik bağlantı toleransı, ardından kilit uygulanır. Bu akışın yeni sürümü otomatik test edildi; fiziksel v4 kabulü bekliyor.

## D. CHILD_ACTIVE BEHAVIOR

- AtlasKid UI background: **kodda YES; fiziksel cihazda henüz doğrulanmadı**.
- `SessionPresentation` kontrollü kilitten çıkış, gerçek sistem launcher'ı ve Activity'nin arka plana alınmasını ayırır. AtlasKid kalıcı HOME recovery bileşeni olarak kalır; aktif oturumda gerçek launcher'a yönlendirir.
- Timer, UsageStats, envanter, politika, heartbeat ve değişiklik kanalı `ScreenTimeService` içinde sürer. Process kapatılmadan UI geri çekilir.
- Servis yeniden başlaması ve boot recovery mevcut; OEM pil yönetimi/force-stop sonrası dayanıklılık fiziksel test gerektirir.

## E. KIOSK / LOCK

WAITING/TIME_EXPIRED/PAUSED/LOCKED/OFFLINE durumları AtlasKid'i öne getirip yönetilen Lock Task'a alır. Home/Recent, gesture kaçışı, bildirim/status bar, settings, uninstall ve ilgili kullanıcı kısıtları resmi DPM mekanizmalarıyla ele alındı. Bunların **hiçbiri yeni sürümde fiziksel olarak verified değildir**.

PIN ile beş dakikalık ebeveyn bakım çıkışı vardır. Kalıcı yönetimden çıkarma eklenmedi. “Tüm uygulamaları sonlandır”ın gerçek karşılığı kontrollü uygulama kullanımını durdurmadır; force-stop iddiası yoktur. “Ekranı kilitle” gerçek admin kilididir; shutdown iddiası yoktur. DPM reboot yalnızca yetki mevcutken desteklenir.

## F. APPLICATION CONTROL

- Inventory: paket, ad, sürüm, sistem/kullanıcı, first/last seen, kurulu/kaldırılmış, kullanım/son kullanım, kategori ve askıya alma durumu senkronize edilir. İkon aktarımı henüz yoktur.
- Block/Allow: parent-authoritative, versiyonlu, cihaz kapsamlı; öncelik yüksek olan kazanır, eşitlikte BLOCK. Günlük limit ve saat/hafta kuralları mevcut.
- New app detection: package receiver + snapshot karşılaştırması. Varsayılan yeni uygulama politikası ebeveynden yönetilir; default block desteklenir.
- Device Owner yoksa veya korunan paket askıya alınamazsa sonuç yetki/ERROR olarak raporlanır. Çalışıyor gibi gösterilmez.
- Envanter/politika yolları otomatik test edildi. Mevcut eski APK v4 envanterini göndermiyor; yeni APK ile fiziksel kabul bekliyor.

## G. WEB CONTROL

Domain block/allow, alt alan adı eşleşmesi, takvim, geçici kural ve cihaz kapsamı uygulanmıştır. DNS-only VPN, Android 10+ `DnsResolver` ile cihazın mevcut doğrulanmış ağı üzerinden çözümleme yapar. Yeni üçüncü taraf DNS sağlayıcısına trafik yönlendirilmez. Tam internet kesme mevcut ayrı VPN servisidir; AtlasKid bağlantısı kapsam dışında tutulur.

HTTPS decrypt/MITM yok. Bu sürüm DoH, uygulamaya özel DNS, doğrudan IP, eski DNS/bağlantı önbelleği ve tüm VPN bypass yollarını kapsayan tam web güvenlik duvarı değildir. Web kategori veri kaynağı/UI'si henüz eklenmedi. Video başlığı veya YouTube izleme geçmişi görünürlüğü yok. Gerçek tablet DNS testi bekliyor.

## H. ANALYTICS

Real data: **YES, veri kaynağı gerçek tablet/backend kayıtlarıdır**; yeni v4 olayları henüz fiziksel cihazdan doğrulanmadı. Olmayan geçmiş için sahte grafik üretilmez.

Uygulananlar: 30 günlük kullanım serisi, uygulama süreleri/payları, gün karşılaştırması, saatlik UTC dağılımı, ilk/son uygulama açılışı, oturum sayısı/ortalama süresi, olay/engel toplamları, görev denemeleri/başarı oranı/kategori dağılımı ve ödül dakikaları. Deterministik özet ve seçilebilir grafikler vardır. Kullanım dashboard'u günlük/saatlik özetlerden okunur; görev raporu mevcut attempt tablosunda SQL aggregate kullanır.

Eksik rapor kapsamı: streak, tüm uygulamalar için limit-aşım sayısı ve en çok denenmiş engelli hedeflerin tam sıralaması, ayrı hafta-günü/sabah-akşam karşılaştırma ekranları. Masaüstü paneli mobil responsive web uygulaması değildir. UsageStats yaklaşık ölçümdür; olay günleri UTC, kullanım günleri tablet saatidir. Saat dilimi birleştirme yayın öncesi tamamlanmalıdır.

## I. TASK SYSTEM

Ebeveyn görev oluşturabilir/düzenleyebilir/devre dışı bırakabilir; şablon, kategori, zorluk, ödül, hafta takvimi ve doğrulama tipi seçer. Matematikte soru sayısı ve gereken doğru sayısı ayarlanır. Okuma, sorumluluk, dil, aktivite ve özel görev modeli genişletilebilir; otomatik değerlendirme şu an matematik içindir, diğer görevler ebeveyn doğrulamasındadır.

Attempt başında görev/soruların snapshot'ı dondurulur. Sonradan görev düzenlemek açık attempt'in ödülünü değiştirmez. Backend notlandırır/onaylar; unique reward ve durable tablet makbuzu ikinci süre kazancını engeller. Görev başına günlük ödül sınırı vardır. Süre kazanımı yalnızca uygun aynı-boot eğitim oturumunu devam ettirebilir; parent lock/yeni boot'u açmaz. Birebir ebeveynin yazdığı özel soru editörü bu sürümde tamamlanmadı; parametrik matematik üretimi vardır.

## J. TEST RESULTS

| Kontrol | Son sonuç |
| --- | --- |
| Python mevcut + yeni regression/integration/UI testleri | 83 passed, 5 subtests passed, 0 failed |
| Yeni yönetim test dosyası | Profil/policy scope, migration, inventory, olay tekrarları, saatlik aggregate, imzalı snapshot, reconnect, request/session, günlük süre, görev/ödül, UI veri koruma |
| Android JVM `ManagedControlTest` | 10 passed, 0 failed, 0 skipped |
| Android lint debug | 0 error, 53 warning |
| Python Ruff E9/F63/F7/F82 | Passed; tüm stil kuralları veya tam statik tip kontrolü değildir |
| Python compileall | Passed |
| Fiziksel/instrumentation test | Çalıştırılmadı; ADB listesinde cihaz yok |

Kanıtlar: `work/managed-control-tests.xml`, `android_app/app/build/test-results/testDebugUnitTest/TEST-com.atlaskid.app.ManagedControlTest.xml`, `android_app/app/build/reports/lint-results-debug.html`.

Testler geçici kayıtlar ve mock transport kullanır. Test modunda production Bridge yolu, gerçek socket connect/bind/send ve gerçek servis açılışı engellenir. DPM/UI kontrol sırası JVM fake driver ile sınandı; bu, Android/OEM davranışını doğrulamaz. Ayrı yalıtılmış arayüz önizlemesi kullanıldı ve kapatıldı. Testler tablete komut göndermedi.

## K. BUILD

```text
Android build: BUILD SUCCESSFUL
Tasks: :app:assembleDebug :app:lintDebug :app:testDebugUnitTest
Variant: debug
Version: 0.4.0-managed-preview (versionCode 4)
minSdk: 26; targetSdk/compileSdk: 36
APK: C:\Users\deniz\OneDrive\Desktop\Atlaskid\android_app\app\build\outputs\apk\debug\app-debug.apk
Delivery copy: C:\Users\deniz\Documents\Codex\2026-09-14\referenced-chatgpt-conversation-this-is-an\AtlasKid-device-owner-preview.apk
SHA-256: FFA6DAA41C95ADE13845162FE8F67717597A0D0FBBEBF3F917ADFF3E7E45AE36
Signature: apksigner verify successful, APK v2 signature
```

Debug imzasıdır, mağaza release paketi değildir. AGP 8.5.2 / compileSdk 36 destek aralığı uyarısı ve SDK XML sürüm uyarısı sürüyor; uyarılar gizlenmedi. Gradle 8.7 wrapper ile son build başarılı.

## L. REAL DEVICE STATUS

Verified bu çalışma: mevcut fiziksel tablet `443b0571…` yeniden başlatılan tek ebeveyn servisinde çevrimiçi, WAITING_FOR_PARENT. Yeni yönetim ekranı bu gerçek kaydı gösteriyor. 8765 tek listener/PID ile doğrulandı; panel hata günlüğü boş. Eşleştirme kayıtları korunarak panel yeniden başlatıldı.

Not verified: v4 APK kurulumu; Device Owner; boot sonrası foreground; Home/Recent/gesture engeli; onay sonrası gerçek launcher; OEM package suspension; arka plan servis dayanıklılığı; DNS filtresi; v4 envanter/policy/ödül uçtan uca. Bu görevde fiziksel tablete yeni aç/kilitle/reboot komutu gönderilmedi. Önceki APK'nin eski canlı testleri v4 kabulü sayılmadı.

## M. MANUAL STEPS REQUIRED TOMORROW

Yalnızca kişisel işlem gerektiren adımlar:

1. Saklamak istediğiniz tablet verilerini ve hesap kurtarma bilgilerini yedekleyin; planladığınız test cihazı fabrika ayarını kendiniz uygulayın. Bu cihazdaki yerel verileri siler.
2. Android ilk kurulumunda gerekirse kişisel Google/Samsung girişini kendiniz tamamlayın. Device Owner öncesinde yeni hesap eklemeyin; OEM engeli olursa durun.
3. USB hata ayıklamayı açıp PC RSA onayını tablette verin. Gerekli fiziksel kabloyu bağlayın.
4. AtlasKid ebeveyn PIN/kurulumunu ve Android'in Usage Access/VPN/bildirim izin ekranlarını kendiniz onaylayın.
5. Kabul sırasında tablette Home/Recent/gesture ve uygulama açma hareketlerini gerçekleştirin.

PC'deki paket yükleme, salt-okunur cihaz kontrolleri ve kontrollü Device Owner atama adımları [exact runbook](device-owner-acceptance.md) içinde; şu anda çalıştırılmadı. İlk 19 fiziksel kabul maddesinin tamamı bekliyor.

## N. KNOWN LIMITATIONS — platform/API

- Standart DPM genel bir shutdown veya tüm üçüncü taraf uygulamalara force-stop API'si sağlamaz; desteklenmeyen işlem başarılı raporlanmaz. [DevicePolicyManager](https://developer.android.com/reference/android/app/admin/DevicePolicyManager)
- Gerçek kaçış engelleme Device Owner/managed Lock Task gerektirir; normal uygulamanın immersive görünümü yeterli değildir. [Lock Task](https://developer.android.com/work/dpc/dedicated-devices/lock-task-mode)
- Sistem/kritik paketler askıya alınamayabilir; OEM provisioning/pil yönetimi farklılaşır. Fiziksel recovery/bootloader erişimi yazılımla mutlak biçimde ortadan kaldırılamaz.
- Android DnsResolver rawQuery API 29+ gerektirir. DNS filtresi şifreli video içeriğini okuyamaz. [DnsResolver](https://developer.android.com/reference/android/net/DnsResolver)
- QUERY_ALL_PACKAGES ve VPN/çocuk verisi kullanımı mağaza beyanı ve inceleme gerektirir; teknik derleme Google Play onayı değildir. [Paket görünürlüğü politikası](https://support.google.com/googleplay/android-developer/answer/10158779)

## O. TOP 5 NEXT ACTIONS

1. Ayrılmış gerçek tablette Device Owner provisioning ve 19 maddelik kabul: özellikle kilit/launcher geçişleri ve ebeveyn bakım çıkışı.
2. Fiziksel APK ile app inventory, yeni yükleme, block/allow, policy reconnect, süre/ödül ve çevrimdışı recovery testleri; gözlenen OEM hatalarını düzeltme.
3. Web korumasının DoH/özel DNS/VPN bypass sınırlarını hedef tarayıcılarda test etme; yönetilen ağ politikası, kategori kaynağı ve destek kapsamını tamamlama.
4. Eksik analitikler, saat dilimi tutarlılığı, görev soru editörü ve bakım/aktif oturum erişim UX'ini tamamlama; sunucu yük ve uzun süreli dayanıklılık testleri.
5. Desteklenen AGP/SDK eşleştirmesi, release signing, veriye erişim/retention, mobil parent kimlik doğrulaması ve Google Play izin/veri güvenliği hazırlığı. İmzalama anahtarı ve hesap girişi kullanıcıya aittir.

## Değişikliklerin dosya haritası

- Android yapılandırma: `app/build.gradle`, `app/src/main/AndroidManifest.xml`, `gradlew`, `gradlew.bat`, `gradle/wrapper/*`.
- Android kontrol: `DeviceControl.java`, `SessionGate.java`, `ChildStateMachine.java`, `SessionPresentation.java`, `ScreenTimeService.java`, `LanClient.java`.
- Yeni veri/politika: `PolicyRuntime.java`, `PolicyDecisions.java`, `EventJournal.java`, `UsageEventCollector.java`, `PackageChangeReceiver.java`, `DomainControlService.java`, `DnsPacket.java`; `TabletTelemetry.java` güncellendi.
- Child UI: `ComposeMainActivity.kt`, `EducationMode.kt`, `ControlSetup.kt`; mevcut Comic Sans/pastel kimliği korunur.
- Parent/backend: `lan_bridge.py`, `policy_store.py`, `reward_engine.py`, `management.py`, `gui.py`.
- Test: `tests/test_management.py`, `tests/test_tablet_data.py`, `tests/tk_support.py`, `tests/manual_management_preview.py`, `tests/conftest.py`, Android `ManagedControlTest.java`; `requirements-dev.txt`.
- Yeni event/API: authenticated `POST /events`; `/sync` içinde policy snapshot/MAC, inventory, event ACK ve policy result; mevcut `/tasks`/attempt uçları yapılandırılmış görevlere bağlandı. Yeni `unlock_session` ve oturuma bağlı reward resume.

Güvenlik açısından açık yayın işleri: PC yerel oturumuna güven modeli, tam uzaktan parent kimlik doğrulaması, büyük olay hacmi için retention/backpressure, web bypass kapsamı ve fiziksel tamper kabulü. Bunlar production-ready diye işaretlenmedi.

Otomatik güvenlik incelemesi kalıcı yönetim kısıtlarını topluca kaldıran ek çıkış değişikliğini reddetti; cihaz güvenliğini fazla zayıflatacağı belirtildi. O değişiklik uygulanmadı. Mevcut PIN korumalı beş dakikalık bakım çıkışı kullanılıyor.
