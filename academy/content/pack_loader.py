"""Validated, immutable Academy grade-two package; answer keys stay on the parent server."""
from functools import lru_cache
from hashlib import sha256
from pathlib import Path, PurePosixPath
import json
import re
import zipfile

PACKAGE = Path(__file__).resolve().parent / 'packs' / 'atlaskid_tr_grade02_1_0_0.zip'
PACKAGE_SHA256 = 'ddb2a0a8c6a12a368d3ae39855666358c2f20342390ea44de6d0eb710336ca9c'
ROOT = 'AtlasKid-Academy-TR-Grade02-v1.0.0/'
SUPPORTED = frozenset(('native_choice', 'native_text', 'choice_fallback'))

@lru_cache(maxsize=1)
def load_pack():
    data = PACKAGE.read_bytes()
    if sha256(data).hexdigest() != PACKAGE_SHA256:
        raise ValueError('Akademi paketinin özeti doğrulanamadı.')
    with zipfile.ZipFile(PACKAGE) as z:
        names=z.namelist()
        if len(names)!=len(set(names)) or z.testzip() is not None: raise ValueError('Akademi paketi bozuk.')
        for name in names:
            p=PurePosixPath(name)
            if not name.startswith(ROOT) or p.is_absolute() or '..' in p.parts or '\\' in name: raise ValueError('Geçersiz paket yolu.')
        manifest=json.loads(z.read(ROOT+'manifest.json'))
        if manifest.get('package_id')!='atlaskid-academy-tr-grade02' or manifest.get('content_version')!='1.0.0' or manifest.get('test_count')!=600 or manifest.get('question_count')!=6000: raise ValueError('Akademi bildirimi geçersiz.')
        checks={}
        for line in z.read(ROOT+'SHA256SUMS.txt').decode('utf-8-sig').splitlines():
            match=re.fullmatch(r'([0-9a-f]{64})\s+(.+)',line.strip())
            if not match or match[2] in checks: raise ValueError('Akademi dosya özeti geçersiz.')
            checks[match[2]]=match[1]
        expected={n[len(ROOT):] for n in names if not n.endswith('/') and n!=ROOT+'SHA256SUMS.txt'}
        if set(checks)!=expected: raise ValueError('Akademi dosyaları eksik veya fazla.')
        for name,digest in checks.items():
            if sha256(z.read(ROOT+name)).hexdigest()!=digest: raise ValueError('Akademi dosyası doğrulanamadı.')
        files=manifest.get('files',[])
        if len(files)!=600 or len(set(files))!=600: raise ValueError('Akademi test listesi geçersiz.')
        tests=[]; question_ids=set(); test_ids=set()
        for name in files:
            if name not in checks or not re.fullmatch(r'[a-z-]+/AK-TR02-[A-Z]+-\d{4}\.json',name): raise ValueError('Akademi test yolu geçersiz.')
            test=json.loads(z.read(ROOT+name));tid=test.get('test_id'); questions=test.get('questions',[])
            if tid in test_ids or not isinstance(tid,str) or len(questions)!=10: raise ValueError('Akademi test kimliği geçersiz.')
            test_ids.add(tid)
            if test.get('category')!=name.split('/')[0] or test.get('content_version')!='1.0.0': raise ValueError('Akademi test sürümü geçersiz.')
            for q in questions:
                qid=q.get('question_id');answer=q.get('correct_answer');options=q.get('options')
                if not isinstance(qid,str) or qid in question_ids or q.get('test_id')!=tid or not isinstance(answer,str) or not answer.strip() or not q.get('question_text') or not isinstance(options,list): raise ValueError('Akademi soru kaydı geçersiz.')
                question_ids.add(qid)
                if options:
                    ids=[o.get('id') for o in options]
                    if len(ids)!=len(set(ids)) or answer not in ids or any(not o.get('text') for o in options): raise ValueError('Akademi seçenekleri geçersiz.')
                media=q.get('media_asset')
                if media and ('assets/'+Path(media).name not in checks or '/' in Path(media).name): raise ValueError('Akademi görseli eksik.')
            tests.append(test)
        if len(question_ids)!=6000: raise ValueError('Akademi soru sayısı geçersiz.')
        return tuple(tests)

def compatible_tests(category):
    return tuple(t for t in load_pack() if t['category']==category and all(q.get('app_support') in SUPPORTED and not q.get('media_asset') for q in t['questions']))

def to_attempt(test):
    questions=[]
    for q in test['questions']:
        item={'id':q['question_id'],'prompt':q['question_text'],'expected':q['correct_answer'], 'hint':q.get('hint') or '', 'explanation':q.get('explanation') or ''}
        if q['options']:item['choices']=[{'id':o['id'],'text':o['text']} for o in q['options']]
        questions.append(item)
    return questions
