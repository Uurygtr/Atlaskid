# Yerel koruma ve Ebeveyn Analiz

## Uygulanan süre kaydı koruması

Süre, kilit, ödül kimlikleri ve ölçülen PC süreleri Windows kullanıcı hesabına bağlı DPAPI şifreleme/bütünlük denetimiyle saklanır. device.json artık düz JSON değildir. Yanındaki device.guard kaydı beklenen dosya özetini korur. Dosya değişikliği, tek dosyalı eski kopyaya dönüş, eksik ana dosya veya çalışma sırasında müdahale hata verir; otomatik 60 dakika oluşturulmaz. Yazma/kayıt hatasında GUI oturumu kilitlenir ve kapanır. Bu işlem gerçek tablet kilidi değildir.

Kaynak: https://learn.microsoft.com/en-us/windows/win32/api/dpapi/nf-dpapi-cryptprotectdata

Eski sürümün düz JSON kaydı bir kez başlangıç kabul edilerek dönüştürülür; eski hak/ödül bilgisi korunur ve .legacy-backup kopyası bırakılır. Eski kaydın daha önce değiştirilmediği kanıtlanamaz. Özel yerel data klasörü Git dışında tutulur.

## Saat davranışı

Çalışırken hak yenileme takvim saati yerine monotonik sayaçla hesaplanır. Takvim saatini ileri/geri almak hak vermez. Aynı açılışta uygulamanın kapalı olduğu süre tutarlı sayaç farkıyla hesaba katılabilir. Yeniden başlatma/saat tutarsızlığında kapalı zaman için kredi verilmez; kalan hak korunur. Bu yüzden gerçek 24 saatlik yenileme belirsiz çevrimdışı aralıklarda gecikebilir. İleri saat değişikliğiyle bonus yaratılmaz.

## Kalan güvenlik sınırı

Bu koruma yerel dosyaları basitçe düzenlemeye karşıdır. Aynı Windows hesabında kod çalıştırabilen biri DPAPI kullanabilir; kodu değiştirmek, bütün data klasörünü silmek veya ana/guard dosyalarını birlikte eski kopyaya döndürmek kesin engellenmez. Family görev/şifre-özeti dosyası bu sürümde ayrı yerel dosyadır; tüm dosyaların değişmezliği sağlanmış değildir. Üretimde ayrı servis yetkisi veya sunucuda imzalı işlem defteri, güvenilir zaman ve Android yönetim politikaları gerekir. Terminal/--minutes demo modları üretim koruması olarak sunulmaz.

## Ebeveyn Analiz

Günlük = 24 saat dilimi, haftalık = Pazartesi–Pazar, aylık = takvim ayı, yıllık = takvim yılı. Önceki/sonraki ve Bugün düğmeleri vardır. Tüm analiz zamanları UTC olarak işaretlidir.

DEMO kaynağı iki yıllık deterministik kurgusal oyun, YouTube ve internet kayıtları gösterir. YouTube internet kategorisine tekrar eklenmez. PC simülasyonu kaynağı yalnızca panel açıkken ölçülen kullanım süresini gösterir; gerçek uygulama/tarayıcı verisi değildir. Kaynaklar karıştırılmaz. Yeni kayıtta gerçek geçmiş yoksa boş ekran gösterilir; demo verisi gerçek diye doldurulmaz.

Grafikler seçili dönemin bütün verisini kullanır; tabloda son 100 kayıt vardır. Çubuk üzerinde kategori süreleri görünür. Günlük ortalama, geçmiş dönemde tüm günlere; içinde bulunulan dönemde bugüne kadar geçen günlere bölünür. Yenile düğmesi yeni kayıtları alır. Kategori sınıflandırması olmayan PC kullanımında yalnızca toplam PC süresi gösterilir. Kalıcı kayıtlarda otomatik saklama/silme henüz uygulanmadı; yayın öncesi veri politikasıyla eşleştirilmeli.
