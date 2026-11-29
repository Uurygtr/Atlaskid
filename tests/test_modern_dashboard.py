"""Verify the read-only modern dashboard never exposes pairing secrets."""
import importlib.util
import json
from pathlib import Path

spec = importlib.util.spec_from_file_location('atlas_modern', Path(__file__).resolve().parents[1] / 'windows_parent' / 'app.py')
module = importlib.util.module_from_spec(spec)
spec.loader.exec_module(module)


def test_snapshot_redacts_credentials(tmp_path):
    folder = tmp_path / 'data' / 'lan'
    folder.mkdir(parents=True)
    (folder / 'devices.json').write_text(json.dumps({'device-123456': {'hash': 'secret-hash', 'request': 'secret-request', 'last_seen': 1, 'remaining_ms': 120000, 'device_status': {'battery_percent': 73, 'network': 'wifi'}}}))
    result = module.family_snapshot(tmp_path)
    assert result['devices'][0]['remainingMs'] == 120000
    assert result['devices'][0]['battery'] == 73
    assert 'secret-hash' not in str(result)
    assert 'secret-request' not in str(result)
    assert result['devices'][0]['online'] is False


def test_snapshot_missing_data_is_unavailable(tmp_path):
    assert module.family_snapshot(tmp_path)['source'] == 'unavailable'


def test_commands_use_current_bridge_and_never_run_on_refresh(tmp_path):
    import threading
    import time
    class Rewards:
        def progress(self, device): return {'completed': 0, 'minutes_earned': 0}
        def catalog(self, device, enabled): return []
    class Bridge:
        def __init__(self):
            self.lock = threading.RLock()
            self.devices = {'real-test-id': {'last_seen': time.time(), 'protocol': 3, 'pending': True, 'capabilities': {'managed_enabled': False}}}
            self.rewards = Rewards()
            self.calls = []
        def decide(self, device, approved): self.calls.append(('decide', device, approved))
        def send_command(self, device, action, minutes): self.calls.append((action, device, minutes))
    bridge = Bridge()
    api = module.Api(bridge, tmp_path)
    api.snapshot()
    assert not bridge.calls
    assert api.command('approve')['ok']
    assert bridge.calls == [('decide', 'real-test-id', True)]
    assert api.command('set_time', 30)['ok']
    assert bridge.calls[-1] == ('set_time', 'real-test-id', 30)
    assert not api.command('reboot')['ok']
    assert not api.command('set_time', 1441)['ok']
    bridge.devices['real-test-id']['capabilities']['managed_enabled'] = True
    assert not api.command('approve')['ok']
    assert api.command('reject')['ok']
    bridge.devices['real-test-id']['last_seen'] = 0
    assert not api.command('reject')['ok']


def test_real_bridge_queues_parent_command_without_touching_real_family(tmp_path):
    from parent_console.lan_bridge import Bridge
    folder=tmp_path/'data'/'lan'
    bridge=Bridge(folder)
    child=bridge.pair(bridge.code)
    bridge.sync(child['token'],{'remaining_ms':60000,'protocol':3,'boot_id':'boot','approved':False})
    api=module.Api(bridge,tmp_path)
    assert api.command('set_time',17)['ok']
    command=bridge.devices[child['device_id']]['command']
    assert command['action']=='set_time'
    assert command['minutes']==17
    assert not api.command('gift_minutes',15)['ok']
    bridge.close()


def test_task_controls_preserve_other_settings_and_are_device_scoped(tmp_path):
    from parent_console.lan_bridge import Bridge
    bridge = Bridge(tmp_path / 'data' / 'lan')
    child = bridge.pair(bridge.code)
    bridge.sync(child['token'], {'remaining_ms': 60000, 'protocol': 3, 'boot_id': 'boot', 'approved': False})
    api = module.Api(bridge, tmp_path)
    initial = api.snapshot()
    assert isinstance(initial['analytics']['daily'], list)
    task = initial['tasks'][0]
    assert not api.update_task(task['id'], 0, True)['ok']
    assert not api.update_task('unknown', 15, True)['ok']
    assert api.update_task(task['id'], 22, False)['ok']
    updated = next(t for t in api.snapshot()['tasks'] if t['title'] == task['title'])
    assert updated['minutes'] == 22 and updated['enabled'] is False
    assert updated['category'] == task['category']
    assert updated['validation'] == task['validation']
    assert bridge.devices[child['device_id']].get('command') is None
    bridge.close()


