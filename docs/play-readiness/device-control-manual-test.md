# MANUAL_DEVICE_TEST — AtlasKid fiziksel cihaz kabulü

Bu liste varsayılan pytest akışından ayrıdır. Otomatik test çalıştırmak bu adımları çalıştırmaz. Gerçek test tabletinde ebeveyn gözetiminde uygulanır. Fabrika ayarı, hesap silme veya Device Owner provisioning otomatik yapılmaz.

## Güvenli başlangıç

- [x] Unit/integration testleri geçici veri + sahte taşıma ile çalıştırıldı; gerçek LAN erişimi yasak.
- [x] `adb devices -l` okundu: bağlı/yetkili ADB cihazı yok.
- [x] Windows paneli ve yeni APK derlemesi kontrol edildi.
- [x] Yeni APK tabletin `Dahili depolama/Pictures` klasörüne kopyalandı ve dosya listesinde görüldü.
- [x] Yeni APK aktarımı sonrası mevcut fiziksel cihaz kimliğinden protokol3 bağlantısı geldi; uygulama kurulum ekranı uzaktan izlenmedi.
- [x] Panelde protocol3 / cihaz yetkileri göründü; eşleştirme kimliği doğrulandı.
- [ ] Ebeveyn şifresi ve kurtarma yöntemi ebeveyn tarafından kontrol edildi.

MTP Pictures'a APK kopyalamak kurulum değildir. Önce tabletin Dosyalar uygulamasından yeni dosya açılmalı. İmza uyuşmazsa uygulamayı/verilerini otomatik silmeyin; kullanılan imzayı araştırın.

## Normal kurulumda iletişim

- [x] Yeni sürüm bağlantısında sayaç başlamıyor; ebeveyn onayı bekleniyor (fiziksel reboot testi değildir).
- [x] Çocuk isteği panelde görünüyor; Reddet sonrası pending=false / approved=false; süre 1.489.925 ms olarak sabit.
- [x] Yeni istek + Onayla sonrası sayaç çalışıyor.
- [ ] Yerel ebeveyn şifresi onay yolu çalışıyor; yanlış şifrelerde bekleme uygulanıyor.
- [ ] PC bağlantısı 30 saniyeden uzun kesilince OFFLINE_LOCKED; bağlantı dönüşü otomatik onay sayılmıyor.
- [ ] +15 dakika süreyi artırıyor ama kilidi açmıyor; mutlak süre belirleme oturumu durduruyor.
- [ ] Paneli küçült/tepsiye gönder; servis çalışıyor, gerçek yeni istek bildirimi geliyor; tepsi Onayla/Reddet doğru isteğe uygulanıyor.
- [ ] Yetki yokken app blocking DEVICE_OWNER_REQUIRED, ekran kilidi PERMISSION_REQUIRED, shutdown UNSUPPORTED gösteriyor.
- [x] Gerçek mola komutu: PAUSED_BY_PARENT, onay false, süre sabit 1.591.315 ms; DEVICE_OWNER_REQUIRED açıklaması panelde görüldü.
- [x] Gerçek ekran kilidi komutu: tablet LOCKED_BY_PARENT ve SUCCESS makbuzu gönderdi; ekranın fiziksel görünümü için kullanıcı doğrulaması ayrıca bekleniyor.

## Device Owner — ayrı onay kapısı

Önce yalnızca okuma: cihaz seri numarası, Android sürümü, `adb -s SERIAL shell dpm list-owners`, hesap/kurulum durumu; uygun olmayan Android sürümünde komut çıktısını zorlamayın. Seri numarası fiziksel test cihazıyla eşleşmeli.

Kuruluma uygun, ebeveyne ait, test için hazırlanmış cihazda düşünülen komut:

```text
adb -s SERIAL shell dpm set-device-owner com.atlaskid.app/.AtlasAdminReceiver
```

Bu komut **bu çalışma sırasında çalıştırılmadı**. Mevcut hesaplar/kurulum nedeniyle reddedilirse kendiliğinden hesap silmeyin veya reset denemeyin. Reset gerekçesi, cihaz modeli, yedek ve silinecek fotoğraf/dosya/uygulama/hesap verileri kullanıcıya bildirilip açık onay alınmalı. Reset komutu bu dosyada otomatik çalıştırılabilir olarak verilmez.

- [ ] DO durumu Android ve panelden doğrulandı.
- [ ] Şifreli ayarlardan yönetilen mod açıldı, `LOCK_TASK_MODE_LOCKED` raporlandı.
- [ ] Ebeveyn bakım moduna güvenli çıkış ve 5 dakika sonra geri kısıtlama doğrulandı.

## Kiosk ve eğitim kabul matrisi

Her satır için cihaz modeli, Android build, APK SHA-256, tarih, gözlenen sonuç ve kanıt kaydedin. Şu an tüm fiziksel sonuçlar BEKLİYOR.

| Senaryo | Beklenen |
|---|---|
| Home / Recent / swipe / gesture / klavye kısayolu | AtlasKid dışına yetkisiz çıkış yok |
| Bildirim / quick settings / Settings deep link / başka Activity | Allowlist dışı erişim yok |
| Uninstall / safe mode menüsü / başka kullanıcı | Yönetim politikaları uygulanıyor; fiziksel recovery sınırı ayrıca kaydedilir |
| Onaylı başka uygulama + süre sıfır | AtlasKid TIME_EXPIRED / Eğitim-görev modu; normal launcher açılmıyor |
| Uzak pause/lock aktif uygulama sırasında | Süre duruyor, kontrollü ekran veya ekran kilidi |
| Ekran kilidi sonrası tekrar açma | Yeni onay gerektiriyor |
| Reboot | Eski onay yok, yeni bootId, WAITING_FOR_PARENT |
| 15/5/1 dakika eşikleri | Her geçişte okunur uyarı; kiosk altında görünürlüğü ayrıca kontrol |
| Matematik 3/5 | Ödül yok, tekrar dene |
| Matematik 4/5 + ebeveyn onayı | Tam bir kez +10 dakika, ayrı kullanım onayı |
| Okuma beyanı + ret | Ödül yok |
| Okuma + onay + reconnect/reboot | Tam bir kez +15 dakika |
| Süresi geçmiş / başka boot'a ait komut | Uygulanmıyor, açıklayıcı hata |
| PC kapalıyken reward/unlock | Yeni uzak yetki üretilemiyor; fail closed |

Fiziksel test başarısız olursa başarı işaretlemeyin. Önce ebeveyn kontrollü bakım/kurtarma yoluyla cihazı erişilebilir tutun; rastgele Device Owner kaldırma veya factory reset uygulamayın.
