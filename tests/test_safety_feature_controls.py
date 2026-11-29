import pytest
from parent_console.lan_bridge import Bridge


def test_parent_feature_settings_apply_to_all_paths_and_stop_active_requests(tmp_path):
    b=Bridge(tmp_path);child=b.pair(b.code);device=child['device_id'];token=child['token']
    try:
        b.sync(token,{'remaining_ms':60000,'protocol':3,'boot_id':'boot','approved':False})
        parent=b.parent_api('','/parent/pair',{'code':b.parents.begin()})['token']
        body={'deviceId':device}
        assert b.parent_api(parent,'/parent/safety/features',body)['features']=={'audio':True,'video':True,'location':True,'directCall':False}
        call=b.parent_api(parent,'/parent/call/start',{**body,'media':'video'})['call']
        b.child_call_api(token,'/child/call/decide',{'bootId':'boot','callId':call['id'],'accept':True})
        request=b.parent_api(parent,'/parent/location/request',body)['request']
        features={'audio':True,'video':False,'location':False}
        assert b.parent_api(parent,'/parent/safety/features/save',{**body,'features':features})['features']=={**features,'directCall':False}
        assert b.parent_api(parent,'/parent/call/status',{**body,'callId':call['id']})['call']['state']=='ended'
        assert b.child_location_api(token,'/child/location/incoming',{'bootId':'boot'})['request'] is None
        with pytest.raises(ValueError):b.start_family_call(device,'local-window','video')
        with pytest.raises(ValueError):b.request_family_location(device)
        with pytest.raises(ValueError):b.child_location_api(token,'/child/location/decide',{'bootId':'boot','requestId':request['id'],'accept':True})
        assert b.start_family_call(device,'local-window','audio')['state']=='ringing'
        b.set_safety_features(device,{'audio':False,'video':True,'location':False})
        assert b.calls.incoming(device) is None
        with pytest.raises(ValueError):b.start_family_call(device,'local-window','audio')
        with pytest.raises(ValueError):b.start_family_call(device,'local-window','video')
        with pytest.raises(ValueError):b.set_safety_features(device,{'audio':True})
        with pytest.raises(PermissionError):b.parent_api('invalid','/parent/safety/features/save',{**body,'features':features})
    finally:b.close()
    again=Bridge(tmp_path)
    try: assert again.safety_features(device)=={'audio':False,'video':True,'location':False,'directCall':False}
    finally:again.close()


def test_daily_quota_is_checked_before_parent_approval_and_shown_on_both_parents(tmp_path):
    from parent_console.approval_safety import approval_block_reasons
    from windows_parent.app import family_snapshot
    import json, time
    state={'last_seen':time.time(),'protocol':3,'policy_client':True,'remaining_ms':3600000,'capabilities':{'managed_enabled':False}}
    assert any('Günlük toplam süre' in reason for reason in approval_block_reasons(state))
    state['daily_budget_ms']=0
    assert any('Günlük toplam ekran süresi' in reason for reason in approval_block_reasons(state))
    state['daily_budget_ms']=15*60000
    assert not approval_block_reasons(state)
    folder=tmp_path/'data'/'lan';folder.mkdir(parents=True)
    (folder/'devices.json').write_text(json.dumps({'device':state}),encoding='utf-8')
    assert family_snapshot(tmp_path)['devices'][0]['remainingMs']==15*60000
    b=Bridge(folder)
    try:
        parent=b.parent_api('','/parent/pair',{'code':b.parents.begin()})['token']
        assert b.parent_api(parent,'/parent/devices',{})['devices'][0]['remaining_ms']==15*60000
    finally:b.close()


def test_device_owner_without_new_quota_evidence_is_fail_closed():
    import time
    from parent_console.approval_safety import approval_block_reasons
    d={'last_seen':time.time(),'protocol':3,'capabilities':{'managed_enabled':False,'device_owner':'available'}}
    assert any('Günlük toplam süre' in reason for reason in approval_block_reasons(d))


def test_direct_call_is_off_by_default_scoped_and_stopped_when_disabled(tmp_path):
    b=Bridge(tmp_path);child=b.pair(b.code);d=child['device_id'];token=child['token']
    try:
        b.sync(token,{'remaining_ms':60000,'protocol':3,'boot_id':'boot','approved':False})
        p=b.parent_api('','/parent/pair',{'code':b.parents.begin()})['token'];body={'deviceId':d}
        call=b.parent_api(p,'/parent/call/start',{**body,'media':'video'})['call']
        assert call['direct'] is False
        with pytest.raises(ValueError):b.child_call_api(token,'/child/call/decide',{'bootId':'boot','callId':call['id'],'accept':True,'mode':'direct'})
        b.parent_api(p,'/parent/call/end',{**body,'callId':call['id']})
        b.set_safety_features(d,{'audio':True,'video':True,'location':True,'directCall':True})
        call=b.parent_api(p,'/parent/call/start',{**body,'media':'video'})['call']
        assert call['direct'] is True
        assert b.child_call_api(token,'/child/call/decide',{'bootId':'boot','callId':call['id'],'accept':True,'mode':'direct'})['call']['state']=='accepted'
        b.set_safety_features(d,{'audio':True,'video':True,'location':True,'directCall':False})
        assert b.parent_api(p,'/parent/call/status',{**body,'callId':call['id']})['call']['state']=='ended'
        with pytest.raises(ValueError):b.parent_api(p,'/parent/call/signal',{**body,'callId':call['id'],'kind':'offer','payload':'sdp'})
    finally:b.close()
