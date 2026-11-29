# AtlasKid: kullanım, ayar ve manuel test kılavuzu

**Durum tarihi:** 29 Kasım 2026 · **Ürün adayı:** 0.6.0-alpha; henüz kabul edilmiş bir sürüm değildir.

Bu kılavuz gerçek aile ve Samsung SM-X230 tablet için hazırlanmıştır. Ekranlardaki işlemleri siz yaparsınız. Uygulama geliştirme sürümüdür; bir düğmenin görünmesi her durumda başarılı çalıştığı anlamına gelmez.

## 1. Şu an nereden başlayacağım?

1. Windows masaüstünde **AtlasKid Ebeveyn** kısayolunu açın. Panel zaten açıksa mevcut pencereyi kullanın.
2. Tablet ve bilgisayarın aynı yerel Wi-Fi ağında olduğundan emin olun. Normal haberleşme Wi-Fi üzerindendir; USB, geliştirme ve kurtarma içindir.
3. Windows panelinin üstündeki listeden kendi fiziksel tabletinizi seçin. Yeşil **Çevrimiçi** ve yakın bir **Son eşitleme** zamanı görünmelidir. **Yenile** durum bilgisini yeniler. Tablet adının yanındaki kısa kimlik, cihaz kaydının sonudur; şifre veya eşleştirme kodu değildir.
4. Android Ebeveyn emülatöründe **Family / Aile** sayfasında aynı tableti seçin. Eski durum görürseniz **Refresh / Yenile** kullanın. Diğer çevrimdışı kayıtları seçmeyin veya silmeyin.
5. Tablette AtlasKid açık olmalıdır. Tabletteki **AtlasKid Kontrol Testi**, yalnızca güvenli kurtarma testleri için kullanılan ayrı test uygulamasıdır.

**Bu teslimatta:** Windows ve Android Ebeveyn aynı gerçek aileye bağlıydı. Tabletin cihaz sahibi yetkisi ve ADB erişimi korunuyordu. Son kurulum için bakımın yeniden başlatmada korunması ve çevrimdışı, yalnızca test uygulamasıyla kurtarma doğrulandı; geçici test kuralı kapatıldı. Daha sonra tablet tekrar 30 dakikalık ebeveyn bakımına girdi. Bakım sürerken kiosk kilidi açık olmayabilir ve ebeveyn onayı güvenlik nedeniyle engellenebilir.

**Aile ayarlarınız:** Süre testi öncesi günlük sınırı ve izin verilen saatleri **Ayarlar** bölümünden okuyun. Saat aralığının dışındaysanız kendi seçiminize göre güncelleyip test sonrası eski değerleri geri kaydedebilirsiniz. Tabletten bildirilen kalan günlük bütçe, önceki kullanımdan etkilenir. Site filtreleri için Android VPN izni gerekebilir; bir kuralın kayıtlı olması filtrelemenin çalıştığı anlamına gelmez.

## 2. Teste hazır duruma geçiş

1. Tablette sağ üstteki **ayar dişlisine** dokunun.
2. Ebeveyn bakımındaysanız ve çocuk modu testi yapmaya hazırsanız **Yönetilen çocuk modunu etkinleştir** düğmesine basın. Varsa önce etkin kullanım oturumunu kendiniz bitirin. **AtlasKid dışına çıkış kısıtlandı** mesajını bekleyin.
3. Windows’ta **Genel bakış → İstekler ve süre** alanındaki güvenlik mesajını okuyun. Onay yalnızca tablet çevrimiçi, geçerli bir istek ve gereken güvenlik koşulları varsa etkinleşir. Günlük bütçe veya saat aralığı da oturumu sınırlayabilir.
4. Tablette kayıtlı izin saatleri dışında test yapıyorsanız Windows’ta **Ayarlar → Çocuk profili ve günlük sınır → Başlangıç / Bitiş → Profili kaydet** yolunu kullanın. Mevcut değerleri önce not alın. Başlangıç ve bitişi arzu ettiğiniz test saatlerini kapsayacak şekilde girin; gece yarısını aşan aralıklar için uygulamanın davranışını ayrıca doğrulayın.

Bu adımlar hiçbir kişisel uygulamayı silmez. Kiosk veya test kontrolü için Device Owner’ı kaldırmayın ve tableti sıfırlamayın.

## 3. Windows ebeveyn paneli: hangi bölüm ne yapar?

