import hashlib
import hmac
import json
import threading
import time
import pytest
from parent_console.policy_store import PolicyStore,normalize_domain,validate_policy
from parent_console.reward_engine import RewardEngine
from parent_console.lan_bridge import Bridge

@pytest.fixture
def store(tmp_path):
    s=PolicyStore(tmp_path/'policies.db')
    yield s
    s.db.close()

def test_policy_versions_and_device_scope(store):
    p=store.put('one',{'type':'APP_BLOCK','target':'app.video'})
    assert store.snapshot('one')['version']==1
    p=store.put('one',{**p,'enabled':False})
    assert p['version']==2 and not store.snapshot('one')['policies'][0]['enabled']
    with pytest.raises(ValueError):store.put('two',p)
    assert store.snapshot('two')['policies']==[]

@pytest.mark.parametrize('raw',[{'type':'UNKNOWN','target':'x'},{'type':'APP_DAILY_LIMIT','target':'app.x','dailyLimit':-1},{'type':'APP_TIME_WINDOW','target':'app.x'},{'type':'WEB_BLOCK','target':'https://example.com'},{'type':'WEB_ALLOW','target':'example.com','priority':True},{'type':'APP_BLOCK','target':'app.x','weekDays':[0]}])
def test_invalid_policy_rejected(raw):
    with pytest.raises(ValueError):validate_policy(raw)

def test_domain_normalization_and_suffix():
    assert normalize_domain('EXAMPLE.COM.')=='example.com'
    assert normalize_domain('örnek.com')=='xn--rnek-4qa.com'

def test_inventory_removal_and_rediscovery(store):
    rows=[{'package':'app.a','label':'A','version':'1'}]
    assert store.ingest_inventory('d',rows)==['app.a']
    first=store.apps('d')[0]['firstSeen']
    assert store.ingest_inventory('d',rows)==[]
    store.ingest_inventory('d',[])
    assert not store.apps('d')[0]['installed']
    store.ingest_inventory('d',rows)
    assert store.apps('d')[0]['firstSeen']==first
    assert store.apps('other')==[]

def test_duplicate_events_and_usage_replace_not_add(store):
    now=int(time.time()*1000)
    e={'id':'event1','type':'SESSION_STARTED','timestamp':now,'sessionId':'s','payload':{}}
    store.event('d',e);store.event('d',e)
    telemetry={'permission':True,'days':[{'date':'2026-09-16','apps':[{'package':'app.a','foreground_ms':1000}]}]}
    store.ingest_usage('d',telemetry);store.ingest_usage('d',telemetry)
    a=store.analytics('d');assert a['events'][0]['count']==1 and a['daily'][0]['milliseconds']==1000

def test_profile_and_migration_preserves_data(tmp_path):
    file=tmp_path/'management.db';s=PolicyStore(file)
    s.set_profile('d',{'name':'Atlas','birthYear':2018,'dailyMinutes':45,'newAppPolicy':'REQUIRE_PARENT_APPROVAL'})
    s.put('d',{'type':'WEB_BLOCK','target':'video.example'})
    snapshot=s.snapshot('d');s.db.close()
    s=PolicyStore(file)
    try:assert s.snapshot('d')==snapshot
    finally:s.db.close()

def test_profile_reconciliation_validation_and_round_trip(store):
    correction={'id':'a'*32,'day':'2026-11-29','usedMs':90*60000,'expiresAt':1795965000000}
    store.set_profile('d',{'dailyMinutes':120,'dailyReconciliation':correction})
    assert store.profile('d')[1]['dailyReconciliation']==correction
    for bad in ({**correction,'usedMs':-1},{**correction,'usedMs':True},{**correction,'id':'bad'},{**correction,'day':'tomorrow'}):
        with pytest.raises(ValueError):store.set_profile('d',{'dailyReconciliation':bad})

def test_signed_policy_snapshot_and_reconnect(tmp_path):
    b=Bridge(tmp_path);p=b.pair(b.code)
    try:
        body={'protocol':3,'boot_id':'boot','remaining_ms':60000,'approved':False,'policy_client':True,'inventory':[],'events':[]}
        b.update_policy(p['device_id'],{'type':'APP_ALLOW','target':'app.learning'})
        reply=b.sync(p['token'],body)
        assert hmac.compare_digest(reply['policy_mac'],hmac.new(p['token'].encode(),reply['policy_payload'].encode(),hashlib.sha256).hexdigest())
        snapshot=json.loads(reply['policy_payload']);assert snapshot['bootId']=='boot' and snapshot['version']==1
        assert json.loads(b.sync(p['token'],body)['policy_payload'])['version']==1
    finally:b.close()

