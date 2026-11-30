# AtlasKid durum raporu — 30 Kasım 2026

Bu rapor Git geçmişini, mevcut kodu ve oturumda kaydedilen fiziksel cihaz gözlemlerini esas alır. Kaynak durumu `384af2c` üzerindedir; `CORE_SESSION_VERIFIED` referansı `5ad0452` korunmaktadır. **0.6.0-alpha nihai kabulü verilmemiştir.**

## Çalışan ve gösterilenler

- Fiziksel Samsung SM-X230, Windows Parent ve Android Parent emülatörü aynı yetkili aileyle daha önce eşleştirildi. Son Android Child güncellemesi veri silinmeden ve eşleşen imzayla kuruldu; Device Owner ve ADB korundu. Son kurulumda bakımın yeniden başlatma sonrası sürdüğü, çevrimdışı kurtarmanın Lock Task'tan çıktığı ve yalnızca izole test uygulamasının askıdan çıktığı gözlendi. Test kuralı geri kapatıldı, yönetilen mod açıldı.
- `5ad0452` için iki dakikalık fiziksel kullanım döngüsü kullanıcı tarafından başarılı olarak kaydedildi. Bu tek test, bütün sürüm işlevlerinin kabulü değildir.
- 300 keşif kartı paketlendi; sınıfa göre gösterim, görselle ilişkili kart ve karıştırılmış sıra uygulandı. Fiziksel cihazda farklı kartlar gösterildi. 300 kart için 128 farklı paket görseli bulunur; her kart için ayrı özgün resim olduğu iddia edilmez.
- 2. sınıf Akademi paketinde 600 test / 6.000 soru vardır; teknik olarak uyumlu 439 test yedi kategori üzerinden kullanılabilir. Gerçek ailenin yerel veritabanına yedi görev atandı ve tablette yedi başlık görüldü. Hayat bilgisi sorusu gerçek tablette açıldı. Bunlar yerel aile verisidir; Git'e yüklenmez.
- Soru ekranındaki Geri düğmesinin yenilemeden sonra pencereyi tekrar açma hatası `384af2c` ile düzeltildi; fiziksel cihazda beklenerek tekrar açılmadığı gözlendi. Android derlemesi ve birim testleri geçti.
- Görüntülü aramanın öne geldiği, kurulduğu ve küçük pencerede sesin sürdüğü kullanıcı tarafından bildirildi. Konum için kullanıcı paylaşımı kabul ettiğini bildirdi. Bu bilgiler bütün cihaz kombinasyonları veya gelecek sürümler için eksiksiz kabul testi değildir.

## Açık işler ve sınırlar

1. Akademi paketindeki 161 görsel veya süreli test henüz açılmadı. Tüm paketin uzman pedagojik, dil ve çocuk pilotu incelemesi tamamlanmadı. Android Parent üzerinden paketten yeni şablon seçimi ve tüm kategorilerin gerçek uçtan uca ödül UAT'si ayrıca doğrulanmalı.
2. Web alan adı filtresi DNS temellidir. Şifreli DNS, doğrudan IP ve önbellek gibi yollar nedeniyle tüm interneti koruduğu garanti edilmez; zorunlu filtre koşulları ve merkezi güvenlik koruması atlanmamalıdır. Chrome'da site engellendiği kullanıcı tarafından bildirildi; bu tüm tarayıcılar ve ağ yolları için garanti değildir. YouTube uygulaması için ayrı ebeveyn kuralı vardır; web kuralından ayrıdır.
3. Üçüncü parti uygulamaları topluca zorla sonlandırma hazır değildir. Standart Android sınırı vardır. Samsung Knox `stopApp` uygun lisans ve uygulama yönetimi yetkisiyle olası bir yoldur; projede SDK/lisans etkinleştirilmemiş ve işlev gerçek cihazda doğrulanmamıştır. Korunacak sistem ve kurtarma bileşenleri için kapsam belirlenmelidir.
4. iOS derlemesi ve mağaza yayını doğrulanmamıştır. Güvenlik Merkezi'nin tüm farklı cihaz/ağ kombinasyonları ve bütün ürün UAT senaryoları bu raporla kabul edilmiş sayılmaz.

## Veri, kaynak ve sürümleme

Git dalı `fix/uat-defect-corrections` üzerindedir. Çalışma ağacındaki `discovery_cards.json`, `scripts/discovery_seed.json`, `scripts/generate_discovery_library.py` ve `desing/` daha önceki ayrı çalışmalardır; bu rapor hazırlanırken değiştirilmedi veya otomatik olarak yeni commit'e alınmadı. Aktif kart kaynağı `ak_discovery_cards.json` dosyasıdır.

Yerel aile görevleri, sertifikalar, belirteçler, cihaz kayıtları ve veritabanları repoya gönderilmemelidir. Git kaynağı, yerel aile verilerinin veya üretilmiş tüm kurulum paketlerinin yedeği değildir. Android debug APK'sının imzası ve kurulum sonrası kurtarma kanıtı sürüm başına ayrıca değerlendirilmelidir.

Teknik içerik güncelleme prosedürü için `AKADEMI_GELISTIRICI_REHBERI_TR.md` dosyasına bakın. Her durumun sonradan değişebileceğini ve yeni test sonuçlarıyla yeniden kayıt altına alınması gerektiğini unutmayın.
