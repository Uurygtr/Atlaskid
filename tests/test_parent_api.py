import time
import pytest
from parent_console.lan_bridge import Bridge

def test_parent_pair_scope_and_revocation(tmp_path):
    b=Bridge(tmp_path);child=b.pair(b.code);code=b.parents.begin()
    with pytest.raises(PermissionError):b.parent_api(child['token'],'/parent/devices',{})
    parent=b.parent_api('', '/parent/pair',{'code':code});token=parent['token']
    assert b.parent_api(token,'/parent/devices',{})['devices'][0]['id']==child['device_id']
    with pytest.raises(PermissionError):b.parent_api('', '/parent/pair',{'code':code})
    b.parent_api(token,'/parent/revoke',{})
    with pytest.raises(PermissionError):b.parent_api(token,'/parent/devices',{})
    b.close()

def test_parent_commands_and_task_scope(tmp_path):
    b=Bridge(tmp_path);child=b.pair(b.code);body={'remaining_ms':60000,'protocol':3,'boot_id':'boot','approved':False};b.sync(child['token'],body)
    parent=b.parent_api('','/parent/pair',{'code':b.parents.begin()});token=parent['token'];device=child['device_id']
    with pytest.raises(ValueError):b.parent_api(token,'/parent/time',{'deviceId':'other','minutes':10})
    task={'id':'p-1','title':'Okuma','category':'okuma','minutes':12,'maxRewardsPerDay':2}
    b.parent_api(token,'/parent/task/save',{'deviceId':device,'task':task})
    assert any(t['id']=='p-1' for t in b.parent_api(token,'/parent/tasks',{'deviceId':device})['tasks'])
    assert b.parent_api(token,'/parent/time',{'deviceId':device,'minutes':10})['status']=='queued'
    assert b.devices[device]['command']['action']=='set_time'
    b.close()

def test_parent_code_expiry(tmp_path):
    b=Bridge(tmp_path);code=b.parents.begin();b.parents.deadline=time.monotonic()-1
    with pytest.raises(PermissionError):b.parent_api('','/parent/pair',{'code':code})
    b.close()


def test_tablet_parent_recovery_requires_paired_token_and_is_single_use(tmp_path):
    b=Bridge(tmp_path)
    try:
        child=b.pair(b.code)
        with pytest.raises(PermissionError): b.issue_parent_recovery('invalid')
        code=b.issue_parent_recovery(child['token'])['code']
        assert len(code)==8 and code.isdigit()
        with pytest.raises(ValueError): b.issue_parent_recovery(child['token'])
        with pytest.raises(PermissionError): b.consume_parent_recovery('invalid')
        b.consume_parent_recovery(code)
        with pytest.raises(PermissionError): b.consume_parent_recovery(code)
    finally: b.close()

def test_tablet_parent_recovery_expires_and_limits_guesses(tmp_path):
    b=Bridge(tmp_path)
    try:
        child=b.pair(b.code);code=b.issue_parent_recovery(child['token'])['code']
        for _ in range(5):
            with pytest.raises(PermissionError): b.consume_parent_recovery('not-a-code')
        with pytest.raises(PermissionError): b.consume_parent_recovery(code)
        b._recovery_last_issue.clear();code=b.issue_parent_recovery(child['token'])['code']
        b._recovery['deadline']=time.monotonic()-1
        with pytest.raises(PermissionError): b.consume_parent_recovery(code)
    finally: b.close()


def test_recovery_updates_only_password_and_preserves_family(tmp_path):
    from unittest.mock import Mock, patch
    from parent_console.family import FamilyUI, FamilyStore
    b=Bridge(tmp_path/'lan')
    try:
        child=b.pair(b.code); code=b.issue_parent_recovery(child['token'])['code']
        path=tmp_path/'family.json'; ui=FamilyUI(Mock(),path)
        ui.store.data['tasks']=[{'id':'existing','title':'Korunan görev'}]
        ui.store.set_password('previous-secret')
        with patch('parent_console.family.simpledialog.askstring',side_effect=[code,'new-secret-123','new-secret-123']), patch('parent_console.family.messagebox.showinfo'):
            assert ui.recover_password(b)
        reloaded=FamilyStore(path)
        assert reloaded.verify('new-secret-123') and not reloaded.verify('previous-secret')
        assert reloaded.data['tasks']==[{'id':'existing','title':'Korunan görev'}]
        with pytest.raises(PermissionError): b.consume_parent_recovery(code)
    finally: b.close()

def test_parent_analytics_requires_parent_and_scopes_device(tmp_path):
    import time
    b=Bridge(tmp_path);child=b.pair(b.code);device=child['device_id']
    try:
        b.policies.event(device,{'id':'session','type':'SESSION_STARTED','timestamp':int(time.time()*1000),'sessionId':'s','payload':{}})
        with pytest.raises(PermissionError):b.parent_api(child['token'],'/parent/analytics',{'deviceId':device})
        token=b.parent_api('','/parent/pair',{'code':b.parents.begin()})['token']
        result=b.parent_api(token,'/parent/analytics',{'deviceId':device})
        assert result['timeline'][0]['type']=='SESSION_STARTED'
        assert 'payload' not in result['timeline'][0]
        with pytest.raises(ValueError):b.parent_api(token,'/parent/analytics',{'deviceId':'unknown'})
    finally:b.close()


def test_parent_learning_review_and_analytics_are_device_scoped(tmp_path):
    b=Bridge(tmp_path);first=b.pair(b.code);b.renew();second=b.pair(b.code)
    try:
        a,z=first['device_id'],second['device_id']
        token=b.parent_api('','/parent/pair',{'code':b.parents.begin()})['token']
        task={'id':'parent-review-task','title':'Kitap','category':'okuma','minutes':7,'validation':'parent'}
        b.parent_api(token,'/parent/task/save',{'deviceId':a,'task':task})
        attempt=b.rewards.begin(a,'boot','profile',task['id'])
        b.rewards.submit(a,'boot',attempt['attemptId'],{'declaration':'Tamamladım'})
        assert len(b.parent_api(token,'/parent/tasks',{'deviceId':a})['pending'])==1
        assert not b.parent_api(token,'/parent/tasks',{'deviceId':z})['pending']
        with pytest.raises(ValueError): b.parent_api(token,'/parent/task/review',{'deviceId':z,'attemptId':attempt['attemptId'],'approve':True})
        with pytest.raises(ValueError): b.parent_api(token,'/parent/task/review',{'deviceId':a,'attemptId':attempt['attemptId'],'approve':'true'})
        with pytest.raises(PermissionError): b.parent_api(first['token'],'/parent/task/review',{'deviceId':a,'attemptId':attempt['attemptId'],'approve':True})
        assert b.parent_api(token,'/parent/task/review',{'deviceId':a,'attemptId':attempt['attemptId'],'approve':True})['status']=='reviewed'
        with pytest.raises(ValueError): b.parent_api(token,'/parent/task/review',{'deviceId':a,'attemptId':attempt['attemptId'],'approve':True})
        report=b.parent_api(token,'/parent/analytics',{'deviceId':a})
        assert report['learning']['rewards'][0]['minutes']==7 and report['source']=='recorded'
        assert not b.parent_api(token,'/parent/analytics',{'deviceId':z})['learning']['rewards']
        assert b.parent_api(token,'/parent/reward/timezone',{'deviceId':a,'timezone':'Europe/Istanbul'})['status']=='saved'
        with pytest.raises(ValueError): b.parent_api(token,'/parent/reward/timezone',{'deviceId':a,'timezone':'invalid/zone'})
    finally:b.close()
