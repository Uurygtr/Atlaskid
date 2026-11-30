# AtlasKid Akademi: geliştirici ve içerik güncelleme rehberi

Durum tarihi: 30 Kasım 2026. Kaynak temel: 384af2c. Bu belge mevcut uygulamayı anlatır; 0.6.0-alpha kabul edilmiş değildir. Aileye özgü görev atamaları ve veriler Git deposunda tutulmaz.

## 1. Sistemin çalışma yolu

1. Windows ebeveyn paneli `windows_parent/frontend/src/AdvancedManagement.tsx` içindeki Görevler ekranında bir şablon seçer ve kaydeder. Android Parent mevcut görevleri düzenleyebilir; paketten yeni şablon seçme desteği aynı kapsamda değildir.
2. `windows_parent/app.py::save_task_details` izin verilen alanları ve cihaz kapsamını doğrular. `parent_console/reward_engine.py::RewardEngine.configure` görevi doğrulayıp yerel SQLite veritabanına kaydeder. Şablonun kaynak kodunda bulunması tek başına çocukta görünmesini sağlamaz: aileye görev atanmalıdır.
3. `parent_console/lan_bridge.py::task_api` eşleştirme belirtecini ve boot kimliğini doğrular; görevleri cihaz, yaş, etkinlik ve günlere göre filtreler. `/tasks` listeyi, `/attempts` yeni denemeyi, `/attempts/submit` yanıtları işler. Yanıt anahtarı istemciye deneme başlamadan gönderilmez.
4. `android_app/app/src/main/java/com/atlaskid/app/EducationMode.kt` görevleri gösterir, soruları ve seçenekleri çizer ve sonucu yollar. Geri ile pencere kapatılabilir; deneme devam eden görev olarak kalır. Ekrandaki henüz gönderilmemiş yanıtlar uygulama yeniden başlatılınca kalıcı olarak saklandığı varsayılmamalıdır.
5. Sunucu gerçek cevabı değerlendirir. Paket görevleri ebeveyn incelemesi gerektirir; uygun sonuç `PENDING_PARENT` olur. Yetkili ebeveynin kararından sonra ödül kaydı oluşur. Günlük limit, merkezi onay ve oturum korumaları ayrı katmanlarda uygulanır; kazanılan ödül doğrudan sınırsız kullanım yetkisi değildir.

## 2. Dosya haritası

| Konum | Görev |
|---|---|
| `academy/content/packs/atlaskid_tr_grade02_1_0_0.zip` | İçe alınmış değişmez içerik paketi; paket içi manifest, testler, görseller, doğrulama ve SHA listesi |
| `academy/content/pack_loader.py` | Sabit paket SHA-256 doğrulaması, ZIP yolları ve iç dosyalar, kimlikler, cevaplar; desteklenebilir test seçimi ve denemeye dönüşüm |
| `parent_console/reward_engine.py` | Şablonlar, aile görevleri, rastgele test seçimi, cevap değerlendirmesi, ebeveyn incelemesi ve ödüller |
| `parent_console/lan_bridge.py` | Yetkili yerel API ve aile/cihaz kapsamı |
| `windows_parent/frontend/src/AdvancedManagement.tsx` | Ebeveyn görev düzenleyicisi ve şablon seçimi |
| `android_parent/app/src/main/java/com/atlaskid/parent/ParentActivity.kt` | Mevcut ebeveyn görevleri ve mobil düzenleme |
| `android_app/app/src/main/java/com/atlaskid/app/EducationMode.kt` | Çocuk görev ve soru deneyimi |
| `android_app/app/src/main/res/raw/ak_discovery_cards.json` | Aktif 300 keşif kartı |
| `android_app/app/src/main/res/drawable-nodpi/ak_discovery_*.png` | Paket kartlarının eşleşen 128 görseli |
| `android_app/app/src/main/res/raw/ak_discovery_keep.xml` | Kaynak küçültmede dinamik isimle yüklenen görselleri koruma |
| `ComposeMainActivity.kt::discoveryCards`, `DiscoveryCard`, `DiscoveryArtwork` | Sınıf filtreleme, karıştırılmış kart sırası, görsel ve cevap gösterimi |
| `tests/test_academy_package.py`, `tests/test_discovery_package.py` | Paket ve ödül akışının hedefli testleri |

