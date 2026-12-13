import sqlite3
import os
from pathlib import Path
from contextlib import closing


def protect(text):
    import win32crypt
    return win32crypt.CryptProtectData(text.encode(), 'Jarvis', None, None, None, 1)


def connect():
    folder = Path(os.environ.get('LOCALAPPDATA', str(Path.home()))) / 'JarvisUltra'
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