| Sol menü | İşlev ve nasıl kullanılır |
| --- | --- |
| **Genel bakış** | Seçili tabletin son durumu, kalan süre, kayıtlı öğrenme özeti, bekleyen istek ve temel işlemler. **Onayla / Reddet** bekleyen isteğe yöneliktir. **15 dk ekle**, **Süreyi belirle** ve **Oturumu bitir** seçili cihaza komut gönderir; sonucu tablette doğrulayın. |
| **Ekran süresi** | Aynı süre ve istek alanları. Günlük üst sınırı değiştirmek için **Ayarlar** bölümünü kullanın. |
| **Akademi** | Mevcut görevlerin ödül dakikasını ve etkin durumunu düzenleyip **Kaydet** ile kaydedin. Ayrıntılı yeni görev ve inceleme için **Yönetim → Görevler** kullanın. |
| **Analitik** | Kayıtlı öğrenme, kullanım ve olayları gösterir. Boş kayıt, mutlaka sıfır kullanım demek değildir; ekran süresi ve saatleri cihazın raporlarına bağlıdır. |
| **Güvenlik merkezi** | Görüşme, tek seferlik konum isteği, kamera/mikrofon/konum özellikleri ve izin durumları. Aşağıdaki ilgili test adımlarını uygulayın. |
| **İçerik kontrolü** | Kayıtlı kullanıcı uygulamaları ve alan adları için izin/engel oluşturma ve kuralları kapatma. Sistem ve güvenlik uygulamalarına kural uygulamaya çalışmayın. |
| **Aile bağlantısı** | Başka ebeveyn cihazını mevcut aileye eşleştirme. Çalışan eşleştirme için yeniden kod üretmeniz gerekmez. Kod ve eşleştirme bilgisi gizlidir. |
| **Ayarlar** | Çocuk profili, günlük dakika, yeni uygulama davranışı ve izin verilen saatler. Değiştirip **Profili kaydet** düğmesine basın. |
| **Yönetim** | İçindeki **Kurallar, Görevler, Cihaz, Bağlantı** sekmeleri ayrıntılı yönetim sağlar. Kural veya görev düzenlemede **Kaydet** gereklidir. Cihaz komutları seçili tablete etki eder. |

Sağ üstteki güneş/ay düğmesi açık ve koyu görünüm arasında geçiş yapar. Bu ayar renk temasını değiştirir; uygulamanın bütün tasarımını düzenleyen bir editör değildir.

## 4. Sizin yapacağınız gerçek testler

### A. Ret ve onay

1. Tabletin ana sayfasında **Kullanım izni iste** seçin.
2. Windows’ta **Genel bakış → İstekler ve süre** bölümüne gidin; bekleyen isteğin göründüğünü kontrol edin. İsterseniz Android Ebeveyn’de **Time / Süre** sayfasını da açın.
3. İlk denemede **Reddet** seçin. Tabletin isteğin reddedildiğini veya izin verilmediğini göstermesini kontrol edin.
4. Tabletten yeni bir istek oluşturun. Güvenlik mesajı yoksa ebeveyn panelinden **Onayla** seçin. Açık bir güvenlik engeli varsa düğmeyi zorlamayın; aşağıdaki sorun giderme bölümünü okuyun.
5. Onaydan sonra Samsung ana ekranına ve izinli başka bir uygulamaya geçin. AtlasKid ön planda kalmak zorunda değildir. Tekrar AtlasKid’i açıp sayacın azaldığını kontrol edin.
6. Süreyi tamamen doldurun. AtlasKid’in geri dönüp normal uygulamalardan çıkışı kısıtladığını gözleyin. Bu tam döngü mevcut son kurulumda henüz bağımsız olarak doğrulanmış değildir; gördüğünüz sonucu not alın.

### B. Süre değişikliği ve günlük sınır

1. **Ayarlar → Günlük süre (dk)** değerini ve kalan günlük bütçeyi dikkate alın; önce eski değeri not edin. **Profili kaydet** sonrasında tabletin senkronizasyonunu bekleyin.
2. **Ekran süresi → Süre (dakika) → Süreyi belirle** veya **15 dk ekle** ile deneme yapın. Onaylanan ya da eklenen süre toplam günlük sınıra takılabilir.
3. Onaylı oturumda **Oturumu bitir** ile sonlandırmayı deneyin. Öğrenme ödülü, uzatma ve birden fazla ebeveyn üzerinden sınırın aşılmaması ayrıca gerçek kullanımda doğrulanmalıdır.

### C. Öğrenme

1. Çocuk ekranında **Akademi’ye git** seçin; uygun matematik veya okuma etkinliğini tamamlayın.
2. Sonucu ve ebeveyn incelemesi gerekip gerekmediğini ekrandan okuyun.
3. Windows’ta **Yönetim → Görevler → İnceleme bekleyen sonuçlar** alanında çalışmayı inceleyin; **Onayla** veya **Reddet** seçin. Otomatik değerlendirmeli bir görevde sonuç farklı akabilir.
4. **Akademi** ve **Analitik** ekranlarında kayıt ve varsa kazanılan süreyi kontrol edin. Çevrimdışı alıştırmaların her sonucu sunucuya kaydedilmeyebilir.