## 3. Mevcut 2. sınıf paketi ve gerçek sınırlar

Arşivde 600 test ve 6.000 soru vardır. Mevcut çizici ve güvenli filtre 439 testi seçer: matematik 123, Türkçe 70, okuma 60, hayat bilgisi 60, İngilizce 46, mantık 40, STEM 40. Görsel veya süreli gösterim gerektiren 161 test kullanılmaz. Bu testlerin tamamlandığı ya da bütün soruların fiziksel cihazda tek tek denendiği iddia edilmemelidir.

Paketin kendi doğrulama raporunda uzman pedagojik inceleme, dil editörü ve çocuk pilotu tamamlanmamış görünür. Teknik bütünlük kontrolü pedagojik doğruluk demek değildir. Özellikle yaşa uygunluk, yanlış cevap seçenekleri, telif ve görsel metinler bağımsız incelenmelidir.

## 4. Yeni Akademi paketi ekleme prosedürü

1. Orijinal ZIP'i ve lisans/kaynak envanterini saklayın; arşivi mevcut verinin üzerine yazmayın. `manifest.json`, `SHA256SUMS.txt`, soru kimlikleri ve şemayı inceleyin. Tekil kimlik, cevap-seçenek tutarlılığı, geçerli yol ve var olan görseller doğrulanmalıdır.
2. İçerik sürümünü değiştirin. Mevcut yükleyici belirli ZIP yolu, paket kimliği, sürüm, test/soru sayıları, yol şablonu ve tüm ZIP için SHA-256 sabitine bağlıdır. Yeni sürüm için kodu ve test beklentilerini birlikte güncelleyin; eski sürümdeki sonuçların anlık görüntüsünü bozmayın.
3. `SUPPORTED` listesini yalnızca istemcide gerçekten çalışan ve test edilen soru biçimleri için genişletin. Görsel sorularda gerçek dosyanın güvenli biçimde yetkili kanaldan taşınması, çizilmesi ve erişilebilir açıklaması; süreli sorularda zaman ölçümü ve yeniden giriş davranışı ayrıca uygulanıp test edilmelidir. Sadece filtreyi gevşetmek yeterli değildir.
4. `PACK_CATEGORIES` ve `PACK_LABELS` eşlemelerini, yaş aralığını ve ebeveynin şablondan görev atama deneyimini kontrol edin. Mevcut görevlere otomatik değişiklik yapmayın. Aynı ailede tekrar kurulumda yinelenen atama oluşturmayan, açık kullanıcı yetkisine dayalı geçiş uygulayın.
5. Paket seçimi `begin` sırasında rastgeledir. Test, soru ve cevap anlık görüntüsü `attempts` ve `attempt_definitions` tablolarına kaydedilir; `contentVersion` ve `packTestId` korunur. Yayınlanmış bir testin anlamını aynı kimlikle değiştirmeyin. Geçmiş denemeleri eski şemada okuyabilecek geçiş testi yazın.
6. Yanıt anahtarı ve açıklamaları çocuk istemciye soru başlamadan taşımayın. Görev, cihaz, boot, aile, ebeveyn onayı ve günlük limit kontrollerini atlamayın. Kişisel aile verisini, belirteçleri ve üretim veritabanlarını Git'e koymayın.
7. Testler: ZIP bozulması/yol geçişi, manifest/özet tutarsızlığı, eksik medya, tekrar eden kimlik, içerik sürümü, her kategori için görev→deneme→yanıt→ebeveyn→ödül, yaş/gün filtreleri, ret, yeniden deneme, kota ve eşzamanlılık. Ardından uygun izole cihazda ve yetkili fiziksel tablette gerçek uçtan uca deneme yapın.

