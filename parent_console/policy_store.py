"""Versioned parent policies, inventory and bounded analytics. Additive SQLite migration."""
import json
import re
import sqlite3
import time
import uuid
from datetime import datetime, timezone

TYPES={'APP_ALLOW','APP_BLOCK','APP_DAILY_LIMIT','APP_TIME_WINDOW','WEB_ALLOW','WEB_BLOCK','DEVICE_LOCK','BEDTIME','SCHOOL_MODE'}
DEFAULTS={'name':'','birthYear':None,'dailyMinutes':60,'newAppPolicy':'DEFAULT_BLOCK','allowedFrom':'07:00','allowedUntil':'21:00','webFilteringEnabled':True}

def normalize_domain(value):
    value=value.strip().lower().rstrip('.')
    if '://' in value or '/' in value or ':' in value:raise ValueError('Domain must be a hostname, not a URL')
    value=value.encode('idna').decode('ascii')
    if len(value)>253 or not re.fullmatch(r'[a-z0-9](?:[a-z0-9.-]*[a-z0-9])?',value) or '..' in value:raise ValueError('Invalid domain')
    return value

def validate_policy(raw):
    p=dict(raw)
    if p.get('type') not in TYPES:raise ValueError('Unsupported policy type')
    target=p.get('target','*')
    if not isinstance(target,str) or not 1<=len(target)<=253:raise ValueError('Invalid target')
    if p['type'].startswith('WEB_'):target=normalize_domain(target)
    if p['type'].startswith('APP_') and not re.fullmatch(r'[A-Za-z0-9_.]+',target):raise ValueError('Invalid package')
    p.update(target=target,enabled=p.get('enabled',True),priority=p.get('priority',100))
    if type(p['enabled']) is not bool or type(p['priority']) is not int or not 0<=p['priority']<=1000:raise ValueError('Invalid priority/enabled')
    if p['type']=='APP_DAILY_LIMIT' and (type(p.get('dailyLimit')) is not int or not 1<=p['dailyLimit']<=1440):raise ValueError('Daily limit required')
    for key in ('allowedFrom','allowedUntil'):
        if key in p and not re.fullmatch(r'(?:[01]\d|2[0-3]):[0-5]\d',str(p[key])):raise ValueError('Invalid time')
    if p['type'] in ('APP_TIME_WINDOW','BEDTIME','SCHOOL_MODE') and not all(k in p for k in ('allowedFrom','allowedUntil')):raise ValueError('Time window required')
    days=p.get('weekDays',list(range(1,8)))
    if not isinstance(days,list) or any(type(d) is not int or d not in range(1,8) for d in days):raise ValueError('Invalid weekdays')
    p['weekDays']=days
    p['expiresAt']=p.get('expiresAt',0)
    if type(p['expiresAt']) is not int or p['expiresAt']<0:raise ValueError('Invalid expiry')
    return p

