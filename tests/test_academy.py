import json
import pytest
from parent_console.reward_engine import RewardEngine

def test_reading_quiz_public_data_feedback_and_reward_once(tmp_path):
    engine=RewardEngine(tmp_path/'academy.db')
    assert any(t['id']=='reading-story' for t in engine.catalog('tablet'))
    attempt=engine.begin('tablet','boot','child','reading-story')
    assert 'fidan' in attempt['passage'] and len(attempt['questions'])==5
    assert all(len(q['choices'])==3 and 'expected' not in q for q in attempt['questions'])
    assert 'expected' not in json.dumps(attempt)
    assert 'explanation' not in json.dumps(attempt)
    assert all(q.get('hint') for q in attempt['questions'])
    private=json.loads(engine.db.execute('SELECT questions FROM attempts WHERE id=?',(attempt['attemptId'],)).fetchone()[0])
    answers={q['id']:q['expected'] for q in private}
    answers['0']='C'
    result=engine.submit('tablet','boot',attempt['attemptId'],answers)
    assert result['status']=='PENDING_PARENT' and result['score']==4
    assert engine.grant('tablet') is None
    engine.decide('tablet',attempt['attemptId'],True)
    assert result['results'][0]['id']=='0' and result['results'][0]['correct'] is False
    assert result['results'][0]['explanation']
    assert engine.progress('tablet')=={'completed':1,'minutes_earned':10}
    assert engine.submit('tablet','boot',attempt['attemptId'],answers)['status']=='APPROVED'
    assert engine.progress('tablet')['minutes_earned']==10
    with pytest.raises(ValueError):engine.submit('other','boot',attempt['attemptId'],answers)
    engine.db.close()

def test_reading_incorrect_answers_do_not_grant_reward(tmp_path):
    engine=RewardEngine(tmp_path/'academy.db');a=engine.begin('tablet','boot','child','reading-story')
    private=json.loads(engine.db.execute('SELECT questions FROM attempts WHERE id=?',(a['attemptId'],)).fetchone()[0])
    answers={q['id']:('B' if q['expected']!='B' else 'C') for q in private}
    result=engine.submit('tablet','boot',a['attemptId'],answers)
    assert result['status']=='RETRY_REQUIRED' and result['score']==0 and engine.grant('tablet') is None
    engine.db.close()

def test_parent_can_configure_reading_and_threshold(tmp_path):
    engine=RewardEngine(tmp_path/'academy.db')
    task=engine.configure('tablet',{'title':'Okuma','category':'okuma','minutes':8,'validation':'automatic','minimumCorrect':3})
    assert engine.begin('tablet','boot','child',task['id'])['minimumCorrect']==3
    with pytest.raises(ValueError):engine.configure('tablet',{**task,'minimumCorrect':6})
    engine.db.close()


def test_reward_timezone_midnight_and_parent_change(tmp_path):
    from datetime import datetime, timezone
    from unittest.mock import patch
    engine=RewardEngine(tmp_path/'academy.db')
    assert engine.reward_timezone('tablet')=='Europe/Istanbul'
    before=datetime(2026,1,1,20,59,tzinfo=timezone.utc).timestamp()
    after=before+120
    with patch('parent_console.reward_engine.time.time',return_value=before):
        a=engine.begin('tablet','boot','child','reading')
        engine.submit('tablet','boot',a['attemptId'],{'declaration':'ok'})
        engine.decide('tablet',a['attemptId'],True)
    with patch('parent_console.reward_engine.time.time',return_value=after):
        assert engine.begin('tablet','boot','child','reading')
        engine.set_reward_timezone('tablet','UTC')
        with pytest.raises(ValueError,match='sınırına'):engine.begin('tablet','boot','child','reading')
        with pytest.raises(ValueError,match='time zone'):engine.set_reward_timezone('tablet','Not/AZone')
    engine.db.close()

def test_clock_rollback_fails_closed(tmp_path):
    from unittest.mock import patch
    engine=RewardEngine(tmp_path/'academy.db');now=1800000000
    with patch('parent_console.reward_engine.time.time',return_value=now):
        a=engine.begin('tablet','boot','child','reading')
        engine.submit('tablet','boot',a['attemptId'],{'declaration':'ok'});engine.decide('tablet',a['attemptId'],True)
    with patch('parent_console.reward_engine.time.time',return_value=now-600):
        with pytest.raises(ValueError,match='Saat geriye'):engine.begin('tablet','boot','child','reading')
    engine.db.close()


def test_learning_analytics_use_recorded_attempts_and_elapsed_estimate(tmp_path):
    from unittest.mock import patch
    engine=RewardEngine(tmp_path/'academy.db')
    with patch('parent_console.reward_engine.time.time',return_value=1800000000):
        attempt=engine.begin('tablet','boot','child','reading-story')
    private=json.loads(engine.db.execute('SELECT questions FROM attempts WHERE id=?',(attempt['attemptId'],)).fetchone()[0])
    with patch('parent_console.reward_engine.time.time',return_value=1800000120):
        engine.submit('tablet','boot',attempt['attemptId'],{q['id']:q['expected'] for q in private})
        engine.decide('tablet',attempt['attemptId'],True)
    analytics=engine.analytics('tablet')
    reading=next(item for item in analytics['skills'] if item['category']=='okuma')
    assert reading['correct']==5 and reading['questions']==5 and reading['completed']==1
    assert analytics['elapsedSeconds']==120 and analytics['timedAttempts']==1
    assert engine.analytics('other')['timedAttempts']==0
    engine.db.close()


