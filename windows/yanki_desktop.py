"""Desktop adapters for the cross-platform, local-only Yankı engine."""
import datetime as dt
import re
import shutil
from pathlib import Path
import time
import psutil

from yanki_engine import query
import world_clock

_WEEK = ('Pazartesi', 'Salı', 'Çarşamba', 'Perşembe', 'Cuma', 'Cumartesi', 'Pazar')
_PRIV = re.compile(r'^(?:bunu hat[ıi]rla|hat[ıi]rla|akl[ıi]nda tut|haf[ıi]za|ar[şs]iv|yeni kaynak|kayna[kğ]|belgele?r?ime|belgem[e]|notlar[ıi]ma)', re.I)
_PREFIX = re.compile(r'^(?:(?:hey|yamaç) +)?(?:yank[ıi]|jarvis)[, :!]+', re.I)


def private_command(text):
    return bool(_PRIV.match(_PREFIX.sub('', text.strip())))


def as_fact(name):
    now = dt.datetime.now()
    if name == 'saat':
        return now.strftime('Saat %H:%M')
    if name == 'tarih':
        return now.strftime('%d.%m.%Y') + ' · ' + _WEEK[now.weekday()]
    if name == 'pil':
        b = psutil.sensors_battery()
        if b is None:
            return 'Bu bilgisayar pil bilgisi paylaşmıyor.'
        return f'Pil %{b.percent:.0f}' + (' · Prize bağlı' if b.power_plugged else ' · Pilde')
    if name == 'bellek':
        vm = psutil.virtual_memory()
        return f'RAM %{vm.percent:.0f} kullanımda · {vm.available / 2**30:.1f} GiB kullanılabilir'
    if name == 'disk':
        disk = shutil.disk_usage(Path.home())
        return f'Diskte {disk.free / 2**30:.1f} GiB boş · Toplam {disk.total / 2**30:.1f} GiB'
    if name == 'durum':
        return '\n'.join(as_fact(k) for k in ('tarih', 'saat', 'pil', 'bellek', 'disk'))
    raise ValueError('Bilinmeyen ölçüm.')


class Dialogue:
    """Only the last number and unit are carried across turns, for at most five minutes."""
    def __init__(self):
        self.forget()

    def forget(self):
        self.previous = None
        self.expires = 0
        self.plan = None

    def think(self, text, lessons=()):
        now = time.monotonic()
        previous = self.previous if now <= self.expires else None
        self.previous = None
        text = _PREFIX.sub('', text)
        r = query('think', text, lessons=lessons, previous=previous, today=dt.date.today().isoformat())
        if r['kind'] in ('forget', 'stop'):
            self.forget()
        steps = r.get('steps', [r])
        instant = dt.datetime.now(dt.timezone.utc)
        for part in steps:
            if part['kind'] == 'world':
                part.update(answer=world_clock.resolve(part, instant), kind='reply', title='Dünya saati')
            if part['kind'] == 'facts':
                try:
                    part['answer'] = as_fact(part['target'])
                except (OSError, ValueError, AttributeError, psutil.Error):
                    part['answer'] = 'Cihaz verisi şu an okunamadı.'
        if r['kind'] == 'plan':
            self.plan = r
        last = steps[-1]
        if last['kind'] == 'number':
            self.previous = {'value': last['value'], 'unit': last.get('unit', '')}
            self.expires = now + 300
        return r
