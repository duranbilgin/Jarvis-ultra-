"""Offline calculations and opt-in personal records. No user code execution."""
import math,json,re,operator
from datetime import datetime
from decimal import Decimal
from contextlib import closing
from pathlib import Path

path=Path(__file__).with_name('catalog.json')
if not path.exists():
    path=Path(__file__).resolve().parents[1]/'android/app/src/main/assets/catalog.json'
CAT=json.loads(path.read_text('utf-8'))
GROUPS=CAT['units']
FORMS={x['title']:x for x in CAT['formulas']}
OPS={'+':operator.add,'-':operator.sub,'*':operator.mul,'/':operator.truediv,'pow':math.pow,'max':max}


def number(raw):
    if not re.fullmatch(r'-?\d{1,16}([.,]\d{1,14})?',raw.strip()):raise ValueError()
    return float(raw.strip().replace(',','.'))


def convert(value,src,dst):
    for units in GROUPS.values():
        if src in units and dst in units:
            scale,bias=units[src]
            other,offset=units[dst]
            return (value*scale+(bias-offset))/other
    raise ValueError()


def quick(text):
    match=re.fullmatch(r'(-?[0-9]+(?:[.,][0-9]+)?) (.+?) (?:kaç|kac) (.+?)[?.!]*', ' '.join(text.split()))
    if not match:return None
    raw,src,dst=match.groups()
    def resolve(unit):
        return CAT['aliases'].get(unit.lower(),unit)
    src,dst=resolve(src),resolve(dst)
    if not all(any(unit in g for g in GROUPS.values()) for unit in (src,dst)):return None
    try:
        return f'{raw} {src} = {convert(number(raw),src,dst):.12g} {dst}'
    except ValueError:
        return 'Birimler veya sayı uyumsuz.'


def evaluate(title,raw):
    form=FORMS[title]
    args=[number(x) for x in raw.split(';')]
    if len(args)!=len(form['fields']) or min(args)<0:raise ValueError()
    stack=[]
    for word in form['expr']:
        if word in OPS:
            b,a=stack.pop(),stack.pop()
            stack.append(OPS[word](a,b))
        elif word in ('sqrt','ceil'):
            stack.append(getattr(math,word)(stack.pop()))
        elif word=='pi':stack.append(math.pi)
        elif word in list('abcdef'):stack.append(args[ord(word)-97])
        else:stack.append(float(word))
        if not math.isfinite(stack[-1]):raise ValueError()
    if len(stack)!=1:raise ValueError()
    return stack[0]


KINDS=['Gelir','Gider','Borç','Alacak','Alışveriş','Günlük','Alışkanlık','Su','Yakıt','Araç bakımı','Park yeri','Doğum günü','Kargo','Vardiya','Fazla mesai','İzin','Hedef','Abonelik','Randevu','Fatura']
MEASURES=['TL']*4+['adet','','kez','mL','L','','','','','saat','saat','gün','','TL','','TL']


def ledger(action,index=0,detail='',amount='',day=None):
    import win32crypt
    from memory import connect,protect
    day=day or datetime.now().date().isoformat()
    with closing(connect()) as db,db:
        db.execute('CREATE TABLE IF NOT EXISTS personal(id INTEGER PRIMARY KEY,data BLOB NOT NULL)')
        db.execute('BEGIN IMMEDIATE')
        row=db.execute('SELECT data FROM personal WHERE id=1').fetchone()
        items=json.loads(win32crypt.CryptUnprotectData(row[0],None,None,None,1)[1].decode()) if row else []
        if action=='add':
            if not 0<len(detail.strip())<=300 or len(items)>=1000:raise ValueError()
            if MEASURES[index] and not re.fullmatch(r'\d{1,9}([.,]\d{1,2})?',amount):raise ValueError()
            items.append([day,index,detail.strip(),amount.replace(',','.') if MEASURES[index] else ''])
        if action=='remove':
            if not items or items[-1]!=detail:raise ValueError()
            items.pop()
        if action in ('add','remove'):
            db.execute('INSERT OR REPLACE INTO personal VALUES(1,?)',(protect(json.dumps(items,ensure_ascii=False)),))
        if action=='last':return items[-1] if items else None
        if action=='balance':
            income,expense=[sum((Decimal(r[3]) for r in items if r[1]==i and r[0][:7]==day[:7]),Decimal(0)) for i in (0,1)]
            return f'{day[:7]} • Gelir {income:.2f} TL • Gider {expense:.2f} TL • Fark {income-expense:.2f} TL'
        selected=[r for r in items if r[1]==index]
        total=sum((Decimal(r[3]) for r in selected if r[3]),Decimal(0))
        return f'{KINDS[index]} • {len(selected)} kayıt'+(f' • {total} {MEASURES[index]}' if MEASURES[index] else '')+'\n'+'\n'.join(f'{d}   {text}   {amt} {MEASURES[i]}' for d,i,text,amt in selected[::-1])