### D. Sesli ve görüntülü görüşme

1. Windows’ta **Güvenlik merkezi → Güvenlik Merkezi özellikleri** alanında istediğiniz görüşme türünün açık olduğunu kontrol edin.
2. **Aile görüşmesi → Görüntülü ara** veya **Sesli ara** seçin. Normal modda tablette isteği kabul edin; Android kamera/mikrofon ve Windows mikrofon izinleri istenirse cihaz üzerinde verin.
3. Görüşmenin görünür ekranda açıldığını, görüntüyü ve iki yönlü sesi ayrı ayrı kontrol edin. **Mikrofonu kapat/aç**, **Kameranı kapat/aç**, tablette varsa ön/arka kamera seçimini deneyin.
4. Onaylı kullanım oturumunda başka uygulamaya geçince küçük pencerenin ve sesin devam edip etmediğine bakın. **Görüşmeyi bitir** ile bitirin; önceki uygulamaya dönüşü kontrol edin.
5. **Görünür doğrudan görüşme** aile ayarı ayrıca açılırsa yalnızca desteklenen açık/izinli koşullarda doğrudan başlama denenir; ekran ve kullanım göstergeleri görünür. Bakımda, ekran kilitliyken veya Android izinleri eksikken ayrıca kabul ya da işlem gerekebilir.

Önceki fiziksel denemede siz çağrının öne gelip bağlandığını ve küçük pencerede sesin sürdüğünü bildirdiniz. Bu, bütün cihazlarda veya iki yönlü sesin her durumda doğrulandığı anlamına gelmez.

### E. Konum

1. **Güvenlik merkezi → Konum iste** seçin.
2. Tablette isteği açın, **Bir kez paylaş** seçin ve Android konum iznini uygun görüyorsanız verin.
3. Panelde ölçümün güncel mi son bilinen mi olduğunu, zamanını ve doğruluğunu kontrol edin. Konum her istek için ayrıca kabul edilir.
4. **Haritada aç** dış harita sağlayıcısına konum gönderilmesi için ayrıca onay ister. **Konumu sil / isteği iptal et** son ölçümü veya isteği kaldırır. Bağlantı/sinyal yoksa konum bulunamayabilir.

### F. İçerik ve site kuralları

1. Önce var olan kuralı ve değerini not edin. **İçerik kontrolü** veya **Yönetim → Kurallar** üzerinden seçili tablete kural ekleyin ya da mevcut kuralı düzenleyin.
2. Site için alan adı girin; yol veya tam bağlantı yerine örneğin `youtube.com` kullanın. **Kuralı kaydet** sonrası cihaz sonucunu kontrol edin.
3. Site filtresi Android VPN iznine ve desteklenen DNS sorgularına bağlıdır; bütün uygulamaları veya bütün trafiği engelleyeceği garanti değildir. Test sonunda yaptığınız geçici kuralı kapatın veya önceki değerine getirin.
4. **İnternet kontrolüne izin ver** yolu: tablette dişli → ebeveyn şifresini doğrudan tablette girin → **Doğrula** → aşağı kaydırıp **Analiz ve internet kontrolü → İnternet kontrolüne izin ver**; Android’in VPN onayını okuyup uygun görürseniz onaylayın. Şifrenizi veya kodu sohbetle paylaşmayın. Android yönetilen modda izin ekranını açmazsa önce ebeveyn bakımına geçin ve sonra yeniden çocuk moduna dönün.

## 5. Android Ebeveyn emülatörü

Ekran dili İngilizce olabilir. **Family / Aile** ile fiziksel tabletinizi seçin; **Refresh / Yenile** ile güncelleyin. **Time / Süre** istek onayı, ret, dakika belirleme ve oturumu durdurma; **Academy / Akademi** görev ve değerlendirme; **Insights / Analitik** kayıtlar; **Settings / Ayarlar** ebeveyn uygulaması ayarları içindir. Aile ekranından **Family call / Aile görüşmesi** ve konum istekleri kullanılabilir. Her komutun sonucunu tablette kontrol edin. Android Ebeveyn’in gerçek ses/video uçtan uca testi ayrıca tamamlanmalıdır.

## 6. Yardım almadan ayarları ve görünümü değiştirme

