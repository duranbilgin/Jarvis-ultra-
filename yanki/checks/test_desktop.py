"""Run after building yanki.dll or libyanki.so."""
from pathlib import Path
import sys
import unittest
from unittest.mock import patch
sys.path.insert(0,str(Path(__file__).resolve().parents[2]/'windows'))
from yanki_desktop import Dialogue, private_command


class DesktopTest(unittest.TestCase):
    def test_follow_up(self):
        d=Dialogue()
        self.assertEqual(d.think('2400 TL’ye %20 indirim yap')['answer'],'1920 TL')
        self.assertEqual(d.think('kalanı üç kişiye böl')['answer'],'640 TL')
        self.assertEqual(d.think('sonuca %10 KDV ekle')['answer'],'704 TL')
        self.assertEqual(d.think('sonucu unut')['kind'],'forget')
        self.assertNotEqual(d.think('kalanı ikiye böl')['kind'],'number')

    def test_intervening_text_expires_context(self):
        d=Dialogue()
        d.think('2400 TL’ye %20 indirim yap')
        d.think('saati söyle')
        self.assertIsNone(d.previous)
        with patch('yanki_desktop.time.monotonic',side_effect=[1,302]):
            d.think('2400 TL’ye %20 indirim yap')
            self.assertNotEqual(d.think('kalanı üç kişiye böl')['kind'],'number')

    def test_mixed_plan_is_data(self):
        d=Dialogue()
        r=d.think('Önce pilimi göster sonra saati söyle ardından WhatsApp aç')
        self.assertEqual(r['steps'][2]['kind'],'draft')
        self.assertIn('Saat',r['steps'][1]['answer'])
        d.forget()
        self.assertIsNone(d.plan)

    def test_private_prefix(self):
        for text in ('Yankı, kaynaklarıma göre onarım ne zaman?', 'Aklında tut 2026 anılarım', 'Hafızama ekle 7'):
            self.assertTrue(private_command(text))
        self.assertFalse(private_command('selam'))

if __name__=='__main__':unittest.main()
