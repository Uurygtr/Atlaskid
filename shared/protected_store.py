"""Windows user-scoped authenticated storage. Not an administrator boundary."""
import ctypes
from ctypes import wintypes
import hashlib
import json
import os

class Blob(ctypes.Structure):
    _fields_ = [("size", wintypes.DWORD), ("data", ctypes.POINTER(ctypes.c_byte))]


def transform(payload, decrypt=False):
    buffer = ctypes.create_string_buffer(payload)
    source = Blob(len(payload), ctypes.cast(buffer, ctypes.POINTER(ctypes.c_byte)))
    output = Blob()
    api = ctypes.WinDLL("crypt32", use_last_error=True)
    free = ctypes.WinDLL("kernel32").LocalFree
    free.argtypes = [ctypes.c_void_p]
    free.restype = ctypes.c_void_p
    if decrypt:
        ok = api.CryptUnprotectData(ctypes.byref(source), None, None, None, None, 1, ctypes.byref(output))
    else:
        ok = api.CryptProtectData(ctypes.byref(source), None, None, None, None, 1, ctypes.byref(output))
    if not ok:
        raise ValueError("Süre kaydı doğrulanamadı. Yeni hak verilmedi.")
    try:
        return ctypes.string_at(output.data, output.size)
    finally:
        free(output.data)


class ProtectedStore:
    def __init__(self, path):
        self.path = path
        self.guard = path.with_suffix(".guard")
        self.expected = None
        self.legacy = False

    def read(self):
        if not self.path.exists():
            if self.guard.exists():
                raise ValueError("Süre kaydı silinmiş; otomatik yeni hak verilmedi.")
            return None
        raw = self.path.read_bytes()
        if not raw.startswith(b"ATLAS2:"):
            if self.guard.exists():
                raise ValueError("Korunan süre kaydı değiştirilmiş.")
            data=json.loads(raw)
            if data.get("version") != 1:
                raise ValueError("Bilinmeyen eski kayıt biçimi.")
            self.legacy=True
            return data
        digest = hashlib.sha256(raw).hexdigest()
        if not self.guard.exists() or transform(self.guard.read_bytes(), True).decode() != digest:
            raise ValueError("Süre kaydı ile güvenlik kaydı uyuşmuyor. Yeni hak verilmedi.")
        self.expected = digest
        return json.loads(transform(raw[7:], True))

    def write(self, data):
        if self.expected is not None:
            if not self.path.exists() or hashlib.sha256(self.path.read_bytes()).hexdigest() != self.expected:
                raise ValueError("Çalışırken süre dosyasına müdahale algılandı.")
            if not self.guard.exists() or transform(self.guard.read_bytes(), True).decode() != self.expected:
                raise ValueError("Güvenlik dosyasına müdahale algılandı.")
        raw = b"ATLAS2:" + transform(json.dumps(data).encode())
        digest = hashlib.sha256(raw).hexdigest()
        for path, value in ((self.path, raw), (self.guard, transform(digest.encode()))):
            temp = path.with_suffix(path.suffix+".tmp")
            with temp.open("wb") as stream:
                stream.write(value)
                stream.flush()
                os.fsync(stream.fileno())
            os.replace(temp, path)
        self.expected = digest
