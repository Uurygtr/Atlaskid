"""Original procedural questions. Expected answers never leave the trusted service.

Version 1.0.0. Difficulty is parent-configured, not a medical assessment.
"""
import secrets

VERSION = '1.0.0'
SKILLS = ('addition', 'subtraction', 'multiplication', 'division', 'comparison', 'patterns')


def generate(skill, difficulty, question_id, randbelow=secrets.randbelow):
    if skill not in SKILLS or type(difficulty) is not int or not 1 <= difficulty <= 10:
        raise ValueError('Invalid mathematics skill or difficulty')
    band = 1 if difficulty <= 3 else 2 if difficulty <= 6 else 3
    limit = (10, 50, 100)[band-1]
    number = lambda n: randbelow(n) + 1
    if skill == 'addition':
        a, b = number(limit), number(limit)
        answer = a + b; prompt = f'{a} + {b} = ?'
        hint = 'Sayıları parçalara ayırarak toplayabilirsin.'
        explanation = f'{a} ile {b} toplandığında {answer} eder.'
    elif skill == 'subtraction':
        a, b = number(limit), number(limit)
        a, b = max(a,b), min(a,b); answer = a-b; prompt = f'{a} − {b} = ?'
        hint = 'Büyük sayıdan başlayıp küçük sayı kadar geri say.'
        explanation = f'{a} sayısından {b} çıkarıldığında {answer} kalır.'
    elif skill == 'multiplication':
        a, b = number((6, 10, 12)[band-1]), number((6, 10, 12)[band-1])
        answer = a*b; prompt = f'{a} × {b} = ?'
        hint = 'Aynı sayıyı tekrar tekrar toplamayı dene.'
        explanation = f'{a} tane {b} toplamı {answer} eder.'
    elif skill == 'division':
        b, answer = number((6,10,12)[band-1]), number((6,10,12)[band-1])
        a = b*answer; prompt = f'{a} ÷ {b} = ?'
        hint = 'Bölünen sayıyı eşit gruplara ayırmayı düşün.'
        explanation = f'{a} sayısı {b} eşit gruba ayrılırsa her grupta {answer} olur.'
    elif skill == 'comparison':
        a, b = number(limit), number(limit)
        if a == b: b = b % limit + 1
        answer=max(a,b);prompt=f'{a} ve {b} sayılarından büyük olanı yaz.'
        hint='Önce onlar basamağını, sonra birler basamağını karşılaştır.'
        explanation=f'{answer}, diğer sayıdan büyüktür.'
    else:
        a, b = number(limit), number((3,7,12)[band-1])
        answer=a+3*b;prompt=f'{a}, {a+b}, {a+2*b}, ?'
        hint='Komşu sayılar arasındaki artışa bak.'
        explanation=f'Her adımda {b} eklenir; sıradaki sayı {answer} olur.'
    return {'id':str(question_id), 'prompt':prompt, 'expected':str(answer), 'hint':hint,
            'explanation':explanation, 'skill':skill, 'difficultyBand':band,
            'operands':[a,b], 'contentVersion':VERSION}
