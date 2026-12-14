import json
import re
from datetime import date,timedelta
from contextlib import closing
from memory import connect,protect
from documents import save


def update(rows,cmd,text):
    if cmd.startswith('stok gir '):
        fields=text[9:].split(';')
        if len(fields)!=3 or not re.fullmatch(r'[\w .-]{1,70}',fields[0]) or not fields[0].strip() or not re.fullmatch(r'\d{1,7}',fields[1]) or not re.fullmatch(r'\d{1,7}([.,]\d{1,2})?',fields[2]):
            return 'Örnek: stok gir ampul;12;25,50'
        name=fields[0].strip()
        units=int(fields[1])
        cost=round(float(fields[2].replace(',','.'))*100)
        rows['items'][name.casefold()]=[name,units,cost]
        return f'{name} • {units} adet • {units*cost/100:.2f} TL'
    if cmd.startswith('görev ata '):
        fields=text[10:].split(';')
        if len(fields)!=3 or any(not x.strip() or len(x)>120 or '|' in x for x in fields):
            return 'Örnek: görev ata Ayşe;Filtre bakımı;2027-01-20'
        try:
            due=date.fromisoformat(fields[2])
        except ValueError:
            return 'Tarih YYYY-AA-GG biçiminde olmalı.'
        rows['jobs'].append([fields[0],fields[1],str(due),'Açık'])
        return 'Görev #'+str(len(rows['jobs']))
    if cmd.startswith('görev tamamla '):
        key=cmd.split()[-1]
        if not re.fullmatch('[0-9]{1,6}',key) or not 1<=int(key)<=len(rows['jobs']):
            return 'Görev bulunamadı.'
        rows['jobs'][int(key)-1][3]=str(date.today())
        return 'Görev tamamlandı.'
    if cmd in ('görevleri listele','günlük plan','haftalık plan','aylık plan'):
        days={'günlük plan':0,'haftalık plan':6,'aylık plan':29}.get(cmd)
        result=['No;Personel;Görev;Son tarih;Durum']
        for n,row in enumerate(rows['jobs'],1):
            if days is not None and (row[3]!='Açık' or date.fromisoformat(row[2])>date.today()+timedelta(days=days)):
                continue
            result.append(str(n)+';'+';'.join(row))
        return '\n'.join(result) if len(result)>1 else 'Görev yok.'
    lines=['Malzeme;Adet;Birim TL;Toplam TL']
    total=0
    for name,count,price in rows['items'].values():
        total+=count*price
        lines.append(f'{name};{count};{price/100:.2f};{count*price/100:.2f}')
    lines.append(f'Toplam;;;{total/100:.2f}')
    return '\n'.join(lines)


def workshop(cmd,text):
    import win32crypt
    with closing(connect()) as db,db:
        db.execute('CREATE TABLE IF NOT EXISTS workshop (id INTEGER PRIMARY KEY, data BLOB NOT NULL)')
        row=db.execute('SELECT data FROM workshop WHERE id=1').fetchone()
        rows=json.loads(win32crypt.CryptUnprotectData(row[0],None,None,None,1)[1].decode()) if row else dict(items={},jobs=[])
        result=update(rows,cmd,text)
        if cmd=='atölye raporu':
            body=result+'\n\n'+update(rows,'görevleri listele','')
            return 'Rapor: '+str(save('xlsx',body.replace('\n','|')))
        if cmd.startswith(('stok gir ','görev ata ','görev tamamla ')):
            db.execute('INSERT OR REPLACE INTO workshop VALUES (1,?)',(protect(json.dumps(rows,ensure_ascii=False)),))
        return result
