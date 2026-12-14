from unittest import TestCase
from datetime import date
from center import operate,search


class CenterTests(TestCase):
    def test_maintenance(self):
        state=dict(items={'ampul':['Ampul',0,125]},jobs=[['Ada','Tesisat','2025-01-01','Açık']])
        operate(state,'demirbaş ekle','M1;Pompa;B blok;1',date(2025,1,1))
        plan=operate(state,'yarınki işlerimi hazırla','',date(2025,1,1))
        for term in ['Pompa','Ampul','Ada']:self.assertIn(term,plan)
        operate(state,'bakım tamamla','M1;Ada;Kontrol')
        self.assertIn('Kontrol',operate(state,'bakım geçmişi','M1'))
        self.assertIn('0 tamamlandı',operate(state,'personel raporu'))
        with self.assertRaises(ValueError):operate(state,'demirbaş ekle','M1;Pompa;B;2')

    def test_meter(self):
        db={}
        operate(db,'sayaç gir','Su;15;8,5')
        self.assertIn('17.00',operate(db,'sayaç gir','Su;17;8,5'))
        self.assertIn('azaldı',operate(db,'sayaç gir','Su;11;8,5'))
        self.assertEqual(len(db['meters']['Su']),2)

    def test_sources(self):
        self.assertIn('örnek.pdf • 1',search({'örnek.pdf':'İstanbul şantiyesi'},'istanbul'))
        self.assertIn('bulunamadı',search({'x':'kapı'},'kablo'))

    def test_models(self):
        from providers import request,ENDPOINTS
        import json
        for provider,url in ENDPOINTS.items():
            r=request(provider,'example','secret','özetle')
            self.assertEqual(r.full_url,url)
            self.assertNotIn(b'secret',r.data)
            self.assertEqual(json.loads(r.data)['messages'][0]['content'],'özetle')
            self.assertEqual('X-api-key' in r.headers,provider=='Claude')

    def test_monitor_restrictions(self):
        from bridge import Session
        import sharing
        from unittest.mock import patch
        s=Session()
        s.paired=True
        s.monitor=('monitor2',(0,0,800,600))
        self.assertTrue(s.grant('frame',True))
        self.assertFalse(s.grant('control',True))
        with patch('sharing.extra_monitors',return_value={}),patch('sharing.ImageGrab.grab') as grab:
            with self.assertRaises(ValueError):sharing.frame(720,s.monitor)
            grab.assert_not_called()

    def test_service_pdf(self):
        from tempfile import TemporaryDirectory
        from pathlib import Path
        from center import service_pdf
        from PIL import Image
        from reader import preview
        with TemporaryDirectory() as folder:
            photo=Path(folder)/'sample.png'
            Image.new('RGB',(120,120)).save(photo)
            dest=Path(folder)/'report.pdf'
            service_pdf('M1','Pompa • Kapı',[photo,photo],dest)
            self.assertIn('Pompa',preview(dest))
            with self.assertRaises(FileExistsError):service_pdf('M1','test',[photo,photo],dest)
        self.assertTrue(operate({},'fiyat karşılaştır','A;100;25|B;110;0').startswith('B •'))
