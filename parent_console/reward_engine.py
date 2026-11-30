"""Server-authoritative tasks, attempts and unique rewards. No client answer keys."""
from academy.content.mathematics.generator import SKILLS as MATH_SKILLS, generate as generate_math
from academy.content.english.generator import generate as generate_english
from academy.content.pack_loader import compatible_tests, to_attempt
from dataclasses import dataclass
import json
import secrets
import sqlite3
import time
from datetime import datetime, timezone
from zoneinfo import ZoneInfo, ZoneInfoNotFoundError

@dataclass(frozen=True)
class Question:
    id: str
    prompt: str
    expected: str
@dataclass(frozen=True)
class Answer:
    question_id: str
    value: str
@dataclass(frozen=True)
class Quiz:
    questions: list
    minimum_correct: int
@dataclass(frozen=True)
class Task:
    id: str
    title: str
    category: str
    minutes: int
    min_age: int=3
    max_age: int=17
    difficulty: int=1
@dataclass(frozen=True)
class Attempt:
    id: str
    device_id: str
    task_id: str
    status: str
@dataclass(frozen=True)
class Reward:
    id: str
    attempt_id: str
    minutes: int
@dataclass(frozen=True)
class ChildProgress:
    completed: int
    minutes_earned: int

TASKS=[Task('math-5','5 matematik sorusu','matematik',10,4,12),Task('reading','10 dakika kitap oku','okuma',15),Task('room','Odanı topla','günlük sorumluluklar',10)]
PACK_CATEGORIES={'mathematics':'matematik','turkish':'kelime bilgisi','reading':'okuma','life-science':'özel görev','english':'İngilizce','logic':'mantık','stem':'özel görev'}
PACK_LABELS={'mathematics':'Matematik','turkish':'Türkçe','reading':'Okuma','life-science':'Hayat bilgisi','english':'İngilizce','logic':'Mantık','stem':'STEM'}

CATEGORIES=('matematik','okuma','kelime bilgisi','İngilizce','mantık','hafıza','günlük sorumluluklar','fiziksel aktivite','özel görev')

# Original short story and comprehension questions. Expected answers stay server-side.
READING_PASSAGE = "Elif, okul yolunda solmuş bir fidan gördü. Evden küçük bir şişe su getirip fidanı suladı. Ertesi gün arkadaşlarıyla fidanın çevresini temizledi. Birkaç hafta sonra fidanın yeni yaprakları çıktı. Elif, küçük bir iyiliğin zamanla büyüyebileceğini düşündü."
READING_QUESTIONS = (
    ("Elif okul yolunda ne gördü?", ("Solmuş bir fidan", "Kırık bir bisiklet", "Küçük bir kedi"), "A"),
    ("Elif fidan için önce ne yaptı?", ("Çevresini boyadı", "Su getirdi", "Yerini değiştirdi"), "B"),
    ("Ertesi gün Elif'e kimler yardım etti?", ("Komşuları", "Öğretmenleri", "Arkadaşları"), "C"),
    ("Birkaç hafta sonra ne oldu?", ("Fidanın yeni yaprakları çıktı", "Fidan kayboldu", "Okul kapandı"), "A"),
    ("Hikâyenin ana düşüncesi nedir?", ("Her gün aynı yolu yürümek gerekir", "Küçük iyilikler zamanla büyüyebilir", "Bitkiler hiç su istemez"), "B"),
)


READING_HINTS = (
    "Hikâyenin ilk cümlesini yeniden oku.",
    "Elif'in evden ne getirdiğini düşün.",
    "İkinci gün onunla birlikte kimlerin çalıştığını bul.",
    "Hikâyenin sonlarına doğru fidandaki değişimi ara.",
    "Elif'in hikâyenin sonunda ne düşündüğüne bak.",
)
READING_EXPLANATIONS = (
    "İlk cümlede Elif'in solmuş bir fidan gördüğü söyleniyor.",
    "Elif evden su getirip fidanı suladı.",
    "Elif ertesi gün arkadaşlarıyla çevreyi temizledi.",
    "Birkaç hafta sonra fidanın yeni yaprakları çıktı.",
    "Elif küçük iyiliklerin zamanla büyüyebileceğini düşündü.",
)