def test_modern_management_edits_only_the_selected_family_device(tmp_path):
    from parent_console.lan_bridge import Bridge
    bridge = Bridge(tmp_path / 'data' / 'lan')
    first = bridge.pair(bridge.code)
    bridge.renew()
    second = bridge.pair(bridge.code)
    for child in (first, second):
        bridge.sync(child['token'], {'remaining_ms': 60000, 'protocol': 3, 'boot_id': 'boot', 'approved': False})
    one, two = first['device_id'], second['device_id']
    api = module.Api(bridge, tmp_path)
    before = bridge.policies.snapshot(two)
    profile = dict(bridge.policies.snapshot(one)['profile'])
    profile['name'] = 'Selected child'
    assert api.save_profile(one[-6:], profile)['ok']
    assert bridge.policies.snapshot(one)['profile']['name'] == 'Selected child'
    assert bridge.policies.snapshot(two) == before
    assert not api.save_profile('bad', profile)['ok']
    assert not api.save_rule(one[-6:], 'personal.not.in.inventory', 'APP_BLOCK')['ok']
    bridge.policies.ingest_inventory(one, [{'package': 'example.testapp', 'label': 'Test', 'version': '1', 'system': False}])
    assert api.save_rule(one[-6:], 'example.testapp', 'APP_BLOCK')['ok']
    rule = api.management(one[-6:])['policies'][0]
    assert rule['enabled'] and rule['target'] == 'example.testapp'
    assert not api.disable_rule(two[-6:], rule['id'])['ok']
    assert api.disable_rule(one[-6:], rule['id'])['ok']
    assert not api.management(one[-6:])['policies'][0]['enabled']
    assert bridge.policies.snapshot(two) == before
    assert all(not bridge.devices[d['device_id']].get('command') for d in (first, second))
    bridge.close()


def test_modern_commands_respect_explicit_tablet_selection(tmp_path):
    from parent_console.lan_bridge import Bridge
    bridge = Bridge(tmp_path / 'data' / 'lan')
    first = bridge.pair(bridge.code)
    bridge.renew()
    second = bridge.pair(bridge.code)
    for child in (first, second):
        bridge.sync(child['token'], {'remaining_ms': 60000, 'protocol': 3, 'boot_id': 'boot', 'approved': False})
    api = module.Api(bridge, tmp_path)
    assert api.command('set_time', 17, first['device_id'][-6:])['ok']
    assert bridge.devices[first['device_id']]['command']['minutes'] == 17
    assert bridge.devices[second['device_id']].get('command') is None
    assert not api.command('set_time', 20, 'bad')['ok']
    bridge.close()


def test_modern_parent_pairing_requires_password_and_uses_pinned_one_time_code(tmp_path):
    from parent_console.lan_bridge import Bridge
    from parent_console.family import FamilyStore
    from parent_console.certificates import ensure_certificate
    root = tmp_path
    lan = root / 'data' / 'lan'
    lan.mkdir(parents=True)
    ensure_certificate(lan / 'cert.pem', lan / 'key.pem')
    family = FamilyStore(root / 'data' / 'family.json')
    family.set_password('correct horse battery')
    bridge = Bridge(lan)
    api = module.Api(bridge, root)
    api.pairing_addresses = lambda: {'ok': True, 'addresses': ['192.168.1.99'], 'emulatorAddress': '10.0.2.2'}
    assert not api.parent_pairing('wrong password', '192.168.1.99')['ok']
    assert bridge.parents.code is None
    assert not api.parent_pairing('correct horse battery', '203.0.113.4')['ok']
    reply = api.parent_pairing('correct horse battery', '192.168.1.99')
    assert reply['ok'] and reply['qr'].startswith('data:image/png;base64,')
    payload = json.loads(reply['payload'])
    assert payload['kind'] == 'atlaskid-parent' and len(payload['pin']) == 64
    assert payload['url'] == 'https://192.168.1.99:8765'
    token = bridge.parent_api('', '/parent/pair', {'code': payload['code']})
    assert token['token']
    import pytest
    with pytest.raises(PermissionError):
        bridge.parent_api('', '/parent/pair', {'code': payload['code']})
    bridge.close()


def test_modern_parent_pairing_rate_limits_failed_passwords(tmp_path):
    from parent_console.lan_bridge import Bridge
    from parent_console.family import FamilyStore
    root = tmp_path
    family = FamilyStore(root / 'data' / 'family.json')
    family.set_password('correct horse battery')
    bridge = Bridge(root / 'data' / 'lan')
    api = module.Api(bridge, root)
    api.pairing_addresses = lambda: {'ok': True, 'addresses': ['192.168.1.99'], 'emulatorAddress': '10.0.2.2'}
    for _ in range(5):
        assert not api.parent_pairing('wrong password', '192.168.1.99')['ok']
    assert 'bir dakika' in api.parent_pairing('correct horse battery', '192.168.1.99')['message']
    assert bridge.parents.code is None
    bridge.close()

