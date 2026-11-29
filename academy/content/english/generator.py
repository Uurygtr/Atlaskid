"""Original bilingual vocabulary exercises, version 1.0.0."""
import secrets

VERSION='1.0.0'
WORDS=(('cat','kedi'),('dog','köpek'),('bird','kuş'),('fish','balık'),('horse','at'),
       ('rabbit','tavşan'),('lion','aslan'),('tiger','kaplan'),('bear','ayı'),('monkey','maymun'),
       ('apple','elma'),('pear','armut'),('orange','portakal'),('banana','muz'),('lemon','limon'),
       ('book','kitap'),('pencil','kurşun kalem'),('table','masa'),('chair','sandalye'),('door','kapı'),
       ('window','pencere'),('bag','çanta'),('ball','top'),('kite','uçurtma'),('tree','ağaç'),
       ('flower','çiçek'),('house','ev'),('car','araba'),('boat','tekne'),('star','yıldız'),
       ('sun','güneş'),('moon','ay'),('cloud','bulut'),('umbrella','şemsiye'),('egg','yumurta'))


# Original emoji illustrations identify the subject, never the answer choice.
ILLUSTRATIONS=('🐈','🐕','🐦','🐟','🐎','🐇','🦁','🐅','🐻','🐒',
               '🍎','🍐','🍊','🍌','🍋','📖','✏️','🪑','🪑','🚪',
               '🪟','🎒','⚽','🪁','🌳','🌼','🏠','🚗','⛵','⭐',
               '☀️','🌙','☁️','☂️','🥚')


def generate(difficulty,question_id,randbelow=secrets.randbelow,exclude=None):
    if type(difficulty) is not int or not 1<=difficulty<=10:raise ValueError('Invalid vocabulary difficulty')
    band=1 if difficulty<=3 else 2 if difficulty<=6 else 3
    available=[i for i in range(len(WORDS)) if i not in (exclude or set())]
    if not available: available=list(range(len(WORDS)))
    index=available[randbelow(len(available))];en,tr=WORDS[index]
    other=[i for i in range(len(WORDS)) if i!=index]; picks=[]
    for _ in range(2):picks.append(other.pop(randbelow(len(other))))
    indices=[index]+picks
    for i in range(len(indices)-1,0,-1):
        j=randbelow(i+1);indices[i],indices[j]=indices[j],indices[i]
    if band==1:
        prompt=f'“{en}” sözcüğünün Türkçesi hangisi?'; choices=[WORDS[i][1] for i in indices];correct=tr
        hint=f'“{en}” sözcüğünün anlamını düşün.';explanation=f'“{en}” Türkçede “{tr}” demektir.'
    elif band==2:
        prompt=f'“{tr}” İngilizcede nasıl söylenir?';choices=[WORDS[i][0] for i in indices];correct=en
        hint=f'İngilizce sözcük “{en[0]}” harfiyle başlar.';explanation=f'“{tr}” İngilizcede “{en}” demektir.'
    else:
        article='an' if en[0] in 'aeiou' else 'a'
        prompt=f'“This is {article} {en}.” cümlesindeki nesne hangisi?';choices=[WORDS[i][1] for i in indices];correct=tr
        hint=f'Cümledeki “{en}” sözcüğüne dikkat et.';explanation=f'“This is {article} {en}.” cümlesindeki “{en}” sözcüğü “{tr}” anlamına gelir.'
    correct_position=choices.index(correct)
    return {'id':str(question_id),'prompt':prompt,'expected':chr(65+correct_position),'hint':hint,'explanation':explanation,
            'choices':[{'id':chr(65+i),'text':choice} for i,choice in enumerate(choices)],
            'contentVersion':VERSION,'difficultyBand':band,'vocabularyIndex':index,'illustration':ILLUSTRATIONS[index]}
