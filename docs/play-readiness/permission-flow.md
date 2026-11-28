# Android izin akışı — uygulanacak tasarım

Durum: uygulanmadı. Gerçek veri toplama başlamadan önce bu akış cihazda doğrulanmalıdır. Ana belgedeki hedef kitle engeli çözülmeden konum entegrasyonu yayına alınmaz.

## 1. Ebeveyn ve cihaz eşleştirme

Ürün kararı: doğrulanmış ebeveyn oturumu → tablet üzerinde görünür eşleştirme → tek kullanımlık, süreli kod → sunucuda aile üyeliği doğrulaması. Başka aileye ait cihaz kimliğini bilmek erişim vermemeli. Eşleştirme henüz uygulanmadı.

## 2. Takibin görünürlüğü

Takip uygulaması gizlenmez; açık kimliği olan simge ve çalışırken sürekli bildirim gerekir. Mağaza açıklaması takip işlevini belirtir. Çocuk dışında kişilerin gizli takibi ürün kapsamına alınmaz. [Takip politikası](https://support.google.com/googleplay/android-developer/answer/9888380).

Android takip bileşeninin bütün yayın kanallarındaki sürümlerinde `isMonitoringTool` değeri `child_monitoring` olarak bildirilecek; derlenmiş manifest üzerinden doğrulanacak. Bu beyan izin veya mağaza kabulü sağlamaz. [Manifest bildirimi](https://support.google.com/googleplay/android-developer/answer/12955211?hl=en).

## 3. Konum özelliğini açma

Önce konumsuz kullanım sunulur. Ebeveynin kendi telefonunun konumu çocuğun konumu yerine istenmez. Veri kaynağı eşleştirilmiş tablet olmalıdır.

Konum açılırken normal akış içinde aşağıdaki açıklama gösterilir. Metin yalnızca belirtilen aktarım gerçekten uygulandığında kullanılabilir:

> Atlaskid, eşleştirilmiş tabletin konumunu yetkili ebeveyn panelinde göstermek için konum verisini toplar ve Atlaskid hizmeti üzerinden ebeveyninizle paylaşır. Arka plan paylaşımını etkinleştirirseniz uygulama kullanılmıyorken de konum alınır. Konum reklam amacıyla kullanılmaz.

Düğmeler: **Devam et** / **Şimdi değil**. Geri dönmek, kapatmak veya beklemek kabul sayılmaz. Ardından Android izin ekranı açılır. Uygulama açıklaması ile sistem izni birbirinin yerine geçmez. [Veri ve onay](https://support.google.com/googleplay/android-developer/answer/10144311?hl=en).

## 4. En az izin, aşamalı erişim

Önce görünür kullanımda gereken yaklaşık konum değerlendirilir; hassas konum yalnızca kanıtlanmış ihtiyaç varsa istenir. Arka plan ayrı bir özellik ve ayrı gerekçe olmalıdır. Android 11+ üzerinde ilgili ayarlar akışı, cihaz dilindeki izin seçeneğiyle anlatılır. Yaklaşık konum seçimi arka plan için de geçerlidir. Reddeden kullanıcı görev/süre özelliklerini kullanmaya devam eder. [Android izin davranışı](https://developer.android.com/develop/sensors-and-location/location/permissions/background).

Arka plan gerekçesi adayı: tablet uygulaması görünür değilken ebeveynin cihazın son konumunu görebilmesi. Gerekliliği henüz kanıtlanmadı. Ön plan alternatifi yeterliyse arka plan izni eklenmeyecek. Foreground service kullanımı Play incelemesini atlatma yolu değildir. [Konum incelemesi](https://support.google.com/googleplay/android-developer/answer/9799150?hl=en).

## 5. Veri durumları — ürün kabul kriteri

| Durum | Beklenen davranış |
| --- | --- |
| Eşleşme yok / onay yok | Toplama ve aktarım yok |
| İzin reddedildi | Baskı yapan tekrar döngüsü yok; konumsuz kullanım |
| Yalnızca yaklaşık | Yaklaşık olarak işaretle; hassasiyet uydurma |
| İzin geri çekildi | Yeni toplama ve aktarımı durdur |
| Cihaz çevrimdışı | Son ölçüm zamanı ve eski veri etiketi |
| Bildirim engelli | Gizli izlemeye düşme; takip devreye alınmasın |
| Yeni eşleştirme | Eski ebeveyn erişimini iptal et |

Ölçüm zamanı, alınma zamanı ve doğruluk ayrı alanlardır. Demo animasyonunun saniyelik hızı gerçek GPS vaadi değildir. Sürekli izleme pil tüketimi ve Android arka plan sınırlamalarıyla ayrıca ölçülecek.
