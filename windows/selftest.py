from tempfile import TemporaryDirectory
from pathlib import Path
from documents import save
from memory import remember, recall, clear
import os


def run():
    import people
    if 'oyuncudur' not in (people.offline('Aras bulut iynemli') or ''):
        raise RuntimeError('Offline biography data')
    import embedded
    if not embedded.ready() or 'paris' not in embedded.answer("Fransa'nın başkenti neresi?").lower():
        raise RuntimeError('Offline text generation')
    with TemporaryDirectory() as folder:
        os.environ['LOCALAPPDATA'] = folder
        remember('Örnek')
        if recall() != ['Örnek']:
            raise RuntimeError('DPAPI')
        from memory import export_private,restore_private
        target=Path(folder)/'test.jvw'
        export_private(target)
        clear()
        restore_private(target)
        if recall()!=['Örnek']:
            raise RuntimeError('Backup')
        clear()
        if recall():
            raise RuntimeError('clear')
        from memory import conversations
        turn=[dict(role="user",content="İstanbul")]
        conversations(turn)
        if conversations()!=turn or conversations(False)!=None or conversations()!=None:
            raise RuntimeError("Conversation storage")
        for kind in ('xlsx','pdf','pptx','docx'):
            if not save(kind,'Türkçe örnek',Path(folder)).stat().st_size:
                raise RuntimeError(kind)
