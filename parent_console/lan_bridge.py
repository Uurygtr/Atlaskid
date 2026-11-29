"""Authenticated local tablet bridge. Run with python -m parent_console.lan_bridge."""
from parent_console.approval_safety import approval_block_reasons
from parent_console.device_status import validate_device_status
from parent_console.paths import application_root
from parent_console.parent_api import ParentCredentials
from parent_console.call_registry import CallRegistry
from parent_console.location_registry import LocationRegistry
from parent_console.certificates import ensure_certificate
from parent_console.tablet_data import validate_telemetry, validate_education
import hashlib
import os
from parent_console.control_protocol import validate_request, validate_result, sign_command
from parent_console.reward_engine import RewardEngine
from parent_console.policy_store import PolicyStore
import json
import secrets
import socket
import ssl
import subprocess
import threading
import time
from datetime import datetime
from zoneinfo import ZoneInfo
from types import SimpleNamespace
from parent_console.family import FamilyUI
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
import tkinter as tk
from tkinter import ttk, messagebox

ROOT = application_root()
DATA = ROOT / 'data' / 'lan'


class Bridge:
    def __init__(self, folder):
        if os.environ.get("ATLASKID_TEST_MODE") == "1" and folder.resolve() == DATA.resolve():
            raise RuntimeError("Production store forbidden in test mode")
        self._parents = None
        self.calls = CallRegistry()
        self.locations = LocationRegistry()
        self._recovery = None
        self._recovery_last_issue = {}
        self._rewards = None
        self._policies = None
        self.folder = folder
        folder.mkdir(parents=True, exist_ok=True)
        self.lock = threading.RLock()
        self.changed = threading.Condition(self.lock)
        self.waiters = set()
        self.closed = False
        path = folder / 'devices.json'
        self.devices = json.loads(path.read_text()) if path.exists() else {}
        self.renew()

    def renew(self):
        self.code = secrets.token_hex(4).upper()
        self.expires = time.monotonic() + 300
        self.attempts = 0

    def save(self):
        temp = self.folder / 'devices.tmp'
        temp.write_text(json.dumps(self.devices), encoding='utf-8')
        temp.replace(self.folder / 'devices.json')
        with self.changed:self.changed.notify_all()

    def pair(self, code):
        with self.lock:
            self.attempts += 1
            if self.attempts > 10 or time.monotonic() > self.expires or not secrets.compare_digest(code, self.code):
                raise ValueError('Eşleştirme kodu geçersiz veya süresi dolmuş.')
            token, device = secrets.token_urlsafe(32), secrets.token_hex(12)
            self.devices[device] = {'hash': hashlib.sha256(token.encode()).hexdigest(), 'pending': False, 'remaining_ms': 3600000, 'approved': False, 'last_seen': 0, 'command': None}
            self.expires = 0
            self.save()
            return {'token': token, 'device_id': device}

    def issue_parent_recovery(self, token):
        # Only an already paired tablet can request a short-lived recovery code.
        if not isinstance(token, str) or not 1 <= len(token) <= 256:
            raise PermissionError('Tablet authorization required')
        with self.lock:
            digest = hashlib.sha256(token.encode()).hexdigest()
            device = next((key for key, item in self.devices.items() if secrets.compare_digest(item.get('hash', ''), digest)), None)
            if device is None:
                raise PermissionError('Tablet authorization required')
            now = time.monotonic()
            if now - self._recovery_last_issue.get(device, -1000) < 30:
                raise ValueError('Bir sonraki kod için 30 saniye bekleyin.')
            code = f'{secrets.randbelow(100000000):08d}'
            self._recovery = {'digest': hashlib.sha256(code.encode()).digest(), 'deadline': now + 180, 'attempts': 0}
            self._recovery_last_issue[device] = now
            return {'code': code, 'expiresIn': 180}

    def consume_parent_recovery(self, code):
        with self.lock:
            record = self._recovery
            if record is None or time.monotonic() >= record['deadline'] or record['attempts'] >= 5:
                self._recovery = None
                raise PermissionError('Kurtarma kodu geçersiz veya süresi dolmuş.')
            record['attempts'] += 1
            valid = isinstance(code, str) and len(code) == 8 and code.isascii() and code.isdigit() and secrets.compare_digest(hashlib.sha256(code.encode()).digest(), record['digest'])
            if not valid:
                if record['attempts'] >= 5: self._recovery = None
                raise PermissionError('Kurtarma kodu geçersiz veya süresi dolmuş.')
            self._recovery = None

    def sync(self, token, body):
        with self.lock:
            path = self.folder / 'devices.json'
            if path.exists():
                try:
                    disk_devices = json.loads(path.read_text(encoding='utf-8'))
                    if isinstance(disk_devices, dict): self.devices = disk_devices
                except (OSError, json.JSONDecodeError):
                    pass
            digest = hashlib.sha256(token.encode()).hexdigest()
            device_id = next((k for k,d in self.devices.items() if secrets.compare_digest(d['hash'], digest)), None)
            device = self.devices.get(device_id)
            if device is None:
                raise PermissionError('Eşleştirme gerekli.')
            remaining = body.get('remaining_ms')
            if type(remaining) is not int or not 0 <= remaining <= 86400000:
                raise ValueError('Geçersiz süre.')
            daily_budget=body.get('daily_budget_ms')
            if daily_budget is not None and (type(daily_budget) is not int or not 0<=daily_budget<=86400000):
                raise ValueError('Geçersiz günlük süre.')
            session_remaining=body.get('session_remaining_ms')
            if session_remaining is not None and (type(session_remaining) is not int or not 0<=session_remaining<=86400000):
                raise ValueError('Geçersiz oturum süresi.')
            telemetry = validate_telemetry(body['telemetry']) if 'telemetry' in body else None
            device_status = validate_device_status(body['device_status']) if 'device_status' in body else None
            education = validate_education(body['education']) if 'education' in body else None
            protocol = body.get('protocol', 1)
            today = datetime.now(ZoneInfo('Europe/Istanbul')).date().isoformat()
            # Existing families retain today's balance; do not fabricate a reset on migration.
            device.setdefault('allowance_day',today)
            if device.get('protocol') == 3 and protocol != 3: raise ValueError('Protocol downgrade rejected')
            if protocol == 3:
                boot = body.get('boot_id')
                if not isinstance(boot,str) or not 1 <= len(boot) <= 100: raise ValueError('Boot ID required')
                request_body = body.get('approval_request')
                checked_request = validate_request(request_body, device_id, boot) if request_body is not None else None
                candidate_profile = body.get('profile_id') if body.get('policy_client') is True else None
                if candidate_profile is not None and (not isinstance(candidate_profile,str) or not 1<=len(candidate_profile)<=100):
                    raise ValueError('Invalid profile identity')
                requested_profile = checked_request['profileId'] if checked_request else candidate_profile
                if requested_profile and device.get('profile_id') and requested_profile!=device['profile_id']:
                    raise ValueError('Profile identity changed; pair again')
                if checked_request and candidate_profile and checked_request['profileId']!=candidate_profile:
                    raise ValueError('Approval profile does not match device profile')
                result = validate_result(body['command_result']) if body.get('command_result') else None
                budget=device.get('remaining_ms',3600000)
                outstanding=device.get('command')
                if outstanding and result and result['id']==outstanding['id'] and result['status']=='SUCCESS' and body.get('ack')==outstanding['id']:
                    if outstanding['action'] in ('gift_minutes','reward_grant'):budget=min(86400000,budget+outstanding.get('minutes',0)*60000)
                    elif outstanding['action']=='set_time':budget=outstanding.get('minutes',0)*60000
                    if outstanding.get('dailyReset'):
                        device['allowance_day']=max(device.get('allowance_day',''),outstanding.get('allowanceDay',''))
                if remaining>budget:raise ValueError('Tablet cannot create its own time grant')
                caps = body.get('capabilities', {})
                if not isinstance(caps,dict) or len(caps)>20:raise ValueError('Invalid capabilities')
                if device.get('boot_id') != boot:
                    # A grant committed before reboot still has a durable client receipt.
                    # Reconcile delivery before discarding the old boot's command queue.
                    if outstanding and result and body.get('ack') == outstanding['id'] and result['id'] == outstanding['id']:
                        device['last_result'] = result
                        if outstanding['action'] == 'reward_grant' and result['status'] == 'SUCCESS':
                            self.rewards.ack(device_id, outstanding['grantId'])
                    device.update(boot_id=boot,command=None,pending=False,approval_request=None,sequence=0)
                device['protocol']=3
                device['capabilities']=caps
                device['state']=str(body.get('state','ERROR'))[:80]
                if checked_request:
                    device['profile_id']=checked_request['profileId']
                    if checked_request['requestId'] not in device.get('consumed_requests',[]):
                        device.update(approval_request=checked_request,request=checked_request['requestId'],pending=True)
                else: device.update(pending=False,approval_request=None)
                cmd=device.get('command')
                if cmd and cmd.get('expiresAt',0)<int(time.time()*1000):
                    device['last_result']={'id':cmd['id'],'status':'ERROR','message':'Komutun süresi doldu.'}
                    device['command']=None
                    # The tablet still presents this valid challenge, so the expired
                    # response was not acknowledged. Allow the parent to decide again;
                    # a fresh envelope has a new sequence and expiry.
                    if (cmd.get('action') in ('approve', 'reject') and checked_request
                            and cmd.get('requestId') == checked_request['requestId']):
                        request_id = checked_request['requestId']
                        device['consumed_requests'] = [x for x in device.get('consumed_requests', []) if x != request_id]
                        device.update(approval_request=checked_request, request=request_id, pending=True)
                if result and device.get('command') and result['id']==device['command']['id']:
                    device['last_result']=result
                    if device['command']['action']=='reward_grant' and result['status']=='SUCCESS':
                        self.rewards.ack(device_id,device['command']['grantId'])
            if device['command'] and body.get('ack') == device['command']['id'] and (protocol!=3 or (result and result['id']==device['command']['id'])):
                if device['command']['action'] == 'education_review':
                    device['education'] = None
                device['command'] = None
            device.update(remaining_ms=remaining, approved=bool(body.get('approved')), last_seen=time.time())
            if session_remaining is None:device.pop('session_remaining_ms',None)
            else:device['session_remaining_ms']=session_remaining
            if daily_budget is not None:device['daily_budget_ms']=daily_budget
            else:device.pop('daily_budget_ms',None)
            # A request has a stable identifier so a rejected request is not recreated by polling.
            request = body.get('request', '')
            if protocol != 3 and request and request != device.get('request'):
                device.update(request=request, pending=True)
            if device_status is not None:
                device['device_status']=device_status
                device['device_status_received_at']=time.time()
            if telemetry is not None:
                device['telemetry'] = telemetry
                self.policies.ingest_usage(device_id,telemetry)
            if body.get('policy_client') is True:
                device['policy_client']=True;device['app_version']=str(body.get('app_version',''))[:80]
                if 'profile_id' in body:
                    if not isinstance(body['profile_id'],str) or not 1<=len(body['profile_id'])<=100:raise ValueError('Invalid profile identity')
                    if device.get('profile_id') and device['profile_id']!=body['profile_id']:raise ValueError('Profile identity changed; pair again')
                    device['profile_id']=body['profile_id']
                info=body.get('child_info')
                if info is not None:
                    if not isinstance(info,dict) or not isinstance(info.get('name'),str) or len(info['name'])>100 or type(info.get('age')) is not int or not 3<=info['age']<=17:raise ValueError('Invalid initial child profile')
                    if self.policies.profile(device_id)[0]==0:
                        self.policies.set_profile(device_id,{'name':info['name'],'birthYear':time.localtime().tm_year-info['age']})
                if 'inventory' in body:
                    new=self.policies.ingest_inventory(device_id,body['inventory'])
                    if new:device['new_apps']=new
                events=body.get('events',[])
                if not isinstance(events,list) or len(events)>100:raise ValueError('Invalid events')
                for event in events:self.policies.event(device_id,event)
                device['policy_result']=body.get('policy_result')
            if education is not None and education['id'] != device.get('reviewed_education'):
                device['education'] = education
            device['protocol'] = protocol if protocol in (2,3) else 1
            device['vpn_ready'] = body.get('vpn_ready') is True
            internet = body.get('internet_state', 'unknown')
            device['internet_state'] = internet if internet in ('open','blocked','revoked','error','permission_required') else 'unknown'
            if protocol == 3 and not device['command']:
                if today>device['allowance_day']:
                    device['command']=self.envelope(device_id,'set_time',minutes=self.policies.profile(device_id)[1]['dailyMinutes'],dailyReset=True,allowanceDay=today)
                else:
                    grant=self.rewards.grant(device_id)
                    if grant:
                        attempt_boot=self.rewards.db.execute('SELECT boot FROM attempts WHERE id=?',(grant['attemptId'],)).fetchone()
                        try:
                            self.require_safe_approval(device, device_id)
                            safe_to_resume=True
                        except ValueError:
                            safe_to_resume=False
                        resume=bool(attempt_boot and attempt_boot[0]==device['boot_id'] and device.get('state') in ('TIME_EXPIRED','TASK_MODE','REWARD_PENDING') and safe_to_resume)
                        device['command']=self.envelope(device_id,'reward_grant',resumeSession=resume,**grant)
            self.save()
            reply=sign_command(device['command'],token) if protocol==3 else {'command': device['command']}
            if protocol==3 and body.get('policy_client') is True:
                snapshot=self.policies.snapshot(device_id)
                snapshot.update(bootId=device['boot_id'],issuedAt=int(time.time()*1000))
                signed=sign_command(snapshot,token)
                reply.update(policy_payload=signed['command_payload'],policy_mac=signed['command_mac'],event_ack=[e['id'] for e in body.get('events',[])])
            if protocol==3:
                reply['incoming_call']=self.calls.incoming(device_id)
                reply['incoming_location']=self.locations.incoming(device_id)
            return reply

    def require_safe_approval(self, device, device_id):
        # Shared fail-closed guard for all clients, including direct open_device.
        reasons = approval_block_reasons(device)
        now = int(time.time() * 1000)
        snapshot = self.policies.snapshot(device_id)
        policies = snapshot['policies']
        configured = any(p.get('enabled', True) and p.get('type', '').startswith('WEB_')
                       and (not p.get('expiresAt') or p['expiresAt'] >= now) for p in policies)
        engine = (device.get('capabilities') or {}).get('engine') or {}
        disabled = snapshot['profile'].get('webFilteringEnabled') is False
        if configured and disabled:
            result = device.get('policy_result') or {}
            # A stale or old tablet must not claim that the parent's new setting was applied.
            if not isinstance(engine, dict) or engine.get('internetProtection') != 'NOT_REQUIRED' or not isinstance(result, dict) or result.get('version') != snapshot['version']:
                reasons.append('FILTER_SETTING_NOT_SYNCED: İnternet filtreleme tercihi tablete henüz uygulanmadı.')
        elif configured and (not isinstance(engine, dict) or engine.get('internetProtection') != 'READY'):
            reason = 'REQUIRED_INTERNET_PROTECTION_UNAVAILABLE: Gerekli internet koruması doğrulanmadı.'
            if not any('REQUIRED_INTERNET_PROTECTION_UNAVAILABLE' in r for r in reasons): reasons.append(reason)
        if reasons:
            raise ValueError('Güvenli onay: ' + ' '.join(reasons))

    def decide(self, device_id, approved, session_minutes=None):
        with self.lock:
            device = self.devices[device_id]
            if approved:
                self.require_safe_approval(device, device_id)
                if device.get('state')=='CHILD_ACTIVE':raise ValueError('Etkin oturum varken yeni onay verilemez.')
                if session_minutes is not None:
                    if type(session_minutes) is not int or not 1<=session_minutes<=1440:raise ValueError('Geçersiz oturum süresi.')
                    if (device.get('capabilities') or {}).get('session_limit_v1') is not True:raise ValueError('Süreli onay için güncel tablet uygulaması gerekli.')
                    budget=device.get('daily_budget_ms');available=device.get('remaining_ms')
                    if type(budget) is not int or type(available) is not int or min(budget,available)<=0:raise ValueError('Kalan süre doğrulanamadı.')
            if not device['pending'] or device['command']:
                raise ValueError('Bekleyen talep yok veya önceki komut henüz alınmadı.')
            if device.get('protocol') == 3:
                request=validate_request(device.get('approval_request'),device_id,device['boot_id'])
                if request['requestId'] in device.get('consumed_requests',[]):raise ValueError('Already consumed')
                duration={'sessionLimitMs':min(session_minutes*60000,budget,available)} if approved and session_minutes is not None else {}
                device['command']=self.envelope(device_id,'approve' if approved else 'reject',**request,**duration)
                device['consumed_requests']=(device.get('consumed_requests',[])+[request['requestId']])[-1000:]
            else:
                raise ValueError('Güvenli onay için yeni APK gerekli.')
            device['pending'] = False
            self.save()

    def parent_request(self, device_id):
        with self.lock:
            device = self.devices[device_id]
            if device['command']:
                raise ValueError('Önceki komut henüz alınmadı.')
            device['command'] = self.envelope(device_id,'parent_request')
            self.save()

    def send_command(self, device_id, action, minutes=0):
        allowed = {'open_device','pause_lock','gift_minutes','cut_internet','open_child_app','limit_apps','close_tablet','show_location','restore_internet','education_mode','screen_lock','reboot','shutdown','set_time'}
        if action not in allowed or type(minutes) is not int or not 0 <= minutes <= 1440: raise ValueError('Geçersiz ebeveyn komutu.')
        with self.lock:
            device = self.devices[device_id]
            if device['command']: raise ValueError('Önceki komut henüz alınmadı.')
            if action == 'pause_lock' and device.get('capabilities', {}).get('managed_enabled') is not False:
                if device.get('state') != 'CHILD_ACTIVE':raise ValueError('Durdurulacak etkin oturum doğrulanmadı.')
                reasons = approval_block_reasons(device, expected_locked=False)
                if reasons:raise ValueError('Güvenli oturum sonlandırma: ' + ' '.join(reasons))
            if action=='open_device':
                self.require_safe_approval(device, device_id)
                if device.get('protocol') != 3:raise ValueError('Güvenli onay için yeni APK gerekli.')
                if device.get('pending'):self.decide(device_id,True)
                elif device.get('policy_client') and device.get('profile_id'):
                    if time.time()-device.get('last_seen',0)>20:raise ValueError('Tablet offline')
                    device['command']=self.envelope(device_id,'unlock_session',profileId=device['profile_id'],sessionId=secrets.token_hex(16))
                    self.save()
                else:raise ValueError('Açma talebi veya güncel APK gerekli.')
                return
            device['command'] = self.envelope(device_id,action,minutes=minutes)
            self.save()


    @property
    def parents(self):
        if self._parents is None:self._parents=ParentCredentials(self.folder/'parents.sqlite3')
        return self._parents

    def safety_features(self, device):
        if device not in self.devices: raise ValueError('Unknown device')
        saved=self.devices[device].get('safety_features',{})
        return {**{name: saved.get(name,True) is True for name in ('audio','video','location')},'directCall':saved.get('directCall',False) is True}

    def set_safety_features(self, device, features):
        with self.lock:
            if not isinstance(features,dict) or not {'audio','video','location'}<=set(features) or set(features)-{'audio','video','location','directCall'} or any(type(v) is not bool for v in features.values()):
                raise ValueError('Geçerli özellik ayarları gerekli.')
            previous=self.safety_features(device)
            features={**previous,**features}
            self.devices[device]['safety_features']=dict(features)
            if previous['directCall'] and not features['directCall']: self.calls.disable(device)
            if not features['audio']: self.calls.disable(device)
            elif not features['video']: self.calls.disable(device,'video')
            if not features['location']: self.locations.delete(device)
            self.save()
            return self.safety_features(device)

    def start_family_call(self, device, parent, media):
        with self.lock:
            settings=self.safety_features(device);state=self.devices[device]
            if media not in ('audio','video'): raise ValueError('Geçersiz görüşme türü.')
            if not settings['audio'] or (media=='video' and not settings['video']): raise ValueError('Görüşme özelliği ebeveyn tarafından kapatıldı.')
            if state.get('protocol')!=3 or not 0<=time.time()-state.get('last_seen',0)<=20: raise ValueError('Tablet çevrimdışı.')
            return self.calls.create(device,parent,media,direct=settings['directCall'])

    def request_family_location(self, device):
        with self.lock:
            if not self.safety_features(device)['location']: raise ValueError('Konum paylaşımı ebeveyn tarafından kapatıldı.')
            state=self.devices[device]
            if state.get('protocol')!=3 or not 0<=time.time()-state.get('last_seen',0)<=20: raise ValueError('Tablet çevrimdışı.')
            return self.locations.request(device)

    def parent_api(self,token,route,body):
        with self.lock:
            if route=='/parent/pair':return self.parents.pair(body.get('code'))
            parent=self.parents.require(token)
            if route=='/parent/devices':
                def shown(d):
                    values=[d.get('remaining_ms'),d.get('daily_budget_ms')]
                    if d.get('state')=='CHILD_ACTIVE':values.append(d.get('session_remaining_ms'))
                    values=[v for v in values if type(v) is int and v>=0]
                    return min(values) if values else None
                return {'devices':[{'id':key,'state':d.get('state'),'remaining_ms':shown(d),'last_seen':d.get('last_seen'),'pending':bool(d.get('pending')),'device_status':d.get('device_status'),'device_status_received_at':d.get('device_status_received_at')} for key,d in self.devices.items()]}
            if route=='/parent/revoke':self.parents.revoke(parent);return {'status':'revoked'}
            device=body.get('deviceId')
            if not isinstance(device,str) or device not in self.devices:raise ValueError('Unknown device')
            if route=='/parent/safety/features':return {'features':self.safety_features(device)}
            if route=='/parent/safety/features/save':return {'features':self.set_safety_features(device,body.get('features'))}
            if route=='/parent/location/request':return {'request':self.request_family_location(device)}
            if route=='/parent/location/status':return self.locations.status(device)
            if route=='/parent/location/retention':return self.locations.set_retention(device,body.get('seconds'))
            if route=='/parent/location/delete':return self.locations.delete(device)
            if route=='/parent/call/start':return {'call':self.start_family_call(device,parent,body.get('media'))}
            if route=='/parent/call/status':return {'call':self.calls.status(body.get('callId'),device,parent,body.get('after',0))}
            if route=='/parent/call/signal':return self.calls.signal(body.get('callId'),device,parent,body.get('kind'),body.get('payload'))
            if route=='/parent/call/end':return {'call':self.calls.end(body.get('callId'),device,parent)}
            if route=='/parent/decision':
                if type(body.get('approve')) is not bool:raise ValueError('Decision required')
                self.decide(device,body['approve'],body.get('sessionMinutes') if body['approve'] else None);return {'status':'queued'}
            if route=='/parent/time':
                self.send_command(device,'set_time',body.get('minutes'));return {'status':'queued'}
            if route=='/parent/pause':
                self.send_command(device,'pause_lock');return {'status':'queued'}
            if route=='/parent/analytics':
                data=self.policies.analytics(device)
                return {'daily':data['daily'],'apps':data['apps'],'usageDay':data['usageDay'],
                        'timeline':data['timeline'],'limitations':data['limitations'],
                        'learning':self.rewards.analytics(device), 'source':'recorded'}
            if route=='/parent/tasks':
                return {'tasks':self.rewards.catalog(device,True),'progress':self.rewards.progress(device),
                        'pending':self.rewards.pending(device),'history':self.rewards.history(device),'timezone':self.rewards.reward_timezone(device)}
            if route=='/parent/task/review':
                attempt=body.get('attemptId');approved=body.get('approve')
                if not isinstance(attempt,str) or not 1<=len(attempt)<=100 or type(approved) is not bool:raise ValueError('Valid review required')
                self.rewards.decide(device,attempt,approved);return {'status':'reviewed'}
            if route=='/parent/reward/timezone':
                self.rewards.set_reward_timezone(device,body.get('timezone'));return {'status':'saved'}
            if route=='/parent/task/save':
                task=body.get('task')
                if not isinstance(task,dict) or not isinstance(task.get('id'),str) or not 1<=len(task['id'])<=100:raise ValueError('Task ID required')
                return {'task':self.rewards.configure(device,task)}
            raise ValueError('Unknown parent route')

    @property
    def rewards(self):
        if self._rewards is None:self._rewards=RewardEngine(self.folder/'rewards.sqlite3')
        return self._rewards

    @property
    def policies(self):
        if self._policies is None:self._policies=PolicyStore(self.folder/'management.sqlite3')
        return self._policies

    def update_policy(self,device,policy):
        with self.changed:
            if device not in self.devices:raise ValueError('Unknown device')
            result=self.policies.put(device,policy)
            self.changed.notify_all()
            return result

    def update_profile(self,device,profile):
        with self.changed:
            if device not in self.devices:raise ValueError('Unknown device')
            self.policies.set_profile(device,profile);self.changed.notify_all()

    def wait_event(self,token,body,timeout=20):
        # Authenticated long-poll: change notifications wake immediately, not on a polling interval.
        with self.changed:
            digest=hashlib.sha256(token.encode()).hexdigest()
            device=next((k for k,d in self.devices.items() if secrets.compare_digest(d['hash'],digest)),None)
            if device is None:raise PermissionError('Pairing required')
            if device in self.waiters:raise ValueError('One event connection per device')
            version=body.get('version',-1)
            if type(version) is not int:raise ValueError('Invalid version')
            self.waiters.add(device)
            try:
                self.changed.wait_for(lambda:self.closed or self.policies.profile(device)[0]>version or bool(self.devices[device].get('command')),timeout)
                if self.closed:raise RuntimeError('Service stopping')
                return {'event':'SYNC_REQUIRED','version':self.policies.profile(device)[0]}
            finally:self.waiters.discard(device)

    def close(self):
        with self.changed:
            self.closed=True;self.changed.notify_all()
            if self._parents is not None:self._parents.close();self._parents=None
            if self._rewards is not None:self._rewards.db.close();self._rewards=None
            if self._policies is not None:self._policies.db.close();self._policies=None

    def envelope(self,device_id,action,**extra):
        device=self.devices[device_id]
        if device.get('protocol')!=3:
            if action in ('approve','open_device','set_time','limit_apps','screen_lock','reboot','shutdown','gift_minutes'):
                raise ValueError('Bu işlem için güvenli protokollü yeni APK gerekli.')
            return {'id':secrets.token_hex(16),'action':action,**extra}
        device['sequence']=device.get('sequence',0)+1
        now=int(time.time()*1000)
        key=secrets.token_hex(16)
        return {**extra,'id':key,'nonce':extra.get('nonce') or secrets.token_hex(16),'requestId':extra.get('requestId') or key,'profileId':extra.get('profileId') or device.get('profile_id',''),'action':action,'deviceId':device_id,'bootId':device['boot_id'],
                'sequence':device['sequence'],'issuedAt':now,'expiresAt':now+60000}

    def child_location_api(self,token,route,body):
        with self.lock:
            if not isinstance(token,str) or len(token)>256:raise PermissionError('Pairing required')
            digest=hashlib.sha256(token.encode()).hexdigest()
            device=next((key for key,d in self.devices.items() if secrets.compare_digest(d['hash'],digest)),None)
            if device is None:raise PermissionError('Pairing required')
            if self.devices[device].get('protocol')!=3 or self.devices[device].get('boot_id')!=body.get('bootId'):raise ValueError('Boot handshake required')
            if route=='/child/location/incoming':return {'request':self.locations.incoming(device)}
            if route=='/child/location/decide':return self.locations.decide(device,body.get('requestId'),body.get('accept'))
            if route=='/child/location/submit':return self.locations.submit(device,body.get('requestId'),body.get('fix'))
            if route=='/child/location/fail':return self.locations.fail(device,body.get('requestId'),body.get('reason'))
            raise ValueError('Unknown location route')

    def child_call_api(self,token,route,body):
        with self.lock:
            if not isinstance(token,str) or len(token)>256:raise PermissionError('Pairing required')
            digest=hashlib.sha256(token.encode()).hexdigest()
            device=next((key for key,d in self.devices.items() if secrets.compare_digest(d['hash'],digest)),None)
            if device is None:raise PermissionError('Pairing required')
            if self.devices[device].get('protocol')!=3 or self.devices[device].get('boot_id')!=body.get('bootId'):raise ValueError('Boot handshake required')
            if route=='/child/call/incoming':return {'call':self.calls.incoming(device)}
            if route=='/child/call/decide':return {'call':self.calls.decide(body.get('callId'),device,body.get('accept'),body.get('mode','manual'))}
            if route=='/child/call/status':return {'call':self.calls.status(body.get('callId'),device,None,body.get('after',0))}
            if route=='/child/call/signal':return self.calls.signal(body.get('callId'),device,None,body.get('kind'),body.get('payload'))
            if route=='/child/call/end':return {'call':self.calls.end(body.get('callId'),device)}
            raise ValueError('Unknown child call route')

    def task_api(self,token,route,body):
        with self.lock:
            digest=hashlib.sha256(token.encode()).hexdigest()
            device_id=next((k for k,d in self.devices.items() if secrets.compare_digest(d['hash'],digest)),None)
            if device_id is None:raise PermissionError('Pairing required')
            device=self.devices[device_id]
            if device.get('protocol')!=3 or device.get('boot_id')!=body.get('bootId'):raise ValueError('Boot handshake required')
            year=self.policies.profile(device_id)[1].get('birthYear')
            age=time.localtime().tm_year-year if year is not None else None
            catalog=[t for t in self.rewards.catalog(device_id) if age is None or t.get('min_age',3)<=age<=t.get('max_age',17)]
            if route=='/tasks':
                statuses=self.rewards.task_statuses(device_id)
                return {'tasks':[{**t,'attemptStatus':statuses.get(t['id'],'ASSIGNED')} for t in catalog],'progress':self.rewards.progress(device_id),'latestAttempt':self.rewards.latest(device_id)}
            if route=='/attempts':
                profile=body.get('profileId')
                if not isinstance(profile,str) or not 1<=len(profile)<=100:raise ValueError('Profile required')
                if not any(t['id']==body.get('taskId') for t in catalog):raise ValueError('Task not available for this profile')
                return self.rewards.begin(device_id,device['boot_id'],profile,body.get('taskId'))
            if route=='/attempts/submit':return self.rewards.submit(device_id,device['boot_id'],body.get('attemptId'),body.get('answers'))
            raise ValueError('Unknown task route')

    def review_attempt(self,device_id,attempt_id,approved):
        with self.changed:
            self.rewards.decide(device_id,attempt_id,approved);self.changed.notify_all()

    def review_education(self, device_id, approved):
        with self.lock:
            device = self.devices[device_id]
            submission = device.get('education')
            if not submission or device.get('command') or submission['id'] == device.get('reviewed_education'):
                raise ValueError('Bekleyen yeni çalışma yok veya komut bekleniyor.')
            device['command'] = {'id': secrets.token_hex(16), 'action': 'education_review', 'minutes': 15 if approved else 0}
            device['reviewed_education'] = submission['id']
            self.save()


