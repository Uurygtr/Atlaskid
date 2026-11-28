import unittest
from datetime import datetime
from pathlib import Path
from uuid import uuid4
from unittest.mock import Mock, patch
from parent_console.family import FamilyStore, FamilyUI
from parent_console.gui import Panel
from mock_device.device import MockDevice


class FamilyTests(unittest.TestCase):
    def setUp(self):
        self.path = Path(__file__).resolve().parents[1] / "work" / "tests" / uuid4().hex / "family.json"
        self.store = FamilyStore(self.path)

    def test_password_persistence_and_rejection(self):
        with self.assertRaises(ValueError):
            self.store.set_password("short")
        self.store.set_password("test-parent-42")
        loaded = FamilyStore(self.path)
        self.assertTrue(loaded.verify("test-parent-42"))
        self.assertFalse(loaded.verify("wrong"))
        self.assertNotIn("test-parent-42", self.path.read_text())

    def test_daily_reminders_completion_and_toggle(self):
        self.store.data["tasks"] = []
        self.store.add("Homework", "18:00")
        self.assertEqual(self.store.due(datetime(2026, 9, 14, 17)), [])
        self.assertEqual(len(self.store.due(datetime(2026, 9, 14, 18))), 1)
        task = self.store.data["tasks"][0]
        task["notified"] = "2026-09-14"
        self.assertEqual(self.store.due(datetime(2026, 9, 14, 19)), [])
        self.assertEqual(len(self.store.due(datetime(2026, 9, 15, 18))), 1)
        task["done"] = "2026-09-15"
        self.assertEqual(self.store.due(datetime(2026, 9, 15, 19)), [])
        self.store.data["reminders"] = False
        self.assertEqual(self.store.due(datetime(2026, 9, 16, 19)), [])
        with self.assertRaises(ValueError):
            self.store.add("", "17:00")
        with self.assertRaises(ValueError):
            self.store.add("Test", "27:00")

    def test_close_and_shutdown_require_authorization(self):
        panel = Mock()
        panel.family.authorize.return_value = False
        Panel.request_close(panel)
        panel.hide_to_tray.assert_called_once()
        panel.hide_to_tray.reset_mock()
        Panel.parent_action(panel, "power")
        panel.device.shutdown.assert_called_once()
        panel.family.authorize.assert_not_called()
        panel.family.authorize.return_value = True
        Panel.request_close(panel)
        panel.hide_to_tray.assert_called_once()

    def test_wrong_password_and_cancel(self):
        panel = Mock()
        ui = FamilyUI(panel, self.path)
        ui.store.set_password("test-parent-42")
        with patch("parent_console.family.simpledialog.askstring", return_value="wrong"), patch("parent_console.family.messagebox.showerror"):
            self.assertFalse(ui.authorize())
        with patch("parent_console.family.simpledialog.askstring", return_value=None):
            self.assertFalse(ui.authorize())
        with patch("parent_console.family.simpledialog.askstring", return_value="test-parent-42"):
            self.assertTrue(ui.authorize())

    def test_simulated_shutdown(self):
        now = [0]
        device = MockDevice(clock=lambda: now[0])
        device.unlock()
        now[0] = 10
        device.shutdown()
        self.assertEqual(device.running_apps, [])
        self.assertFalse(device.powered)
        self.assertFalse(device.unlock())
        remaining = device.remaining
        now[0] = 100
        device.tick()
        self.assertEqual(device.remaining, remaining)
        device.power_on()
        self.assertTrue(device.locked)
        self.assertTrue(device.unlock())
