"""Single-writer persistent budget for the local PC prototype."""
import json
import math
import os
import time
from pathlib import Path
from mock_device.device import MockDevice
from shared.protected_store import ProtectedStore


class PersistentDevice(MockDevice):
    PERIOD = 86400

    def __init__(self, path, seconds=3600, clock=time.monotonic, wall=time.time):
        self.path = Path(path)
        self.path.parent.mkdir(parents=True, exist_ok=True)
        self._handle = self.path.with_suffix(".lock").open("a+b")
        # Protect against two panels overwriting each other's budget.
        import msvcrt
        if self.path.with_suffix(".lock").stat().st_size == 0:
            self._handle.write(b"0")
            self._handle.flush()
        self._handle.seek(0)
        try:
            msvcrt.locking(self._handle.fileno(), msvcrt.LK_NBLCK, 1)
        except OSError:
            self._handle.close()
            raise ValueError("Başka bir kalıcı Atlaskid oturumu açık. Önce onu kapatın.") from None
        self.store = ProtectedStore(self.path)
        self._wall = wall
        self._ready = False
        try:
            super().__init__(seconds, clock)
            now = wall()
            self.allowance = float(seconds)
            self.period_start = now
            self.last_seen = now
            self.rewards = []
            self.usage = {}
            data = self.store.read()
            if data is not None:
                if self.store.legacy:
                    data["version"] = 2
                    data["saved_mono"] = clock()
                for key in ("remaining", "allowance", "period_start", "last_seen"):
                    if isinstance(data[key], bool) or not isinstance(data[key], (float, int)) or not math.isfinite(data[key]) or data[key] < 0:
                        raise ValueError("Geçersiz süre kaydı; hak otomatik sıfırlanmadı.")
                if data["version"] != 2 or data["allowance"] <= 0 or data["period_start"] > data["last_seen"]:
                    raise ValueError("Geçersiz süre kaydı.")
                for key in ("locked", "powered", "internet"):
                    if not isinstance(data[key], bool):
                        raise ValueError("Geçersiz kilit kaydı.")
                if not isinstance(data["rewards"], list) or not all(isinstance(item, str) for item in data["rewards"]):
                    raise ValueError("Geçersiz ödül kaydı.")
                self.remaining = data["remaining"]
                self.allowance = data["allowance"]
                self.period_start = data["period_start"]
                self.last_seen = data["last_seen"]
                self.rewards = data["rewards"]
                self.usage = data.get("usage", {})
                if not isinstance(self.usage, dict) or not all(isinstance(v,(int,float)) and math.isfinite(v) and v>=0 for v in self.usage.values()):
                    raise ValueError("Geçersiz kullanım kaydı.")
                self.locked = data["locked"]
                self.powered = data["powered"]
                self.internet = data["internet"]
                saved_mono = data["saved_mono"]
                if not isinstance(saved_mono, (int,float)) or not math.isfinite(saved_mono) or saved_mono < 0:
                    raise ValueError("Geçersiz güvenilir sayaç kaydı.")
                delta = max(0, clock()-saved_mono)
                # Ignore calendar changes. Across a reboot elapsed time is uncertain;
                # use no closed-app credit rather than granting a fresh allowance.
                if abs((now-self.last_seen)-delta) > 120:
                    delta = 0
                    self._record("Saat/yeniden başlatma farkı: kapalı süre dönem yenilemede kullanılmadı.")
                now = self.last_seen + delta
                # A crash while unlocked must not give back unaccounted time.
                if not self.locked:
                    self.remaining = max(0, self.remaining - max(0, now-self.last_seen))
                    if not self.remaining:
                        self.locked = True
                self._record("Kayıtlı süre ve kilit durumu yüklendi.")
            if self.store.legacy:
                backup=self.path.with_suffix(".legacy-backup")
                if not backup.exists():
                    with backup.open("xb") as stream:
                        stream.write(self.path.read_bytes())
                self._record("Eski süre kaydı korumalı biçime taşındı; eski kayıt başlangıç kabul edildi.")
            self._anchor_wall = max(now, self.last_seen)
            self._anchor_mono = clock()
            self._ready = True
            self.tick()
        except Exception:
            self.release()
            raise

    def tick(self):
        before = self.remaining
        super().tick()
        if not self._ready:
            return
        now = max(self.last_seen, self._anchor_wall + self._clock()-self._anchor_mono)
        consumed=max(0,before-self.remaining)
        if consumed:
            from datetime import datetime, timezone
            key=datetime.fromtimestamp(now,timezone.utc).strftime("%Y-%m-%dT%H")
            self.usage[key]=self.usage.get(key,0)+consumed
        if now >= self.period_start+self.PERIOD:
            periods = int((now-self.period_start)//self.PERIOD)
            self.period_start += periods*self.PERIOD
            self.remaining = self.allowance
            self.locked = True
            self._record("Yeni 24 saatlik hak tanımlandı; eski hak birikmez.")
        self.last_seen = now
        self.save()

    def save(self):
        data = {"version": 2, "saved_mono": self._clock(), "remaining": self.remaining, "allowance": self.allowance,
                "period_start": self.period_start, "last_seen": self.last_seen,
                "locked": self.locked, "powered": self.powered, "internet": self.internet,
                "rewards": self.rewards, "usage": self.usage}
        try:
            self.store.write(data)
        except (OSError, ValueError):
            self.remaining = 0
            self.locked = True
            raise

    def lock(self):
        super().lock()
        self.save()

    def unlock(self):
        result = super().unlock()
        self.save()
        return result

    def bonus(self, seconds=900):
        super().bonus(seconds)
        self.save()

    def deduct(self, seconds):
        self._validate(seconds)
        self.tick()
        self.remaining = max(0, self.remaining-seconds)
        if not self.remaining:
            self.locked = True
        self._record(f"Ebeveyn {seconds/60:g} dakika çıkardı.")
        self.save()

    def reward(self, completion_id, seconds, approved=False):
        self._validate(seconds)
        if not approved or not isinstance(completion_id, str) or not completion_id:
            return False
        self.tick()
        if completion_id in self.rewards:
            return False
        if not math.isfinite(self.remaining+seconds):
            raise ValueError("Toplam süre çok büyük.")
        self.remaining += seconds
        self.rewards.append(completion_id)
        self._record(f"Doğrulanmış görev ödülü: {seconds/60:g} dakika.")
        self.save()
        return True

    def set_internet(self, enabled):
        super().set_internet(enabled)
        self.save()

    def shutdown(self):
        super().shutdown()
        self.save()

    def power_on(self):
        super().power_on()
        self.save()

    def release(self):
        if not self._handle.closed:
            self._handle.close()
