import pytest
from parent_console.lan_bridge import Bridge
from parent_console.call_registry import CallRegistry


def test_call_requires_explicit_child_acceptance_and_scoped_participants(tmp_path):
    b=Bridge(tmp_path);child=b.pair(b.code);b.renew();other=b.pair(b.code)
    try:
        for item in (child,other):b.sync(item['token'],{'remaining_ms':60000,'protocol':3,'boot_id':'boot','approved':False})
        parent=b.parent_api('','/parent/pair',{'code':b.parents.begin()})['token']
        second=b.parent_api('','/parent/pair',{'code':b.parents.begin()})['token']
        device=child['device_id'];body={'deviceId':device};peer={'bootId':'boot'}
        call=b.parent_api(parent,'/parent/call/start',{**body,'media':'video'})['call'];cid=call['id']
        assert call['state']=='ringing'
        sync=b.sync(child['token'],{'remaining_ms':60000,'protocol':3,'boot_id':'boot','approved':False})
        assert sync['incoming_call']['id']==cid
        with pytest.raises(ValueError):b.parent_api(parent,'/parent/call/signal',{**body,'callId':cid,'kind':'offer','payload':'sdp'})
        with pytest.raises(PermissionError):b.child_call_api(other['token'],'/child/call/decide',{**peer,'callId':cid,'accept':True})
        with pytest.raises(PermissionError):b.parent_api(second,'/parent/call/status',{**body,'callId':cid})
        with pytest.raises(ValueError):b.child_call_api(child['token'],'/child/call/decide',{**peer,'callId':cid,'accept':'yes'})
        assert b.child_call_api(child['token'],'/child/call/incoming',peer)['call']['id']==cid
        assert b.child_call_api(child['token'],'/child/call/decide',{**peer,'callId':cid,'accept':True})['call']['state']=='accepted'
        b.parent_api(parent,'/parent/call/signal',{**body,'callId':cid,'kind':'offer','payload':'offer-sdp'})
        child_status=b.child_call_api(child['token'],'/child/call/status',{**peer,'callId':cid,'after':0})['call']
        assert child_status['messages'][0]['payload']=='offer-sdp'
        b.child_call_api(child['token'],'/child/call/signal',{**peer,'callId':cid,'kind':'answer','payload':'answer-sdp'})
        assert b.parent_api(parent,'/parent/call/status',{**body,'callId':cid,'after':0})['call']['messages'][0]['payload']=='answer-sdp'
        with pytest.raises(PermissionError):b.parent_api(second,'/parent/call/end',{**body,'callId':cid})
        b.child_call_api(child['token'],'/child/call/end',{**peer,'callId':cid})
        assert b.parent_api(parent,'/parent/call/status',{**body,'callId':cid})['call']['state']=='ended'
        with pytest.raises(ValueError):b.parent_api(parent,'/parent/call/signal',{**body,'callId':cid,'kind':'candidate','payload':{'candidate':'x'}})
    finally:b.close()


def test_ringing_timeout_and_bounded_signaling():
    now=[1.0];calls=CallRegistry(now=lambda:now[0]);call=calls.create('d','p','audio');cid=call['id']
    with pytest.raises(ValueError):calls.create('d','p','video')
    now[0]+=61;assert calls.status(cid,'d','p',0)['state']=='expired'
    with pytest.raises(ValueError):calls.decide(cid,'d',True)
    nxt=calls.create('d','p','audio');calls.decide(nxt['id'],'d',True)
    for i in range(calls.MAX_MESSAGES):calls.signal(nxt['id'],'d','p','candidate',{'candidate':str(i)})
    with pytest.raises(ValueError):calls.signal(nxt['id'],'d','p','candidate',{'candidate':'overflow'})
    calls.end(nxt['id'],'d','p');assert not calls.status(nxt['id'],'d','p',0)['messages']
