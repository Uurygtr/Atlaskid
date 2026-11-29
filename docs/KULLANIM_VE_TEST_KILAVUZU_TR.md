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

## 8. UI ve arka taraf: uygulama nasıl çalışıyor?

Bu bölüm tasarlanan davranış ile kanıtlanmış sonucu ayırır. Bir işlevin kodda bulunması, her gerçek cihaz ve ağ koşulunda test edildiği anlamına gelmez.

### 8.1. Üç ekran, bir yerel aile servisi

1. **Windows Ebeveyn ekranı**, düğmeleri ve panoları gösteren modern React arayüzüdür. Bu arayüz, Windows üzerinde çalışan Python uygulamasına yerel bir köprü üzerinden istek gönderir. Windows uygulaması aile kayıtlarını ve yerel ağ servisini yönetir.
2. **Çocuk tableti**, Android uygulamasını, çocuk ekranını, eğitim akışlarını, ebeveyn ayarlarını ve sayaç servisini çalıştırır. Android Device Owner yetkisi ve cihaz politikaları burada uygulanır.
3. **Android Ebeveyn**, aynı aile servisine bağlanan ayrı bir ebeveyn uygulamasıdır. Kullanıcı arayüzündeki kararlar yetkili istekler olarak Windows servisinin ortak kurallarına ulaşır.
4. Normal veri alışverişi yerel Wi-Fi üzerindedir. Android emülatöründe bilgisayarın yerel servisine erişim için kullanılan adres fiziksel cihazın ağ adresinden farklı olabilir. İnternet bağlantısı veya bulut hesabı, yerel onay akışının önkoşulu olarak varsayılmamalıdır.

Windows kapalıysa yerel servis de durur: o sırada yeni çevrimiçi ebeveyn komutları ve sunucu üzerinden görüşme/konum istekleri çalışmaz. Daha önce onaylanmış oturumun bağlantısız devam etmesi ve kurtarma, tabletin kendi uygulamasına bağlıdır; her kesinti koşulu fiziksel cihazda ayrıca doğrulanmalıdır.

### 8.2. Bağlantı ve eşleştirme nasıl korunuyor?

- **UI:** Windows’taki **Aile bağlantısı** ve **Yönetim → Bağlantı** ekranları gerekli olduğunda yeni bağlantı bilgisi üretir. Zaten eşleşmiş aile için bu işlemi tekrarlamak gerekmez.
- **Servis:** Eşleştirmede kısa ömürlü, tek kullanımlık kod ve bir sertifika özeti kullanılır. Ebeveyn telefonu için Windows ebeveyn şifresiyle yetkilendirme gerekir. Tablet ve ebeveynler aileye ayrı yetkilerle bağlanır.
- **Güvenlik:** Yerel HTTPS kullanılır; eşleştirme sırasında alınan sertifika özeti, doğru sunucuyu tanımak için kullanılır. Kodun veya QR bilgisinin ele geçirilmesi risklidir; bunları yayımlamayın. Çalışan eşleştirmeyi silmek veya sertifika kontrolünü kapatmak bağlantı sorununun çözümü değildir.
- **Ekranda çevrimiçi:** Panel, en son cihaz bildiriminin güncelliğine bakar. Bildirim yakın zamanda gelmemişse çevrimdışı görünür. **Yenile**, sunucuya yeni durum okumayı dener; tabletin tüm işlevlerinin gerçekten çalıştığını ispatlamaz.

### 8.3. Onay düğmesinden tablete kadar olan yol

1. **Tablet UI:** Çocuk **Kullanım izni iste** seçer; uygulama o isteği cihaz, profil ve mevcut başlatma durumuna bağlı bir kimlikle oluşturur.
2. **Yerel servis:** İstek eşleşmiş tabletten geldiyse kayda alınır ve seçili cihaz için bekleyen istek olarak sunulur. Önceden kullanılmış veya çakışan istekler yeniden işlenmemelidir.
3. **Ebeveyn UI:** Windows veya Android Ebeveyn’de **Onayla / Reddet** seçilir. Windows düğmesinin etkin olması yalnızca ön kontrolün görünümüdür; esas karar serviste tekrar denetlenir.
4. **Merkezi kontrol:** Servis cihazın güncel ve çevrimiçi olmasını, uygun protokolü, geçerli süre bilgisini ve yönetilen cihaz için Device Owner, bakım dışı durum, beklenen kiosk durumu, sayaç hizmeti ve bu kuruluma ait kurtarma kanıtlarını kontrol eder. Eksik koşul varsa onay reddedilir. Bekleyen başka bir komut veya yinelenen karar da işlemi engelleyebilir.
5. **Güvenli komut:** Uygun komut belirli tablete, başlatma durumuna ve sıralamaya bağlanır; kısa süreli ve mesaj doğrulamalıdır. Tablet komutun kaynağını, kapsamını, sırasını ve geçerliliğini kontrol eder. İstek/komutun kuyruğa alınması, tabletin uyguladığı anlamına gelmez.
6. **Tablet sonucu:** Tablet komutu işler, başarı veya hata bildirir. Panel bu sonucu senkronizasyonla alır. Beklenen sonuç ile gerçek sonucu ikisinde de görmek gerekir.

