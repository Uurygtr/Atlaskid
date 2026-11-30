import json
import unittest
from unittest.mock import patch
from academy.content.pack_loader import load_pack, compatible_tests
from parent_console.reward_engine import RewardEngine, PACK_CATEGORIES

class AcademyPackageIntegrationTests(unittest.TestCase):
    def test_package_integrity_and_unsupported_media_exclusion(self):
        tests=load_pack()
        self.assertEqual(600,len(tests))
        self.assertEqual(6000,sum(len(t['questions']) for t in tests))
        self.assertEqual(439,sum(len(compatible_tests(category)) for category in PACK_CATEGORIES))
        for category in PACK_CATEGORIES:
            for t in compatible_tests(category):
                self.assertTrue(all(not q.get('media_asset') and q['app_support'] in ('native_choice','native_text','choice_fallback') for q in t['questions']))

    def test_parent_control_and_attempt_snapshot(self):
        engine=RewardEngine(':memory:')
        for template in (t for t in engine.templates() if t.get('contentKind')=='academy_pack'):
            category=template['packCategory']
            task=engine.configure('device',{**template,'id':'assigned-'+category})
            with self.assertRaises(ValueError):
                engine.configure('device',{**task,'validation':'automatic'})
            attempt=engine.begin('device','boot','profile',task['id'])
            self.assertEqual(10,len(attempt['questions']))
            self.assertTrue(all('expected' not in q and 'explanation' not in q for q in attempt['questions']))
            definition=engine.definition(attempt['attemptId'])
            self.assertEqual('1.0.0',definition['contentVersion'])
            self.assertTrue(definition['packTestId'])
            row=engine.db.execute('SELECT questions FROM attempts WHERE id=?',(attempt['attemptId'],)).fetchone()
            answers={q['id']:q['expected'] for q in json.loads(row[0])}
            result=engine.submit('device','boot',attempt['attemptId'],answers)
            self.assertEqual((10,'PENDING_PARENT'),(result['score'],result['status']))
            self.assertIsNone(engine.grant('device'))
            engine.decide('device',attempt['attemptId'],True)
            self.assertEqual(10,engine.grant('device')['minutes'])
            engine.db.execute('UPDATE rewards SET delivered=1 WHERE device=?',('device',))

if __name__=='__main__': unittest.main()
