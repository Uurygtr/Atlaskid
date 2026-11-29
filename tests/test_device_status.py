import pytest
from parent_console.device_status import validate_device_status
from parent_console.safety_center import safety_snapshot
from parent_console.lan_bridge import Bridge

@pytest.mark.parametrize('status',[{'battery_percent':-1},{'battery_percent':101},{'battery_percent':True},{'charging':1},{'network':[]},{'network':'wifi','network_validated':1},{'network':'none','network_validated':True},{'location':'secret'}])
def test_invalid_device_status_rejected(status):
    with pytest.raises(ValueError):validate_device_status(status)

def test_safety_status_freshness_and_unknown_values():
    state={'last_seen':1000,'device_status_received_at':999,'device_status':{'battery_percent':36,'charging':False,'network':'wifi','network_validated':False}}
    view=safety_snapshot(state,1001)
    assert view['battery']=='%36' and view['charging']=='Hayır'
    assert view['network']=='Wi-Fi · internet doğrulanmadı'
    state['device_status_received_at']=900
    view=safety_snapshot(state,1001)
    assert view['connection']=='Çevrimiçi' and view['battery']=='Cihazdan bildirilmedi'
    assert view['network']=='Cihazdan bildirilmedi'

def test_status_requires_pair_and_older_clients_do_not_refresh_its_timestamp(tmp_path):
    bridge=Bridge(tmp_path);pair=bridge.pair(bridge.code);token=pair['token'];device=pair['device_id']
    body={'remaining_ms':60000,'approved':False,'protocol':3,'boot_id':'test-boot','device_status':{'battery_percent':44,'charging':True,'network':'wifi','network_validated':True}}
    with pytest.raises(PermissionError):bridge.sync('wrong-token',body)
    bridge.sync(token,body);state=bridge.devices[device]
    assert state['device_status']['battery_percent']==44
    stamp=state['device_status_received_at']
    body.pop('device_status');bridge.sync(token,body)
    assert bridge.devices[device]['device_status_received_at']==stamp
    bridge.close()
