import sqlite3
import os
from pathlib import Path
from contextlib import closing


def protect(text):
    import win32crypt
    return win32crypt.CryptProtectData(text.encode(), 'Yankı', None, None, None, 1)


def connect():
    folder = Path(os.environ.get('LOCALAPPDATA', str(Path.home()))) / 'YankiData'
    folder.mkdir(parents=True, exist_ok=True)
    db = sqlite3.connect(folder/'memory.sqlite3')
    try:
        db.execute('PRAGMA secure_delete=ON')
        with db:
            db.execute('CREATE TABLE IF NOT EXISTS notes (id INTEGER PRIMARY KEY, text BLOB NOT NULL)')
            for key, value in db.execute("SELECT id,text FROM notes WHERE typeof(text)='text'").fetchall():
                db.execute('UPDATE notes SET text=? WHERE id=?', (protect(value), key))
        return db
    except Exception:
        db.close()
        raise


def remember(text):
    if not text.strip() or len(text) > 4000:
        raise ValueError()
    with closing(connect()) as db, db:
        db.execute('INSERT INTO notes(text) VALUES (?)', (protect(text),))


def recall():
    import win32crypt
    with closing(connect()) as db:
        return [win32crypt.CryptUnprotectData(r[0], None, None, None, 1)[1].decode()
                for r in db.execute('SELECT text FROM notes ORDER BY id DESC LIMIT 50')]


def clear():
    with closing(connect()) as db, db:
        db.execute('DELETE FROM notes')


def conversations(value=None):
    import json
    with closing(connect()) as db, db:
        db.execute('CREATE TABLE IF NOT EXISTS chat_cache (id INTEGER PRIMARY KEY, data BLOB NOT NULL)')
        if value is False:
            db.execute('DELETE FROM chat_cache')
            return None
        if value is not None:
            data=protect(json.dumps(value[-100:],ensure_ascii=False))
            db.execute('INSERT OR REPLACE INTO chat_cache VALUES (1,?)',(data,))
        row=db.execute('SELECT data FROM chat_cache WHERE id=1').fetchone()
        if row:
            import win32crypt
            return json.loads(win32crypt.CryptUnprotectData(row[0],None,None,None,1)[1].decode())


def export_private(path):
    import win32crypt,json,base64
    with closing(connect()) as db:
        tables={r[0] for r in db.execute("SELECT name FROM sqlite_master WHERE type='table'")}
        result={}
        for name,column in [('notes','text'),('chat_cache','data'),('workshop','data'),('personal','data'),('yanki_library','data'),('yanki_lessons','data')]:
            if name in tables:
                result[name]=[base64.b64encode(r[0]).decode() for r in db.execute(f'SELECT {column} FROM {name} ORDER BY id')]
    payload=protect('JARVIS-WIN-1\n'+json.dumps(result))
    if len(payload)>32*1024**2:
        raise ValueError()
    with open(path,'xb') as dest:
        dest.write(payload)


def restore_private(path):
    import win32crypt,json,base64
    with open(path,'rb') as source:
        payload=source.read(32*1024**2+1)
    if len(payload)>32*1024**2:
        raise ValueError()
    head,_,body=win32crypt.CryptUnprotectData(payload,None,None,None,1)[1].decode().partition('\n')
    if head!='JARVIS-WIN-1':raise ValueError()
    result=json.loads(body)
    with closing(connect()) as db,db:
        for name,column in [('notes','text'),('chat_cache','data'),('workshop','data'),('personal','data'),('yanki_library','data'),('yanki_lessons','data')]:
            if name not in result:continue
            if name!='notes':
                db.execute(f'CREATE TABLE IF NOT EXISTS {name}(id INTEGER PRIMARY KEY, data BLOB NOT NULL)')
            db.execute(f'DELETE FROM {name}')
            for n,item in enumerate(result[name],1):
                blob=base64.b64decode(item,validate=True)
                plain=win32crypt.CryptUnprotectData(blob,None,None,None,1)[1]
                if name in ('yanki_library','yanki_lessons'):
                    from yanki_library import encode,validate_lessons
                    if n!=1:raise ValueError()
                    (encode if name=='yanki_library' else validate_lessons)(json.loads(plain.decode()))
                db.execute(f'INSERT INTO {name}(id,{column}) VALUES (?,?)',(n,blob))
