import hashlib
import hmac
import json
import socket
import time
from pathlib import Path
import pytest
from parent_console.lan_bridge import Bridge, DATA, handler_for
from parent_console.control_protocol import validate_request

@pytest.fixture
def session(tmp_path):
    b=Bridge(tmp_path);pair=b.pair(b.code)
    request={'deviceId':pair['device_id'],'profileId':'child1','requestId':'request1','nonce':'nonce1','bootId':'boot1','timestamp':int(time.time()*1000),'sessionType':'CHILD_SESSION'}
    body={'remaining_ms':60000,'approved':False,'protocol':3,'boot_id':'boot1','approval_request':request,'capabilities':{'managed_enabled':False}}
    b.sync(pair['token'],body)
    yield b,pair,body
    b.close()

def test_signature_and_parent_approval(session):
    b,p,body=session;b.decide(p['device_id'],True)
    reply=b.sync(p['token'],body);payload=reply['command_payload']
    assert hmac.compare_digest(reply['command_mac'],hmac.new(p['token'].encode(),payload.encode(),hashlib.sha256).hexdigest())
    cmd=json.loads(payload)
    assert cmd['nonce']=='nonce1' and cmd['bootId']=='boot1' and cmd['action']=='approve'
    assert not b.devices[p['device_id']]['approved']

def test_required_internet_protection_blocks_approval_without_consuming_request(session):
    b,p,body=session
    caps={'managed_enabled':True,'device_owner':'available','maintenance':False,'lock_task_active':True,
          'runtime_error':'','engine':{'background':'BACKGROUND_MONITORING_AVAILABLE','internetProtection':'REQUIRED_INTERNET_PROTECTION_UNAVAILABLE'},
          'recovery_evidence':{'schema':1,'offline_fixture_recovery':True,'maintenance_reboot':True}}
    body.update(capabilities=caps,policy_client=True,daily_budget_ms=60000,profile_id='child1')
    b.sync(p['token'],body)
    with pytest.raises(ValueError,match='REQUIRED_INTERNET_PROTECTION_UNAVAILABLE'):
        b.decide(p['device_id'],True)
    assert b.devices[p['device_id']]['pending'] is True
    assert b.devices[p['device_id']]['command'] is None
    assert body['approval_request']['requestId'] not in b.devices[p['device_id']].get('consumed_requests',[])
    caps['engine']['internetProtection']='READY'
    b.sync(p['token'],body)
    b.decide(p['device_id'],True)

def test_configured_web_rule_requires_confirmed_protection_for_older_clients(session):
    b,p,body=session
    b.policies.put(p['device_id'],{'type':'WEB_BLOCK','target':'example.test'})
    with pytest.raises(ValueError,match='REQUIRED_INTERNET_PROTECTION_UNAVAILABLE'):
        b.decide(p['device_id'],True)
    assert b.devices[p['device_id']]['pending'] is True
    assert b.devices[p['device_id']]['command'] is None

def test_parent_filter_toggle_preserves_rules_and_requires_tablet_sync(session):
    b,p,body=session; device=p['device_id']
    b.policies.put(device,{'type':'WEB_BLOCK','target':'example.test'})
    original=b.policies.snapshot(device)['policies']
    # An old profile remains protected by default.
    with pytest.raises(ValueError,match='REQUIRED_INTERNET_PROTECTION_UNAVAILABLE'):b.decide(device,True)
    b.update_profile(device,{'webFilteringEnabled':False})
    snapshot=b.policies.snapshot(device)
    assert snapshot['policies']==original
    with pytest.raises(ValueError,match='FILTER_SETTING_NOT_SYNCED'):b.decide(device,True)
    body.update(policy_client=True,profile_id='child1',daily_budget_ms=60000,policy_result={'version':snapshot['version']},
                capabilities={'managed_enabled':False,'engine':{'internetProtection':'NOT_REQUIRED'}})
    b.sync(p['token'],body)
    b.decide(device,True)
    b.update_profile(device,{'webFilteringEnabled':True})
    assert b.policies.snapshot(device)['policies']==original

def test_filter_setting_rejects_non_boolean(session):
    b,p,_=session
    for value in ('false',0,None):
        with pytest.raises(ValueError,match='web filtering'):b.update_profile(p['device_id'],{'webFilteringEnabled':value})