class PolicyStore:
    def __init__(self,path):
        self.db=sqlite3.connect(path,check_same_thread=False)
        self.db.execute('PRAGMA journal_mode=WAL')
        self.db.executescript('''
        CREATE TABLE IF NOT EXISTS schema_migrations(version INTEGER PRIMARY KEY, applied REAL NOT NULL);
        CREATE TABLE IF NOT EXISTS profiles(device TEXT PRIMARY KEY, version INTEGER NOT NULL, body TEXT NOT NULL);
        CREATE TABLE IF NOT EXISTS policies(id TEXT PRIMARY KEY, device TEXT NOT NULL, body TEXT NOT NULL);
        CREATE TABLE IF NOT EXISTS inventory(device TEXT NOT NULL, package TEXT NOT NULL, body TEXT NOT NULL, first_seen REAL NOT NULL, last_seen REAL NOT NULL, installed INTEGER NOT NULL, PRIMARY KEY(device,package));
        CREATE TABLE IF NOT EXISTS events(device TEXT NOT NULL, id TEXT NOT NULL, type TEXT NOT NULL, stamp INTEGER NOT NULL, session TEXT NOT NULL, payload TEXT NOT NULL, PRIMARY KEY(device,id));
        CREATE INDEX IF NOT EXISTS events_day ON events(device,stamp);
        CREATE TABLE IF NOT EXISTS event_metadata(device TEXT NOT NULL, id TEXT NOT NULL, app_version TEXT NOT NULL, protocol_version INTEGER, verification TEXT NOT NULL, PRIMARY KEY(device,id));
        CREATE TABLE IF NOT EXISTS usage_daily(device TEXT NOT NULL, day TEXT NOT NULL, package TEXT NOT NULL, milliseconds INTEGER NOT NULL, PRIMARY KEY(device,day,package));
        CREATE TABLE IF NOT EXISTS event_daily(device TEXT NOT NULL, day TEXT NOT NULL, type TEXT NOT NULL, count INTEGER NOT NULL, PRIMARY KEY(device,day,type));
        CREATE TABLE IF NOT EXISTS event_metrics(device TEXT NOT NULL, day TEXT NOT NULL, type TEXT NOT NULL, duration INTEGER NOT NULL, PRIMARY KEY(device,day,type));
        CREATE TABLE IF NOT EXISTS hourly_usage(device TEXT NOT NULL, day TEXT NOT NULL, hour INTEGER NOT NULL, milliseconds INTEGER NOT NULL, PRIMARY KEY(device,day,hour));
        CREATE TABLE IF NOT EXISTS app_activity_daily(device TEXT NOT NULL, day TEXT NOT NULL, package TEXT NOT NULL, first_use INTEGER NOT NULL, last_use INTEGER NOT NULL, PRIMARY KEY(device,day,package));
        INSERT OR IGNORE INTO schema_migrations VALUES(1,strftime('%s','now'));
        INSERT OR IGNORE INTO schema_migrations VALUES(2,strftime('%s','now'));
        ''')
    def profile(self,device):
        row=self.db.execute('SELECT version,body FROM profiles WHERE device=?',(device,)).fetchone()
        return (row[0],json.loads(row[1])) if row else (0,dict(DEFAULTS))
    def bump(self,device,body=None):
        version,current=self.profile(device)
        self.db.execute('INSERT OR REPLACE INTO profiles VALUES(?,?,?)',(device,version+1,json.dumps(current if body is None else body)))
        return version+1
    def set_profile(self,device,body):
        p={**DEFAULTS,**self.profile(device)[1],**body}
        if not isinstance(p['name'],str) or len(p['name'])>100 or (p['birthYear'] is not None and (type(p['birthYear']) is not int or not 2000<=p['birthYear']<=datetime.now().year)):raise ValueError('Invalid child profile')
        if type(p['dailyMinutes']) is not int or not 1<=p['dailyMinutes']<=1440:raise ValueError('Invalid daily allowance')
        if type(p['webFilteringEnabled']) is not bool:raise ValueError('Invalid web filtering setting')
        if 'vpnAuthorizationEnabled' in p and type(p['vpnAuthorizationEnabled']) is not bool:raise ValueError('Invalid VPN authorization setting')
        correction=p.get('dailyReconciliation')
        if correction is not None:
            if not isinstance(correction,dict) or set(correction)!={'id','day','usedMs','expiresAt'}:raise ValueError('Invalid daily reconciliation')
            if not isinstance(correction['id'],str) or not re.fullmatch(r'[0-9a-f]{32}',correction['id']):raise ValueError('Invalid reconciliation id')
            if not isinstance(correction['day'],str) or not re.fullmatch(r'\d{4}-\d{2}-\d{2}',correction['day']):raise ValueError('Invalid reconciliation day')
            if type(correction['usedMs']) is not int or not 0<=correction['usedMs']<=86400000 or type(correction['expiresAt']) is not int or correction['expiresAt']<=0:raise ValueError('Invalid reconciliation values')
        if p['newAppPolicy'] not in ('DEFAULT_ALLOW','DEFAULT_BLOCK','REQUIRE_PARENT_APPROVAL'):raise ValueError('Invalid default policy')
        for key in ('allowedFrom','allowedUntil'):
            if not re.fullmatch(r'(?:[01]\d|2[0-3]):[0-5]\d',p[key]):raise ValueError('Invalid allowed hours')
        with self.db:return self.bump(device,p)
    def put(self,device,raw):
        p=validate_policy(raw);p['id']=p.get('id') or uuid.uuid4().hex
        old=self.db.execute('SELECT device,body FROM policies WHERE id=?',(p['id'],)).fetchone()
        if old and old[0]!=device:raise ValueError('Policy scope mismatch')
        now=int(time.time()*1000)
        p.update(deviceId=device,profileId=device,createdAt=json.loads(old[1])['createdAt'] if old else now,updatedAt=now,createdBy='local-parent')
        with self.db:
            p['version']=self.bump(device)
            self.db.execute('INSERT OR REPLACE INTO policies VALUES(?,?,?)',(p['id'],device,json.dumps(p)))
        return p
    def snapshot(self,device):
        version,profile=self.profile(device)
        return {'version':version,'deviceId':device,'profile':profile,'policies':[json.loads(r[0]) for r in self.db.execute('SELECT body FROM policies WHERE device=? ORDER BY id',(device,))]}
    def ingest_inventory(self,device,rows):
        if not isinstance(rows,list) or len(rows)>1000:raise ValueError('Invalid inventory')
        clean=[]
        for r in rows:
            if not isinstance(r,dict) or not re.fullmatch(r'[A-Za-z0-9_.]{1,240}',r.get('package','')):raise ValueError('Invalid package')
            if any(not isinstance(r.get(k,''),str) or len(r.get(k,''))>300 for k in ('label','version')):raise ValueError('Invalid inventory metadata')
            clean.append(r)
        now=time.time();new=[]
        with self.db:
            self.db.execute('UPDATE inventory SET installed=0 WHERE device=?',(device,))
            for r in clean:
                old=self.db.execute('SELECT first_seen FROM inventory WHERE device=? AND package=?',(device,r['package'])).fetchone()
                if not old:new.append(r['package'])
                self.db.execute('INSERT OR REPLACE INTO inventory VALUES(?,?,?,?,?,1)',(device,r['package'],json.dumps(r),old[0] if old else now,now))
        return new
    def apps(self,device):
        return [{**json.loads(r[1]),'firstSeen':r[2],'lastSeen':r[3],'installed':bool(r[4])} for r in self.db.execute('SELECT package,body,first_seen,last_seen,installed FROM inventory WHERE device=? ORDER BY package',(device,))]
    def ingest_usage(self,device,telemetry):
        if not telemetry or not telemetry['permission']:return
        with self.db:
            for day in telemetry['days']:
                self.db.execute('DELETE FROM usage_daily WHERE device=? AND day=?',(device,day['date']))
                self.db.executemany('INSERT INTO usage_daily VALUES(?,?,?,?)',[(device,day['date'],a['package'],a['foreground_ms']) for a in day['apps']])
    def event(self,device,e):
        if not isinstance(e,dict) or not isinstance(e.get('id'),str) or not 1<=len(e['id'])<=100 or not isinstance(e.get('type'),str) or not 1<=len(e['type'])<=60:raise ValueError('Invalid event')
        claimed=e.get('deviceId','')
        if not isinstance(claimed,str) or (claimed and claimed!=device):raise ValueError('Event device mismatch')
        app_version=e.get('appVersion','');protocol=e.get('protocolVersion');verification=e.get('verification','UNAVAILABLE')
        if not isinstance(app_version,str) or len(app_version)>80 or (protocol is not None and (type(protocol) is not int or not 1<=protocol<=100)) or verification not in ('DEVICE_REPORTED','UNAVAILABLE'):raise ValueError('Invalid event metadata')
        session=e.get('sessionId','')
        if not isinstance(session,str) or len(session)>100:raise ValueError('Invalid event session')
        stamp=e.get('timestamp');data=e.get('payload',{});payload=json.dumps(data)
        if not isinstance(data,dict):raise ValueError('Event payload must be an object')
        duration=data.get('durationMs',0)
        if type(duration) is not int or not 0<=duration<=86400000:raise ValueError('Invalid event duration')
        if type(stamp) is not int or not 0<=stamp<=int(time.time()*1000)+30000 or len(payload)>4000:raise ValueError('Invalid event payload')
        day=datetime.fromtimestamp(stamp/1000,timezone.utc).date().isoformat()
        with self.db:
            cur=self.db.execute('INSERT OR IGNORE INTO events VALUES(?,?,?,?,?,?)',(device,e['id'],e['type'],stamp,session,payload))
            if cur.rowcount:
                self.db.execute('INSERT INTO event_metadata VALUES(?,?,?,?,?)',(device,e['id'],app_version,protocol,verification))
                self.db.execute('INSERT INTO event_daily VALUES(?,?,?,1) ON CONFLICT(device,day,type) DO UPDATE SET count=count+1',(device,day,e['type']))
                self.db.execute('INSERT INTO event_metrics VALUES(?,?,?,?) ON CONFLICT(device,day,type) DO UPDATE SET duration=duration+excluded.duration',(device,day,e['type'],duration))
                if e['type']=='APP_USAGE_RECORDED':
                    cursor=stamp-duration
                    while cursor<stamp:
                        end=min(stamp,(cursor//3600000+1)*3600000);when=datetime.fromtimestamp(cursor/1000,timezone.utc)
                        self.db.execute('INSERT INTO hourly_usage VALUES(?,?,?,?) ON CONFLICT(device,day,hour) DO UPDATE SET milliseconds=milliseconds+excluded.milliseconds',(device,when.date().isoformat(),when.hour,end-cursor));cursor=end
                if e['type']=='APP_OPENED' and isinstance(data.get('package'),str):
                    self.db.execute('INSERT INTO app_activity_daily VALUES(?,?,?,?,?) ON CONFLICT(device,day,package) DO UPDATE SET first_use=MIN(first_use,excluded.first_use),last_use=MAX(last_use,excluded.last_use)',(device,day,data['package'][:240],stamp,stamp))
    def analytics(self,device):
        daily=[dict(day=r[0],milliseconds=r[1]) for r in self.db.execute('SELECT day,SUM(milliseconds) FROM usage_daily WHERE device=? GROUP BY day ORDER BY day DESC LIMIT 30',(device,))]
        latest=daily[0]['day'] if daily else ''
        apps=[dict(package=r[0],milliseconds=r[1]) for r in self.db.execute('SELECT package,milliseconds FROM usage_daily WHERE device=? AND day=? ORDER BY milliseconds DESC',(device,latest))]
        counts=[dict(day=r[0],type=r[1],count=r[2]) for r in self.db.execute('SELECT day,type,count FROM event_daily WHERE device=? ORDER BY day DESC LIMIT 300',(device,))]
        durations=[dict(day=r[0],type=r[1],milliseconds=r[2]) for r in self.db.execute('SELECT day,type,duration FROM event_metrics WHERE device=? ORDER BY day DESC LIMIT 300',(device,))]
        hourly=[dict(day=r[0],hour=r[1],milliseconds=r[2]) for r in self.db.execute('SELECT day,hour,milliseconds FROM hourly_usage WHERE device=? ORDER BY day DESC,hour LIMIT 720',(device,))]
        activity=[dict(day=r[0],package=r[1],firstUse=r[2],lastUse=r[3]) for r in self.db.execute('SELECT day,package,first_use,last_use FROM app_activity_daily WHERE device=? ORDER BY day DESC LIMIT 300',(device,))]
        lifecycle_types=('LEARNING_TASK_STARTED','LEARNING_TASK_COMPLETED','LEARNING_RESULT_EVALUATED','SCREEN_TIME_REQUESTED','PARENT_APPROVED','PARENT_REJECTED','SESSION_STARTED','SESSION_ENDED','SESSION_EXPIRED','TIME_EXPIRED','KIOSK_EXITED','KIOSK_RESTORED','PARENT_RECOVERY_STARTED','PARENT_RECOVERY_COMPLETED','MAINTENANCE_STARTED','MAINTENANCE_ENDED','SESSION_EXTENDED')
        placeholders=','.join('?' for _ in lifecycle_types)
        timeline=[dict(id=r[0],type=r[1],timestamp=r[2],sessionId=r[3],appVersion=r[4] or '',protocolVersion=r[5],verification=r[6] or 'UNAVAILABLE') for r in self.db.execute(f'SELECT e.id,e.type,e.stamp,e.session,m.app_version,m.protocol_version,m.verification FROM events e LEFT JOIN event_metadata m ON e.device=m.device AND e.id=m.id WHERE e.device=? AND e.type IN ({placeholders}) ORDER BY e.stamp DESC,e.id LIMIT 50',(device,*lifecycle_types))]
        return {'daily':daily,'apps':apps,'events':counts,'durations':durations,'hourly':hourly,'activity':activity,'timeline':timeline,'usageDay':latest,'limitations':['UsageStats aggregates are approximate','Event dates are UTC; usage dates follow tablet local time','No data is not zero usage']}
