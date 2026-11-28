import math
import time
from shared.events import Event


class MockDevice:
    """In-memory simulation. Clock injection makes elapsed-time tests deterministic."""

    def __init__(self, seconds=3600, clock=time.monotonic):
        self._validate(seconds)
        self.remaining = float(seconds)
        self.locked = True
        self.powered = True
        self.running_apps = ["Örnek oyun", "Örnek video uygulaması"]
        self.internet = True
        self.events = []
        self._clock = clock
        self._last = clock()
        self._record("Simülasyon başladı; cihaz kilitli.")

    @staticmethod
    def _validate(value):
        if isinstance(value, bool) or not isinstance(value, (int, float)) or not math.isfinite(value) or value <= 0:
            raise ValueError("Süre sıfırdan büyük, sonlu bir sayı olmalı.")

    def _record(self, message):
        self.events.append(Event.create(message))

    def tick(self):
        now = self._clock()
        elapsed = max(0, now - self._last)
        self._last = now
        if not self.locked:
            self.remaining = max(0, self.remaining - elapsed)
            if self.remaining == 0:
                self.locked = True
                self._record("Süre doldu; cihaz otomatik kilitlendi.")

    def lock(self):
        self.tick()
        if not self.locked:
            self.locked = True
            self._record("Ebeveyn cihazı kilitledi.")

    def unlock(self):
        self.tick()
        if not self.powered:
            self._record("Açma reddedildi: simüle tablet kapalı.")
            return False
        if self.remaining <= 0:
            self._record("Açma reddedildi: süre yok.")
            return False
        if self.locked:
            self.locked = False
            self._record("Ebeveyn cihazı açtı.")
        return True

    def bonus(self, seconds=900):
        self._validate(seconds)
        self.tick()
        if not math.isfinite(self.remaining + seconds):
            raise ValueError("Toplam süre çok büyük.")
        self.remaining += seconds
        self._record(f"{seconds / 60:g} dakika bonus eklendi.")

    def set_internet(self, enabled):
        self.tick()
        if self.internet != enabled:
            self.internet = enabled
            self._record("İnternet simülasyonu: " + ("açık" if enabled else "kapalı"))

    def stop_apps(self):
        self.lock()
        self.running_apps.clear()
        self._record("Simülasyon: tüm uygulamalar sonlandırıldı; cihaz kilitlendi.")

    def shutdown(self):
        self.stop_apps()
        self.powered = False
        self._record("Simülasyon: tablet kapatıldı.")

    def power_on(self):
        self.powered = True
        self._record("Simülasyon: tablet başlatıldı; cihaz kilitli.")

    def snapshot(self):
        self.tick()
        return {"remaining_seconds": math.ceil(self.remaining), "locked": self.locked, "internet": self.internet}
