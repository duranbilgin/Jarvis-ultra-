import os
from unittest import TestCase
from unittest.mock import patch
from tempfile import TemporaryDirectory
from urllib.parse import parse_qs, urlparse
from commands import execute
from actions import PROMPTS
from routines import routine
from sharing import frame
from PIL import Image
from io import BytesIO


class Actions(TestCase):
    def test_confirmation(self):
        for cmd in PROMPTS:
            self.assertIn('onay',execute(cmd))

    @patch('actions.webbrowser.open')
    def test_links(self, launch):
        execute('whatsapp mesaj 905550001122 Kahve & çay')
        parsed = urlparse(launch.call_args.args[0])
        self.assertEqual(parsed.path,'/905550001122')
        self.assertEqual(parse_qs(parsed.query), {'text':['Kahve & çay']})
        execute('posta yaz a@example.com Not &bcc=kimse')
        self.assertEqual(parse_qs(urlparse(launch.call_args.args[0]).query),{'body':['Not &bcc=kimse']})
        execute('youtube ara Öğle')
        self.assertEqual(parse_qs(urlparse(launch.call_args.args[0]).query),{'search_query':['Öğle']})

    @patch('actions.webbrowser.open')
    def test_bad_address(self, launch):
        execute('posta yaz a@example.com?cc=x Test')
        execute('whatsapp mesaj abc Merhaba')
        launch.assert_not_called()

    def test_routine(self):
        with TemporaryDirectory() as folder, patch.dict(os.environ, LOCALAPPDATA=folder):
            self.assertIn('kaydedildi',routine('rutin sabah=saat kaç;sesi yükselt'))
            self.assertEqual(routine('rutin sabah'),['saat kaç','sesi yükselt'])
            for bad in ('rutin sabah','bilgisayarı kapat','notlarımı sil'):
                self.assertIn('İzinli',routine('rutin sabah='+bad))
            self.assertEqual(routine('rutin sabah'),['saat kaç','sesi yükselt'])

    @patch('sharing.ImageGrab.grab')
    def test_resolution(self, grab):
        grab.return_value=Image.new('RGB',(1920,1080))
        self.assertEqual(Image.open(BytesIO(frame())).size,(1280,720))

class SharedPad(TestCase):
    def test_conflict_retry_and_delete(self):
        from unittest.mock import Mock
        import sys
        from pad import exchange
        stub=Mock()
        stub.CryptProtectData.side_effect=lambda data,*args: b'x'+data
        stub.CryptUnprotectData.side_effect=lambda data,*args: ('',data[1:])
        with TemporaryDirectory() as folder, patch.dict(os.environ, LOCALAPPDATA=folder), patch.dict(sys.modules,win32crypt=stub):
            first=dict(body='Klima',version='')
            saved=exchange(first)
            self.assertEqual(saved,exchange(first))
            self.assertTrue(exchange(dict(body='Su',version=''))['conflict'])
            self.assertEqual(exchange()['body'],'Klima')
            removed=exchange(dict(body='',version=saved['version']))
            self.assertNotEqual(removed['version'],saved['version'])
            self.assertTrue(exchange(first)['conflict'])
            self.assertEqual(exchange()['body'],'')

class Vision(TestCase):
    def test_resize(self):
        from sharing import photo
        from pathlib import Path
        with TemporaryDirectory() as folder:
            path=Path(folder)/'sample.png'
            Image.new('RGBA',(2000,1000)).save(path)
            with Image.open(BytesIO(photo(path))) as result:
                self.assertEqual(result.size,(1280,640))
                self.assertEqual(result.mode,'RGB')

class WindowGuard(TestCase):
    def test_target_change_cancels(self):
        from unittest.mock import Mock
        import sys
        from target import confirm
        root, run, report=Mock(),Mock(),Mock()
        with patch.dict(sys.modules,win32gui=Mock()), patch('target.messagebox.askyesno',return_value=True), patch('target.identify',side_effect=[(5,8,'Editor'),(6,8,'Other')]):
            confirm(root,'yapıştır',lambda:True,run,report)
            root.after.call_args.args[1]()
            run.assert_not_called()
            self.assertIn('iptal',report.call_args.args[0])
