import tempfile
import unittest
from pathlib import Path
from parent_console.lan_bridge import Bridge

class TabletDataTests(unittest.TestCase):
    def setUp(self):
        self.folder=tempfile.TemporaryDirectory()
        self.bridge=Bridge(Path(self.folder.name))
        pair=self.bridge.pair(self.bridge.code)
        self.token=pair['token']; self.device=pair['device_id']
        self.body={'remaining_ms':60000,'approved':False,'protocol':2,'vpn_ready':True,'internet_state':'blocked',
                   'telemetry':{'permission':True,'sampled_at':1000,'timezone':'Europe/Istanbul','days':[{'date':'2026-09-16','apps':[{'package':'example.app','foreground_ms':12000}]}]}}

    def tearDown(self):
        self.bridge.close()
        self.folder.cleanup()

    def test_retries_replace_snapshot_and_persist(self):
        for _ in range(3):self.bridge.sync(self.token,self.body)
        reloaded=Bridge(Path(self.folder.name))
        try:data=reloaded.devices[self.device]
        finally:reloaded.close()
        self.assertEqual(data['telemetry']['days'][0]['apps'][0]['foreground_ms'],12000)
        self.assertEqual(data['internet_state'],'blocked')
        self.assertTrue(data['vpn_ready'])

    def test_permission_revocation_clears_usage(self):
        self.bridge.sync(self.token,self.body)
        self.body['telemetry']['permission']=False
        self.bridge.sync(self.token,self.body)
        self.assertEqual(self.bridge.devices[self.device]['telemetry']['days'],[])

    def test_invalid_payload_rejected(self):
        self.body['telemetry']['days'][0]['apps'][0]['foreground_ms']=-1
        with self.assertRaises(ValueError):self.bridge.sync(self.token,self.body)
        self.assertNotIn('telemetry',self.bridge.devices[self.device])

    def test_education_review_once_and_ack(self):
        self.body['education']={'id':'exercise-1','title':'Matematik','answers':'1+1=2'}
        self.bridge.sync(self.token,self.body)
        self.bridge.review_education(self.device,True)
        command=self.bridge.sync(self.token,self.body)['command']
        self.assertEqual(command['minutes'],15)
        with self.assertRaises(ValueError):self.bridge.review_education(self.device,True)
        self.body['ack']=command['id'];self.bridge.sync(self.token,self.body)
        self.assertIsNone(self.bridge.devices[self.device]['education'])
        self.assertIsNone(self.bridge.devices[self.device]['command'])
        self.assertFalse(self.bridge.devices[self.device]['approved'])

    def test_network_command_not_actual_state_until_reported(self):
        self.body['internet_state']='open';self.bridge.sync(self.token,self.body)
        self.bridge.send_command(self.device,'cut_internet')
        self.assertEqual(self.bridge.devices[self.device]['internet_state'],'open')
        self.body['internet_state']='blocked';self.bridge.sync(self.token,self.body)
        self.assertEqual(self.bridge.devices[self.device]['internet_state'],'blocked')

    def test_token_required(self):
        with self.assertRaises(PermissionError):self.bridge.sync('wrong-token',self.body)
