import unittest
from unittest.mock import patch, MagicMock
from assistant import chat

@patch("embedded.ready", return_value=False)
class AssistantTest(unittest.TestCase):
    @patch('assistant.urllib.request.build_opener')
    def test_offline(self, opener, ready):
        opener.return_value.open.side_effect=OSError('offline')
        self.assertIn('hazır değil',chat('Merhaba'))
    @patch('assistant.urllib.request.build_opener')
    def test_response(self, opener, ready):
        response=opener.return_value.open.return_value.__enter__.return_value
        response.read.return_value=b'{"message":{"content":"Merhaba"}}'
        self.assertEqual(chat('Merhaba'),'Merhaba')
if __name__=='__main__':
    unittest.main()
