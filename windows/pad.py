"""A single, explicitly shared note. Private notes never enter this table."""
from contextlib import closing
from uuid import uuid4
from memory import connect, protect


def exchange(change=None):
    import win32crypt
    with closing(connect()) as db, db:
        db.execute('BEGIN IMMEDIATE')
        db.execute('CREATE TABLE IF NOT EXISTS pad (id INTEGER PRIMARY KEY, version TEXT, body BLOB)')
        row = db.execute('SELECT version, body FROM pad WHERE id=1').fetchone()
        version, body = ('', '') if not row else (
            row[0], win32crypt.CryptUnprotectData(row[1], None, None, None, 1)[1].decode())
        conflict = False
        if change is not None:
            value = change['body']
            if not isinstance(value, str) or len(value) > 4000:
                raise ValueError('Not en fazla 4000 karakter olabilir.')
            if value != body:
                if change['version'] != version:
                    conflict = True
                else:
                    version, body = str(uuid4()), value
                    db.execute('INSERT OR REPLACE INTO pad VALUES (1,?,?)', (version, protect(body)))
        return dict(version=version, body=body, conflict=conflict)
