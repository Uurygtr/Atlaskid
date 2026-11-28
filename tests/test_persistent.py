import unittest
from pathlib import Path
from uuid import uuid4
from mock_device.persistent import PersistentDevice


class PersistentTests(unittest.TestCase):
    def setUp(self):
        self.path=Path(__file__).resolve().parents[1]/"work"/"tests"/uuid4().hex/"device.json"
        self.now=100000
        self.mono=0
        self.devices=[]

    def open(self):
        device=PersistentDevice(self.path,clock=lambda:self.mono,wall=lambda:self.now)
        self.devices.append(device)
        return device

    def tearDown(self):
        for device in self.devices:
            device.release()

    def test_restart_no_free_time_and_lock_persists(self):
        device=self.open()
        device.unlock()
        self.mono+=60
        self.now+=60
        device.lock()
        device.release()
        loaded=self.open()
        self.assertEqual(loaded.remaining,3540)
        self.assertTrue(loaded.locked)

    def test_24_hours_not_midnight_and_no_accumulation(self):
        device=self.open()
        device.deduct(3600)
        self.now+=86399
        self.mono+=86399
        device.tick()
        self.assertEqual(device.remaining,0)
        self.now+=1
        self.mono+=1
        device.tick()
        self.assertEqual(device.remaining,3600)
        self.assertTrue(device.locked)
        self.now+=86400*3
        self.mono+=86400*3
        device.tick()
        self.assertEqual(device.remaining,3600)

    def test_parent_adjustment_and_reward_once_after_restart(self):
        device=self.open()
        device.deduct(9999)
        self.assertEqual(device.remaining,0)
        self.assertFalse(device.unlock())
        self.assertFalse(device.reward("task:day",900))
        self.assertTrue(device.reward("task:day",900,approved=True))
        device.release()
        loaded=self.open()
        self.assertFalse(loaded.reward("task:day",900,approved=True))
        self.assertEqual(loaded.remaining,900)
        loaded.bonus(60)
        loaded.deduct(120)
        self.assertEqual(loaded.remaining,840)

    def test_crash_unlocked_consumes_elapsed_time(self):
        device=self.open()
        device.unlock()
        device.release()
        self.now+=4000
        self.mono+=4000
        loaded=self.open()
        self.assertEqual(loaded.remaining,0)
        self.assertTrue(loaded.locked)

    def test_corrupt_file_and_second_writer_do_not_reset(self):
        device=self.open()
        with self.assertRaises(ValueError):
            self.open()
        device.release()
        self.path.write_text("broken",encoding="utf-8")
        with self.assertRaises(ValueError):
            self.open()
        self.assertEqual(self.path.read_text(),"broken")

    def test_clock_rollback_does_not_grant(self):
        device=self.open()
        device.deduct(3600)
        self.now-=86400
        device.tick()
        self.assertEqual(device.remaining,0)

    def test_forward_clock_does_not_renew(self):
        device=self.open()
        device.deduct(3600)
        self.now+=86400*400
        device.tick()
        self.assertEqual(device.remaining,0)
        device.release()
        loaded=self.open()
        self.assertEqual(loaded.remaining,0)

    def test_modified_protected_bytes_fail_closed(self):
        device=self.open()
        raw=self.path.read_bytes()
        self.path.write_bytes(raw[:-1]+bytes([raw[-1]^1]))
        with self.assertRaises(ValueError):
            device.tick()
        self.assertTrue(device.locked)
        self.assertEqual(device.remaining,0)

    def test_old_snapshot_is_rejected(self):
        device=self.open()
        old=self.path.read_bytes()
        device.deduct(100)
        device.release()
        self.path.write_bytes(old)
        with self.assertRaises(ValueError):
            self.open()

    def test_legacy_migration_preserves_budget(self):
        import json
        self.path.parent.mkdir(parents=True)
        self.path.write_text(json.dumps({"version":1,"remaining":123,"allowance":3600,"period_start":self.now,"last_seen":self.now,"locked":True,"powered":True,"internet":True,"rewards":["done"]}))
        device=self.open()
        self.assertEqual(device.remaining,123)
        self.assertEqual(device.rewards,["done"])
        self.assertTrue(self.path.read_bytes().startswith(b"ATLAS2:"))
        self.assertTrue(self.path.with_suffix(".legacy-backup").exists())

    def test_missing_primary_with_guard_rejects_new_grant(self):
        from shared.protected_store import transform
        self.path.parent.mkdir(parents=True)
        self.path.with_suffix(".guard").write_bytes(transform(b"existing-record"))
        with self.assertRaises(ValueError):
            self.open()
