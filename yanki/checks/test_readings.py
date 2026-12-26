"""Distinguish read-only measurements from buying advice, appointments and actions."""
import sys
from pathlib import Path
import unittest
from measure import HERE, samples
from yanki_engine import query


def ask(text):
    return query('think',text,today='2026-12-26')


class Readings(unittest.TestCase):
    def test_product_questions_do_not_trigger_measurements(self):
        for text in ('Şarj adaptörüm kaç watt olmalı', 'Pil kaç mAh olmalı', 'Hızlı şarj kablosu önerir misin',
                     'RAM yükseltmek oyunlarda işe yarar mı', 'Harici disk bağlama adımları neler',
                     'Bellek kartını biçimlendirme','bulut depolama fiyatları ne durumda',
                     'Bilgisayarıma hangi RAM uyar', 'Belgeye bugünün tarihini ekle',
                     'Başvurular hangi gün sona eriyor','Saat dilimini Ankara yap'):
            with self.subTest(text=text):
                self.assertNotEqual(ask(text)['kind'],'facts')

    def test_natural_readings(self):
        for text,target in [('şu dakka saat kac oldu ya','saat'), ('Bana şu anki RAM yüzdesini yaz','bellek'),
                            ('Günlerden neydi hatırlatsana','tarih'), ('Tarihi gün ve ay olarak söyler misin','tarih'),
                            ('Pilin doluluk oranını öğrenmek istiyorum','pil')]:
            self.assertEqual(ask(text).get('target'),target,text)

    def test_messages_reminders_and_explicit_online_are_preserved(self):
        for text in ('mesaj Ayşe saati yaz', 'hatırlat 10 pil al', 'Çevrimiçi telefonun pili ne durumda',
                     'not saat kaç', 'ara Ramazan', 'Aliye RAM kullanımını yaz','Ayşe saat kaç yaz',
                     'Uygulamayı açar mısın','bugünün tarihini takvime ekle', 'saat kaç söyleme',
                     'RAM yüzdesini gösterme','Şarjım yok WhatsApp aç'):
            self.assertEqual(ask(text)['kind'],'pass',text)

    def test_device_scope(self):
        # The combination with the Android Java router is measured by karsilastir.py.
        for text,label in samples(HERE/'gunluk.txt').items():
            result=ask(text)
            if label=='diger':
                self.assertNotEqual(result.get('target'),'tarih',text)
                self.assertNotEqual(result['kind'],'facts',text)
            else:
                self.assertEqual(result.get('target'),label,text)

    def test_calendar_and_power_still_work(self):
        self.assertEqual(ask('5 iş günü sonra hangi gün')['answer'],'1 Ocak 2027 Cuma')
        self.assertEqual(ask('29 Şubat 2028 hangi gün')['answer'],'29 Şubat 2028 Salı')
        self.assertEqual(ask('220 volt 5 amper kaç watt')['answer'],'1100 W')
        self.assertEqual(ask('Kalan garanti süresinin bitiş tarihi nedir')['tool'],'arsiv')


if __name__=='__main__':
    unittest.main()