## 5. Keşif kartı ekleme ve güncelleme

Aktif kaynak `ak_discovery_cards.json` dosyasıdır; ayrı `discovery_cards.json` ve `scripts/generate_discovery_library.py` çalışma ağacındaki önceki iş olabilir ve aktif paket yerine geçtiği varsayılmamalıdır. Kartlarda benzersiz kimlik, başlık, bilgi, soru, cevap, konu, sınıflar, güvenilir görsel kaynak ve açıklama bulunmalıdır. Dinamik Android kaynak adları `ak_discovery_[0-9a-f]{14}` biçimindedir; görselin drawable içinde ve keep dosyasında bulunduğunu doğrulayın. Görsel içerikle ilgili olmalı, doğru olmalı ve kullanım lisansı açık olmalıdır.

Kartlar sınıf seçimine göre filtrelenir; bir tur karıştırılır, tur sonunda yeniden karıştırılır ve sınırda aynı kartın art arda gelmesi önlenir. Ebeveynin özel kartları ayrı yerel tercihlerdedir; paket güncellerken silinmemelidir. Sınıf değişimi ve özel kartı ekleme/silme sonrasında listeyi ve yanıt gizleme davranışını doğrulayın.

## 6. Derleme, dağıtım ve güvenli test

- Java 21 seçin ve Android Child için `cd android_app` ardından `gradlew.bat :app:assembleDebug :app:testDebugUnitTest` çalıştırın. APK imza özetini cihazda kurulu sürümle karşılaştırın; silerek yeniden kurmayın.
- Windows arayüzü `windows_parent/frontend` altında derlenir. `scripts/build_modern_windows.ps1` modern frontend ve paket ZIP'ini PyInstaller çıktısına ekler; paketin çıktı içinde gerçekten bulunduğunu kontrol edin.
- `python -m pytest -q` ve hedefli `python -m pytest tests/test_academy_package.py tests/test_discovery_package.py -q` için proje bağımlılıkları gerekir. Yalnızca başarılı derlemeyi fiziksel kabul saymayın.
- Android güncellemesinden önce etkin kullanıcı testini kesmeyin. Doğrulanmış imzayla veri koruyan güncelleme yapın. Kurulum sonrası gerekli kurtarma kanıtı, Device Owner, ADB, Wi-Fi, VPN yetkisi ve merkezi onay kontrolünü gerçek durumlarına göre doğrulayın; kişisel uygulamalara test kuralı uygulamayın.
- Mevcut aile verisi örneğin `%LOCALAPPDATA%\AtlasKid\data\lan` altında yerel veritabanlarında bulunur. Gizli belirteçleri ve sertifikaları içerebileceğinden korumalı yedek alın; Git'e veya herkese açık raporlara kopyalamayın. `CORE_SESSION_VERIFIED` / `5ad0452` temelini silmeyin ya da üzerine yazmayın.

## 7. Gelecek iş ve kabul ölçütleri

- 161 desteklenmeyen test için görsel/süreli gösterim ve gerçek cihaz testleri.
- Tüm 600 testin pedagojik, dil, bilimsel doğruluk ve lisans incelemesi.
- Android Parent'tan şablon atama ve gerçek ailede uçtan uca sonuç/ödül doğrulaması.
- Kaydedilmemiş cevapların uygulama yeniden başlatıldığında korunması gerekiyorsa mahremiyet ve süre aşımı dikkate alınarak ayrıca tasarım.
- Ekran süreleri, merkezi güvenlik, çevrimdışı kurtarma ve mevcut UAT regresyonlarını koruma.

Tek bir başarılı test veya bu belge sürüm kabulü değildir. Her değişiklikte hangi istemci, içerik sürümü, cihaz, gözlemlenen sonuç ve açık kusurlar kaydedilmelidir.