def test_realtime_wakes_on_policy_change_without_socket(tmp_path):
    b=Bridge(tmp_path);p=b.pair(b.code);result=[];ready=threading.Event()
    def wait():
        ready.set();result.append(b.wait_event(p['token'],{'version':0},timeout=2))
    worker=threading.Thread(target=wait);worker.start();ready.wait(1)
    b.update_policy(p['device_id'],{'type':'APP_BLOCK','target':'app.video'})
    worker.join(3)
    try:assert result==[{'event':'SYNC_REQUIRED','version':1}]
    finally:b.close()

def test_realtime_rejects_unknown_device(tmp_path):
    b=Bridge(tmp_path)
    try:
        with pytest.raises(PermissionError):b.wait_event('unknown',{'version':0},timeout=0)
    finally:b.close()

def test_configurable_automatic_quiz_snapshot_and_duplicate_reward(tmp_path):
    e=RewardEngine(tmp_path/'reward.db')
    try:
        task=e.configure('d',{'title':'3 soru','category':'matematik','minutes':12,'questionCount':3,'minimumCorrect':2,'validation':'automatic'})
        a=e.begin('d','boot','child',task['id'])
        e.configure('d',{**task,'minutes':99,'minimumCorrect':3})
        assert e.begin('d','boot','child',task['id'])['minutes']==12
        qs=json.loads(e.db.execute('SELECT questions FROM attempts WHERE id=?',(a['attemptId'],)).fetchone()[0])
        answers={q['id']:q['expected'] for q in qs};answers[qs[-1]['id']]='wrong'
        assert e.submit('d','boot',a['attemptId'],answers)['status']=='APPROVED'
        e.submit('d','boot',a['attemptId'],answers)
        assert e.progress('d')=={'completed':1,'minutes_earned':12}
        with pytest.raises(ValueError):e.submit('other','boot',a['attemptId'],answers)
        with pytest.raises(ValueError):e.configure('other',task)
    finally:e.db.close()

def test_parent_task_disable_and_validation(tmp_path):
    e=RewardEngine(tmp_path/'reward.db')
    try:
        t=e.configure('d',{'id':'reading','title':'Kitap','category':'okuma','minutes':20,'enabled':False})
        assert not any(x['id'] in ('reading',t['id']) for x in e.catalog('d'))
        with pytest.raises(ValueError):e.begin('d','boot','child',t['id'])
        with pytest.raises(ValueError):e.configure('d',{'title':'Beyan','category':'özel görev','minutes':15,'validation':'automatic'})
        assert any(x['id']=='reading' for x in e.catalog('other'))
    finally:e.db.close()

def test_management_ui_edits_scoped_policy_and_profile(tmp_path):
    import tkinter as tk
    from types import SimpleNamespace
    from parent_console.management import ManagementWindow
    from tests.tk_support import root as test_root
    root=test_root();b=Bridge(tmp_path);p=b.pair(b.code)
    view=ManagementWindow(SimpleNamespace(window=root,lan=b,lan_device=p['device_id'],management=None));view.window.withdraw()
    try:
        view.app_vars['target'].set('test.application');view.save_policy(False)
        assert b.policies.snapshot(p['device_id'])['policies'][0]['type']=='APP_BLOCK'
        view.profile_vars['name'].set('Test child');view.save_profile()
        assert b.policies.profile(p['device_id'])[1]['name']=='Test child'
        view.task_vars['title'].set('Test task');view.save_task()
        assert any(t['title']=='Test task' for t in b.rewards.catalog(p['device_id']))
        assert 'safety' in view.pages
        assert view.safety.values['location'].get()=='Henüz kullanılamıyor'
        view.safety.language.set('English');view.safety.update({},0)
        assert view.safety.values['calls'].get()=='Not available yet'
    finally:view.close();b.close()

def test_hourly_aggregate_splits_boundary_and_deduplicates(store):
    from datetime import datetime,timezone
    stamp=int(datetime(2026,9,15,12,10,tzinfo=timezone.utc).timestamp()*1000)
    e={'id':'interval','type':'APP_USAGE_RECORDED','timestamp':stamp,'payload':{'durationMs':1200000,'package':'test.app'}}
    store.event('d',e);store.event('d',e)
    rows=store.analytics('d')['hourly']
    assert {r['hour']:r['milliseconds'] for r in rows}=={11:600000,12:600000}

