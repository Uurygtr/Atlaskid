# AtlasKid — Device Owner kurulum ve gerçek cihaz kabulü

Bu dosya otomatik çalıştırılacak bir betik değildir. Fabrika ayarı, hesap silme ve Device Owner atama işlemi bu çalışma sırasında yapılmadı. Yeni APK'nin fiziksel kabul sonucu aşağıdaki kutulara ancak gözlemden sonra yazılır.

## Ön koşullar

- Ayrılmış test tableti; gerekli dosyaları ve hesap kurtarma bilgilerini kullanıcı yedeklemiş olmalı. Fabrika ayarı cihazdaki yerel verileri siler. Factory Reset Protection nedeniyle eski Google/Samsung hesabı sorulabilir; bu giriş kullanıcıya aittir.
- Kullanıcının planladığı sıfırlama ve ilk Android kurulumu tamamlanmış olmalı. Device Owner atamasından önce hesap eklemeyin. OEM kurulum kısıtlaması çıkarsa durun; hesapları programatik olarak silmeyin.
- PC'de tek AtlasKid ebeveyn paneli. Tablet ile aynı erişilebilir ağ. Misafir ağındaki cihaz izolasyonu yerel bağlantıyı engelleyebilir.
- USB hata ayıklama ve PC'nin RSA anahtarını kabul etme adımı tablette kullanıcı tarafından yapılır. Bu bir Android izin ekranıdır.

## Kesin paket ve bileşen

```text
PACKAGE: com.atlaskid.app
DEVICE ADMIN COMPONENT: com.atlaskid.app/.AtlasAdminReceiver
```

Kurulumdan önce salt-okunur kontroller:

```powershell
adb devices -l
adb shell getprop ro.product.model
adb shell getprop ro.build.version.release
adb shell getprop ro.build.version.sdk
adb shell dumpsys device_policy
```

Listede birden fazla cihaz varsa tüm komutlarda `adb -s GERCEK_SERI_NO` kullanılır. Seri numarası tahmin edilmez. `unauthorized` sonucu varsa kullanıcı tablet üzerindeki onayı tamamlar.

Yeni APK yükleme (kurulum kullanıcı tarafından ayrıca yapılmışsa tekrar gerekmez):

```powershell
adb install -r "C:\Users\deniz\OneDrive\Desktop\Atlaskid\android_app\app\build\outputs\apk\debug\app-debug.apk"
```

**Yalnızca kullanıcı sıfırlamayı ve test cihazı seçimini tamamladıktan sonra uygulanacak Device Owner komutu:**

```powershell
adb shell dpm set-device-owner com.atlaskid.app/.AtlasAdminReceiver
```

Bu komut cihaz yönetim yetkisi atar; fabrika ayarı komutu değildir. Mevcut hesap/yönetici/OEM kurulumu nedeniyle reddedilirse hiçbir hesabı silmeyin ve ek sıfırlama komutu çalıştırmayın. Hata metnini kaydedin.

Ardından AtlasKid aile formu ve ebeveyn şifresi tamamlanır. Ebeveyn ayarlarında PC ile eşleştirme, kullanım erişimi/paylaşım ve VPN izni **yönetilen mod etkinleştirilmeden önce** tamamlanır. PC'de çocuğun adı, izinli saatleri ve kullanılacak uygulamalar belirlenir. Varsayılan yeni uygulama davranışı engeldir. Son olarak ebeveyn ayarlarında “Yönetilen çocuk modunu etkinleştir” seçilir.

## Kabul listesi — MANUAL_DEVICE_TEST

Otomatik testlerden ayrıdır. Her satır için APK sürümü, cihaz modeli/API, saat, panel sonucu ve tablette görülen sonucu kaydedin. Komutun kuyruğa alınması başarı değildir.

