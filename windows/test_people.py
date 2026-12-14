import unittest
from unittest.mock import patch
import people
from assistant import chat


class PeopleTest(unittest.TestCase):
    @patch('assistant.embedded.answer',side_effect=AssertionError)
    @patch('urllib.request.build_opener',side_effect=AssertionError)
    def test_offline(self,*_):
        for q in ('Aras bulut iynemli kimdir','Aras Bulut İynemli kim?', 'Kimdir Aras Bulut İynemli?','ARAS BULUT IYNEMLI KIMDIR'):
            answer=chat(q)
            self.assertIn('oyuncudur',answer)
            self.assertIn('1990',answer)
            self.assertIn('Vikipedi',answer)
        self.assertEqual(chat('Bilinmeyen Kişi kimdir?'),people.MISSING)
        self.assertIn('biyokimyager',chat('Aziz Sancar kimdir'))

    @patch('urllib.request.build_opener')
    def test_reject_ambiguous_or_wrong_page(self,opener):
        page=opener.return_value.open.return_value.__enter__.return_value
        page.read.return_value=b'{"title":"A B","type":"disambiguation","extract":"test","wikibase_item":"Q1"}'
        self.assertEqual(people.lookup('A B'),people.MISSING)
        page.read.return_value=b'{"title":"X Y","type":"standard","extract":"test","wikibase_item":"Q1"}'
        self.assertEqual(people.lookup('A B'),people.MISSING)
        opener.return_value.open.side_effect=TimeoutError()
        self.assertEqual(people.lookup('A B'),people.MISSING)

    def test_unrelated(self):
        self.assertIsNone(people.subject('Bugün hava nasıl?'))
        self.assertFalse(people.valid('Test user?query=1'))
