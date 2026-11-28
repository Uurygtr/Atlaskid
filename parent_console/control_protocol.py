"""Version 3 control envelopes: device/boot scope, expiring requests, signed commands."""
import hashlib
import hmac
import json
import time

STATUSES = {'SUCCESS','UNSUPPORTED','PERMISSION_REQUIRED','DEVICE_OWNER_REQUIRED','ERROR'}

def text(value, name, limit=100):
    field=value.get(name)
    if not isinstance(field,str) or not 1<=len(field)<=limit:
        raise ValueError(f'Invalid {name}')
    return field

def validate_request(value, device_id, boot_id, now=None):
    if not isinstance(value,dict): raise ValueError('Request required')
    now=time.time() if now is None else now
    clean={k:text(value,k) for k in ('deviceId','profileId','bootId','requestId','nonce','sessionType')}
    if clean['deviceId']!=device_id or clean['bootId']!=boot_id or clean['sessionType']!='CHILD_SESSION':
        raise ValueError('Request scope mismatch')
    stamp=value.get('timestamp')
    if type(stamp) is not int or not now*1000-300000<=stamp<=now*1000+30000:raise ValueError('Request expired or clock incorrect')
    clean['timestamp']=stamp
    if 'sessionId' in value:
        clean['sessionId']=text(value,'sessionId')
        expiry=value.get('expiry')
        if type(expiry) is not int or not stamp<expiry<=stamp+300000 or expiry<now*1000:raise ValueError('Invalid session expiry')
        clean['expiry']=expiry
    return clean

def sign_command(command, token):
    if command is None:return {'command_payload':None,'command_mac':None}
    payload=json.dumps(command,separators=(',',':'),sort_keys=True,ensure_ascii=False)
    return {'command_payload':payload,'command_mac':hmac.new(token.encode(),payload.encode(),hashlib.sha256).hexdigest()}

def validate_result(value):
    if not isinstance(value,dict) or value.get('status') not in STATUSES:raise ValueError('Invalid command result')
    return {'id':text(value,'id'),'status':value['status'],'message':text(value,'message',1000)}
