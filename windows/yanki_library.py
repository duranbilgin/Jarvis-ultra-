"""Windows private source vault. All file contents and titles share one DPAPI-protected snapshot."""
from contextlib import closing
import json

import memory

TABLE = 'yanki_library'
MAX, TITLE, SIZE, LIMIT = 20, 56, 6000, 64000


def units(value):
    """Use the same limits as Java even for non-BMP characters."""
    return len(value.encode('utf-16-le')) // 2


def encode(rows):
    if not isinstance(rows, list) or len(rows) > MAX:
        raise ValueError('En fazla 20 kaynak saklanabilir.')
    for row in rows:
        if not isinstance(row, dict) or set(row) != {'title', 'text'}:
            raise ValueError('Geçersiz kaynak.')
        for field, maximum in (('title', TITLE), ('text', SIZE)):
            value = row[field]
            if not isinstance(value, str) or not value.strip() or units(value) > maximum:
                raise ValueError('Başlık 1–56, metin 1–6000 karakter olmalı.')
    data = json.dumps(rows, ensure_ascii=False, separators=(',', ':'))
    if units(data) > LIMIT:
        raise ValueError('Kaynakların toplamı 64.000 karakteri geçemez.')
    return data


def _read(db):
    db.execute('CREATE TABLE IF NOT EXISTS yanki_library (id INTEGER PRIMARY KEY, data BLOB NOT NULL)')
    row = db.execute('SELECT data FROM yanki_library WHERE id=1').fetchone()
    if row is None:
        return []
    import win32crypt
    items = json.loads(win32crypt.CryptUnprotectData(row[0], None, None, None, 1)[1].decode())
    encode(items)
    return items


def read():
    with closing(memory.connect()) as db, db:
        return _read(db)


def replace(snapshot, index, new_value):
    with closing(memory.connect()) as db, db:
        db.execute('BEGIN IMMEDIATE')
        rows = _read(db)
        if rows != snapshot:
            raise ValueError('Kaynaklar değişti. Arşivi yeniden aç.')
        if index is None and new_value is not None:
            rows.append(new_value)
        elif index is None or not 0 <= index < len(rows):
            raise ValueError('Bu kaynak bulunamadı.')
        elif new_value is None:
            rows.pop(index)
        else:
            rows[index] = new_value
        value = encode(rows)
        if rows:
            db.execute('INSERT OR REPLACE INTO yanki_library VALUES (1, ?)', (memory.protect(value),))
        else:
            db.execute('DELETE FROM yanki_library')


def validate_lessons(items):
    from yanki_engine import query
    result = query('lessons', lessons=items)
    if not result.get('ok'):
        raise ValueError(result.get('answer', 'İfade geçersiz.'))


def _lessons(db):
    db.execute('CREATE TABLE IF NOT EXISTS yanki_lessons (id INTEGER PRIMARY KEY, data BLOB NOT NULL)')
    row = db.execute('SELECT data FROM yanki_lessons WHERE id=1').fetchone()
    if row is None:
        return []
    import win32crypt
    items = json.loads(win32crypt.CryptUnprotectData(row[0], None, None, None, 1)[1].decode())
    validate_lessons(items)
    return items


def lessons():
    with closing(memory.connect()) as db, db:
        return _lessons(db)


def save_lessons(snapshot, values):
    validate_lessons(values)
    with closing(memory.connect()) as db, db:
        db.execute('BEGIN IMMEDIATE')
        if _lessons(db) != snapshot:
            raise ValueError('Sözlük değişti. Yeniden aç.')
        if values:
            blob=memory.protect(json.dumps(values, ensure_ascii=False))
            db.execute('INSERT OR REPLACE INTO yanki_lessons VALUES (1, ?)', (blob,))
        else:
            db.execute('DELETE FROM yanki_lessons')