**Ret:** Geçerli bir isteği kapatır; çocuğa yeni kullanım oturumu vermemelidir. **Onay:** Güvenlik ve süre koşulları sağlanırsa oturum başlatmayı dener. **Oturumu bitir:** Etkin oturumun durdurulmasını ister; yönetilen durumda kendi güvenlik denetimleri de vardır.

### 8.4. Çocuk ekranının durumları ve sayaç

Kullanıcıya basitleştirilmiş akış şöyledir: **ebeveyn bekleniyor → istek gönderildi → onay → kullanım etkin → süre doldu → kontrollü ekrana dönüş**. Reddedilme, ebeveynin durdurması, ağ kesintisi ve hata ayrı durumlara neden olabilir.

Sayaç Android’de ekrandan bağımsız bir arka plan hizmetiyle çalışır; uygulama görünmezken de takip edilmesi amaçlanır. Onaylı oturumdayken ağ kesilirse mevcut sürenin devam etmesi, yeni çevrimdışı oturum verilmemesi amaçlanır. Günlük kullanım hesabı **Europe/Istanbul** günü üzerinden tutulur. Saat geriye giderse, eski kullanım geçmişi bilinmiyorsa veya etkin oturum sırasında yeniden başlatma gibi belirsizlikler varsa sistem süreyi korumacı biçimde sınırlayabilir.

Ekranda görülen oturum süresi, ebeveynin günlük toplam sınırından ayrıdır. Tabletin fiilen kullanabileceği süre günlük bütçeyle sınırlandırılır; ödül veya uzatma bu toplam sınırı aşmamalıdır. Gerçek cihaz, birden çok ebeveyn, yeniden başlatma ve çevrimdışı senaryolarının tümü için henüz tam uçtan uca kabul testi yoktur.

### 8.5. Kiosk, bakım ve kurtarma birbirinden nasıl ayrılır?

- **Device Owner:** Android’in bu kuruluma verdiği cihaz yönetimi yetkisidir. Varlığı tek başına kiosk kilidinin o an açık olduğunu göstermez.
- **Lock Task / yönetilen çocuk modu:** Çocuk erişimi kısıtlıyken uygulamadan çıkışı sınırlar. Onaylı normal kullanım sırasında çocuğun Android uygulamalarına geçebilmesi hedeflenir.
- **Ebeveyn bakım modu:** Yetkili ebeveynin kısıtlamaları geçici olarak kaldırıp cihaza erişebilmesini sağlar. Süre seçilir; bu sırada otomatik ebeveyn onayı verilmiş sayılmaz.
- **Kurtarma kanıtı:** Geliştirme adayında bakımın yeniden başlatmada sürmesi ve ağ kapalıyken yalnızca izole test uygulamasına uygulanan kısıtlamanın geri alınması, **o APK kurulumuna bağlı** kaydedilir. APK güncellemesi bu kanıtın yeniden doğrulanmasını gerektirebilir. Test uygulamasına dayalı bu mekanizma nihai üretim kurulum akışı olarak kabul edilmemiştir.
- **Kişisel uygulama kuralları:** Kiosk kilidinden ayrıdır. Kod, önceden yüklenmiş sistem ve erişilebilirlik bileşenlerini korumayı ve yalnızca açık ebeveyn kurallarını uygulamayı amaçlar. Yeni kuralın sonucu cihazda doğrulanmalıdır.

### 8.6. Akademi ve ödül arka tarafı

Windows **Akademi** ve **Yönetim → Görevler** ekranlarında görev tanımları, ödül dakikası, etkinlik, zorluk ve doğrulama türü düzenlenir. Android Ebeveyn’de **Academy / Akademi** benzer görev ve inceleme seçeneklerini sunar. Çocuk bir çalışma başlatıp tamamladığında, çevrimiçi görev için yanıt ve sonuç servisteki öğrenme kayıtlarıyla ilişkilendirilir. Otomatik değerlendirme olan görev ile ebeveynin onayladığı görev aynı yol değildir.

Bir onaylı sonuç ödül kaydına dönüşebilir; ödülün iletilmesi ayrıca takip edilir. Ödül, tek başına her durumda cihaz kilidini açan bir komut olarak görülmemelidir. Günlük üst sınır ve diğer koşullar geçerlidir. Çevrimdışı alıştırmaların sonuç aktarımı sınırlıdır; boş analitik ekranı "hiç çalışma yapılmadı" anlamına gelmez. Matematik ve okuma akışları mevcut olsa da tüm müfredat ve her ödül kombinasyonu tamamlanmış kabul edilmemiştir.

