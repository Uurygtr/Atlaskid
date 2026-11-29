import tkinter as tk
import unittest
import time
from pathlib import Path
from tempfile import TemporaryDirectory
from unittest.mock import Mock, patch
from parent_console.gui import Panel
from parent_console.lan_bridge import Bridge

class PanelTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        from tests.tk_support import root
        cls.root=root()
    @classmethod
    def tearDownClass(cls):pass  # Shared interpreter is closed by the session fixture.

    def setUp(self):
        self.temp=TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.bridge=Bridge(Path(self.temp.name))
        self.pair=self.bridge.pair(self.bridge.code)
        self.key=self.pair['device_id']
        self.window=tk.Toplevel(self.root); self.window.withdraw()
        self.server=Mock(spec=['shutdown','server_close'])
        with patch('parent_console.gui.start_lan_server',side_effect=AssertionError('Real network forbidden')), patch('parent_console.gui.Bridge',side_effect=AssertionError('Real data forbidden')):
            self.panel=Panel(self.window,bridge=self.bridge,server_factory=lambda _:self.server)
        self.addCleanup(self.panel.close)
        self.report()

    def report(self, **changes):
        body=dict(remaining_ms=2303000,approved=False,protocol=3,boot_id='test-boot',vpn_ready=True,internet_state='open',capabilities={'managed_enabled':False},approval_request={'deviceId':self.key,'profileId':'test-child','bootId':'test-boot','requestId':'request1','nonce':'nonce1','timestamp':int(time.time()*1000),'sessionType':'CHILD_SESSION'})
        body.update(changes)
        if 'ack' in changes:body['command_result']={'id':changes['ack'],'status':'SUCCESS','message':'Test only'}
        self.bridge.sync(self.pair['token'],body)
        self.panel.refresh()

    def test_unlock_waits_for_tablet_ack(self):
        self.panel.unlock_button.invoke()
        command=self.bridge.devices[self.key]['command']
        self.assertEqual(command['action'],'approve')
        self.assertFalse(self.bridge.devices[self.key]['approved'])
        self.assertTrue(self.panel.unlock_button.instate(['disabled']))
        self.report(ack=command['id'],approved=True)
        self.assertEqual(self.panel.display_device,'Süre açık')

    def test_bonus_does_not_change_reported_time(self):
        self.panel.bonus_button.invoke()
        self.assertEqual(self.bridge.devices[self.key]['command']['minutes'],15)
        self.assertEqual(self.panel.remaining.get(),'38:23')
        self.assertFalse(self.bridge.devices[self.key]['approved'])

    def test_offline_disables_commands(self):
        self.bridge.devices[self.key]['last_seen']=0
        self.panel.refresh()
        for button in (self.panel.unlock_button,self.panel.bonus_button,self.panel.internet_button):
            self.assertTrue(button.instate(['disabled']))
        self.panel.bonus_button.invoke()
        self.assertIsNone(self.bridge.devices[self.key]['command'])

    def test_pending_request_and_offline_status_are_not_hidden_by_old_result(self):
        self.bridge.devices[self.key]['last_result']={'id':'old','status':'SUCCESS','message':'Earlier command'}
        self.panel.refresh()
        self.assertIn('açma talebi var',self.panel.notice.get())
        self.bridge.devices[self.key]['last_seen']=0
        self.panel.refresh()
        self.assertIn('Tablet bekleniyor',self.panel.notice.get())

    def test_vpn_uses_reported_state(self):
        self.panel.internet_button.invoke()
        command=self.bridge.devices[self.key]['command']
        self.assertEqual(command['action'],'cut_internet')
        self.assertNotIn('engelli',self.panel.display_network)
        self.report(ack=command['id'],internet_state='blocked')
        self.assertIn('engelli',self.panel.display_network)
        self.panel.internet_button.invoke()
        self.assertEqual(self.bridge.devices[self.key]['command']['action'],'restore_internet')
