import re
from contextlib import closing
from memory import connect
from actions import KEYS

ALLOWED = set(KEYS) | {'saat kaç','depolama alanını söyle','hesap makinesini aç','not defterini aç',
                        'dosyaları aç','ayarları aç','youtube aç','güç ayarlarını aç','ağ ayarlarını aç'}


def routine(command):
    with closing(connect()) as db, db:
        db.execute('CREATE TABLE IF NOT EXISTS routines(name TEXT PRIMARY KEY, steps TEXT NOT NULL)')
        if command == 'rutinleri listele':
            return '\n'.join(f'{name} → {steps}' for name, steps in db.execute('SELECT * FROM routines')) or 'Rutin yok.'
        name, _, body = command[6:].partition('=')
        name = name.strip()
        if not re.fullmatch(r'[\w ]{1,40}', name):
            return 'Geçerli rutin adı girin.'
        if '=' in command:
            steps = [s.strip() for s in body.split(';')]
            if not 1 <= len(steps) <= 8 or not set(steps) <= ALLOWED:
                return '1–8 adım seçin. İzinli komutlar: '+', '.join(sorted(ALLOWED))
            db.execute('INSERT OR REPLACE INTO routines VALUES (?,?)', (name, ';'.join(steps)))
            return 'Rutin kaydedildi.'
        row = db.execute('SELECT steps FROM routines WHERE name=?', (name,)).fetchone()
        if not row:
            return 'Rutin bulunamadı.'
        steps = row[0].split(';')
        if not 1 <= len(steps) <= 8 or not set(steps) <= ALLOWED:
            return 'Geçersiz işlem sırası.'
        return steps
