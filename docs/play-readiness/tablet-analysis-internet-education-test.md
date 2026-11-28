# Tablet analizi, internet kontrolü ve Eğitim/görev modu

## Uygulanan akış
- Tablet, ebeveynin paylaşım tercihi ve Android kullanım erişimi birlikte açıksa son 7 günlük uygulama sürelerini HTTPS ile gönderir. Ham internet trafiği, web adresleri ve video içerikleri toplanmaz. Android süreleri yaklaşık ölçümlerdir.
- Ölçüm dakikada bir yenilenir. Panel aynı günün özetini yeniden eklemek yerine değiştirir. Paylaşım kapatılınca sonraki senkronizasyonda geçmiş özet temizlenir. PC kapalıyken temizleme PC tekrar bağlandığında gerçekleşir.
- Yerel VPN diğer uygulamaların IPv4 ve IPv6 paketlerini düşürür. AtlasKid PC bağlantısı için VPN dışında kalır. Başka VPN ile birlikte çalışmaz. Trafik kaydı tutulmaz. Bu özellik cihaz kilidi veya kaldırılamaz yönetim değildir.
- VPN engelleme komutunun alınması başarı anlamına gelmez; panel tabletin bildirdiği uygulanmış durumu izler. İzin reddi ve VPN iptali ayrıca görünür.
- Eğitim/görev modu süre sıfırken görünür. Panelin test düğmesi süreyi değiştirmeden aynı ekranı açar. Arka plandan zorla ekran açılması Android tarafından sınırlanabilir; süre bitiş bildirimi de sağlanır.
- Matematik (10 toplama), İngilizce (5 kelime), günlük görev beyanı ebeveyn analizindeki inceleme alanına gönderilir. Onay bir kez 15 dakika ekler; açma onayı ayrıca gerekir.
- Ebeveyn bağlantı hizmeti görünür bildirimle çalışır; zorla durdurma/reboot sonrası kesintisiz çalışacağı iddia edilmez.

## Doğrulanmış
- [x] APK assembleDebug derlemesi.
- [x] Sunucu token doğrulaması ve geçersiz veri reddi.
- [x] Tekrarlanan kullanım özetlerinin iki kez sayılmaması.
- [x] Kullanım paylaşımı kapatılınca panel verisinin temizlenmesi.
- [x] Eğitim onayının yeniden gönderimde iki kez verilmemesi.
- [x] Engelleme komutu ile uygulanmış durumun ayrılması.

## Fiziksel tablette tamamlanacak
- [x] Yeni APK kurulumu; eski eşleştirme korunur.
- [ ] Ebeveyn ayarlarından kullanım paylaşımı ve Android kullanım erişimi.
- [ ] Ebeveyn ayarlarından Android VPN onayı; reddetme yolu.
- [ ] Bir uygulama kullanıldıktan sonra analizde süre değişimi.
- [ ] İnterneti kapat: tarayıcı yeni sayfa yükleyemez; PC–tablet senkronu devam eder.
- [ ] İnterneti aç: tarayıcı yeniden yükler (önbellekten gösterilen sayfa kanıt değildir).
- [ ] VPN iptal edilince panelin engelli göstermemesi; IPv6 ağında engel.
- [ ] Süre sıfırdayken Eğitim/görev modu; ayrıca test görünümünden çıkış.
- [ ] Çalışmayı gönder, panelde cevapları incele, reddet; tekrar çalış ve onayla.
- [ ] Ödülden sonra kilitli kalma ve ayrı açma talebi.
- [ ] Uygulama kapatma/reboot/çevrimdışı durumları ve üretim öncesi izin/politika incelemesi.

Android VPN referansı: https://developer.android.com/develop/connectivity/vpn

## 16 Eylül 2026 fiziksel tablet kontrolü
- Tablet 443b0571 yeni protokol 2 ile aynı eşleştirmeden bağlandı; süre 38:23, onay bekliyor.
- Eğitim/görev testi panelden gönderildi ve tablet komutu onayladı; süre değişmedi. Ekranın fiziksel görünümü ve görev gönderimi henüz doğrulanmadı.
- Android VPN izni alındı. Panelden kapat komutu sonrası tablet blocked bildirdi ve senkron devam etti (son veri yaşı 0,1 saniye). Ardından aç komutu sonrası open bildirimi doğrulandı. Test sonunda internet açık bırakıldı.
- Tarayıcı trafiğinin gerçekten engellenmesi, IPv6 ve VPN izin iptali ayrıca test edilecek; durum bildirimi tek başına bunların kanıtı değildir.
- Kullanım erişimi/paylaşım koşulu henüz false; gerçek kullanım verisi testi bekliyor.


## 16 Eylül 2026 test izolasyonu düzeltmesi
- Kullanıcı fiziksel testleri doğruladığını bildirdi; hangi tekil senaryoların tamamlandığı ayrıca ayrıştırılacak.
- Tam test çalışmasında eski panel testlerinin gerçek data/lan deposuna erişebildiği görüldü. Fiziksel tablet süresine 30 dakika eklendi ve sayaç başlatıldı. Mola komutuyla tekrar durduruldu: 67:27, approved=false, internet=open. Önceki 38:23 değeri henüz geri yüklenmedi; mevcut APK süre azaltma komutu desteklemiyor.
- Panel artık test köprüsü ve servis fabrikası alabiliyor. Panel testleri ayrı geçici depo ve ağ açmayan servisle çalışıyor; gerçek köprü oluşturma ve gerçek sunucu başlatma çağrıları testte hata üretir.
- Panel testleri eski demo beklentileri yerine çevrimdışı komut engeli, onay bekleme, bonusun raporlanan süreyi erken değiştirmemesi ve VPN durum onayı sözleşmelerini doğruluyor.
- Tüm testler: 38 geçti. Yanlışlıkla test olarak toplanan contextmanager yardımcı işlevinin adı düzeltildi; önceki pytest uyarısı giderildi.
- Tablet kullanım permission=false bildiriyor; YouTube kullanım ve video geçmişi testleri tamamlanmış değildir.