### 8.7. Görüşme ve konum arka tarafı

**Görüşme:** Ebeveyn çağrısı serviste seçili cihaza bağlı geçici bir istek oluşturur. Normal modda tablet isteği kabul eder; kullanıcıların gördüğü ekranlar kamera ve mikrofon izinlerine bağlıdır. Görünür doğrudan görüşme ayrıca etkinse farklı başlama davranışı olabilir, ancak ekran ve kullanım göstergeleri görünür kalır. Servis bağlantı kurma mesajlarını taşır; medya WebRTC’nin şifreli aktarımıyla cihazlar arasında kurulur. Bu sürümde uzak ağlar için TURN aktarıcısı yoktur; aynı yerel ağdaki gerçek sonuç test edilmelidir. Görüşme sona erince medya durdurulur; servis medya kaydı tutmaz.

**Konum:** Her istek için tablette karar verilir. Kabulden sonra Android konum izni ve mevcut ölçüme göre gerçek konum veya son bilinen konum gönderilir; zaman ve doğrulukla gösterilir. İstek kısa ömürlüdür. Son ölçüm sunucu belleğinde sınırlı süre tutulur, sunucu kapanınca kaybolur; **Konumu sil** mevcut ölçüm veya isteği kaldırır. Harita açılırsa konum dış harita sağlayıcısıyla paylaşılır; ayrıca onay gösterilir. Bu akış sürekli izleme değildir.

### 8.8. Kural, analitik ve veri depolama

Windows servisinin profil, politika, uygulama listesi ve olay kayıtları yerel aile verileri altında tutulur; görevler ve değerlendirmeler de ayrı yerel kayıtlardadır. Android kendi oturum, sayaç, eşleştirme, politika ve kurtarma durumunu cihazda saklar. Ürünü kaldırmak, veriyi temizlemek veya sertifikaları değiştirmek aileyi ve güvenli eşleştirmeyi etkileyebilir.

**İçerik kontrolü / Yönetim → Kurallar** ekranındaki kayıt, sunucuya kaydedilen niyettir. Tabletin eşitleyip uygulaması ve sonuç bildirmesi ayrı bir adımdır. Site engelleme Android’in yerel VPN ve DNS desteğine bağlıdır; Android VPN izni yoksa kural ekranda etkin görünse bile çalıştığı söylenemez. Analitik yalnızca alınmış olay ve ölçümlere dayanır; kullanılmayan veri, eksik izin veya bağlantı kesintisi nedeniyle boş görünebilir. Bazı geçmiş olaylar için sürüm veya doğrulama bilgisi bulunmayabilir.

### 8.9. Kullanıcının değiştirebileceği UI ile geliştirme sınırı

Bu sürümde kullanıcı; tema, günlük sınır, saat aralığı, görev/ödül, kurallar ve Güvenlik Merkezi anahtarlarını mevcut ekranlardan değiştirebilir. Konum isteği, görüşme ve cihaz komutları düğmelerle başlatılır. UI üzerinden uygulama sayfalarının yerleşimini serbestçe tasarlayan bir düzenleyici yoktur.

Gerçek görsel değişiklikte Windows ekranları React/TypeScript ve CSS, Android ekranları Compose kaynakları, simge seti ise ortak SVG kaynağı üzerinden değiştirilir. Sonrasında ilgili uygulamanın tekrar derlenmesi ve ekranda kontrol edilmesi gerekir. Android Çocuk uygulaması güncellenirse güvenli onay için kurulum sonrası kurtarma koşulları yeniden ortaya çıkabilir. Windows ve Android Ebeveyn’in aynı adlı her ekranının aynı yeteneklere sahip olduğu varsayılmamalıdır.

### 8.10. Sonraki çalışmaya devretme listesi

1. Önce kullanıcının manuel test notlarını okuyun: hangi cihaz, hangi ekran/düğme, beklenen ve gerçek sonuç, tam hata metni.
2. Son kurulu APK ve mevcut cihaz durumuna ait kurtarma kanıtlarını okuyun; önceden geçen fiziksel testleri sebepsiz tekrarlamayın. Gerçek aile verisini ve ebeveyn kurallarını koruyun.
3. Bekleyen öncelikler: onay → normal Android → arka plan sayacı → süre bitimi → kiosk döngüsünü son kurulumda kayıtlara dayanarak doğrulamak; VPN/site kuralının gerçek sonucunu ölçmek; Android Ebeveyn’den ses/video ve çoklu ebeveyn/günlük sınır senaryolarını sınamak.
4. Windows ve Android ekranlarının işlev eşitliği, akademi kapsamı, erişilebilirlik, iOS’un macOS/Xcode üzerinde derlenmesi ve mağaza gereklilikleri ayrıca değerlendirilmelidir. 0.6.0-alpha ancak gerçek kabul koşulları tamamlandığında kabul edilir.
