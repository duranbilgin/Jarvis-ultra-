from datetime import datetime
from contextlib import closing
from memory import connect, protect
from documents import save


def service(command, text):
    with closing(connect()) as db, db:
        db.execute('''CREATE TABLE IF NOT EXISTS tickets (
            id INTEGER PRIMARY KEY, opened TEXT NOT NULL, category TEXT NOT NULL,
            description BLOB NOT NULL, closed TEXT)''')
        now = datetime.now().isoformat(timespec='minutes')
        if command.startswith('arıza ekle '):
            category, _, description = text.strip()[11:].partition(';')
            if category.lower().strip() not in ('elektrik','tesisat','marangozluk','iklimlendirme') or not description.strip():
                return 'Örnek: arıza ekle elektrik;Koridor aydınlatması'
            cur = db.execute('INSERT INTO tickets(opened,category,description) VALUES (?,?,?)',
                             (now, category.strip(), protect(description.strip())))
            return f'Arıza kaydı #{cur.lastrowid}'
        if command.startswith('arıza kapat '):
            ref = command.split()[-1]
            if not ref.isdecimal():
                return 'Kayıt numarası gerekli.'
            cur = db.execute('UPDATE tickets SET closed=? WHERE id=? AND closed IS NULL', (now, ref))
            return 'Kayıt kapatıldı.' if cur.rowcount else 'Bu numarada açık kayıt yok.'
        import win32crypt
        rows = ['No;Açılış;Kategori;Açıklama;Kapanış']
        for ref, opened, category, blob, closed in db.execute('SELECT * FROM tickets ORDER BY id DESC'):
            desc = win32crypt.CryptUnprotectData(blob, None, None, None, 1)[1].decode()
            rows.append(';'.join([str(ref),opened,category,desc.replace(';',',').replace('|','/'),closed or 'Açık']))
        if len(rows) == 1:
            return 'Arıza kaydı yok.'
        if command == 'arıza raporu':
            return 'Excel raporu: ' + str(save('xlsx', '|'.join(rows)))
        return '\n'.join(rows)
