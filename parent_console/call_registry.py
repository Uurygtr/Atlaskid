"""Ephemeral, authenticated signaling state for explicit-consent LAN calls.

This module transports WebRTC signaling only. It never captures, forwards or
records media; peers must use WebRTC's encrypted DTLS-SRTP transport.
"""
import secrets
import time


class CallRegistry:
    RING_SECONDS = 60
    CALL_SECONDS = 30 * 60
    MAX_MESSAGES = 256

    def __init__(self, now=time.monotonic):
        self._now = now
        self._calls = {}

    def _expire(self):
        now = self._now()
        for call in self._calls.values():
            if call['state'] in ('ringing', 'accepted') and now >= call['deadline']:
                call['state'] = 'expired'
                call['messages'].clear()
        # Bounded memory and no durable call history or media content.
        for key in list(self._calls):
            if self._calls[key]['state'] in ('ended', 'declined', 'expired') and now - self._calls[key]['created'] > self.CALL_SECONDS + self.RING_SECONDS:
                del self._calls[key]

    def create(self, device, parent, media, direct=False):
        self._expire()
        if type(direct) is not bool: raise ValueError('Invalid direct call setting')
        if media not in ('audio', 'video'):
            raise ValueError('Invalid call type')
        if any(c['device']==device and c['state'] in ('ringing','accepted') for c in self._calls.values()):
            raise ValueError('A call is already in progress for this tablet')
        now = self._now();key = secrets.token_urlsafe(24)
        self._calls[key] = {'id':key,'device':device,'parent':parent,'media':media,
                            'state':'ringing','direct':direct,'created':now,'deadline':now+self.RING_SECONDS,
                            'sequence':0,'messages':[]}
        return self._public(self._calls[key])

    @staticmethod
    def _public(call):
        return {k:call[k] for k in ('id','media','state','direct')}

    def _get(self, call_id, device, parent=None):
        self._expire()
        if not isinstance(call_id,str) or len(call_id)>100:raise ValueError('Invalid call')
        call=self._calls.get(call_id)
        if call is None or call['device']!=device or (parent is not None and call['parent']!=parent):
            raise PermissionError('Call not available')
        return call

    def disable(self, device, media=None):
        """End affected calls when a parent disables a feature."""
        for call in self._calls.values():
            if call['device']==device and call['state'] in ('ringing','accepted') and (media is None or call['media']==media):
                call['state']='ended'
                call['messages'].clear()

    def incoming(self, device):
        self._expire()
        call=next((c for c in self._calls.values() if c['device']==device and c['state'] in ('ringing','accepted')),None)
        return self._public(call) if call else None

    def decide(self, call_id, device, accept, mode="manual"):
        if type(accept) is not bool:raise ValueError('Explicit decision required')
        call=self._get(call_id,device)
        if call['state']!='ringing':raise ValueError('Call is no longer ringing')
        if mode not in ('manual','direct') or (mode=='direct' and (not accept or not call['direct'])):raise ValueError('Direct call is not enabled')
        call['state']='accepted' if accept else 'declined'
        call['deadline']=self._now()+self.CALL_SECONDS
        return self._public(call)

    def status(self, call_id, device, parent, after):
        if type(after) is not int or after<0:raise ValueError('Invalid message cursor')
        call=self._get(call_id,device,parent)
        recipient='parent' if parent is not None else 'child'
        messages=[m for m in call['messages'] if m['to']==recipient and m['sequence']>after]
        return {**self._public(call),'messages':messages}

    def signal(self, call_id, device, parent, kind, payload):
        call=self._get(call_id,device,parent)
        if call['state']!='accepted':raise ValueError('The receiving device must accept the call first')
        sender='parent' if parent is not None else 'child'
        if kind in ('offer','answer'):
            if (kind=='offer')!=(sender=='parent') or not isinstance(payload,str) or not 1<=len(payload)<=48000:
                raise ValueError('Invalid session description')
        elif kind=='candidate':
            if not isinstance(payload,dict) or set(payload)-{'candidate','sdpMid','sdpMLineIndex'}:
                raise ValueError('Invalid ICE candidate')
            if not isinstance(payload.get('candidate'),str) or not 1<=len(payload['candidate'])<=4096:
                raise ValueError('Invalid ICE candidate')
            mid=payload.get('sdpMid');line=payload.get('sdpMLineIndex')
            if mid is not None and (not isinstance(mid,str) or len(mid)>100):raise ValueError('Invalid ICE media ID')
            if line is not None and (type(line) is not int or not 0<=line<=255):raise ValueError('Invalid ICE line')
        else:raise ValueError('Invalid signaling message')
        if len(call['messages'])>=self.MAX_MESSAGES:raise ValueError('Signaling limit reached')
        call['sequence']+=1
        call['messages'].append({'sequence':call['sequence'],'to':'child' if sender=='parent' else 'parent','kind':kind,'payload':payload})
        return {'status':'queued'}

    def end(self, call_id, device, parent=None):
        call=self._get(call_id,device,parent)
        if call['state'] in ('ringing','accepted'):call['state']='ended'
        call['messages'].clear()
        return self._public(call)
