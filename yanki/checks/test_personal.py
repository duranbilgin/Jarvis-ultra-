"""The private dictionary never learns executable commands. Comparisons retain original evidence."""
from pathlib import Path
import sys
import unittest
sys.path.insert(0,str(Path(__file__).resolve().parents[2]/'windows'))
from yanki_engine import query


def personal(text, examples):
    return query('think',text,lessons=examples,today='2026-12-21')


class Lessons(unittest.TestCase):
    items=[dict(phrase='Yola hazır mıyım',target='pil'),dict(phrase='Motorun hâli',target='durum')]

    def test_exact_typo_and_near_tie(self):
        self.assertTrue(query('lessons',lessons=self.items)['ok'])
        self.assertEqual(personal('Bana yola hazir miyim lutfen',self.items)['target'],'pil')
        self.assertEqual(personal('Yola hazir miym',self.items)['kind'],'learned')
        self.assertEqual(personal('Motorun hali',self.items)['target'],'durum')
        self.assertEqual(personal('bana öğret',self.items)['tool'],'ogret')
        self.assertEqual(personal('sözlüğüm',self.items)['tool'],'ogret')
        two=[dict(phrase='Yolun hali',target='durum'),dict(phrase='Yolum hali',target='saat')]
        self.assertNotEqual(personal('Yolu hali',two)['kind'],'learned')

    def test_control_plane_is_not_trainable(self):
        for phrase in ('kapat telefonu','hey yanki dur','bütün işlemleri durdur','hatırla yeni','notu sil',
                       'yola hazır mıyım sonra dosya aç','tel 1234567890','arkadaşımı ara','özel@example.org',
                       'mesaj gönder','çevrimiçi hava','yankı dur','şifrem örnek','kelime','a'*201):
            self.assertFalse(query('lessons',lessons=[dict(phrase=phrase,target='pil')])['ok'],phrase)
        self.assertFalse(query('lessons',lessons=self.items*2)['ok'])
        for target in ('sil','uyandir','dosya','http','arkadaşımı ara','gonder','kapat'):
            self.assertFalse(query('lessons',lessons=[dict(phrase='Bir örnek',target=target)])['ok'])
        self.assertFalse(query('lessons',lessons=[dict(phrase='Bir örnek',target='pil',url='x')])['ok'])
        self.assertEqual(personal('dur',self.items)['kind'],'stop')
        self.assertEqual(personal('çevrimiçi Yola hazır mıyım',self.items)['kind'],'pass')
        self.assertNotIn('personal',personal('Yola hazır mıyım değil',self.items))

    def test_follow_up_errors(self):
        self.assertEqual(personal('Şarjım kaçta',[])['target'],'pil')
        self.assertEqual(personal('telefon hafızam dolu mu',[])['target'],'disk')
        for text in ('saat kaçta otobüs kalkıyor','benim doğum günüm hangi gün','toplantı hangi gün',
                     'Bugün kaç randevum var', 'şarjım saat kaçta dolar','takvimde bugün ne var',
                     'RAM bellek nasıl çalışır', 'Bellek nasıl temizlenir?', 'saat kaç lira', 'akıllı saat kaç para','Madrid’de saat kaç','saat kaç dakika eder',
                     'RAM ne işe yarar', 'Askeri saat dilimi nedir','Telefonumda depolama nasıl artırılır'):
            self.assertNotEqual(personal(text,[])['kind'],'facts',text)


class Comparison(unittest.TestCase):
    def compare(self,*lines,topic='filtre fiyatı'):
        return query('compare',topic,sources=[dict(title='Teklif '+str(i),text=s) for i,s in enumerate(lines,1)])

    def test_difference_preserves_provenance(self):
        a='İlk kalem.\nFiltre fiyatı 1.450,75 TL.'
        b='Filtre ücreti 1230 lira.'
        r=self.compare(a,'Malzemeler henüz gelmedi.',b)
        self.assertEqual(r['differenceCents'],22075)
        self.assertIn('220,75 TL',r['answer'])
        self.assertIn('[2] daha düşük',r['answer'])
        self.assertEqual([p['source'] for p in r['evidence']],[0,2])
        self.assertEqual(r['evidence'][0]['line'],2)
        self.assertEqual(r['evidence'][1]['excerpt'],b)

    def test_identical_missing_and_ambiguous(self):
        a='Filtre fiyatı 150 TL.'
        self.assertIn('birebir aynı',self.compare(a,a)['answer'])
        self.assertEqual(self.compare(a)['kind'],'clarify')
        self.assertEqual(self.compare(a,'Farklı konu')['kind'],'missing')
        self.assertEqual(self.compare(a,a,topic='A-923')['kind'],'missing')
        for b in ['Filtre fiyatı 120 EUR.', 'Filtre fiyatı 2 adet 300 TL.', 'Filtre fiyatı -100 TL.',
                  'Filtre fiyatı 9,400 TL.','Filtre fiyatı 2.5 TL.', 'Filtre fiyatı 100 TL. Filtre fiyatı 200 TL.',
                  'Filtre fiyatı 200 TL KDV hariç.', 'Filtre fiyatı 9.0301 TL.','Filtre fiyatı 2 bin TL.']:
            self.assertNotIn('differenceCents',self.compare(a,b),b)
        rows=self.compare(*([a]*12))
        self.assertEqual(rows['compared'],12)
        self.assertEqual(len(rows['evidence']),6)
        self.assertNotIn('differenceCents',rows)

if __name__=='__main__':unittest.main()
