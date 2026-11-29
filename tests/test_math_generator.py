import random
import pytest
from academy.content.mathematics.generator import generate, SKILLS
from parent_console.reward_engine import RewardEngine

@pytest.mark.parametrize('difficulty',[1,5,9])
@pytest.mark.parametrize('skill',SKILLS)
def test_generated_math_answers_hints_and_variety(skill,difficulty):
    rng=random.Random(100+difficulty);prompts=set()
    for i in range(500):
        q=generate(skill,difficulty,i,rng.randrange);a,b=q['operands'];value=int(q['expected'])
        assert q['hint'] and q['explanation'] and q['contentVersion']=='1.0.0'
        assert value=={'addition':lambda:a+b,'subtraction':lambda:a-b,'multiplication':lambda:a*b,'division':lambda:a//b,'comparison':lambda:max(a,b),'patterns':lambda:a+3*b}[skill]()
        if skill=='division':assert b>0 and a%b==0
        prompts.add(q['prompt'])
    assert len(prompts)>=30


def test_math_configuration_and_answers_remain_server_side(tmp_path):
    engine=RewardEngine(tmp_path/'rewards.sqlite3')
    try:
        task={'id':'math-exercise','title':'Örüntüler','category':'matematik','minutes':5,'validation':'automatic','questionCount':5,'minimumCorrect':4,'mathSkills':['patterns']}
        engine.configure('child',task)
        for invalid in ([],['bad'],['addition','addition'],[{}]):
            with pytest.raises(ValueError):engine.configure('child',{**task,'mathSkills':invalid})
        attempt=engine.begin('child','boot','profile',task['id'])
        assert len(attempt['questions'])==5
        assert all('expected' not in q and 'operands' not in q for q in attempt['questions'])
        assert all(q['hint'] and ',' in q['prompt'] for q in attempt['questions'])
        import json
        row=engine.db.execute('select questions from attempts where id=?',(attempt['attemptId'],)).fetchone()
        answers={q['id']:q['expected'] for q in json.loads(row[0])}
        result=engine.submit('child','boot',attempt['attemptId'],answers)
        assert result['status']=='APPROVED' and result['score']==5
        assert all(q['explanation'] for q in result['results'])
        assert engine.progress('child')['minutes_earned']==5
    finally:engine.db.close()