def handler_for(bridge):
    class Handler(BaseHTTPRequestHandler):
        def log_message(self, *_):
            pass

        def do_POST(self):
            self.connection.settimeout(10)
            try:
                length = int(self.headers.get('Content-Length', '0'))
                if not 0 < length <= 524288:
                    raise ValueError('Geçersiz istek.')
                body = json.loads(self.rfile.read(length))
                if not isinstance(body, dict):
                    raise ValueError('JSON object required.')
                if self.path == '/tablet/parent-recovery':
                    reply=bridge.issue_parent_recovery(self.headers.get('Authorization','').removeprefix('Bearer '))
                elif self.path.startswith('/child/location/'):
                    reply=bridge.child_location_api(self.headers.get('Authorization','').removeprefix('Bearer '),self.path,body)
                elif self.path.startswith('/child/call/'):
                    reply=bridge.child_call_api(self.headers.get('Authorization','').removeprefix('Bearer '),self.path,body)
                elif self.path.startswith('/parent/'):
                    reply=bridge.parent_api(self.headers.get('Authorization','').removeprefix('Bearer '),self.path,body)
                elif self.path == '/pair':
                    reply = bridge.pair(str(body.get('code', '')))
                elif self.path == '/sync':
                    reply = bridge.sync(self.headers.get('Authorization', '').removeprefix('Bearer '), body)
                elif self.path == '/events':
                    reply=bridge.wait_event(self.headers.get('Authorization','').removeprefix('Bearer '),body)
                elif self.path in ('/tasks','/attempts','/attempts/submit'):
                    reply=bridge.task_api(self.headers.get('Authorization','').removeprefix('Bearer '),self.path,body)
                else:
                    self.send_error(404)
                    return
                status = 200
            except PermissionError:
                status, reply = 401, {'error': 'Eşleştirme gerekli.'}
            except (ValueError, TypeError, KeyError):
                status, reply = 400, {'error': 'İstek veya eşleştirme kodu geçersiz.'}
            data = json.dumps(reply).encode()
            self.send_response(status)
            self.send_header('Content-Type', 'application/json')
            self.send_header('Content-Length', str(len(data)))
            self.end_headers()
            self.wfile.write(data)
    return Handler

