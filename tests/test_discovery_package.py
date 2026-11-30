import json
import re
from pathlib import Path

ROOT=Path(__file__).resolve().parents[1]/'android_app/app/src/main/res'

def test_discovery_package_has_300_unique_cards_and_all_images():
    cards=json.loads((ROOT/'raw/ak_discovery_cards.json').read_text(encoding='utf-8'))
    assert len(cards)==300
    assert len({c['id'] for c in cards})==300
    assert {grade:sum(grade in c['grades'] for c in cards) for grade in (1,2,3)}=={1:100,2:100,3:100}
    for card in cards:
        assert all(card.get(k) for k in ('title','fact','question','answer','illustration','illustrationAlt'))
        name=card['illustration']
        assert re.fullmatch(r'ak_discovery_[0-9a-f]{14}',name)
        assert (ROOT/'drawable-nodpi'/f'{name}.png').is_file()
