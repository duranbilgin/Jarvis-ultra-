"""Exercise transaction boundaries without using any real account. Packaged tests also use Windows DPAPI."""
import os
import sys
import tempfile
import unittest
from unittest.mock import patch
from pathlib import Path

import memory
import yanki_library as lib


class FakeAccount:
    def __init__(self):
        self.fail = False

    def CryptProtectData(self, value, *args):
        if self.fail:
            raise OSError('unavailable')
        return b'fake:' + value[::-1]

    def CryptUnprotectData(self, value, *args):
        if not value.startswith(b'fake:'):
            raise OSError('wrong account')
        return '',value[5:][::-1]


class VaultTest(unittest.TestCase):
    def setUp(self):
        folder = self.enterContext(tempfile.TemporaryDirectory())
        self.path = Path(folder)
        self.account = FakeAccount()
        self.enterContext(patch.dict(os.environ, LOCALAPPDATA=folder))
        self.enterContext(patch.dict(sys.modules, win32crypt=self.account))
        self.item = dict(title='A-1 servis',text='Filtre değişimi')

    def test_restore_preserves_sources_and_stays_independent(self):
        lib.replace([],None,self.item)
        backup=self.path/'yanki.jvw'
        memory.export_private(backup)
        lib.replace([self.item],0,None)
        self.assertEqual(lib.read(),[])
        memory.restore_private(backup)
        self.assertEqual(lib.read(),[self.item])
        self.assertFalse((self.path/'JarvisUltra').exists())

    def test_stale_snapshot_and_failure_dont_overwrite(self):
        lib.replace([],None,self.item)
        with self.assertRaises(ValueError):
            lib.replace([],None,self.item)
        self.account.fail=True
        with self.assertRaises(OSError):
            lib.replace(lib.read(),0,dict(title='B',text='Yeni'))
        self.assertEqual(lib.read(),[self.item])

    def test_bounded_data(self):
        for item in ({},dict(title=' ',text='abc'),dict(title='abc',text='a'*6001),
                     dict(title='🟢'*29,text='a'),dict(title='a',text='   ')):
            with self.assertRaises(ValueError):
                lib.replace([],None,item)
        for rows in ([self.item]*21,[dict(title='B',text='ç'*6000)]*11):
            with self.assertRaises(ValueError):
                lib.encode(rows)
        self.assertEqual(lib.read(),[])

    def test_title_is_not_plaintext(self):
        lib.replace([],None,self.item)
        with memory.closing(memory.connect()) as db:
            blob=db.execute('SELECT data FROM yanki_library').fetchone()[0]
            self.assertNotIn(self.item['title'].encode(),blob)
            self.assertNotIn(self.item['text'].encode(),blob)