def test_timed_approval_requires_capable_tablet_and_caps_daily_budget(session):
    b,p,body=session;device=p['device_id']
    body.update(policy_client=True,profile_id='child1',daily_budget_ms=90000,
                capabilities={'managed_enabled':False,'session_limit_v1':False})
    b.sync(p['token'],body)
    with pytest.raises(ValueError,match='güncel tablet'):b.decide(device,True,2)
    assert b.devices[device]['pending'] and b.devices[device]['command'] is None
    body['capabilities']['session_limit_v1']=True;b.sync(p['token'],body)
    b.decide(device,True,2)
    command=json.loads(b.sync(p['token'],body)['command_payload'])
    assert command['sessionLimitMs']==60000  # the earned balance is lower than the daily budget
    with pytest.raises(ValueError):b.decide(device,True,2)

def test_timed_approval_rejects_invalid_duration_without_consuming_request(session):
    b,p,body=session;body.update(policy_client=True,profile_id='child1',daily_budget_ms=60000,
        capabilities={'managed_enabled':False,'session_limit_v1':True});b.sync(p['token'],body)
    for value in (0,-1,1441,1.5,True,'2'):
        with pytest.raises(ValueError):b.decide(p['device_id'],True,value)
        assert b.devices[p['device_id']]['pending'] and b.devices[p['device_id']]['command'] is None

def test_two_parents_cannot_approve_same_timed_request(session):
    import threading
    b,p,body=session;body.update(policy_client=True,profile_id='child1',daily_budget_ms=60000,
        capabilities={'managed_enabled':False,'session_limit_v1':True});b.sync(p['token'],body)
    barrier=threading.Barrier(2);results=[]
    def approve():
        barrier.wait()
        try:b.decide(p['device_id'],True,2);results.append('approved')
        except ValueError:results.append('rejected')
    threads=[threading.Thread(target=approve) for _ in range(2)]
    for t in threads:t.start()
    for t in threads:t.join()
    assert sorted(results)==['approved','rejected']
    assert b.devices[p['device_id']]['command']['sessionLimitMs']==60000

def test_approval_expiry_boundary_matches_five_minute_challenge(session):
    b,p,body=session
    request=body['approval_request']
    request['sessionId']='test-session'
    request['expiry']=request['timestamp']+300000
    assert validate_request(request,p['device_id'],'boot1',now=request['timestamp']/1000)['expiry']==request['expiry']
    request['expiry']+=1
    with pytest.raises(ValueError,match='Invalid session expiry'):
        validate_request(request,p['device_id'],'boot1',now=request['timestamp']/1000)

def test_reconnect_same_command_not_new_grant(session):
    b,p,body=session;b.decide(p['device_id'],True)
    first=b.sync(p['token'],body)
    assert b.sync(p['token'],body)==first
    cmd=json.loads(first['command_payload']);body.update(ack=cmd['id'],command_result={'id':cmd['id'],'status':'SUCCESS','message':'Applied'})
    assert b.sync(p['token'],body)['command_payload'] is None
    with pytest.raises(ValueError):b.decide(p['device_id'],True)

def test_new_boot_discards_old_approval(session):
    b,p,body=session;b.decide(p['device_id'],True)
    body.update(boot_id='boot2');body.pop('approval_request')
    assert b.sync(p['token'],body)['command_payload'] is None
    assert not b.devices[p['device_id']]['pending']

def test_parent_deny_is_scoped(session):
    b,p,body=session;b.decide(p['device_id'],False)
    assert json.loads(b.sync(p['token'],body)['command_payload'])['action']=='reject'

@pytest.mark.parametrize('field,value',[('deviceId','other'),('bootId','other'),('timestamp',1),('nonce',''),('sessionType','ADMIN')])
def test_invalid_request_rejected(session,field,value):
    b,p,body=session;body['approval_request'][field]=value
    with pytest.raises(ValueError):b.sync(p['token'],body)

def test_expired_command_no_longer_sent(session):
    b,p,body=session;b.decide(p['device_id'],True)
    b.devices[p['device_id']]['command']['expiresAt']=1;b.save()
    assert b.sync(p['token'],body)['command_payload'] is None
    assert b.devices[p['device_id']]['pending'] is True
    b.decide(p['device_id'],False)
    replacement = json.loads(b.sync(p['token'],body)['command_payload'])
    assert replacement['action'] == 'reject'
    assert replacement['requestId'] == body['approval_request']['requestId']