def test_daily_allowance_is_authoritative_and_acknowledged(tmp_path):
    b=Bridge(tmp_path);p=b.pair(b.code);device=p['device_id']
    try:
        b.update_profile(device,{'dailyMinutes':45})
        b.devices[device]['allowance_day']='2000-01-01';b.save()
        body={'protocol':3,'boot_id':'b','remaining_ms':0,'approved':False}
        command=json.loads(b.sync(p['token'],body)['command_payload'])
        assert command['action']=='set_time' and command['minutes']==45 and command['dailyReset']
        assert b.devices[device]['remaining_ms']==0
        body.update(remaining_ms=2700000,ack=command['id'],command_result={'id':command['id'],'status':'SUCCESS','message':'applied'})
        assert b.sync(p['token'],body)['command_payload'] is None
        assert b.devices[device]['allowance_day']==command['allowanceDay'] and not b.devices[device]['approved']
    finally:b.close()

def test_reward_resume_is_bound_to_same_boot_and_task_state(tmp_path):
    b=Bridge(tmp_path);p=b.pair(b.code);d=p['device_id']
    try:
        body={'protocol':3,'boot_id':'b1','remaining_ms':0,'approved':False,'state':'REWARD_PENDING','capabilities':{'managed_enabled':False}}
        b.sync(p['token'],body)
        a=b.rewards.begin(d,'b1','child','reading');b.rewards.submit(d,'b1',a['attemptId'],{'declaration':'Done'});b.review_attempt(d,a['attemptId'],True)
        command=json.loads(b.sync(p['token'],body)['command_payload']);assert command['resumeSession'] is True
        body.update(boot_id='b2',state='WAITING_FOR_PARENT')
        next_command=json.loads(b.sync(p['token'],body)['command_payload'])
        assert next_command['grantId']==command['grantId'] and next_command['resumeSession'] is False
    finally:b.close()

def test_reward_does_not_resume_before_required_filter_is_ready(tmp_path):
    b=Bridge(tmp_path);p=b.pair(b.code);d=p['device_id']
    try:
        b.policies.put(d,{'type':'WEB_BLOCK','target':'example.test'})
        body={'protocol':3,'boot_id':'b1','remaining_ms':0,'approved':False,'state':'REWARD_PENDING',
              'capabilities':{'managed_enabled':False,'engine':{'internetProtection':'NOT_REQUIRED'}}}
        b.sync(p['token'],body)
        a=b.rewards.begin(d,'b1','child','reading');b.rewards.submit(d,'b1',a['attemptId'],{'declaration':'Done'});b.review_attempt(d,a['attemptId'],True)
        command=json.loads(b.sync(p['token'],body)['command_payload'])
        assert command['action']=='reward_grant' and command['resumeSession'] is False
    finally:b.close()

def test_tablet_profile_initialization_does_not_override_parent(tmp_path):
    b=Bridge(tmp_path);p=b.pair(b.code);d=p['device_id']
    try:
        body={'protocol':3,'boot_id':'b','remaining_ms':0,'approved':False,'policy_client':True,'child_info':{'name':'Initial','age':3}}
        b.sync(p['token'],body);assert b.policies.profile(d)[1]['name']=='Initial'
        catalog=b.task_api(p['token'],'/tasks',{'bootId':'b'})['tasks'];assert not any(t['id']=='math-5' for t in catalog)
        b.update_profile(d,{'name':'Parent choice','birthYear':2018});b.sync(p['token'],body)
        assert b.policies.profile(d)[1]['name']=='Parent choice'
    finally:b.close()

def test_approval_session_and_expiry_are_signed(tmp_path):
    from parent_console.control_protocol import validate_request
    b=Bridge(tmp_path);p=b.pair(b.code);now=int(time.time()*1000)
    request=dict(deviceId=p['device_id'],profileId='child',requestId='r',nonce='n',bootId='b',timestamp=now,sessionType='CHILD_SESSION',sessionId='s',expiry=now+300000)
    try:
        body={'protocol':3,'boot_id':'b','remaining_ms':60000,'approved':False,'approval_request':request,'capabilities':{'managed_enabled':False}}
        b.sync(p['token'],body);b.decide(p['device_id'],True)
        command=json.loads(b.sync(p['token'],body)['command_payload']);assert command['sessionId']=='s'
        with pytest.raises(ValueError):validate_request({**request,'expiry':now-1},p['device_id'],'b')
    finally:b.close()

