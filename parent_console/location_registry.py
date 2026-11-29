"""Explicit one-shot location sharing; coordinates are held in memory only."""
import math
import secrets
import time


class LocationRegistry:
    def __init__(self, wall=time.time, monotonic=time.monotonic):
        self.wall=wall;self.monotonic=monotonic;self.requests={};self.last={};self.retention={};self.outcome={}
    def _sweep(self):
        now=self.monotonic()
        for d,r in list(self.requests.items()):
            if now>=r['deadline']:del self.requests[d]
        for d,v in list(self.last.items()):
            if now>=v['deleteAt']:del self.last[d]
    def request(self,device):
        self._sweep()
        if device in self.requests:raise ValueError('A location request is already pending')
        r={'id':secrets.token_urlsafe(24),'state':'pending','deadline':self.monotonic()+120};self.requests[device]=r
        return {'id':r['id'],'state':r['state'],'expiresIn':120}
    def incoming(self,device):
        self._sweep();r=self.requests.get(device)
        return {'id':r['id'],'state':r['state']} if r else None
    def decide(self,device,request_id,accept):
        self._sweep();r=self.requests.get(device)
        if not r or r['id']!=request_id or r['state']!='pending' or type(accept) is not bool:raise ValueError('Invalid location decision')
        if not accept:
            del self.requests[device];self.outcome[device]='declined';return {'state':'declined'}
        r['state']='accepted';return {'state':'accepted'}
    def submit(self,device,request_id,fix):
        self._sweep();r=self.requests.get(device)
        if not r or r['id']!=request_id or r['state']!='accepted':raise ValueError('Location acceptance required')
        if not isinstance(fix,dict) or set(fix)!={'latitude','longitude','accuracy','timestamp','permission','source'}:raise ValueError('Invalid location')
        for name in ('latitude','longitude','accuracy'):
            if type(fix[name]) not in (int,float) or not math.isfinite(fix[name]):raise ValueError('Invalid coordinate')
        if not -90<=fix['latitude']<=90 or not -180<=fix['longitude']<=180 or not 0<=fix['accuracy']<=1000000:raise ValueError('Invalid coordinate')
        stamp=fix['timestamp'];now=self.wall()
        if type(stamp) is not int or stamp<=0 or stamp>int((now+120)*1000) or stamp<int((now-30*86400)*1000):raise ValueError('Invalid location time')
        if fix['permission'] not in ('coarse','fine') or fix['source'] not in ('current','last_known'):raise ValueError('Invalid location status')
        ttl=self.retention.get(device,3600);self.last[device]={'fix':dict(fix),'receivedAt':int(now*1000),'deleteAt':self.monotonic()+ttl}
        del self.requests[device];self.outcome[device]='received';return {'state':'received'}
    def fail(self,device,request_id,reason):
        self._sweep();r=self.requests.get(device)
        if not r or r['id']!=request_id or r['state']!='accepted' or reason not in ('permission_denied','unavailable','cancelled'):raise ValueError('Invalid location failure')
        del self.requests[device];self.outcome[device]=reason;return {'state':reason}
    def status(self,device):
        self._sweep();v=self.last.get(device);request=self.requests.get(device)
        if not v:return {'status':'unavailable','location':None,'request':request['state'] if request else None,'retentionSeconds':self.retention.get(device,3600),'outcome':self.outcome.get(device)}
        age=max(0,int(self.wall()*1000)-v['fix']['timestamp'])
        return {'status':'current' if age<=300000 and v['fix']['source']=='current' else 'stale','location':{**v['fix'],'receivedAt':v['receivedAt']},'request':request['state'] if request else None,'retentionSeconds':self.retention.get(device,3600),'outcome':self.outcome.get(device)}
    def set_retention(self,device,seconds):
        if type(seconds) is not int or not 60<=seconds<=86400:raise ValueError('Invalid retention')
        self.retention[device]=seconds
        if device in self.last:self.last[device]['deleteAt']=min(self.last[device]['deleteAt'],self.monotonic()+seconds)
        return self.status(device)
    def delete(self,device):
        self.last.pop(device,None);self.requests.pop(device,None);self.outcome[device]='cancelled';return self.status(device)