def test_advanced_management_preserves_scope_and_supports_full_task_and_rules(tmp_path):
    from parent_console.lan_bridge import Bridge
    bridge=Bridge(tmp_path/'data'/'lan');first=bridge.pair(bridge.code);bridge.renew();second=bridge.pair(bridge.code)
    try:
        one,two=first['device_id'],second['device_id'];api=module.Api(bridge,tmp_path)
        for device in (first,second):bridge.sync(device['token'],{'remaining_ms':60000,'protocol':3,'boot_id':'boot','approved':False})
        bridge.policies.ingest_inventory(one,[{'package':'test.application','label':'Test','version':'1','system':False}])
        before=bridge.policies.snapshot(two)
        rule={'type':'APP_DAILY_LIMIT','target':'test.application','enabled':True,'priority':125,'dailyLimit':20,'allowedFrom':'08:00','allowedUntil':'19:00','weekDays':[1,2,3,4,5],'expiresAt':0}
        assert api.save_advanced_policy(one[-6:],rule)['ok']
        saved=api.management(one[-6:])['policies'][0]
        assert saved['dailyLimit']==20 and saved['weekDays']==[1,2,3,4,5]
        assert not api.save_advanced_policy(two[-6:],{**rule,'id':saved['id']})['ok']
        assert not api.save_advanced_policy(one[-6:],{**rule,'target':'unlisted.personal.app'})['ok']
        task={'title':'Reading review','category':'okuma','minutes':12,'min_age':6,'max_age':12,'difficulty':2,'maxRewardsPerDay':2,'enabled':True,'validation':'parent','weekDays':[1,2,3,4,5,6,7]}
        assert api.save_task_details(one[-6:],task)['ok']
        saved_task=next(t for t in api.management(one[-6:])['tasks'] if t['title']=='Reading review')
        assert not api.save_task_details(two[-6:],{**task,'id':saved_task['id']})['ok']
        attempt=bridge.rewards.begin(one,'boot','profile',saved_task['id'])
        bridge.rewards.submit(one,'boot',attempt['attemptId'],{'declaration':'Completed'})
        assert len(api.management(one[-6:])['pendingLearning'])==1
        assert not api.review_learning(two[-6:],attempt['attemptId'],True)['ok']
        assert api.review_learning(one[-6:],attempt['attemptId'],True)['ok']
        assert not api.review_learning(one[-6:],attempt['attemptId'],True)['ok']
        assert api.save_reward_timezone(one[-6:],'Europe/Istanbul')['ok']
        assert not api.save_reward_timezone(one[-6:],'not/a-zone')['ok']
        assert bridge.policies.snapshot(two)==before
        assert all(bridge.devices[d].get('command') is None for d in (one,two))
    finally:bridge.close()


def test_password_recovery_and_tablet_pairing_keep_security_checks(tmp_path):
    from parent_console.lan_bridge import Bridge
    from parent_console.family import FamilyStore
    from parent_console.certificates import ensure_certificate
    root=tmp_path;folder=root/'data'/'lan';folder.mkdir(parents=True)
    ensure_certificate(folder/'cert.pem',folder/'key.pem');family=FamilyStore(root/'data'/'family.json');family.set_password('previous-password')
    bridge=Bridge(folder);child=bridge.pair(bridge.code);api=module.Api(bridge,root)
    try:
        api.pairing_addresses=lambda:{'ok':True,'addresses':['192.168.1.11'],'emulatorAddress':'10.0.2.2'}
        assert not api.tablet_pairing('203.0.113.99')['ok']
        pairing = api.tablet_pairing('192.168.1.11')
        assert pairing['qr'].startswith('data:image/png;base64,') and 0 < pairing['expiresIn'] <= 300
        recovery=bridge.issue_parent_recovery(child['token'])['code']
        assert not api.recover_pc_password(recovery,'short','short')['ok']
        assert not api.recover_pc_password('00000000' if recovery!='00000000' else '11111111','new-password','new-password')['ok']
        assert api.recover_pc_password(recovery,'new-password','new-password')['ok']
        assert not api.recover_pc_password(recovery,'another-password','another-password')['ok']
        assert FamilyStore(root/'data'/'family.json').verify('new-password')
    finally:bridge.close()


def test_advanced_parent_request_uses_selected_device_and_refuses_duplicate(tmp_path):
    from parent_console.lan_bridge import Bridge
    bridge=Bridge(tmp_path/'data'/'lan'); child=bridge.pair(bridge.code)
    try:
        bridge.sync(child['token'],{'remaining_ms':60000,'protocol':3,'boot_id':'boot','approved':False})
        api=module.Api(bridge,tmp_path); suffix=child['device_id'][-6:]
        assert api.device_command(suffix,'parent_request')['ok']
        assert bridge.devices[child['device_id']]['command']['action']=='parent_request'
        assert not api.device_command(suffix,'parent_request')['ok']
    finally: bridge.close()


def test_math_skills_can_be_configured_in_windows_and_are_visible_to_mobile(tmp_path):
    from parent_console.lan_bridge import Bridge
    bridge=Bridge(tmp_path/'data'/'lan');child=bridge.pair(bridge.code);device=child['device_id']
    try:
        api=module.Api(bridge,tmp_path)
        task={'title':'İşlem alıştırması','category':'matematik','minutes':8,'validation':'automatic','questionCount':5,'minimumCorrect':4,'mathSkills':['subtraction','division']}
        assert api.save_task_details(device[-6:],task)['ok']
        parent=bridge.parent_api('','/parent/pair',{'code':bridge.parents.begin()})['token']
        mobile=bridge.parent_api(parent,'/parent/tasks',{'deviceId':device})['tasks']
        assert next(t for t in mobile if t['title']==task['title'])['mathSkills']==['subtraction','division']
    finally:bridge.close()
