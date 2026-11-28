# Atlaskid — Google Play hazırlığı

## Güncel durum — 16 Eylül 2026

Android uygulaması ve yerel HTTPS tablet bağlantısı artık vardır. Aşağıdaki 14 Eylül metni ilk tasarım aşamasının tarihsel kaydıdır; bugünkü uygulama/test durumunu anlatmaz. Güncel kanıtlar:

- [Cihaz kontrolü mühendislik raporu — 20 başlık](device-control-engineering-report.md)
- [MANUAL_DEVICE_TEST fiziksel cihaz kabul listesi](device-control-manual-test.md)

En yeni çalışma: [Device Owner hazırlık raporu, A–O](device-owner-readiness-report.md) ve [kurulum/kabul listesi](device-owner-acceptance.md). 83 Python testi, 5 alt test ve 10 Android JVM testi geçti; Android build başarılı, lint 0 hata / 53 uyarı. Device Owner ve fiziksel kiosk kabulü henüz yapılmadı; Google Play yayınına hazır olduğu iddia edilmez. Önceki 20 başlıklı rapor tarihsel kontrol önizlemesidir.

## İlk tasarım kaydı

İnceleme tarihi: 14 Eylül 2026. Durum: tasarım ve yayın hazırlığı; Google Play onayı alınmış değildir.

Bu paket Android kodu, işletim sistemi izni veya yayın başvurusu oluşturmaz. Mevcut ürün Python PC simülasyonudur. Gerçek konum, internet/YouTube/oyun geçmişi toplanmaz. Aile görevleri, şifre özeti ve olay günlükleri yerelde saklanır. Bunlar şifreli bir veritabanında değildir; şifre özeti tek başına tüm dosyayı şifrelemez.

## Belgeler

- [İzin akışı](permission-flow.md): Android uygulaması için uygulanacak davranış ve metinler.
- [Veri politikası taslağı](data-policy-draft.md): mevcut durum, önerilen veri sınırları ve eksik yayın bilgileri.
- [Yayın kontrol listesi](release-checklist.md): kanıt gerektiren tamamlanmamış işler.

## Kritik karar

Google Play Families, yalnızca çocuklara yönelik uygulamaların konum izni istemesini ve hassas konum işlemesini kısıtlar. Atlaskid'in soru/görev ekranları ve çocuk odaklı görselleri hedef kitle değerlendirmesinde dikkate alınmalıdır. Ebeveynlere pazarlama yapmak veya iki paket kullanmak tek başına istisna sağlamaz. Her bileşenin gerçek işlevi, kullanıcısı ve dağıtımı değerlendirilmeden konumlu sürüm yayınlanmayacak. Hedef kitle yanlış beyan edilerek bu koşul aşılmayacak. [Families](https://support.google.com/googleplay/android-developer/answer/9893335?hl=en), [Hedef kitle](https://support.google.com/googleplay/android-developer/answer/9867159?hl=en).

## Koruma hedefi — ürün kararı

Çocuğun normal kullanımda süre/kilit kurallarını aşmasını önlemek. Yeniden başlatma süre vermez; süre bittiğinde eğlence erişimi durur, görev/soru ekranı kalır. Ödüller tek seferlik doğrulanır. Uygulama açılışı ve beklenmedik kapanma sonrası kurtarma Android cihazında test edilecek. Fiziksel müdahaleye karşı mutlak garanti yoktur. Gizli takip veya işletim sistemi izinlerini atlatma hedef değildir. Ebeveyn panelinde tekrar tekrar şifre yerine gelecekte güvenli ebeveyn oturumu gerekir. Mevcut panelde hesap/eşleştirme altyapısı yoktur.

Galaxy Tab A11+ 8/256 GB kullanıcı tarafından bildirilen test cihazıdır; Android sürümü ve yönetilen cihaz desteği henüz doğrulanmadı.
