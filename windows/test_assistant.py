import unittest
from unittest.mock import patch, MagicMock
from assistant import chat

class AssistantTest(unittest.TestCase):
    @patch('assistant.urllib.request.build_opener')
    def test_offline(self, opener):
        opener.return_value.open.side_effect=OSError('offline')
        self.assertIn('hazır değil',chat('Merhaba'))
    @patch('assistant.urllib.request.build_opener')
    def test_response(self, opener):
        response=opener.return_value.open.return_value.__enter__.return_value
        response.read.return_value=b'{"message":{"content":"Merhaba"}}'
        self.assertEqual(chat('Merhaba'),'Merhaba')
if __name__=='__main__':
    unittest.main()
