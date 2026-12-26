"""Exercise parsed city names against IANA zone rules without location access."""
from datetime import datetime, timezone
from pathlib import Path
import sys
import unittest
sys.path.insert(0,str(Path(__file__).resolve().parents[2]/'windows'))
from yanki_engine import query
from yanki_desktop import Dialogue
from world_clock import resolve


def at(question, iso='2026-12-25T22:30:00'):
    now=datetime.fromisoformat(iso).replace(tzinfo=timezone.utc)
    request=query('think',question,today=iso[:10])
    if request['kind']!='world':
        raise ValueError(str(request))
    return resolve(request,now)


class WorldTime(unittest.TestCase):
    def test_correct_source_date_and_dst(self):
        q="İstanbul'da saat 14:30 iken Londra'da saat kaç?"
        self.assertIn('Londra · 11:30 · 26.12.2026 · UTC+00:00 · −03:00',at(q))
        self.assertIn('Londra · 12:30 · 04.07.2026 · UTC+01:00 · −02:00',at(q,'2026-07-04T19:30:00'))

    def test_odd_offset_and_previous_day(self):
        self.assertIn('Katmandu · 04:15 · 26.12.2026 · UTC+05:45',at('Katmandu saat kaç'))
        self.assertIn('Yeni Delhi · 04:00',at('Yeni Delhi’de saat kaç?'))
        self.assertIn('New York · 23:45 · 26.12.2026',at('Yarın Tokyo’da saat 13.45 iken New York’ta saat kaç?'))
        self.assertIn('aynı saat',at('Berlin ve Paris arasında saat farkı nedir?'))

    def test_dst_gap_and_fold(self):
        self.assertIn('bu saat yok',at('New York’ta 02:15 iken İstanbul’da saat kaç','2026-03-08T12:00:00'))
        self.assertIn('iki kez',at('New York’ta 01:45 iken İstanbul’da saat kaç','2026-11-01T12:00:00'))
        self.assertIn('bu saat yok',at('Berlin’de 02:15 iken İstanbul’da saat kaç','2026-03-29T12:00:00'))

    def test_invalid_requests(self):
        for q in ('Londra’da 29:10 iken Paris’te saat kaç', 'Londra saati ile 12:00', 'Londra yarın saat kaç'):
            self.assertEqual(query('think',q)['kind'],'clarify',q)
        for q in ('Londra’dan uçak saat kaçta kalkıyor', 'Tokyo saat kaç mesaj gönder',
                  'New York saat kaç diye hatırlat', 'Çevrimiçi İstanbul saat kaç',
                  'Turuşka saat kaç', 'Berlin’de saat 10:30 için alarm kur', 'Londra saat kordonu'):
            self.assertEqual(query('think',q)['kind'],'pass',q)

    def test_city_aliases_and_iana_data(self):
        import re
        source=Path(__file__).resolve().parents[2]/'native/yanki/world.h'
        cities=re.findall(r'\{"([^"]+)","([^"]+)","([^"]+)"\}',source.read_text(encoding='utf8').split('return data;')[0])
        self.assertGreaterEqual(len(cities),60)
        self.assertEqual(query('cities')['zones'],[{'city':c,'zone':z} for c,z,_ in cities])
        for name,zone,aliases in cities:
            for spelling in [name,*aliases.split('|')]:
                with self.subTest(city=spelling):
                    r=query('think',spelling+' saat kaç')
                    self.assertEqual(r['zones'],[{'city':name,'zone':zone}])
                    self.assertIn(name+' · ',resolve(r))

    def test_plan_and_default(self):
        self.assertEqual(at('Dünya saati').count('UTC'),5)
        d=Dialogue()
        self.assertIn('UTC',d.think('London saat kaç')['answer'])
        plan=d.think('Önce saati söyle sonra Katmandu’da saat kaç?')
        self.assertEqual(plan['resolved'],2)
        self.assertIn('UTC+05:45',plan['steps'][1]['answer'])


if __name__=='__main__':
    unittest.main()
