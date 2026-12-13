import sqlite3
import os
from pathlib import Path
from contextlib import closing

def connect():
    folder=Path(os.environ.get('LOCALAPPDATA',str(Path.home())))/'JarvisUltra'
    folder.mkdir(parents=True,exist_ok=True)
    db=sqlite3.connect(folder/'memory.sqlite3')
    db.execute('CREATE TABLE IF NOT EXISTS notes (id INTEGER PRIMARY KEY, text TEXT NOT NULL)')
    return db

def remember(text):
    if not text.strip(): return
    with closing(connect()) as db, db:
        db.execute('INSERT INTO notes(text) VALUES (?)',(text[:4000],))

def recall():
    with closing(connect()) as db:
        return [r[0] for r in db.execute('SELECT text FROM notes ORDER BY id DESC LIMIT 50')]

def clear():
    with closing(connect()) as db, db:
        db.execute('DELETE FROM notes')
