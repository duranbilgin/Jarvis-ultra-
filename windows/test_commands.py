import unittest
from unittest.mock import patch
from commands import execute

class CommandsTest(unittest.TestCase):
    @patch('commands.subprocess.Popen')
    def test_calculator(self, launch):
        self.assertEqual(execute('Hesap makinesini aç'),'Uygulama başlatma isteği gönderildi.')
        launch.assert_called_once_with(['calc.exe'])
    def test_unknown(self):
        self.assertEqual(execute('bilinmeyen'),'Bu komut henüz desteklenmiyor.')
if __name__=='__main__':
    unittest.main()