def test_parent_initiated_unlock_has_new_scoped_session(tmp_path):
    b=Bridge(tmp_path);p=b.pair(b.code);d=p['device_id']
    try:
        body={'protocol':3,'boot_id':'boot','remaining_ms':60000,'approved':False,'state':'PAUSED_BY_PARENT','policy_client':True,'daily_budget_ms':60000,'profile_id':'child','capabilities':{'managed_enabled':False}}
        b.sync(p['token'],body);b.send_command(d,'open_device')
        with pytest.raises(ValueError):b.sync(p['token'],{**body,'profile_id':'other-child'})
        first=json.loads(b.sync(p['token'],body)['command_payload'])
        assert first['action']=='unlock_session' and first['profileId']=='child' and first['nonce'] and first['sessionId']
        assert json.loads(b.sync(p['token'],body)['command_payload'])==first
        body.update(ack=first['id'],command_result={'id':first['id'],'status':'SUCCESS','message':'applied'})
        b.sync(p['token'],body);b.send_command(d,'open_device')
        second=json.loads(b.sync(p['token'],body)['command_payload'])
        assert second['sessionId']!=first['sessionId'] and second['sequence']>first['sequence']
        body['boot_id']='new-boot';assert b.sync(p['token'],body)['command_payload'] is None
    finally:b.close()


def test_reward_cannot_resume_managed_session_without_recovery_evidence(tmp_path):
    b=Bridge(tmp_path);p=b.pair(b.code);d=p['device_id']
    try:
        body={'protocol':3,'boot_id':'boot','remaining_ms':0,'approved':False,'state':'REWARD_PENDING','capabilities':{'managed_enabled':True}}
        b.sync(p['token'],body)
        a=b.rewards.begin(d,'boot','child','reading');b.rewards.submit(d,'boot',a['attemptId'],{'declaration':'Done'});b.review_attempt(d,a['attemptId'],True)
        command=json.loads(b.sync(p['token'],body)['command_payload'])
        assert command['action']=='reward_grant' and command['resumeSession'] is False
    finally:b.close()

def test_lifecycle_metadata_is_scoped_and_old_records_remain_readable(store):
    stamp=int(time.time()*1000)
    old={'id':'old','type':'SESSION_STARTED','timestamp':stamp-1,'sessionId':'prior','payload':{}}
    new={'id':'new','deviceId':'family-device','type':'SESSION_EXPIRED','timestamp':stamp,'sessionId':'session-1','appVersion':'0.5.14-design.1','protocolVersion':3,'verification':'DEVICE_REPORTED','payload':{}}
    store.event('family-device',old)
    store.event('family-device',new)
    store.event('family-device',new)
    timeline=store.analytics('family-device')['timeline']
    assert len(timeline)==2
    assert timeline[0]['sessionId']=='session-1' and timeline[0]['verification']=='DEVICE_REPORTED'
    assert timeline[0]['appVersion']=='0.5.14-design.1' and timeline[0]['protocolVersion']==3
    assert timeline[1]['verification']=='UNAVAILABLE'
    assert store.analytics('other')['timeline']==[]
    with pytest.raises(ValueError):store.event('other',{**new,'id':'forged'})
    with pytest.raises(ValueError):store.event('family-device',{**new,'id':'forged','verification':'VERIFIED'})


def test_lifecycle_retry_is_deduplicated_and_acknowledged(tmp_path):
    b=Bridge(tmp_path);paired=b.pair(b.code);device=paired['device_id'];token=paired['token']
    try:
        event={'id':'event-1','deviceId':device,'type':'SESSION_STARTED','timestamp':int(time.time()*1000),'sessionId':'s','appVersion':'test','protocolVersion':3,'verification':'DEVICE_REPORTED','payload':{}}
        body={'protocol':3,'boot_id':'boot','remaining_ms':0,'approved':False,'policy_client':True,'events':[event]}
        assert b.sync(token,body)['event_ack']==['event-1']
        assert b.sync(token,body)['event_ack']==['event-1']
        assert len(b.policies.analytics(device)['timeline'])==1
    finally:b.close()
