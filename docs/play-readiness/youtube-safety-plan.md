# YouTube / YouTube Kids: görünürlük ve içerik koruması

Durum: tasarım ve gereksinimler; video geçmişi entegrasyonu uygulanmış değildir.

## Mevcut gerçek sınırlar
- AtlasKid son 7 günün yaklaşık uygulama kullanım sürelerini kullanım paylaşımı ve Android kullanım erişimi açıkken alabilir. Bu, video izleme süresi veya video başlığı kanıtı değildir.
- VPN şu anda bütün diğer uygulamaların internetini açar/kapatır. Trafik yönlendiren alan adı filtresi, DNS geçmişi ve video içerik analizi yoktur.
- Önceden kaydedilmemiş internet geçmişi geriye dönük üretilemez. HTTPS trafiği üzerinden video başlığı/içeriği okunmuyor.
- Canlı kullanım bilgisi ile son alınan kayıt ayrı gösterilmeli; eski kayıt hiçbir zaman “şu an izliyor” diye sunulmamalı.

## YouTube için uygulanacak yaklaşım
1. Ebeveyn izniyle uygulama kullanım raporu: YouTube / YouTube Kids günlük süreleri, son güncelleme ve izin durumu. Video geçmişinden ayrı tutulacak.
2. Google'ın gözetimli hesap özellikleriyle geçmiş inceleme, kanal engelleme ve otomatik oynatmayı kapatma. AtlasKid'in bunları değiştirdiği veya Google hesabına bağlı olduğu iddia edilmeyecek.
3. YouTube Kids'in ebeveyn tarafından seçilen içeriklerle sınırlı modu cihazda mevcutsa kullanılacak. Google hesabı/ebeveyn doğrulamasını kullanıcı tamamlayacak.
4. AtlasKid içinde ebeveyn onaylı içerik alanı ayrıca geliştirilecekse yalnız bu alanın başlatma/durdurma olayları kaydedilecek; başka uygulamaların tüm video geçmişini kapsadığı iddia edilmeyecek. Kaynak ve ölçüm yöntemi her kayıtta bulunacak.
5. Genel YouTube'a, tarayıcıya veya başka hesaba geçişle kısıtlamanın aşılması ayrıca test edilecek. Sadece AtlasKid ekranındaki izin listesi cihaz genelinde güvence sağlamaz.

## Kabul testleri
- [ ] Kullanım paylaşımı ve Android erişimi ayrı ayrı açıkken YouTube kullanım verisi gelir.
- [ ] İzin kapalıyken sıfır dakika yerine “veri izni kapalı” görünür.
- [ ] Tablet çevrimdışıyken son ölçüm zamanı görünür, canlı izleniyor etiketi çıkmaz.
- [ ] Ebeveyn onaylı Kids içeriği açılır, onaylanmayan içerik bulunamaz/oynatılamaz.
- [ ] Normal YouTube, tarayıcı ve farklı hesaba geçiş yolları kontrol edilir.
- [ ] Hesap geçmişi doğru çocuk hesabından incelenir; AtlasKid'de olmayan veriler varmış gibi gösterilmez.
- [ ] Geçmiş kayıt saklama süresi, ebeveyn erişimi, silme ve çocuk için anlaşılır bilgilendirme tamamlanır.

Kaynaklar (16 Eylül 2026):
- https://support.google.com/youtubekids/answer/13877231?hl=tr
- https://support.google.com/youtubekids/answer/6172308
