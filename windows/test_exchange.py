import unittest,base64,hashlib
from exchange import Mailbox,LIMIT


class ExchangeTest(unittest.TestCase):
    def test_transfer(self):
        box=Mailbox()
        data='Türkçe metin'.encode()
        info=box.handle(dict(action='begin',name='../örnek',kind='text',size=len(data),digest=hashlib.sha256(data).hexdigest()))
        req=dict(action='write',token=info['token'],data=base64.b64encode(data).decode())
        with self.assertRaises(ValueError):
            box.handle(dict(req,offset=1))
        box.handle(dict(req,offset=0))
        self.assertEqual(box.incoming,('_örnek','text',data))
        self.assertIn('error',box.handle(dict(action='begin')))

    def test_constraints(self):
        box=Mailbox()
        with self.assertRaises(ValueError):
            box.handle(dict(action='begin',size=LIMIT+1,kind='file'))
        info=box.handle(dict(action='begin',name='a',kind='file',size=1,digest='bad'))
        with self.assertRaises(ValueError):
            box.handle(dict(action='write',offset=0,data='YQ==',token=info['token']))
        self.assertIsNone(box.incoming)
        box.offer('a',b'1','file')
        token=box.outgoing[0]['token']
        box.offer('b',b'2','file')
        with self.assertRaises(ValueError):
            box.handle(dict(action='read',token=token,offset=0))

    def test_workshop(self):
        from workshop import update
        data=dict(items={},jobs=[])
        def run(cmd):return update(data,cmd,cmd)
        self.assertIn('21.45',run('stok gir lamba;3;7,15'))
        self.assertEqual('Görev #1',run('görev ata Ayşe;Filtre;2020-01-01'))
        self.assertIn('Ayşe',run('günlük plan'))
        run('görev tamamla 1')
        self.assertEqual('Görev yok.',run('günlük plan'))

    def test_formats(self):
        from tempfile import TemporaryDirectory
        from pathlib import Path
        from documents import save
        from reader import preview
        with TemporaryDirectory() as directory:
            for kind in ('xlsx','docx','pptx','pdf'):
                self.assertIn('Örnek',preview(save(kind,'Örnek',Path(directory))))