def launch(root):
    import tkinter as tk
    from tkinter import ttk,simpledialog,messagebox
    from zoneinfo import ZoneInfo,available_timezones
    win=tk.Toplevel(root)
    win.title('JARVIS • Beceri merkezi')
    win.geometry('720x530')
    win.configure(bg='#06111f')
    ttk.Label(win,text='BECERİ MERKEZİ',foreground='#65e5ff',font=('Segoe UI',16,'bold')).pack(anchor='w',padx=20,pady=12)
    controls=ttk.Frame(win)
    controls.pack(fill='x',padx=20)
    panel=ttk.Frame(win)
    panel.pack(fill='x',padx=20,pady=12)
    output=tk.Text(win,bg='#0c2232',fg='#d7f7ff',wrap='word',font=('Segoe UI',11),padx=14,pady=14)
    output.pack(fill='both',expand=True,padx=20,pady=(0,20))
    def show(text):
        output.configure(state='normal')
        output.delete('1.0','end')
        output.insert('1.0',text)
        output.configure(state='disabled')
    def guard(fn):
        def run():
            try:fn()
            except Exception:show('Girdi, kayıt kapasitesi veya işlem geçersiz. Birimleri ve sıfıra bölmeyi kontrol edin.')
        return run
    def button(frame,label,fn):
        ttk.Button(frame,text=label,command=guard(fn)).pack(side='left',padx=2)
    def select(row,values,width=20):
        combo=ttk.Combobox(row,values=list(values),state='readonly',width=width)
        combo.current(0)
        combo.pack(side='left',padx=3)
        return combo
    def row():
        frame=ttk.Frame(panel)
        frame.pack(fill='x',pady=4)
        return frame
    def tab(mode):
        for child in panel.winfo_children():child.destroy()
        show('')
        top=row()
        if mode==0:
            category=select(top,GROUPS)
            value=ttk.Entry(top,width=15)
            value.insert(0,'1');value.pack(side='left')
            source=select(top,['m'],10)
            dest=select(top,['km'],10)
            def update(*_):
                values=list(GROUPS[category.get()])
                for i,combo in enumerate((source,dest)):
                    combo['values']=values;combo.current(i)
            category.bind('<<ComboboxSelected>>',update)
            button(top,'Dönüştür',lambda:show(f'{value.get()} {source.get()} = {convert(number(value.get()),source.get(),dest.get()):.12g} {dest.get()}'))
            update();source.set('km');dest.set('m')
        elif mode==1:
            category=select(top,dict.fromkeys(f['category'] for f in FORMS.values()))
            name=select(top,FORMS,34)
            label=ttk.Label(row())
            label.pack(anchor='w')
            value=ttk.Entry(row(),width=60);value.pack(anchor='w')
            def refresh(*_):
                form=FORMS[name.get()]
                label.configure(text='  ;  '.join(form['fields']))
                value.delete(0,'end');value.insert(0,';'.join(form['example']))
            def update(*_):
                name['values']=[k for k,f in FORMS.items() if f['category']==category.get()]
                name.current(0);refresh()
            name.bind('<<ComboboxSelected>>',refresh)
            category.bind('<<ComboboxSelected>>',update);update()
            button(top,'Hesapla',lambda:show(f"{name.get()} • {evaluate(name.get(),value.get()):.12g} {FORMS[name.get()]['unit']}"))
            show('Alanları noktalı virgülle ayırın. Örnek değerleri kendi ölçülerinizle değiştirin.')
        elif mode==2:
            kind=select(top,KINDS)
            def add():
                i=kind.current()
                detail=simpledialog.askstring(KINDS[i],'Açıklama • tarih gerekiyorsa belirtin',parent=win)
                if not detail:return
                amount=simpledialog.askstring(KINDS[i],MEASURES[i],parent=win) if MEASURES[i] else ''
                if amount is not None:show(ledger('add',i,detail,amount))
            def undo():
                item=ledger('last')
                if item and messagebox.askyesno('Son kaydı kaldır',KINDS[item[1]]+' • '+item[2],parent=win,default='no'):
                    show(ledger('remove',item[1],item))
            button(top,'Ekle',add);button(top,'Göster',lambda:show(ledger('list',kind.current())))
            button(top,'Aylık bütçe',lambda:show(ledger('balance')))
            button(top,'Son kaydı geri al',undo)
            show('Kayıtlar bu Windows hesabında şifrelenir. Randevu ve doğum günü kayıtları alarm kurmaz.')
        else:
            zones=sorted(available_timezones())
            city=select(top,zones,38);city.set('Europe/Istanbul')
            button(top,'Saati göster',lambda:show(datetime.now(ZoneInfo(city.get())).strftime('%d.%m.%Y  %H:%M:%S  %Z  UTC%z')))
    for i,label in enumerate(['Dönüştürücü','Hesaplar','Kişisel defter','Dünya saati']):
        button(controls,label,lambda i=i:tab(i))
    tab(0)
