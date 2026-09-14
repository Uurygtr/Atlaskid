import argparse
import cmd
import json
import sys
import threading
from dataclasses import asdict
from pathlib import Path
from mock_device.device import MockDevice


class Console(cmd.Cmd):
    intro = "Atlaskid PC Simülasyonu — komutlar için help yazın."
    prompt = "Atlaskid> "

    def __init__(self, device, log_path):
        super().__init__()
        self.device = device
        self.log_path = log_path
        self.guard = threading.RLock()
        self.saved = 0
        self.log_failed = False

    def flush_events(self):
        pending = self.device.events[self.saved:]
        if not pending:
            return
        try:
            self.log_path.parent.mkdir(parents=True, exist_ok=True)
            with self.log_path.open("a", encoding="utf-8") as stream:
                for event in pending:
                    stream.write(json.dumps(asdict(event), ensure_ascii=False) + "\n")
            self.saved = len(self.device.events)
            self.log_failed = False
        except OSError as error:
            if not self.log_failed:
                print(f"Olay dosyasına yazılamadı; kayıtlar bellekte tutuluyor: {error}")
            self.log_failed = True

    def onecmd(self, line):
        with self.guard:
            self.device.tick()
            try:
                return super().onecmd(line)
            finally:
                self.flush_events()

    def emptyline(self):
        pass

    def default(self, line):
        print("Bilinmeyen komut. Komutlar için help yazın.")

    def do_status(self, arg):
        """status: Kalan süreyi, kilidi ve internet durumunu gösterir."""
        state = self.device.snapshot()
        minutes, seconds = divmod(state["remaining_seconds"], 60)
        print(f"Kalan: {minutes:02d}:{seconds:02d} | Cihaz: {'kilitli' if state['locked'] else 'açık'} | İnternet: {'açık' if state['internet'] else 'kapalı'}")

    def do_lock(self, arg):
        """lock: Cihazı kilitler ve süre tüketimini durdurur."""
        self.device.lock()
        self.do_status("")

    def do_unlock(self, arg):
        """unlock: Süre varsa cihazı açar ve sayacı başlatır."""
        if not self.device.unlock():
            print("Süre yok. Önce bonus ekleyin.")
        self.do_status("")

    def do_bonus(self, arg):
        """bonus [dakika]: Bonus ekler; varsayılan 15 dakika. Kilidi açmaz."""
        try:
            minutes = float(arg) if arg.strip() else 15
            self.device.bonus(minutes * 60)
        except (ValueError, OverflowError):
            print("Geçersiz bonus. Örnek: bonus 15 (pozitif, sonlu sayı).")
            return
        self.do_status("")

    def do_internet(self, arg):
        """internet on|off: Yalnızca sahte cihazın internet durumunu değiştirir."""
        value = arg.strip().lower()
        if value not in ("on", "off"):
            print("Kullanım: internet on veya internet off")
            return
        self.device.set_internet(value == "on")
        self.do_status("")

    def do_events(self, arg):
        """events: Bu oturumdaki olayları UTC zamanıyla gösterir."""
        for event in self.device.events:
            print(f"{event.timestamp} | {event.message}")

    def do_exit(self, arg):
        """exit: Simülasyondan çıkar."""
        print("Simülasyon kapatıldı.")
        return True

    do_EOF = do_exit


def main():
    # Windows redirected output may default to a non-Turkish code page.
    for stream in (sys.stdout, sys.stderr):
        if hasattr(stream, "reconfigure"):
            stream.reconfigure(encoding="utf-8")
    parser = argparse.ArgumentParser(description="Atlaskid PC cihaz simülasyonu")
    parser.add_argument("--minutes", type=float, default=60, help="Başlangıç süresi (varsayılan 60)")
    parser.add_argument("--log", type=Path, default=Path(__file__).resolve().parents[1] / "logs" / "events.log")
    args = parser.parse_args()
    try:
        device = MockDevice(args.minutes * 60)
    except ValueError as error:
        parser.error(str(error))
    console = Console(device, args.log)
    stop = threading.Event()

    def timer():
        while not stop.wait(0.1):
            with console.guard:
                device.tick()
                console.flush_events()

    worker = threading.Thread(target=timer, daemon=True)
    worker.start()
    try:
        console.cmdloop()
    except KeyboardInterrupt:
        print("\nSimülasyon kapatıldı.")
    finally:
        stop.set()
        worker.join()
        with console.guard:
            device.tick()
            console.flush_events()


if __name__ == "__main__":
    main()