class ExclusiveHTTPServer(ThreadingHTTPServer):
    # Windows SO_REUSEADDR can give two panels the same listening port.
    allow_reuse_address = False
    allow_reuse_port = False

    def server_bind(self):
        if hasattr(socket, 'SO_EXCLUSIVEADDRUSE'):
            self.socket.setsockopt(socket.SOL_SOCKET, socket.SO_EXCLUSIVEADDRUSE, 1)
        super().server_bind()

    def get_request(self):
        connection,address=super().get_request()
        connection.settimeout(10)
        try:
            # Defer TLS negotiation to the per-request worker. A stalled TLS client must
            # not occupy the only accept loop and disconnect every managed tablet.
            return self.tls_context.wrap_socket(connection,server_side=True,do_handshake_on_connect=False),address
        except Exception:connection.close();raise


def start_lan_server(bridge, port=8765, *, tls_folder=None):
    if os.environ.get("ATLASKID_TEST_MODE") == "1":raise RuntimeError("Real listener forbidden in tests")
    certificate_folder = Path(tls_folder) if tls_folder is not None else DATA
    cert, key = certificate_folder / 'cert.pem', certificate_folder / 'key.pem'
    ensure_certificate(cert,key)
    server = ExclusiveHTTPServer(('0.0.0.0', port), handler_for(bridge))
    tls = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER); tls.minimum_version = ssl.TLSVersion.TLSv1_2; tls.load_cert_chain(cert, key)
    server.tls_context = tls
    threading.Thread(target=server.serve_forever, daemon=True).start()
    # UDP discovery keeps the tablet independent from the PC's changing Wi-Fi IP.
    discovery_stop = threading.Event()
    server.discovery_stop = discovery_stop
    fingerprint = hashlib.sha256(ssl.PEM_cert_to_DER_cert(cert.read_text(encoding='utf-8'))).hexdigest()
    def discover():
        sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        sock.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
        sock.setsockopt(socket.SOL_SOCKET, socket.SO_BROADCAST, 1)
        sock.bind(('0.0.0.0', 8766)); sock.settimeout(1.0)
        while not discovery_stop.is_set():
            try:
                data, addr = sock.recvfrom(128)
                if data == b'ATLASKID_DISCOVER':
                    probe = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
                    try:
                        probe.connect((addr[0], addr[1])); local_ip = probe.getsockname()[0]
                    finally:
                        probe.close()
                    reply = json.dumps({'url': f'https://{local_ip}:8765', 'pin': fingerprint}).encode()
                    sock.sendto(reply, addr)
            except socket.timeout:
                continue
            except OSError:
                break
        sock.close()
    threading.Thread(target=discover, daemon=True).start()
    return server


