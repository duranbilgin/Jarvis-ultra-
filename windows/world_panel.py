"""World clock. Every selection is local to this page, including meeting times."""
from datetime import datetime, timezone
import re
import time
import tkinter as tk
from tkinter import ttk
from PIL import ImageTk

from core import render
from world_clock import instances, offset, ClockError
from yanki_panel import label, action, row, INK, MINT, TEXT, SOFT, PANEL, EDGE, PURPLE


def show(desk, core, places):
    page = desk.page('Dünya saati', 'İki şehir seç. İlk şehirdeki saati değiştirerek diğer şehirde hangi güne denk geldiğini gör.', desk.examples)
    revision = desk.revision
    zones = {place['city']: place for place in places}
    names = sorted(zones, key=str.casefold)
    controls = row(page, side='bottom', space=10)
    desk.clock_status = info = label(page, '', SOFT, 11)
    info.configure(wraplength=610, justify='center', anchor='center')
    info.pack(side='bottom', fill='x', pady=(5, 3))
    bar = row(page, side='bottom', space=6)
    label(bar, 'İlk şehirde', SOFT, 11).pack(side='left', padx=(0, 12))
    day = ttk.Combobox(bar, values=('Dün','Bugün','Yarın'), width=9, state='readonly')
    day.current(1)
    day.pack(side='left', padx=(0, 12), ipady=4)
    desk.clock_entry = hour = ttk.Entry(bar, width=7, font=('Consolas', 13), justify='center')
    hour.pack(side='left', ipady=3)
    label(bar, 'SS:DD', SOFT, 10).pack(side='left', padx=9)
    region = tk.Frame(page, bg=INK)
    region.pack(fill='both', expand=True, pady=8)
    region.columnconfigure(0, weight=1, uniform='city')
    region.columnconfigure(2, weight=1, uniform='city')
    region.rowconfigure(0, weight=1)
    globe = tk.Label(region, bg=INK, borderwidth=0)
    globe.grid(row=0, column=1, padx=12)
    selectors, values, dates, offsets, timelines = [], [], [], [], []
    for index, (color, default) in enumerate([(MINT,'İstanbul'), (PURPLE,'Londra')]):
        box = tk.Frame(region, bg=PANEL, padx=12, pady=12, highlightbackground=EDGE, highlightthickness=1)
        box.grid(row=0, column=index*2, sticky='nsew')
        label(box, 'İLK ŞEHİR' if index == 0 else 'İKİNCİ ŞEHİR', color, 10, True).pack(anchor='w', pady=(0,9))
        choice = ttk.Combobox(box, values=names, width=14, font=('Segoe UI',12), state='readonly')
        choice.set(default)
        choice.pack(fill='x', ipady=4)
        selectors.append(choice)
        v = label(box, '—', TEXT, 30, True)
        v.pack(expand=True, anchor='center')
        values.append(v)
        date = label(box, '', SOFT, 11)
        date.pack(anchor='center')
        dates.append(date)
        timeline = tk.Canvas(box, bg=PANEL, highlightthickness=0, height=35, width=96)
        timeline.pack(fill='x', pady=(5, 0))
        timelines.append(timeline)
        utc = label(box, '', color, 11, True)
        utc.pack(anchor='center', pady=(2, 0))
        offsets.append(utc)

    picked = -1
    def active():
        return desk.visible and desk.revision == revision

    def position(axis, minutes, color):
        axis.delete('all')
        width = max(12, axis.winfo_width() - 18)
        for h in range(25):
            x = 9 + width*h/24
            axis.create_line(x, 6 if h%6==0 else 10, x, 15, fill=SOFT if h%6==0 else EDGE, width=2)
            if h%6==0:
                axis.create_text(x, 26, text=f'{h:02d}', font=('Consolas',8), fill=SOFT)
        x = 9 + width*minutes/1440
        axis.create_line(9, 4, x, 4, fill=color, width=2)
        axis.create_oval(x-3, 1, x+3, 7, fill=color, outline=color)

    def report(message):
        info.configure(text=message, fg='#ffcb6e')
        for axis in timelines:
            axis.delete('all')
        for el in values+dates+offsets:
            el.configure(text='—')

    def update(*_):
        if not active():
            return
        places = [zones[choice.get()] for choice in selectors]
        try:
            clocks = instances(dict(zones=places, minutes=picked, shift=day.current()-1), datetime.now(timezone.utc))
        except ClockError as err:
            report(str(err))
            return
        minutes = []
        for i, local in enumerate(clocks):
            values[i].configure(text=local.strftime('%H:%M'))
            dates[i].configure(text=local.strftime('%d.%m.%Y'))
            minutes.append(int(local.utcoffset().total_seconds()//60))
            offsets[i].configure(text='UTC'+offset(minutes[-1]))
            position(timelines[i], local.hour*60 + local.minute, PURPLE if i else MINT)
        delta = minutes[1]-minutes[0]
        diff = offset(delta) if delta else 'Aynı saat'
        info.configure(fg=SOFT, text=('Şimdi' if picked < 0 else 'Seçilen saat')+'   ·   İlk şehre göre fark   '+diff)
        if picked < 0 and hour.focus_get() is not hour:
            hour.delete(0,'end')
            hour.insert(0, clocks[0].strftime('%H:%M'))

    def apply(*_):
        nonlocal picked
        match = re.fullmatch(r'([01]?[0-9]|2[0-3])[:.]([0-5][0-9])',hour.get().strip())
        if not match:
            picked = None
            report('00:00 ile 23:59 arasında bir saat yaz.')
            return
        picked = int(match[1])*60+int(match[2])
        update()

    def now():
        nonlocal picked
        picked = -1
        desk.root.focus_set()
        day.current(1)
        update()

    def swap():
        a,b = (cb.get() for cb in selectors)
        selectors[0].set(b)
        selectors[1].set(a)
        if picked is not None:
            update()

    def refresh():
        if not active():
            return
        if picked == -1:
            update()
        desk.root.after(int((60 - time.time() % 60)*1000)+60,refresh)

    def draw():
        if not active():
            return
        side = max(90, min(168, region.winfo_width()//5, region.winfo_height()-16))
        globe.image = ImageTk.PhotoImage(render(side,0 if core.reduced else time.monotonic(),False,MINT,core.land),master=page)
        globe.configure(image=globe.image)
        if not core.reduced:
            desk.root.after(65, draw)

    for axis in timelines:
        axis.bind('<Configure>', lambda _: update() if picked is not None else None)
    for cb in selectors:
        cb.bind('<<ComboboxSelected>>', lambda _: update() if picked is not None else None)
    hour.bind('<Return>',apply)
    day.bind('<<ComboboxSelected>>',apply)
    desk.clock_apply = action(bar, 'Dönüştür', apply, True, side='right')
    action(controls, 'Yer değiştir', swap)
    action(controls, 'Şimdiye dön', now)
    label(controls, str(len(names))+' seçenek  ·  Çevrimdışı', MINT, 10, True).pack(side='right')
    desk.root.after_idle(draw)
    refresh()
