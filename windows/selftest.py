from tempfile import TemporaryDirectory
from pathlib import Path
from documents import save
from memory import remember, recall, clear
import os


def run():
    with TemporaryDirectory() as folder:
        os.environ['LOCALAPPDATA'] = folder
        remember('Örnek')
        if recall() != ['Örnek']:
            raise RuntimeError('DPAPI')
        clear()
        if recall():
            raise RuntimeError('clear')
        for kind in ('xlsx','pdf','pptx','docx'):
            if not save(kind,'Türkçe örnek',Path(folder)).stat().st_size:
                raise RuntimeError(kind)