- **Tema:** Windows panelinde sağ üst güneş/ay simgesine basın. Açık/koyu tema değişir.
- **Günlük sınır ve saat:** **Ayarlar → Çocuk profili ve günlük sınır**, değerleri değiştirip **Profili kaydet**.
- **Görev/ödül:** **Akademi** üzerinden mevcut görevin dakikasını değiştirin; daha ayrıntılı seçenekler **Yönetim → Görevler** bölümünde. **Görevi kaydet** veya ilgili **Kaydet** düğmesini kullanın.
- **Site/uygulama:** **İçerik kontrolü** ya da **Yönetim → Kurallar**. Değişikliği kaydedin ve cihaz sonucunu bekleyin.
- **Görüşme/konum aç-kapat:** **Güvenlik merkezi → Güvenlik Merkezi özellikleri**. Bir özelliği kapatmak ilgili etkin isteği bitirebilir; konumu kapatmak son konum kaydını da temizleyebilir.
- **Bakım modu:** Tablette dişli → hızlı bakım açıksa 5/15/30 dakika seçip kaydırıcıyı sağa sürükleyin; değilse şifreyi tablette doğrulayıp süreyi seçin ve **Bakım moduna geç**e basın. İşiniz bitince **Yönetilen çocuk modunu etkinleştir** ile dönün. Şifresiz hızlı bakım açıkken tableti kullanan herkes bakım ve yönetilen mod arasında geçebilir; ayarı değiştirmek ebeveyn doğrulaması gerektirir.
- **Şifre kurtarma:** Tablette ebeveyn doğrulamasından sonra **PC ebeveyn şifresini kurtar**; Windows’ta **Yönetim → Bağlantı → PC ebeveyn şifresini kurtar**. Kod kısa süreli ve gizlidir.

**Görsel tasarımı değiştirmek:** Bu sürümde düğmeleri sürükleyerek, sayfa düzenini veya simgeyi değiştiren bir ekran bulunmuyor. Tema ve yukarıdaki ayarlar arayüzden değişir; gerçek tasarım değişikliği kaynak kodu düzenleme ve yeniden derleme gerektirir. Bilgisayarda proje klasörünü Android Studio veya uygun bir kod düzenleyiciyle açabilirsiniz: Windows ekranları `windows_parent/frontend/src`, çocuk ekranları `android_app/app/src/main/java/com/atlaskid/app`, Android Ebeveyn ekranları `android_parent/app/src/main/java/com/atlaskid/parent` altındadır. Ortak simge kaynağı `design/brand/atlas-icon.svg` dosyasıdır. Bilmediğiniz güvenlik ve eşleştirme ayarlarını değiştirmeyin; Android APK güncellemesi o kuruluma ait kurtarma kanıtını yenileme gerektirebilir. Uygulamayı kaldırmak veya verileri temizlemek çözüm değildir.

## 7. Sorun giderme ve sonraki çalışma için not

- **Çevrimdışı:** Doğru tableti seçin, tablet ve PC Wi-Fi bağlantısını kontrol edip panelde **Yenile**ye basın. Android Ebeveyn’de de **Refresh** kullanın. Eşleştirmeyi gereksiz yere sıfırlamayın.
- **Onay pasif:** Önce gerçek bir istek olduğuna bakın; tabletin çevrimiçi ve çocuk modunda olduğunu kontrol edin. Paneldeki güvenlik nedenini okuyun. Bakım, etkin olmayan kiosk, eksik son-kurulum kurtarma kanıtı veya günlük bütçe onayı durdurabilir. Koruma aşılmamalıdır.
- **Süre başlamıyor:** Günlük kalan bütçeyi ve **Ayarlar → Başlangıç / Bitiş** saatlerinin test yaptığınız zamanı kapsadığını kontrol edin.
- **YouTube engeli uygulanmıyor:** Tablet VPN izni ve cihazın bildirdiği politika sonucunu kontrol edin; DNS tabanlı filtre tüm trafiği kapsamaz.
- **Görüşme gelmiyor veya ses yok:** Her iki cihazın bağlantısını, Güvenlik Merkezi anahtarlarını, tabletin ön plandaki isteğini ve Android/Windows kamera-mikrofon izinlerini kontrol edin. Windows mikrofonu yoksa tek yönlü dinleme modu devreye girebilir; iki yönlü ses varsaymayın.
- **Sonraki geliştirme başlangıcı:** Bu kılavuzdaki gerçek testlerin tarihini, hangi cihazda hangi düğmeye basıldığını, beklenen/gerçek sonucu ve görünen hata metnini not edin. Öncelik: kullanım süresi döngüsünün son kurulumda doğrulanması, VPN/site kuralının gerçek sonucu, Android Ebeveyn görüşmesi, ardından eksik özellikler ve iOS doğrulaması. Tekrar aynı testleri yapmadan önce son kayıtları okuyun.

Test notları: Tarih/saat: __________ · Cihaz ve ekran: __________ · İşlem: __________ · Beklenen: __________ · Gerçek sonuç/hata: __________
