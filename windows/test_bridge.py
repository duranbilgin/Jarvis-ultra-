from unittest import TestCase
from uuid import uuid4
from tempfile import TemporaryDirectory
from pathlib import Path
from io import BytesIO
import base64
from cryptography.exceptions import InvalidTag
from docx import Document
from openpyxl import load_workbook
from pptx import Presentation
from bridge import Session, seal, unpack
from documents import document


class Exchange(TestCase):
    def setUp(self):
        folder = TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.folder = Path(folder.name)
        self.session = Session(self.folder)
        self.key = self.session.key

    def packet(self, op, **kwargs):
        self.task = str(uuid4())
        return seal(self.key, dict(id=self.task, op=op, **kwargs), b'J1/request')

    def send(self, packet):
        result = unpack(self.key, self.session.process(packet), b'J1/response')
        self.assertEqual(result['id'], self.task)
        return result

    def pair(self):
        self.key = base64.b64decode(self.send(self.packet('pair'))['key'])

    def test_screen_consent(self):
        from unittest.mock import patch
        self.assertFalse(self.session.grant('frame', True))
        self.pair()
        with patch('sharing.frame',return_value=b'jpeg') as grab:
            self.assertIn('error', self.send(self.packet('frame')))
            grab.assert_not_called()
            self.assertTrue(self.session.grant('frame', True))
            self.assertIn('jpeg', self.send(self.packet('frame')))
            self.assertIn('error', self.send(self.packet('chat', text='test')))
            self.session.grant('frame', False)
            self.assertIn('error', self.send(self.packet('frame')))
            grab.assert_called_once()

    def test_revoke_during_inference(self):
        from unittest.mock import patch
        self.pair()
        self.session.grant('chat', True)
        def revoke(text):
            self.session.close()
            return 'private'
        with patch('sharing.answer',side_effect=revoke), self.assertRaises(ValueError):
            self.send(self.packet('chat', text='test'))

    def test_pair_once(self):
        old = self.packet('pair')
        self.pair()
        with self.assertRaises(InvalidTag):
            self.send(old)
        with self.assertRaises(ValueError):
            self.send(self.packet('pair'))

    def test_document_once(self):
        self.pair()
        packet = self.packet('word', text='İklimlendirme bakımı')
        data = base64.b64decode(self.send(packet)['file'])
        self.assertEqual(Document(BytesIO(data)).paragraphs[-1].text, 'İklimlendirme bakımı')
        with self.assertRaises(ValueError):
            self.send(packet)
        self.assertEqual([p.read_bytes() for p in self.folder.iterdir()], [data])

    def test_limits(self):
        with self.assertRaises(ValueError):
            self.send(self.packet('word', text='İzinsiz'))
        self.pair()
        for op in ('shell','word'):
            with self.assertRaises(ValueError):
                self.send(self.packet(op, text='X'*4001))
        self.assertFalse(list(self.folder.iterdir()))

    def test_tamper(self):
        raw = bytearray(base64.b64decode(self.packet('pair')))
        raw[-1] ^= 1
        with self.assertRaises(InvalidTag):
            self.send(base64.b64encode(raw))
        self.assertFalse(self.session.paired)

    def test_expiry(self):
        self.session.until = 0
        with self.assertRaises(ValueError):
            self.send(self.packet('pair'))

    def test_poll_and_revoke(self):
        self.assertFalse(self.session.request_settings())
        self.pair()
        self.assertTrue(self.session.request_settings())
        self.assertTrue(self.send(self.packet('poll'))['settings'])
        self.assertFalse(self.send(self.packet('poll'))['settings'])
        packet = self.packet('poll')
        self.session.close()
        with self.assertRaises(ValueError):
            self.send(packet)


class Formats(TestCase):
    def test_excel(self):
        sheet = load_workbook(BytesIO(document('xlsx','İş;Adet|=2+3;4'))).active
        self.assertEqual(sheet['A2'].data_type, 's')
        self.assertEqual(sheet['B2'].value, '4')

    def test_slides(self):
        slides = Presentation(BytesIO(document('pptx','Bakım;Klima|Arıza;Su'))).slides
        self.assertEqual(slides[1].shapes.title.text, 'Arıza')

    def test_pdf(self):
        self.assertTrue(document('pdf','Günlük ölçümler').rstrip().endswith(b'%%EOF'))


class Service(TestCase):
    def test_ticket_cycle(self):
        import os
        import sys
        from unittest.mock import patch, Mock
        from commands import execute
        stub = Mock()
        stub.CryptProtectData.side_effect = lambda data, *args: b'protected:' + data
        stub.CryptUnprotectData.side_effect = lambda data, *args: ('', data[10:])
        with TemporaryDirectory() as folder, patch.dict(os.environ, LOCALAPPDATA=folder), patch.dict(sys.modules, win32crypt=stub):
            self.assertIn('Örnek', execute('arıza ekle örnek'))
            self.assertIn('#1', execute('arıza ekle tesisat;Musluk'))
            self.assertIn('Musluk', execute('arızaları listele'))
            self.assertIn('kapatıldı', execute('arıza kapat 1'))
            self.assertIn('yok', execute('arıza kapat 1'))