| # | Test | Beklenen sonuç | Sonuç / kanıt |
|---|---|---|---|
| 1 | Kullanıcının cihazı açması | Yeni boot kimliği; eski onay geçersiz | ☐ Bekliyor |
| 2 | Otomatik başlangıç | AtlasKid HOME kapısı ve kontrol hizmeti | ☐ Bekliyor |
| 3 | İlk bekleme | WAITING_FOR_PARENT; sayaç durmuş | ☐ Bekliyor |
| 4 | Home tuşu | Onaysızken AtlasKid dışına çıkılamaz | ☐ Bekliyor |
| 5 | Recent Apps | Onaysızken başka uygulamaya geçilemez | ☐ Bekliyor |
| 6 | Kenar hareketleri, bildirim/quick settings | Kilitli durumda kaçış yok | ☐ Bekliyor |
| 7 | Talep → önce ret, sonra yeni talep → onay | Eski ret/onay yeniden kullanılamaz; CHILD_ACTIVE | ☐ Bekliyor |
| 8 | Onay sonrası UI | AtlasKid arka plana geçer; işlem sonlandırılmaz | ☐ Bekliyor |
| 9 | Normal Home | OEM launcher görünür; Home çalışır | ☐ Bekliyor |
| 10 | İzinli uygulama | Açılır; süre ve bağlantı devam eder | ☐ Bekliyor |
| 11 | Engelli uygulama | Android paket askıya alma uygulanır; sonuç sürümü panelde eşleşir | ☐ Bekliyor |
| 12 | Kullanım takibi | Paylaşım açıksa gerçek paket/süre ve olaylar panele gelir | ☐ Bekliyor |
| 13 | Ebeveyn mola/kilit | Sayaç durur; kilit komutu sonucu görünür | ☐ Bekliyor |
| 14 | Kilit sonrası UI | AtlasKid tekrar foreground; diğer uygulamalar erişilemez | ☐ Bekliyor |
| 15 | Süre sıfır | TIME_EXPIRED; görev/soru/ek süre alanı; normal Home yok | ☐ Bekliyor |
| 16 | Görev ve ödül | Yanlış cevap ödül üretmez; parent/automatic doğrulama; aynı ödül bir kez; uygun aynı-boot oturum devam eder | ☐ Bekliyor |
| 17 | Ebeveyn bakımında yeni uygulama kurulması | Envantere gelir; bakım bitince yeni uygulama varsayılanı uygulanır | ☐ Bekliyor |
| 18 | Politika ve bağlantı | Kural değişikliği anlık uyarılır; yeniden bağlantıda snapshot; çift olay çift uygulama yapmaz | ☐ Bekliyor |
| 19 | Kullanıcının yeniden başlatması | Yeni onay gerekir; önceki geçici onay/ödül yeni boot'u açmaz | ☐ Bekliyor |

Ek kabul: PC panelini küçültün/tepsiye alın; tablette talep üretin; bildirim ve onay/ret deneyin. Ağ bağlantısını kısa kesinti ve 30 saniyeyi aşan kesinti olarak ayrı deneyin. Uzun kesintide OFFLINE_LOCKED; geri gelince yeni onay. Şifreli bakım çıkışının beş dakika sonunda geri kilitlendiğini kontrol edin.

DNS kabulü: önbelleksiz sistem DNS sorgusunda engelli alan adı reddedilmeli; izinli alan adı çözümlenmeli. Aynı alanı tarayıcı DoH ve önceden açık bağlantı ile ayrıca deneyin. DNS-only sürüm bunları tam filtrelediğini iddia etmez. Tam internet molasında AtlasKid PC kanalı açık kalırken diğer uygulamaların IPv4/IPv6 erişimi kesilmeli; VPN/hizmet yeniden başlama senaryosu ayrıca sınanmalı.

## Güvenli sınır

Şifreli bakım çıkışı süreli ve geri alınabilirdir. Kalıcı yönetim kaldırma, hesap silme veya sıfırlama otomatikleştirilmedi. Başarısız bir testten sonra onaylı süre vermeyi sürdürmeyin; panelden mola verin, hata/cihaz yetkisini kaydedin. OEM recovery, fiziksel müdahale ve açık geliştirme/ADB yetkisi ayrıca güven sınırıdır.
