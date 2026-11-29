import json,random,pytest
from academy.content.english.generator import generate,WORDS
from parent_console.reward_engine import RewardEngine

@pytest.mark.parametrize('difficulty',[1,5,9])
def test_vocabulary_content_correct_distractors_and_variety(difficulty):
    rng=random.Random(difficulty);prompts=set()
    for i in range(500):
        q=generate(difficulty,i,rng.randrange);en,tr=WORDS[q['vocabularyIndex']]
        options=q['choices'];correct=next(x['text'] for x in options if x['id']==q['expected'])
        assert correct==(en if difficulty==5 else tr)
        assert len({x['text'] for x in options})==3 and q['hint'] and q['explanation']
        prompts.add(q['prompt'])
    assert len(prompts)>=30


def test_english_quiz_is_server_graded_and_existing_manual_tasks_stay_manual(tmp_path):
    engine=RewardEngine(tmp_path/'rewards.sqlite3')
    try:
        task={'id':'english','title':'Kelimeler','category':'İngilizce','minutes':5,'validation':'automatic','questionCount':5,'minimumCorrect':4}
        engine.configure('child',task);attempt=engine.begin('child','boot','profile','english')
        assert len(attempt['questions'])==5 and all('expected' not in q for q in attempt['questions'])
        assert all(len(q['choices'])==3 and q['hint'] for q in attempt['questions'])
        raw=json.loads(engine.db.execute('select questions from attempts where id=?',(attempt['attemptId'],)).fetchone()[0]);answers={q['id']:q['expected'] for q in raw}
        result=engine.submit('child','boot',attempt['attemptId'],answers)
        assert result['status']=='APPROVED' and result['score']==5 and engine.progress('child')['minutes_earned']==5
        manual={'id':'manual','title':'Manuel görev','category':'İngilizce','minutes':3,'validation':'parent'}
        engine.configure('child',manual);assert not engine.begin('child','boot','profile','manual')['questions']
    finally:engine.db.close()

def test_default_english_is_visible_illustrated_and_respects_family_override(tmp_path):
    engine=RewardEngine(tmp_path/'english-default.sqlite3')
    try:
        task=next(t for t in engine.catalog('family-a') if t['id']=='language')
        assert task['contentKind']=='english_vocabulary'
        attempt=engine.begin('family-a','boot','child','language')
        assert len(attempt['questions'])==5
        assert all(q.get('illustration') and 'expected' not in q for q in attempt['questions'])
        raw=json.loads(engine.db.execute('SELECT questions FROM attempts WHERE id=?',(attempt['attemptId'],)).fetchone()[0])
        assert len({q['vocabularyIndex'] for q in raw})==5
        engine.configure('family-a',{**task,'enabled':False})
        assert not any(t['id'].endswith('language') for t in engine.catalog('family-a'))
        assert any(t['id']=='language' for t in engine.catalog('family-b'))
    finally:
        engine.db.close()
