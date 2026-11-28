# Atlaskid veri politikası — iç taslak, yayımlanamaz

Bu belge yürürlükte bir mağaza gizlilik politikası değildir. Ürün kararlarını ve mevcut davranışı ayırır. Yayıncı, iletişim, hizmet sağlayıcılar ve silme işlemleri belirlenmeden dışarıya politika olarak sunulmayacak.

## Bugünkü PC sürümü

Yerel `data/family.json` günlük görev başlıklarını, saatlerini, tamamlanma/bildirim günlerini ve tuzlanmış şifre özetini saklar. `logs/` işlem olaylarını içerir. `work/tests/` test kayıtlarıdır. Otomatik saklama süresi veya silme arayüzü henüz yoktur. Gerçek GPS, tarayıcı geçmişi, video geçmişi veya oyun hareketi okunmaz. Harita ve kullanım tabloları örnektir. Sunucuya aktarım yoktur. Dosyalar Git dışında tutulur; bu, yerel erişime karşı şifreleme değildir.

## Hedef veri envanteri — önerilen ilk sürüm sınırları

Aşağıdaki süreler Google'ın dayattığı süreler değil, uygulanıp doğrulanması gereken ürün önerileridir.

| Veri | Amaç | Önerilen saklama | Durum |
| --- | --- | --- | --- |
| Ebeveyn hesabı, aile/cihaz eşleştirmesi | Yetkili erişim | Hesap/eşleşme ömrü | Yok |
| Son konum, ölçüm zamanı, doğruluk | Tablet konumu | Son nokta, en çok 24 saat; rota geçmişi yok | Demo |
| Günlük uygulama/oyun süreleri | Ekran zamanı özeti | 30 gün | Demo |
| Alan adı ve video başlığı | Kullanım özeti | İlk gerçek sürümde kapalı; erişim doğrulanınca ayrı karar | Demo |
| Rutin ve tamamlanma kaydı | Sorumluluklar | Aktif rutin; geçmiş için 30 gün | Yerel prototip |
| Süre/ödül işlem kimlikleri | Çift ödülü ve süre sıfırlamayı önlemek | Etkin dönem + 30 gün önerisi | Kalıcı güvenli defter yok |
| Güvenlik olayları | Hata ve kötüye kullanım incelemesi | 30 gün; konum/metin içermeden | Yok |

## İşleme ve güvenlik kararları

Reklam SDK'sı ve veri satışı planlanmıyor. Keylogger, özel mesaj, parola ve gereksiz kalıcı donanım kimlikleri toplanmayacak. Veri yalnızca yetkili aileye açılacak. Sunucu yetkilendirmesi, TLS, cihaz anahtarları, yedekler, olay kayıtları ve SDK veri akışları ayrı test edilir; mevcut üründe bunlar varmış gibi beyan edilmez.

Hesap açma eklenirse uygulama içi ve web üzerinden hesap/veri silme başvurusu sağlanacak. Silme aile ilişkileri, cihaz erişimi, ana veriler, kuyruklar ve yedek politikasını kapsamalı. Hedef: ana veriler için 7 gün, yedekler için 30 gün; bunlar uygulanmadan kullanıcıya taahhüt edilmeyecek. Meşru saklama istisnaları varsa açıkça tanımlanacak.

## Yayın metninde doldurulacak alanlar

- Yayıncı/tüzel kişi ve gizlilik iletişim adresi: BELİRLENMEDİ.
- Barındırma bölgesi, hizmet sağlayıcılar, harita sağlayıcısı: BELİRLENMEDİ.
- Kamuya açık politika ve hesap silme adresi: OLUŞTURULMADI.
- Kesin saklama süreleri, silme ve yedek test kanıtları: YOK.
- Hedef ülkeler, çocuk yaşları ve ilgili hukuki değerlendirme: TAMAMLANMADI.

Politika erişilebilir web sayfası olarak yayımlanmalı; uygulama ve mağazada bağlantısı bulunmalı. Veri Güvenliği beyanı gerçek uygulama ve SDK davranışıyla aynı olmalı. [Google Play User Data](https://support.google.com/googleplay/android-developer/answer/10144311?hl=en).