class RewardEngine:
    def __init__(self,path):
        self.db=sqlite3.connect(path,check_same_thread=False)
        self.db.execute('PRAGMA journal_mode=WAL')
        self.db.executescript('''CREATE TABLE IF NOT EXISTS attempts(id TEXT PRIMARY KEY, device TEXT NOT NULL, boot TEXT NOT NULL, profile TEXT NOT NULL, task TEXT NOT NULL, status TEXT NOT NULL, questions TEXT NOT NULL, answers TEXT, score INTEGER, created REAL NOT NULL);
        CREATE TABLE IF NOT EXISTS rewards(id TEXT PRIMARY KEY, attempt TEXT UNIQUE NOT NULL, device TEXT NOT NULL, minutes INTEGER NOT NULL, delivered INTEGER NOT NULL DEFAULT 0);''')
        self.db.executescript('''CREATE TABLE IF NOT EXISTS task_definitions(id TEXT PRIMARY KEY,device TEXT NOT NULL,body TEXT NOT NULL);
        CREATE TABLE IF NOT EXISTS attempt_definitions(attempt TEXT PRIMARY KEY,body TEXT NOT NULL);
        CREATE TABLE IF NOT EXISTS reward_settings(device TEXT PRIMARY KEY, timezone TEXT NOT NULL);''')
        if 'submitted' not in {row[1] for row in self.db.execute('PRAGMA table_info(attempts)')}:
            with self.db:self.db.execute('ALTER TABLE attempts ADD COLUMN submitted REAL')
        if 'issued' not in {row[1] for row in self.db.execute('PRAGMA table_info(rewards)')}:
            with self.db:self.db.execute('ALTER TABLE rewards ADD COLUMN issued REAL')
    def templates(self):
        return [dict(id=t.id,title=t.title,category=t.category,minutes=t.minutes,min_age=t.min_age,max_age=t.max_age,difficulty=t.difficulty,enabled=True,validation='parent',questionCount=5,minimumCorrect=4,weekDays=list(range(1,8))) for t in TASKS]+[
            dict(id='reading-story',title='Hikâyeyi oku ve keşfet',category='okuma',minutes=10,min_age=7,max_age=12,difficulty=1,enabled=True,validation='parent',contentKind='reading_comprehension',questionCount=5,minimumCorrect=4,weekDays=list(range(1,8))),
            dict(id='language',title='İngilizce kelime keşfi',category='İngilizce',minutes=10,min_age=3,max_age=17,difficulty=1,enabled=True,validation='parent',contentKind='english_vocabulary',questionCount=5,minimumCorrect=4,weekDays=list(range(1,8))),
            dict(id='exercise',title='10 dakika hareket et',category='fiziksel aktivite',minutes=10,enabled=True,validation='parent'),
            dict(id='custom',title='Özel görev',category='özel görev',minutes=10,enabled=True,validation='parent')]+[dict(id='pack-'+key,title='2. sınıf · '+PACK_LABELS[key],category=category,minutes=10,min_age=7,max_age=8,difficulty=1,enabled=True,validation='parent',contentKind='academy_pack',packCategory=key,questionCount=10,minimumCorrect=7,maxRewardsPerDay=1,weekDays=list(range(1,8))) for key,category in PACK_CATEGORIES.items()]
    def configure(self,device,raw):
        t={'min_age':3,'max_age':17,'difficulty':1,'maxRewardsPerDay':1,'enabled':True,'validation':'parent','weekDays':list(range(1,8)),**raw}
        if type(t['maxRewardsPerDay']) is not int or not 1<=t['maxRewardsPerDay']<=20:raise ValueError('Invalid daily reward count')
        if not isinstance(t.get('title'),str) or not 1<=len(t['title'])<=150 or t.get('category') not in CATEGORIES:raise ValueError('Invalid task')
        if type(t.get('minutes')) is not int or not 1<=t['minutes']<=120 or type(t['enabled']) is not bool:raise ValueError('Invalid reward/enabled')
        if any(type(t[k]) is not int for k in ('min_age','max_age','difficulty')) or not 3<=t['min_age']<=t['max_age']<=17 or not 1<=t['difficulty']<=10:raise ValueError('Invalid age/difficulty')
        if t['validation'] not in ('parent','automatic'):raise ValueError('Invalid validation')
        if t.get('contentKind') is not None and t['contentKind']!='academy_pack' and (t['category'],t['contentKind']) not in (('okuma','reading_comprehension'),('okuma','physical_book'),('İngilizce','english_vocabulary')):raise ValueError('Invalid content kind')
        if t.get('contentKind')=='academy_pack':
            if PACK_CATEGORIES.get(t.get('packCategory'))!=t['category'] or t['validation']!='parent' or not compatible_tests(t['packCategory']):raise ValueError('Geçersiz Akademi paketi veya ebeveyn kontrolü.')
            t['questionCount']=10;t['minimumCorrect']=7
        if t.get('contentKind')=='physical_book' and t['validation']!='parent':raise ValueError('Physical book reading requires parent verification')
        if not isinstance(t['weekDays'],list) or any(type(d) is not int or not 1<=d<=7 for d in t['weekDays']):raise ValueError('Invalid schedule')
        if t.get('contentKind')=='academy_pack':
            pass
        elif t['category']=='matematik':
            t.setdefault('mathSkills',['addition'])
            if not isinstance(t['mathSkills'],list) or not 1<=len(t['mathSkills'])<=len(MATH_SKILLS) or any(not isinstance(x,str) or x not in MATH_SKILLS for x in t['mathSkills']) or len(set(t['mathSkills']))!=len(t['mathSkills']):raise ValueError('Invalid mathematics skills')
            t.setdefault('questionCount',5);t.setdefault('minimumCorrect',4)
            if type(t['questionCount']) is not int or type(t['minimumCorrect']) is not int or not 1<=t['minimumCorrect']<=t['questionCount']<=30:raise ValueError('Invalid quiz threshold')
        elif t['category']=='İngilizce' and (t['validation']=='automatic' or t.get('contentKind')=='english_vocabulary'):
            t['contentKind']='english_vocabulary';t.setdefault('questionCount',5);t.setdefault('minimumCorrect',4)
            if type(t['questionCount']) is not int or type(t['minimumCorrect']) is not int or not 1<=t['minimumCorrect']<=t['questionCount']<=30:raise ValueError('Invalid quiz threshold')
        elif t['category']=='okuma' and (t['validation']=='automatic' or t.get('contentKind')=='reading_comprehension'):
            t.setdefault('minimumCorrect',4)
            if type(t['minimumCorrect']) is not int or not 1<=t['minimumCorrect']<=len(READING_QUESTIONS):raise ValueError('Invalid reading threshold')
        elif t['validation']=='automatic':raise ValueError('This activity requires parent verification')
        t['id']=t.get('id') or secrets.token_hex(16)
        old=self.db.execute('SELECT device FROM task_definitions WHERE id=?',(t['id'],)).fetchone()
        if old and old[0]!=device:raise ValueError('Task scope mismatch')
        # Seed overrides use per-device IDs so one family's template cannot change another's.
        if t['id'] in {x['id'] for x in self.templates()[:5]}:t['id']=device+':'+t['id']
        with self.db:self.db.execute('INSERT OR REPLACE INTO task_definitions VALUES(?,?,?)',(t['id'],device,json.dumps(t)))
        return t
    def catalog(self,device=None,include_disabled=False):
        rows=[json.loads(r[0]) for r in self.db.execute('SELECT body FROM task_definitions WHERE device=?',(device,))] if device else []
        overridden={r['id'].split(':',1)[-1] for r in rows}
        items=[t for t in self.templates()[:5] if t['id'] not in overridden]+rows
        return items if include_disabled else [t for t in items if t.get('enabled',True) and time.localtime().tm_wday+1 in t.get('weekDays',list(range(1,8)))]
    def definition(self,key,task_id=None):
        row=self.db.execute('SELECT body FROM attempt_definitions WHERE attempt=?',(key,)).fetchone()
        if row:return json.loads(row[0])
        return next(t for t in self.templates()[:5] if t['id']==task_id)
    def reward_timezone(self,device):
        row=self.db.execute('SELECT timezone FROM reward_settings WHERE device=?',(device,)).fetchone()
        return row[0] if row else 'Europe/Istanbul'
    def set_reward_timezone(self,device,name):
        if not isinstance(name,str) or len(name)>100:raise ValueError('Invalid IANA time zone')
        try:ZoneInfo(name)
        except (ZoneInfoNotFoundError,ValueError):raise ValueError('Invalid IANA time zone')
        with self.db:self.db.execute('INSERT OR REPLACE INTO reward_settings VALUES(?,?)',(device,name))
    def _check_daily_limit(self,device,task):
        # Use the parent's current IANA calendar; old rewards fall back to attempt time.
        now=time.time();zone=ZoneInfo(self.reward_timezone(device))
        today=datetime.fromtimestamp(now,timezone.utc).astimezone(zone).date()
        rows=self.db.execute("SELECT COALESCE(r.issued,a.created) FROM rewards r JOIN attempts a ON a.id=r.attempt WHERE r.device=? AND a.task=?",(device,task['id'])).fetchall()
        if any(stamp>now+300 for (stamp,) in rows):raise ValueError('Saat geriye alındı; ödül sınırı için saat düzeltilmeli.')
        earned=sum(datetime.fromtimestamp(stamp,timezone.utc).astimezone(zone).date()==today for (stamp,) in rows)
        if earned>=task.get('maxRewardsPerDay',1):raise ValueError('Bu görevin bugünkü ödül sınırına ulaşıldı.')
    def begin(self,device,boot,profile,task_id):
        task=next((t for t in self.catalog(device) if t['id']==task_id),None)
        if not task:raise ValueError('Unknown task')
        self._check_daily_limit(device,task)
        active=self.db.execute("SELECT id,questions,task FROM attempts WHERE device=? AND boot=? AND status='STARTED' ORDER BY created DESC LIMIT 1",(device,boot)).fetchone()
        if active and active[2]==task_id:return self.public_attempt(active[0],active[1],self.definition(active[0],task_id))
        questions=[]
        if task.get('contentKind')=='academy_pack':
            candidates=compatible_tests(task['packCategory'])
            if not candidates:raise ValueError('Uygun Akademi testi bulunamadı.')
            chosen=candidates[secrets.randbelow(len(candidates))]
            questions=to_attempt(chosen)
            task={**task,'passage':chosen.get('passage'),'minimumCorrect':chosen['minimum_correct'],'contentVersion':chosen['content_version'],'packTestId':chosen['test_id']}
        elif task['category']=='matematik':
            skills=task.get('mathSkills',['addition'])
            for i in range(task.get('questionCount',5)):
                questions.append(generate_math(skills[secrets.randbelow(len(skills))],task.get('difficulty',1),i))
        elif task['category']=='İngilizce' and task.get('contentKind')=='english_vocabulary':
            used_vocabulary=set()
            for i in range(task.get('questionCount',5)):
                question=generate_english(task.get('difficulty',1),i,exclude=used_vocabulary)
                questions.append(question);used_vocabulary.add(question['vocabularyIndex'])
        elif task['category']=='okuma' and (task.get('validation')=='automatic' or task.get('contentKind')=='reading_comprehension'):
            task={**task,'passage':READING_PASSAGE}
            for i,(prompt,choices,expected) in enumerate(READING_QUESTIONS):
                questions.append({'id':str(i),'prompt':prompt,'expected':expected,'hint':READING_HINTS[i],'explanation':READING_EXPLANATIONS[i],'choices':[{'id':chr(65+j),'text':text} for j,text in enumerate(choices)]})
        key=secrets.token_hex(16);raw=json.dumps(questions)
        with self.db:
            self.db.execute("UPDATE attempts SET status='ABANDONED' WHERE device=? AND status='STARTED'",(device,))
            self.db.execute('INSERT INTO attempts(id,device,boot,profile,task,status,questions,answers,score,created) VALUES(?,?,?,?,?,?,?,?,?,?)',(key,device,boot,profile,task['id'],'STARTED',raw,None,None,time.time()))
            self.db.execute('INSERT INTO attempt_definitions VALUES(?,?)',(key,json.dumps(task)))
        return self.public_attempt(key,raw,task)
    def public_attempt(self,key,raw,task):
        questions=json.loads(raw)
        return {'attemptId':key,'taskId':task['id'],'title':task['title'],'minutes':task['minutes'],'passage':task.get('passage'), 'minimumCorrect':task.get('minimumCorrect',4) if questions else None,'questions':[{'id':q['id'],'prompt':q['prompt'],**({'hint':q['hint']} if 'hint' in q else {}),**({'choices':q['choices']} if 'choices' in q else {}),**({'illustration':q['illustration']} if 'illustration' in q else {})} for q in questions]}
    def submit(self,device,boot,key,answers):
        row=self.db.execute('SELECT status,questions,boot,created,task FROM attempts WHERE id=? AND device=?',(key,device)).fetchone()
        if not row or row[2]!=boot:raise ValueError('Attempt scope mismatch')
        if row[0]!='STARTED':return {'attemptId':key,'status':row[0]}
        if time.time()-row[3]>3600:raise ValueError('Attempt expired')
        qs=json.loads(row[1]);expected={q['id'] for q in qs} or {'declaration'}
        if not isinstance(answers,dict) or set(answers)!=expected or any(not isinstance(v,str) or len(v)>500 or (not qs and not v.strip()) for v in answers.values()):raise ValueError('Invalid answers')
        score=sum(answers[q['id']].strip()==q['expected'] for q in qs)
        task=self.definition(key,row[4]);minimum=task.get('minimumCorrect',4)
        status='PENDING_PARENT' if not qs or score>=minimum else 'RETRY_REQUIRED'
        if status=='PENDING_PARENT' and qs and task.get('validation')=='automatic':status='APPROVED'
        with self.db:
            self.db.execute('UPDATE attempts SET status=?,answers=?,score=?,submitted=? WHERE id=?',(status,json.dumps(answers),score,time.time(),key))
            if status=='APPROVED':
                self._check_daily_limit(device,task)
                self.db.execute('INSERT INTO rewards(id,attempt,device,minutes,issued) VALUES(?,?,?,?,?)',(secrets.token_hex(16),key,device,task['minutes'],time.time()))
        return {'attemptId':key,'status':status,'score':score,'minimumCorrect':minimum if qs else None,'results':[{'id':q['id'],'prompt':q['prompt'],'answer':answers[q['id']],'expected':q['expected'],'choices':q.get('choices',[]),'correct':answers[q['id']].strip()==q['expected'],'explanation':q.get('explanation','')} for q in qs]}
    def pending(self,device):
        rows=self.db.execute("SELECT id,task,questions,answers,score FROM attempts WHERE device=? AND status='PENDING_PARENT' ORDER BY created",(device,)).fetchall()
        return [{'id':r[0],'title':self.definition(r[0],r[1])['title'],'questions':json.loads(r[2]),'answers':json.loads(r[3]),'score':r[4]} for r in rows]
    def history(self,device):
        rows=self.db.execute("SELECT id,task,status,questions,answers,score,created,submitted FROM attempts WHERE device=? AND submitted IS NOT NULL ORDER BY submitted DESC LIMIT 50",(device,)).fetchall()
        history=[]
        for key,task_id,status,raw_questions,raw_answers,score,created,submitted in rows:
            task=self.definition(key,task_id); answers=json.loads(raw_answers or '{}')
            questions=[]
            for q in json.loads(raw_questions):
                value=answers.get(q['id'],'')
                questions.append({'id':q['id'],'prompt':q['prompt'],'answer':value,'expected':q['expected'],'correct':bool(value.strip()) and value.strip()==q['expected'],'choices':q.get('choices',[])})
            history.append({'id':key,'taskId':task_id,'title':task['title'],'category':task.get('category'),'difficulty':task.get('difficulty'), 'status':status,'score':score,'created':created,'submitted':submitted,'questions':questions,'declaration':answers.get('declaration')})
        return history
    def decide(self,device,key,approved):
        with self.db:
            row=self.db.execute('SELECT task,status FROM attempts WHERE id=? AND device=?',(key,device)).fetchone()
            if not row or row[1]!='PENDING_PARENT':raise ValueError('No pending attempt')
            task=self.definition(key,row[0]);minutes=task['minutes']
            if approved:self._check_daily_limit(device,task)
            self.db.execute('UPDATE attempts SET status=? WHERE id=?',('APPROVED' if approved else 'REJECTED',key))
            if approved:self.db.execute('INSERT INTO rewards(id,attempt,device,minutes,issued) VALUES(?,?,?,?,?)',(secrets.token_hex(16),key,device,minutes,time.time()))
    def grant(self,device):
        row=self.db.execute('SELECT id,attempt,minutes FROM rewards WHERE device=? AND delivered=0 ORDER BY rowid LIMIT 1',(device,)).fetchone()
        return {'grantId':row[0],'attemptId':row[1],'minutes':row[2]} if row else None
    def ack(self,device,grant):
        with self.db:self.db.execute('UPDATE rewards SET delivered=1 WHERE device=? AND id=?',(device,grant))
    def progress(self,device):
        row=self.db.execute('SELECT COUNT(*),COALESCE(SUM(minutes),0) FROM rewards WHERE device=?',(device,)).fetchone()
        return vars(ChildProgress(*row))

    def latest(self,device):
        row=self.db.execute('SELECT id,status FROM attempts WHERE device=? ORDER BY created DESC LIMIT 1',(device,)).fetchone()
        return {'id':row[0],'status':row[1]} if row else None

    def task_statuses(self,device):
        rows=self.db.execute("SELECT task,status FROM attempts WHERE device=? ORDER BY created DESC,rowid DESC",(device,)).fetchall()
        statuses={}
        for task,status in rows:statuses.setdefault(task,status)
        return statuses

    def analytics(self,device):
        daily=[dict(day=r[0],attempts=r[1],completed=r[2],correct=r[3],questions=r[4]) for r in self.db.execute("SELECT date(created,'unixepoch'),COUNT(*),SUM(status='APPROVED'),COALESCE(SUM(score),0),COALESCE(SUM(json_array_length(questions)),0) FROM attempts WHERE device=? AND status!='STARTED' GROUP BY 1 ORDER BY 1 DESC LIMIT 30",(device,))]
        rewards=[dict(day=r[0],minutes=r[1]) for r in self.db.execute("SELECT date(a.created,'unixepoch'),SUM(r.minutes) FROM rewards r JOIN attempts a ON a.id=r.attempt WHERE r.device=? GROUP BY 1 ORDER BY 1 DESC LIMIT 30",(device,))]
        categories=[dict(category=r[0],completed=r[1]) for r in self.db.execute("SELECT COALESCE(json_extract(d.body,'$.category'),a.task),COUNT(*) FROM attempts a LEFT JOIN attempt_definitions d ON d.attempt=a.id WHERE a.device=? AND a.status='APPROVED' GROUP BY 1",(device,))]
        skills=[]
        for category,correct,questions,completed in self.db.execute("""SELECT COALESCE(json_extract(d.body,'$.category'),a.task),COALESCE(SUM(a.score),0),COALESCE(SUM(json_array_length(a.questions)),0),SUM(a.status='APPROVED') FROM attempts a LEFT JOIN attempt_definitions d ON d.attempt=a.id WHERE a.device=? AND a.status NOT IN ('STARTED','ABANDONED') GROUP BY 1""",(device,)):
            skills.append({'category':category,'correct':correct,'questions':questions,'completed':completed})
        timing=self.db.execute("SELECT COUNT(*),COALESCE(SUM(MIN(3600,MAX(0,submitted-created))),0) FROM attempts WHERE device=? AND submitted IS NOT NULL AND submitted>=created",(device,)).fetchone()
        return {'daily':daily,'rewards':rewards,'categories':categories,'skills':skills,'elapsedSeconds':int(timing[1]),'timedAttempts':timing[0]}