def test_ack_without_outcome_does_not_clear_command(session):
    b,p,body=session;b.send_command(p['device_id'],'screen_lock')
    body['ack']=b.devices[p['device_id']]['command']['id']
    assert b.sync(p['token'],body)['command_payload'] is not None

def test_protocol_downgrade_rejected(session):
    b,p,body=session;body['protocol']=2
    with pytest.raises(ValueError):b.sync(p['token'],body)

def test_network_and_production_store_guard():
    with pytest.raises(AssertionError):socket.socket().connect(('192.168.1.18',8765))
    with pytest.raises(AssertionError):Bridge(DATA)

def test_device_error_visible_not_success(session):
    b,p,body=session;b.send_command(p['device_id'],'limit_apps');cmd=b.devices[p['device_id']]['command']
    body.update(ack=cmd['id'],command_result={'id':cmd['id'],'status':'DEVICE_OWNER_REQUIRED','message':'Provisioning required'})
    b.sync(p['token'],body)
    assert b.devices[p['device_id']]['last_result']['status']=='DEVICE_OWNER_REQUIRED'

def test_task_api_grade_and_reward_once(session):
    b,p,body=session
    data={'bootId':'boot1','profileId':'child1','taskId':'math-5'}
    attempt=b.task_api(p['token'],'/attempts',data)
    assert all('expected' not in q for q in attempt['questions'])
    questions=json.loads(b.rewards.db.execute('SELECT questions FROM attempts WHERE id=?',(attempt['attemptId'],)).fetchone()[0])
    answers={q['id']:q['expected'] for q in questions}
    submit={**data,'attemptId':attempt['attemptId'],'answers':answers}
    assert b.task_api(p['token'],'/attempts/submit',submit)['status']=='PENDING_PARENT'
    assert b.rewards.grant(p['device_id']) is None
    b.review_attempt(p['device_id'],attempt['attemptId'],True)
    with pytest.raises(ValueError):b.review_attempt(p['device_id'],attempt['attemptId'],True)
    cmd=json.loads(b.sync(p['token'],body)['command_payload'])
    assert cmd['minutes']==10 and cmd['action']=='reward_grant'
    body.update(ack=cmd['id'],command_result={'id':cmd['id'],'status':'SUCCESS','message':'Reward persisted'})
    assert b.sync(p['token'],body)['command_payload'] is None
    b.task_api(p['token'],'/attempts/submit',submit)
    assert b.rewards.grant(p['device_id']) is None
    assert b.rewards.progress(p['device_id'])=={'completed':1,'minutes_earned':10}

def test_wrong_answers_cannot_be_parent_rewarded(session):
    b,p,body=session;data={'bootId':'boot1','profileId':'child1','taskId':'math-5'}
    a=b.task_api(p['token'],'/attempts',data)
    result=b.task_api(p['token'],'/attempts/submit',{**data,'attemptId':a['attemptId'],'answers':{str(i):'wrong' for i in range(5)}})
    assert result['status']=='RETRY_REQUIRED'
    with pytest.raises(ValueError):b.review_attempt(p['device_id'],a['attemptId'],True)

def test_tablet_cannot_mint_time_in_telemetry(session):
    b,p,body=session;body['remaining_ms']=120000
    with pytest.raises(ValueError):b.sync(p['token'],body)
    assert b.devices[p['device_id']]['remaining_ms']==60000

def test_reward_remains_unique_across_server_restart(session):
    b,p,body=session
    a=b.task_api(p['token'],'/attempts',{'bootId':'boot1','profileId':'child1','taskId':'reading'})
    b.task_api(p['token'],'/attempts/submit',{'bootId':'boot1','attemptId':a['attemptId'],'answers':{'declaration':'read'}})
    b.review_attempt(p['device_id'],a['attemptId'],True)
    grant=b.rewards.grant(p['device_id']);b.close()
    reopened=Bridge(b.folder)
    try:
        assert reopened.rewards.grant(p['device_id'])==grant
        with pytest.raises(ValueError):reopened.review_attempt(p['device_id'],a['attemptId'],True)
    finally:reopened.close()

