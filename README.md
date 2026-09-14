# Atlaskid

Ebeveyn kontrolü ve öğrenme ödül sistemi — ilk çalışan PC simülasyonu.

## Çalıştırma

Python 3.10 veya üzeri gerekir. Ek paket gerekmez.

Windows'ta `Baslat.cmd` dosyasına çift tıklayın. Alternatif olarak proje klasöründe:

```powershell
python -m parent_console
```

Cihaz 60 dakika süreyle, kilitli ve simüle internet açık olarak başlar. `unlock` sayacı başlatır. Sayaç gerçek geçen zamana göre, komut beklenirken de çalışır. `status` güncel durumu gösterir; ekran sürekli yenilenmez.

| Komut | İşlev |
| --- | --- |
| status | Kalan süre, kilit ve internet durumu |
| unlock | Süre varsa cihazı aç ve sayacı başlat |
| lock | Kilitle ve süre tüketimini durdur |
| bonus | 15 dakika ekle |
| bonus 5 | 5 dakika ekle |
| internet on | Simüle interneti aç |
| internet off | Simüle interneti kapat |
| events | Oturum olaylarını göster |
| help | Komut yardımı |
| exit | Çıkış (Ctrl+C de kullanılabilir) |

Süre sıfırda otomatik kilitlenir. Bonus eklemek kilidi açmaz; ardından `unlock` gerekir. İnternetin kapanması süre tüketimini durdurmaz.

Hızlı deneme için `python -m parent_console --minutes 0.1` ile başlayıp `unlock` yazın. Altı saniye sonra `status` ile otomatik kilidi kontrol edin.

Olaylar UTC zamanlarıyla `logs/events.log` dosyasına JSON satırları olarak eklenir. Farklı konum için `--log yol` kullanılabilir. Yazma hatası olursa uyarı verilir ve olaylar bellekte korunur. Loglar Git tarafından yok sayılır. Her açılış yeni bir simülasyon başlatır; kalan süre ve cihaz durumu oturumlar arasında kaydedilmez.

## Test

```powershell
python -m unittest discover -s tests -v
```

## Yapı

- `parent_console/`: terminal arayüzü ve arka plan sayacı
- `mock_device/`: sahte cihaz davranışları
- `shared/`: ortak olay modeli
- `tests/`: davranış ve gerçek konsol süreci testleri
- `docs/`: kapsam ve kabul senaryosu
- `android_app/`: ilerisi için ayrılmış boş iskelet

Bu sürüm bilgisayarın gerçek internetini veya kilidini değiştirmez. Android Studio, ADB ve tablet entegrasyonu içermez.
