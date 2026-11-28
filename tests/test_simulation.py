import contextlib
import io
import json
import os
import subprocess
import sys
import uuid
import time
import unittest
from pathlib import Path
from mock_device.device import MockDevice
from parent_console.__main__ import Console


@contextlib.contextmanager
def simulation_directory():
    # Keep test artifacts inside the project; do not delete files.
    folder = Path(__file__).resolve().parents[1] / "work" / "tests" / uuid.uuid4().hex
    folder.mkdir(parents=True)
    yield str(folder)


class DeviceTests(unittest.TestCase):
    def setUp(self):
        self.now = 0
        self.device = MockDevice(clock=lambda: self.now)

    def test_countdown_and_pause(self):
        self.now = 100
        self.assertEqual(self.device.snapshot()["remaining_seconds"], 3600)
        self.device.unlock()
        self.now += 25
        self.device.lock()
        self.now += 100
        self.assertEqual(self.device.snapshot()["remaining_seconds"], 3575)
        self.device.unlock()
        self.now += 5
        self.assertEqual(self.device.snapshot()["remaining_seconds"], 3570)

    def test_expiry_bonus_and_explicit_unlock(self):
        self.device.unlock()
        self.now = 4000
        self.device.tick()
        self.assertTrue(self.device.locked)
        self.assertEqual(self.device.remaining, 0)
        self.assertFalse(self.device.unlock())
        self.device.bonus()
        self.assertTrue(self.device.locked)
        self.assertEqual(self.device.remaining, 900)
        self.assertTrue(self.device.unlock())

    def test_expiry_recorded_once(self):
        self.device.unlock()
        self.now = 3600
        self.device.tick()
        count = len(self.device.events)
        self.now += 10
        self.device.tick()
        self.assertEqual(len(self.device.events), count)

    def test_internet_does_not_pause_countdown(self):
        self.device.unlock()
        self.device.set_internet(False)
        self.now = 15
        state = self.device.snapshot()
        self.assertFalse(state["internet"])
        self.assertEqual(state["remaining_seconds"], 3585)
        self.device.set_internet(True)
        self.assertTrue(self.device.internet)

    def test_invalid_durations(self):
        for value in (0, -1, float("nan"), float("inf"), True):
            with self.subTest(value=value):
                with self.assertRaises(ValueError):
                    MockDevice(value)
                with self.assertRaises(ValueError):
                    self.device.bonus(value)
        self.assertEqual(self.device.remaining, 3600)


class ConsoleTests(unittest.TestCase):
    def test_commands_validation_and_json_log(self):
        with simulation_directory() as folder:
            log = Path(folder) / "events.log"
            device = MockDevice(clock=lambda: 0)
            console = Console(device, log)
            with contextlib.redirect_stdout(io.StringIO()) as output:
                for command in ("status", "unlock", "bonus", "internet off", "lock", "bonus nan", "bonus -1", "bonus text", "internet invalid", "unknown", "events"):
                    console.onecmd(command)
                self.assertTrue(console.onecmd("exit"))
            self.assertEqual(device.remaining, 4500)
            self.assertTrue(device.locked)
            self.assertFalse(device.internet)
            rows = [json.loads(line) for line in log.read_text(encoding="utf-8").splitlines()]
            self.assertEqual(len(rows), len(device.events))
            self.assertIn("Geçersiz bonus", output.getvalue())
            self.assertIn("Bilinmeyen komut", output.getvalue())

    def test_log_failure_keeps_events_in_memory(self):
        with simulation_directory() as folder:
            console = Console(MockDevice(), Path(folder))
            with contextlib.redirect_stdout(io.StringIO()) as output:
                console.onecmd("unlock")
            self.assertEqual(console.saved, 0)
            self.assertGreaterEqual(len(console.device.events), 2)
            self.assertIn("bellekte", output.getvalue())

    def test_real_process_expires_while_waiting_for_input(self):
        with simulation_directory() as folder:
            log = Path(folder) / "events.log"
            process = subprocess.Popen([sys.executable, "-m", "parent_console", "--minutes", "0.001", "--log", str(log)], stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True, encoding="utf-8", env={**os.environ, "PYTHONIOENCODING": "cp1252"})
            try:
                process.stdin.write("unlock\n")
                process.stdin.flush()
                deadline = time.monotonic() + 5
                expired = False
                while time.monotonic() < deadline:
                    if log.exists() and "otomatik kilitlendi" in log.read_text(encoding="utf-8"):
                        expired = True
                        break
                    time.sleep(0.05)
                output, error = process.communicate("status\nexit\n", timeout=5)
                self.assertTrue(expired, output + error)
                self.assertEqual(process.returncode, 0, error)
                self.assertIn("Kalan: 00:00 | Cihaz: kilitli", output)
            finally:
                if process.poll() is None:
                    process.kill()
                    process.communicate()

    def test_invalid_startup_argument(self):
        result = subprocess.run([sys.executable, "-m", "parent_console", "--minutes", "nan"], capture_output=True)
        self.assertEqual(result.returncode, 2)


if __name__ == "__main__":
    unittest.main()