def test_http_handlers_in_process_without_socket(session):
    import io
    from unittest.mock import Mock
    b,p,body=session
    handler=handler_for(b).__new__(handler_for(b))
    handler.connection=Mock();handler.path='/tasks'
    raw=json.dumps({'bootId':'boot1'}).encode()
    handler.headers={'Content-Length':str(len(raw)),'Authorization':'Bearer '+p['token']}
    handler.rfile=io.BytesIO(raw);handler.wfile=io.BytesIO()
    handler.send_response=Mock();handler.send_header=Mock();handler.end_headers=Mock()
    handler.do_POST()
    handler.send_response.assert_called_once_with(200)
    assert 'reading-story' in {task['id'] for task in json.loads(handler.wfile.getvalue())['tasks']}
    handler.send_response.reset_mock();handler.rfile=io.BytesIO(raw);handler.wfile=io.BytesIO();handler.headers['Authorization']='Bearer invalid'
    handler.do_POST();handler.send_response.assert_called_once_with(401)

def test_committed_reward_receipt_survives_tablet_reboot(session):
    b,p,body=session
    a=b.task_api(p['token'],'/attempts',{'bootId':'boot1','profileId':'child1','taskId':'reading'})
    b.task_api(p['token'],'/attempts/submit',{'bootId':'boot1','attemptId':a['attemptId'],'answers':{'declaration':'read'}})
    b.review_attempt(p['device_id'],a['attemptId'],True)
    cmd=json.loads(b.sync(p['token'],body)['command_payload'])
    body.pop('approval_request')
    body.update(boot_id='boot2',remaining_ms=960000,approved=False,ack=cmd['id'],command_result={'id':cmd['id'],'status':'SUCCESS','message':'Persisted before reboot'})
    assert b.sync(p['token'],body)['command_payload'] is None
    assert b.rewards.grant(p['device_id']) is None
    assert b.devices[p['device_id']]['remaining_ms']==960000
    assert not b.devices[p['device_id']]['approved']
    assert b.sync(p['token'],body)['command_payload'] is None

def test_listener_uses_exclusive_windows_binding(monkeypatch):
    from unittest.mock import Mock
    from parent_console.lan_bridge import ExclusiveHTTPServer
    from http.server import ThreadingHTTPServer
    parent_bind=Mock()
    monkeypatch.setattr(ThreadingHTTPServer,'server_bind',parent_bind)
    server=ExclusiveHTTPServer.__new__(ExclusiveHTTPServer)
    server.socket=Mock()
    server.server_bind()
    assert not server.allow_reuse_address and not server.allow_reuse_port
    if hasattr(socket,'SO_EXCLUSIVEADDRUSE'):
        server.socket.setsockopt.assert_called_once_with(socket.SOL_SOCKET,socket.SO_EXCLUSIVEADDRUSE,1)
    parent_bind.assert_called_once_with()


def test_all_approval_paths_fail_closed_for_managed_unknown_or_stale(session):
    b,p,body=session
    d=b.devices[p['device_id']]
    for caps in ({'managed_enabled':True}, {}, {'managed_enabled':None}):
        d['capabilities']=caps
        with pytest.raises(ValueError,match='Güvenli onay'):
            b.decide(p['device_id'],True)
        assert d['pending'] and not d['command']
    d['capabilities']={'managed_enabled':False}
    d['last_seen']=0
    with pytest.raises(ValueError,match='Güvenli onay'):
        b.decide(p['device_id'],True)
    assert d['pending'] and not d['command']


def test_authenticated_parent_api_cannot_bypass_managed_approval_guard(session):
    b,p,body=session
    code=b.parents.begin()
    token=b.parent_api('', '/parent/pair', {'code':code})['token']
    device=b.devices[p['device_id']]
    device['capabilities']={'managed_enabled':True}
    with pytest.raises(ValueError,match='Güvenli onay'):
        b.parent_api(token,'/parent/decision',{'deviceId':p['device_id'],'approve':True})
    assert device['pending'] and device['command'] is None
    device['capabilities']={'managed_enabled':False}
    assert b.parent_api(token,'/parent/decision',{'deviceId':p['device_id'],'approve':True})['status']=='queued'
    with pytest.raises(ValueError):
        b.parent_api(token,'/parent/decision',{'deviceId':p['device_id'],'approve':True})


def test_direct_open_device_cannot_bypass_managed_guard(session):
    b,p,_=session
    device=b.devices[p['device_id']]
    device['capabilities']={'managed_enabled':True}
    with pytest.raises(ValueError, match='Güvenli onay'):
        b.send_command(p['device_id'],'open_device')
    assert device['command'] is None and device['pending']


