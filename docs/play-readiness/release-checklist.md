# Yayın kontrol listesi

14 Eylül 2026 — Yayına hazır değil. İşaretlenmemiş her madde açık iştir. Belgelerin yazılması Android uygulamasının uygunluğunu kanıtlamaz.

## Hazırlananlar

- [x] Resmi kaynaklar incelendi ve tasarım belgelerine bağlandı.
- [x] Konum izin akışı ve ret/geri çekme davranışları tanımlandı.
- [x] Mevcut veri ile gelecek veri hedefleri ayrıldı.

## Yayın engelleri

- [ ] Her paketin hedef kitlesi ve Families/konum uyumu değerlendirilmiş; gerekirse Play politika desteğiyle açıklığa kavuşmuş.
- [ ] Çalışan Android sürümü, Galaxy Tab A11+ üzerinde gerçek test kanıtı.
- [ ] Güvenli ebeveyn hesabı ve aileler arası erişim izolasyonu.
- [ ] Kamuya açık politika, yayıncı bilgisi, iletişim ve silme kaynakları.
- [ ] Android izin akışı, görünür takip bildirimi, simge ve mağaza açıklaması birlikte doğrulanmış.
- [ ] Arka plan izni gerekçesi kabul edilebilir; gerekli değilse tüm etkin kanallardan kaldırılmış.

## Başvuru kanıt paketi

Arka plan konumu kullanılacaksa tek temel özellik üzerinden izin beyanı hazırlanacak. Android cihazında açıklama → sistem izni → uygulama görünür değilken özellik davranışını gösteren kısa video çekilecek. Gerçek sürüm yerine PC demo videosu sunulmayacak. Uygulama içi ve mağaza gizlilik bağlantıları kontrol edilecek. [Başvuru rehberi](https://support.google.com/googleplay/android-developer/answer/9799150?hl=en).

- [ ] İmzalı AAB, birleştirilmiş manifest ve bağımlılık/SDK envanteri arşivlenmiş.
- [ ] Bütün etkin test/üretim kanallarında takip bildirimi metadata kontrolü.
- [ ] İnceleyici için demo hesap/eşleştirme adımları ve ulaşılabilir video.
- [ ] Veri Güvenliği formu gerçek veri akışına göre doldurulmuş.
- [ ] Güncel hedef API, FGS/bildirim kuralları, yaş derecelendirmesi ve geliştirici hesap test şartları başvuru tarihinde yeniden kontrol edilmiş.
- [ ] Accessibility, VPN veya geniş paket görünürlüğü kullanılacaksa kendi politika incelemesi tamamlanmış; henüz izin eklenmemiş.

## Cihaz ve güvenlik testleri — her satıra sonuç/kanıt ekle

| Test | Kabul ölçütü | Kanıt |
| --- | --- | --- |
| Konum reddi ve geri çekme | Veri toplama durur, görevler çalışır | Bekliyor |
| Yaklaşık konum / bağlantısızlık | Doğruluk ve son ölçüm zamanı dürüst gösterilir | Bekliyor |
| Başka aile kimliğiyle erişim | Sunucu reddeder | Bekliyor |
| Hesap/eşleşme silme | Erişim iptal, veri ve kuyruklar silinir | Bekliyor |
| Yeniden başlatma / süreç ölümü | Süre korunur, kilit geri gelir | Bekliyor |
| Saat değiştirme / çift ödül | Yeni süre üretilmez | Bekliyor |
| Home, geri, son uygulamalar | Seçilen yönetim modunda kaçış yok | Bekliyor |
| Ebeveyn çıkışı ve kurtarma | Doğrulanmış çıkış, güvenli kurtarma | Bekliyor |
| Uzun süreli konum | Pil ve güncelleme gecikmesi ölçülmüş | Bekliyor |

İnceleme sonucu Google'a aittir. Bu liste hukuki veya mağaza onayı değildir. Gerçek veriye geçiş ve mağaza gönderimi henüz yapılmadı.