def main():
    window = tk.Tk()
    window.title('AtlasKid · Gerçek tablet bağlantısı')
    window.geometry('850x550')
    # Temporary development mode: parent panel opens without a password during LAN testing.
    family = FamilyUI(SimpleNamespace(window=window), ROOT / 'data' / 'family.json')
    bridge = Bridge(DATA)
    cert, key = DATA / 'cert.pem', DATA / 'key.pem'
    ensure_certificate(cert,key)
    fingerprint = hashlib.sha256(ssl.PEM_cert_to_DER_cert(cert.read_text())).hexdigest()
    def current_addresses():
        return sorted({i[4][0] for i in socket.getaddrinfo(socket.gethostname(), None, socket.AF_INET) if not i[4][0].startswith('127.')})
    addresses = current_addresses()
    server = ThreadingHTTPServer(('0.0.0.0', 8765), handler_for(bridge))
    tls = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
    tls.minimum_version = ssl.TLSVersion.TLSv1_2
    tls.load_cert_chain(cert, key)
    server.socket = tls.wrap_socket(server.socket, server_side=True)
    threading.Thread(target=server.serve_forever, daemon=True).start()
    box = ttk.Frame(window, padding=20)
    box.pack(fill='both', expand=True)
    ttk.Label(box, text='Tablet bağlantısı', font=('Segoe UI', 22, 'bold')).pack(anchor='w')
    ttk.Label(box, text='Tablet: Ebeveyn ayarları → PC ile eşleştir. Bu pencere açık kalmalı.').pack(anchor='w', pady=10)
    details = tk.Text(box, height=5, wrap='word')
    details.pack(fill='x')
    def show_code():
        nonlocal addresses
        addresses = current_addresses()
        details.delete('1.0', 'end')
        details.insert('end', '\n'.join(f'https://{ip}:8765' for ip in addresses) + '\nSertifika SHA-256: ' + fingerprint + '\n5 dakikalık tek kullanımlık kod: ' + bridge.code)
        details.insert('end', '\nAndroid Studio emülatörü: https://10.0.2.2:8765')
    show_code()
    def renew():
        with bridge.lock:
            bridge.renew()
        show_code()
    ttk.Button(box, text='Yeni eşleştirme kodu', command=renew).pack(anchor='w', pady=8)
    tree = ttk.Treeview(box, columns=('status', 'time', 'request'), show='tree headings')
    tree.heading('#0', text='Tablet')
    for col, label in [('status', 'Bağlantı'), ('time', 'Kalan dakika'), ('request', 'Talep / komut')]:
        tree.heading(col, text=label)
    tree.pack(fill='both', expand=True)
    def decide(approved):
        if tree.selection():
            try:
                bridge.decide(tree.selection()[0], approved)
            except ValueError as error:
                messagebox.showerror('Talep', str(error))
    ttk.Button(box, text='Seçili talebi onayla', command=lambda: decide(True)).pack(side='left', pady=10)
    ttk.Button(box, text='Reddet', command=lambda: decide(False)).pack(side='left', padx=10)
    def parent_request():
        if tree.selection():
            try: bridge.parent_request(tree.selection()[0])
            except ValueError as error: messagebox.showerror('Tablet isteği', str(error))
    ttk.Button(box, text='Tablete açma isteği gönder', command=parent_request).pack(side='left', padx=10)
    def command(action, minutes=0):
        if tree.selection():
            try: bridge.send_command(tree.selection()[0], action, minutes)
            except ValueError as error: messagebox.showerror('Tablet komutu', str(error))
    ttk.Button(box, text='Cihazı aç', command=lambda: command('open_device')).pack(side='left', padx=10)
    ttk.Button(box, text='Mola / kilitle', command=lambda: command('pause_lock')).pack(side='left', padx=10)
    ttk.Button(box, text='+15 dk hediye', command=lambda: command('gift_minutes', 15)).pack(side='left', padx=10)
    def refresh():
        with bridge.lock:
            for device_id, d in bridge.devices.items():
                values = ('Çevrimiçi' if time.time() - d['last_seen'] < 20 else 'Çevrimdışı', round(d['remaining_ms']/60000, 1), 'Komut bekliyor' if d['command'] else 'Açma talebi' if d['pending'] else '—')
                if tree.exists(device_id):
                    tree.item(device_id, values=values)
                else:
                    tree.insert('', 'end', iid=device_id, text=device_id[:8], values=values)
        window.after(2000, refresh)
    refresh()
    window.mainloop()
    server.shutdown()
    server.server_close()


if __name__ == '__main__':
    main()
