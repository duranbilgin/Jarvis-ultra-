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

class Arithmetic(unittest.TestCase):
    def test_local(self):
        from arithmetic import calculate
        for prompt,expected in [('(2+3) çarpı 4 kaç eder?', '20'),('6-3-2','1'),
                                ('1,25 artı 1,5','2,75'),('2+3*4','14'),('7x8','56')]:
            self.assertEqual(calculate(prompt),expected)
        self.assertIsNone(calculate('2+3; print(4)'))
        self.assertIn('tanımsız',calculate('8/(2-2)'))
        self.assertIn('anlaşılmadı',calculate('7+(4'))
