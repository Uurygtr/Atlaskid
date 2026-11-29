import pytest
from parent_console.lan_bridge import Bridge
from parent_console.location_registry import LocationRegistry


def test_location_consent_scope_permission_freshness_and_deletion(tmp_path):
 b=Bridge(tmp_path);a=b.pair(b.code);b.renew();z=b.pair(b.code)
 try:
  for item in (a,z):b.sync(item['token'],{'remaining_ms':60000,'protocol':3,'boot_id':'boot','approved':False})
  token=b.parent_api('','/parent/pair',{'code':b.parents.begin()})['token'];device=a['device_id'];body={'deviceId':device};child={'bootId':'boot'}
  request=b.parent_api(token,'/parent/location/request',body)['request'];key=request['id']
  fix={'latitude':41.0,'longitude':29.0,'accuracy':50.,'timestamp':int(b.locations.wall()*1000),'permission':'coarse','source':'current'}
  with pytest.raises(ValueError):b.child_location_api(a['token'],'/child/location/submit',{**child,'requestId':key,'fix':fix})
  with pytest.raises(ValueError):b.child_location_api(z['token'],'/child/location/decide',{**child,'requestId':key,'accept':True})
  with pytest.raises(PermissionError):b.parent_api(a['token'],'/parent/location/status',body)
  assert b.sync(a['token'],{'remaining_ms':60000,'protocol':3,'boot_id':'boot','approved':False})['incoming_location']['id']==key
  b.child_location_api(a['token'],'/child/location/decide',{**child,'requestId':key,'accept':True})
  with pytest.raises(ValueError):b.child_location_api(a['token'],'/child/location/submit',{**child,'requestId':key,'fix':{**fix,'latitude':float('nan')}})
  b.child_location_api(a['token'],'/child/location/submit',{**child,'requestId':key,'fix':fix})
  data=b.parent_api(token,'/parent/location/status',body);assert data['status']=='current' and data['location']['accuracy']==50
  assert b.parent_api(token,'/parent/location/status',{'deviceId':z['device_id']})['location'] is None
  assert b.parent_api(token,'/parent/location/delete',body)['location'] is None
  with pytest.raises(ValueError):b.child_location_api(a['token'],'/child/location/submit',{**child,'requestId':key,'fix':fix})
 finally:b.close()


def test_location_expires_and_denial_is_visible():
 clock=[2000000.0];mono=[0.0];registry=LocationRegistry(lambda:clock[0],lambda:mono[0]);r=registry.request('a')
 registry.decide('a',r['id'],True);registry.fail('a',r['id'],'permission_denied');assert registry.status('a')['outcome']=='permission_denied'
 r=registry.request('a');registry.decide('a',r['id'],True)
 registry.submit('a',r['id'],{'latitude':1,'longitude':2,'accuracy':100,'timestamp':int(clock[0]*1000),'permission':'coarse','source':'current'})
 clock[0]+=301;assert registry.status('a')['status']=='stale'
 registry.set_retention('a',60);mono[0]+=61;assert registry.status('a')['location'] is None


def test_deleting_location_also_cancels_in_flight_consent():
 registry=LocationRegistry();request=registry.request('device');registry.decide('device',request['id'],True)
 registry.delete('device')
 with pytest.raises(ValueError):
  registry.submit('device',request['id'],{'latitude':1,'longitude':2,'accuracy':10,'timestamp':int(registry.wall()*1000),'permission':'fine','source':'current'})
 assert registry.status('device')['request'] is None