def test_reading_types_keep_comprehension_and_physical_book_separate(tmp_path):
    engine=RewardEngine(tmp_path/'academy.db')
    base={'title':'Okuma','category':'okuma','minutes':8,'validation':'parent','minimumCorrect':3}
    story=engine.configure('tablet',{**base,'contentKind':'reading_comprehension'})
    attempt=engine.begin('tablet','boot','child',story['id'])
    assert attempt['passage'] and len(attempt['questions'])==5
    private=json.loads(engine.db.execute('SELECT questions FROM attempts WHERE id=?',(attempt['attemptId'],)).fetchone()[0])
    result=engine.submit('tablet','boot',attempt['attemptId'],{q['id']:q['expected'] for q in private})
    assert result['status']=='PENDING_PARENT' and engine.grant('tablet') is None
    engine.decide('tablet',attempt['attemptId'],True)
    assert engine.grant('tablet')['minutes']==8
    book=engine.configure('tablet',{**base,'contentKind':'physical_book'})
    physical=engine.begin('tablet','boot','child',book['id'])
    assert physical['passage'] is None and physical['questions']==[]
    assert engine.submit('tablet','boot',physical['attemptId'],{'declaration':'Okudum'})['status']=='PENDING_PARENT'
    assert len(engine.pending('tablet'))==1
    with pytest.raises(ValueError,match='parent verification'):
        engine.configure('tablet',{**base,'validation':'automatic','contentKind':'physical_book'})
    with pytest.raises(ValueError,match='reading threshold'):
        engine.configure('tablet',{**base,'contentKind':'reading_comprehension','minimumCorrect':6})
    engine.db.close()


def test_learning_history_records_actual_answers_and_unanswered(tmp_path):
    engine=RewardEngine(tmp_path/'academy.db')
    attempt=engine.begin('tablet','boot','child','reading-story')
    private=json.loads(engine.db.execute('SELECT questions FROM attempts WHERE id=?',(attempt['attemptId'],)).fetchone()[0])
    answers={q['id']:q['expected'] for q in private};answers['0']='';answers['1']='not-the-answer'
    result=engine.submit('tablet','boot',attempt['attemptId'],answers)
    assert result['score']==3 and result['status']=='RETRY_REQUIRED'
    row=engine.history('tablet')[0]
    assert row['taskId']=='reading-story' and len(row['questions'])==5
    assert row['questions'][0]['answer']=='' and not row['questions'][0]['correct']
    assert row['questions'][1]['answer']=='not-the-answer' and not row['questions'][1]['correct']
    assert row['questions'][2]['correct'] and row['questions'][2]['expected']==answers['2']
    assert engine.history('other')==[] and engine.grant('tablet') is None
    engine.db.close()


def test_pending_result_status_does_not_hide_other_assigned_tasks(tmp_path):
    engine=RewardEngine(tmp_path/'academy.db')
    previous=engine.begin('tablet','boot','child','reading')
    engine.submit('tablet','boot',previous['attemptId'],{'declaration':'Okudum'})
    statuses=engine.task_statuses('tablet')
    assert statuses['reading']=='PENDING_PARENT'
    assert statuses.get('math-5','ASSIGNED')=='ASSIGNED'
    math=engine.begin('tablet','boot','child','math-5')
    assert len(math['questions'])==5
    assert engine.task_statuses('tablet')=={'math-5':'STARTED','reading':'PENDING_PARENT'}
    assert engine.task_statuses('other')=={}
    engine.db.close()

def test_fifteen_question_math_history_contains_each_actual_answer(tmp_path):
    engine=RewardEngine(tmp_path/'math-history.sqlite3')
    try:
        task=engine.configure('tablet',{'id':'math-assessment','title':'Matematik testi','category':'matematik','minutes':5,'validation':'parent','questionCount':15,'minimumCorrect':12,'mathSkills':['addition','subtraction']})
        attempt=engine.begin('tablet','boot','child',task['id'])
        private=json.loads(engine.db.execute('SELECT questions FROM attempts WHERE id=?',(attempt['attemptId'],)).fetchone()[0])
        answers={q['id']:q['expected'] for q in private}
        answers[private[0]['id']]=''
        result=engine.submit('tablet','boot',attempt['attemptId'],answers)
        assert result['score']==14 and result['status']=='PENDING_PARENT'
        row=engine.history('tablet')[0]
        assert len(row['questions'])==15
        for question in row['questions']:
            assert question['answer']==answers[question['id']]
            assert question['expected']==next(q['expected'] for q in private if q['id']==question['id'])
            assert question['correct']==bool(question['answer'])
        engine.decide('tablet',attempt['attemptId'],True)
        assert engine.grant('tablet')['minutes']==5
    finally:engine.db.close()
