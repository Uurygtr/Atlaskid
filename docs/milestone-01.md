# M01 — PC simülasyonu

## Kabul senaryosu

1. `python -m parent_console` çalıştırın; `status` 60:00 ve kilitli durumunu göstermeli.
2. `unlock` yazın, birkaç saniye bekleyin; `status` sürenin azaldığını göstermeli.
3. `lock` yazın; beklerken süre sabit kalmalı.
4. `bonus` yazın; süre 15 dakika artmalı, kilit korunmalı.
5. `internet off` ve `internet on` ile sahte cihazın durumunu değiştirin.
6. `events` ile olayları inceleyin; `exit` ile çıkın.
7. `--minutes 0.1` ile yeni oturum açın, `unlock` yazın ve altı saniye bekleyin; otomatik kilitlenmeli.

## Tasarım sınırları

Tek cihaz ve tek ebeveyn konsolu aynı Python sürecindedir. Süre hesabı monotonik saat kullanır. Arka plan sayacı ve konsol komutları ortak kilitle sıralanır. Olay zamanları UTC'dir. Kalıcı cihaz durumu, kullanıcı hesabı, ağ sunucusu ve Android bağlantısı bu sürümde yoktur. Program kapalıyken süre tüketilmez; yeniden açılış yeni oturumdur. Log dosyası geçmiş olayları saklar; konsoldaki events yalnızca mevcut oturumu gösterir.

## Doğrulama

Python 3.13.15 üzerinde dokuz otomatik test geçti: sayaç ve duraklatma, süre bitişi ve bonus, tek seferlik otomatik kilit olayı, internet durumu, geçersiz süreler, konsol komutları ve JSON kaydı, log yazma hatası, komut beklerken gerçek süreçte otomatik kilit ve geçersiz başlangıç parametresi. Test çıktıları dosya silmeden `work/tests/` altında tutulur ve Git dışında bırakılır.
