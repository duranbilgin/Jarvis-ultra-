from unittest import TestCase
import skills_local as s
from unittest.mock import patch
import tempfile,os,sys,types,math


class CatalogTests(TestCase):
    def test_all_units(self):
        count=0
        for choices in s.GROUPS.values():
            for a in choices:
                for b in choices:
                    if a==b:continue
                    v=s.convert(123.4,a,b)
                    self.assertAlmostEqual(s.convert(v,b,a),123.4)
                    count+=1
        self.assertEqual(count,3606)
        self.assertAlmostEqual(s.convert(32,'°F','°C'),0)
        self.assertEqual(s.convert(1,'GiB','MiB'),1024)
        self.assertEqual(s.convert(1,'km','m'),1000)
        with self.assertRaises(ValueError):s.convert(1,'m','kg')

    def test_formulas(self):
        for title,f in s.FORMS.items():
            self.assertTrue(math.isfinite(s.evaluate(title,';'.join(f['example']))))
        self.assertEqual(s.evaluate('KDV dahil','100;20'),120)
        self.assertEqual(s.evaluate('Yol masrafı','250;6,5;45;100'),831.25)
        with self.assertRaises(ArithmeticError):s.evaluate('Kare süresi','0')

    def test_personal(self):
        with tempfile.TemporaryDirectory() as folder,patch.dict(os.environ,LOCALAPPDATA=folder),patch.dict(sys.modules,win32crypt=types.SimpleNamespace(CryptProtectData=lambda data,*_:data,CryptUnprotectData=lambda blob,*_:(None,blob))):
            s.ledger('add',0,'Maaş','200','2026-01-01')
            s.ledger('add',1,'Yemek','10,25','2026-01-03')
            s.ledger('add',1,'Diğer','25','2026-02-01')
            self.assertIn('189.75',s.ledger('balance',day='2026-01-05'))
            s.ledger('remove',1,s.ledger('last'))
            self.assertEqual(s.ledger('last')[2],'Yemek')
            with self.assertRaises(ValueError):s.ledger('add',1,'test','-2')

    def test_quick(self):
        self.assertIn('2500 m',s.quick('2,5 kilometre kaç metre?'))
        self.assertIsNone(s.quick('saat kaç'))
        self.assertIn('uyumsuz',s.quick('1 m kaç kg'))