def test_failed_managed_entry_cannot_be_approved_as_unmanaged(session):
    b, p, _ = session
    device = b.devices[p['device_id']]
    device['capabilities'] = {'managed_enabled': False, 'runtime_error': 'Kiosk entry failed'}
    for approve in (lambda: b.decide(p['device_id'], True),
                    lambda: b.send_command(p['device_id'], 'open_device')):
        with pytest.raises(ValueError, match='Güvenli onay'):
            approve()
        assert device['pending'] and device['command'] is None


@pytest.mark.parametrize('caps', [
    {'managed_enabled': False, 'device_owner': 'available', 'runtime_error': ''},
    {'managed_enabled': False, 'maintenance': True, 'runtime_error': ''},
])
def test_managed_owner_or_maintenance_cannot_approve_as_unmanaged(session, caps):
    b, p, _ = session
    device = b.devices[p['device_id']]
    device['capabilities'] = caps
    with pytest.raises(ValueError, match='Güvenli onay'):
        b.decide(p['device_id'], True)
    assert device['pending'] and device['command'] is None


def test_managed_approval_needs_every_current_safety_evidence(session):
    b,p,_=session;d=b.devices[p['device_id']]
    evidence={'schema':1,'offline_fixture_recovery':True,'maintenance_reboot':True}
    caps={'managed_enabled':True,'device_owner':'available','maintenance':False,'lock_task_active':True,'runtime_error':'','engine':{'background':'BACKGROUND_MONITORING_AVAILABLE'},'recovery_evidence':evidence}
    d['capabilities']=caps
    d['daily_budget_ms']=60000
    for key,value in [('device_owner','requires Device Owner'),('maintenance',True),('lock_task_active',False),('runtime_error','failure')]:
        previous=caps[key];caps[key]=value
        with pytest.raises(ValueError,match='Güvenli onay'):b.decide(p['device_id'],True)
        assert d['pending'] and not d['command'];caps[key]=previous
    for key in ('offline_fixture_recovery','maintenance_reboot'):
        evidence[key]=False
        with pytest.raises(ValueError,match='Güvenli onay'):b.decide(p['device_id'],True)
        assert d['pending'] and not d['command'];evidence[key]=True
    caps['engine']['background']='ERROR'
    with pytest.raises(ValueError,match='Güvenli onay'):b.decide(p['device_id'],True)
    caps['engine']['background']='BACKGROUND_MONITORING_AVAILABLE'
    b.decide(p['device_id'],True)
    assert d['command']['action']=='approve'


def test_managed_end_session_needs_recovery_evidence_and_active_state(session):
    b,p,_=session;d=b.devices[p['device_id']]
    d['state']='CHILD_ACTIVE'
    d['capabilities']={'managed_enabled':True,'device_owner':'available','maintenance':False,'lock_task_active':False,'runtime_error':'','engine':{'background':'BACKGROUND_MONITORING_AVAILABLE'},'recovery_evidence':{'schema':1,'offline_fixture_recovery':False,'maintenance_reboot':True}}
    with pytest.raises(ValueError,match='Güvenli oturum sonlandırma'):b.send_command(p['device_id'],'pause_lock')
    assert d['command'] is None
    d['capabilities']['recovery_evidence']['offline_fixture_recovery']=True
    b.send_command(p['device_id'],'pause_lock')
    assert d['command']['action']=='pause_lock'

def test_vpn_authorization_is_separate_and_survives_partial_profile_updates(session):
    b,p,_=session; device=p['device_id']
    b.update_profile(device,{'webFilteringEnabled':False,'vpnAuthorizationEnabled':True})
    b.update_profile(device,{'webFilteringEnabled':True})
    profile=b.policies.profile(device)[1]
    assert profile['vpnAuthorizationEnabled'] is True and profile['webFilteringEnabled'] is True
    b.update_profile(device,{'vpnAuthorizationEnabled':False})
    profile=b.policies.profile(device)[1]
    assert profile['vpnAuthorizationEnabled'] is False and profile['webFilteringEnabled'] is True
    for invalid in ('false',None,0):
        with pytest.raises(ValueError,match='VPN authorization'):
            b.update_profile(device,{'vpnAuthorizationEnabled':invalid})
