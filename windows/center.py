"""Local searchable excerpts, maintenance and planning. No generated commands."""
import json
import re
from contextlib import closing
from datetime import date,timedelta
from pathlib import Path
from uuid import uuid4
from decimal import Decimal
from memory import connect,protect
from documents import save


def words(text):
    return set(re.findall(r'\w+',text.replace('İ','i').replace('I','ı').lower()))


def search(library,query):
    terms=words(query)
    if not terms:return 'Arama sözcüğü girin.'
    hits=[]
    for name,text in library.items():
        for pos in range(0,len(text),320):
            block=text[pos:pos+420]
            score=len(terms & words(block))
            if score:
                hits.append((score,f'{name} • {pos+1}–{pos+len(block)}\n{block}'))
    return '\n\n'.join(x[1] for x in sorted(hits,reverse=True)[:4]) or 'Kaynaklarda eşleşme bulunamadı.'


def parts(value,count):
    fields=[s.strip() for s in value.split(';')]
    if len(fields)!=count or any(not s or len(s)>120 or any(c in s for c in '|\r\n') for s in fields):
        raise ValueError('Alanları noktalı virgülle ayırın.')
    return fields


def money(text):
    if not re.fullmatch(r'[0-9]{1,8}([.,][0-9]{1,2})?',text):raise ValueError()
    return Decimal(text.replace(',','.'))


def operate(db,cmd,value='',today=None):
    today=today or date.today()
    assets=db.setdefault('assets',{})
    docs=db.setdefault('library',{})
    readings=db.setdefault('meters',{})
    tasks=db.get('jobs',[])
    stock=db.get('items',{})
    if cmd=='kaynak ekle':
        from reader import preview
        path=Path(value)
        text=preview(path)
        if not text.strip():return 'Okunabilir metin bulunamadı.'
        if len(docs)>=100:raise ValueError()
        key=f'{path.name} [{uuid4().hex[:8]}]'
        docs[key]=text
        return f'Kaynak • {key} • {len(text)} karakter'
    if cmd=='kaynaklar':return '\n'.join(docs) or 'Kayıtlı kaynak yok.'
    if cmd=='kaynak ara':return search(docs,value)
    if cmd=='kaynak sil':
        if value not in docs:return 'Tam kaynak adını ve köşeli parantezdeki kimliği girin.'
        del docs[value]
        return 'Kaynak kaldırıldı.'
    if cmd=='demirbaş ekle':
        code,label,place,period=parts(value,4)
        if not re.fullmatch('[A-Za-z0-9_-]{1,32}',code) or code in assets or not 1<=int(period)<=3650:raise ValueError()
        assets[code]=dict(label=label,place=place,days=int(period),due=str(today+timedelta(days=int(period))),log=[])
        return f'{code} • İlk bakım {assets[code]["due"]}'
    if cmd=='bakım tamamla':
        code,person,note=parts(value,3)
        asset=assets[code]
        asset['log'].append([str(today),person,note])
        asset['due']=str(today+timedelta(days=asset['days']))
        return f'{code} • Sonraki bakım {asset["due"]}'
    if cmd=='demirbaş bul':
        if value not in assets:return 'Demirbaş bulunamadı.'
        a=assets[value]
        return f"{value} • {a['label']} • {a['place']} • {a['due']}"+'\n'+operate(db,'bakım geçmişi',value)
    if cmd=='bakım geçmişi':
        return '\n'.join(' • '.join(row) for row in assets[value]['log']) or 'Bakım kaydı yok.'
    if cmd=='etiket oluştur':
        import qrcode
        asset=assets[value]
        folder=Path.home()/'Documents'/'JarvisUltra'
        folder.mkdir(parents=True,exist_ok=True)
        path=folder/f'QR-{uuid4()}.png'
        qrcode.make('JARVIS-ASSET:'+value).save(path)
        return f'{asset["label"]} • {path}'
    if cmd=='demirbaşlar':
        return '\n'.join(f"{code} • {a['label']} • {a['place']} • {a['due']}" for code,a in sorted(assets.items(),key=lambda row:row[1]['due'])) or 'Demirbaş yok.'
    if cmd=='sayaç gir':
        name,reading,price=parts(value,3)
        current,unit=money(reading),money(price)
        series=readings.setdefault(name,[])
        used=current-Decimal(series[-1][1]) if series else Decimal(0)
        if used<0:return 'Endeks azaldı. Sayaç değiştiyse yeni ad kullanın.'
        series.append([str(today),str(current),str(used),str(used*unit)])
        return 'İlk endeks kaydedildi.' if len(series)==1 else f'Tüketim {used} • Tahmini {used*unit:.2f} TL'
    if cmd=='tüketim raporu':
        return '\n'.join(f'{k} • {d} • endeks {v} • fark {u} • {Decimal(p):.2f} TL' for k,rows in readings.items() for d,v,u,p in rows) or 'Sayaç kaydı yok.'
    if cmd=='personel raporu':
        people=sorted(set(row[0] for row in tasks))
        return '\n'.join(f"{p} • {sum(r[0]==p and r[3]!='Açık' for r in tasks)} tamamlandı / {sum(r[0]==p for r in tasks)} toplam" for p in people) or 'Görev kaydı yok.'
    if cmd=='fiyat karşılaştır':
        quotes=[]
        for entry in value.split('|'):
            supplier,price,shipping=parts(entry,3)
            quotes.append((money(price)+money(shipping),supplier))
        return '\n'.join(f'{supplier} • kargo dahil {price:.2f} TL' for price,supplier in sorted(quotes))
    if cmd=='teklif oluştur':
        rows=['Kalem;Adet;Birim fiyat TL;Tutar TL']
        total=0
        for item in value.split('|'):
            name,count=parts(item,2)
            if not count.isdecimal() or not 1<=int(count)<=1000000:raise ValueError()
            label,available,price=stock[name.casefold()]
            cost=int(count)*price
            total+=cost
            rows.append(f'{label};{count};{price/100:.2f};{cost/100:.2f}')
        rows.append(f'Vergi hariç toplam;;;{total/100:.2f}')
        return str(save('xlsx','|'.join(rows)))
    if cmd in ('yarınki işlerimi hazırla','planı dışa aktar'):
        day=str(today+timedelta(days=1))
        lines=[f'İş planı • {day}','Açık ve gecikmiş görevler']
        lines.extend(' • '.join(row[:3]) for row in tasks if row[3]=='Açık' and row[2]<=day)
        lines.append('Bakım zamanı gelenler')
        lines.extend(f"{code} • {a['label']} • {a['place']} • {a['due']}" for code,a in assets.items() if a['due']<=day)
        lines.append('Stokta kalmayanlar')
        lines.extend(row[0] for row in stock.values() if not row[1])
        if cmd=='planı dışa aktar':
            return '\n'.join(str(save(kind,sep.join(lines))) for kind,sep in [('xlsx','|'),('pdf','\n')])
        return '\n'.join(lines)
    raise ValueError()


def center(cmd,value):
    import win32crypt
    with closing(connect()) as con,con:
        con.execute('CREATE TABLE IF NOT EXISTS workshop (id INTEGER PRIMARY KEY, data BLOB NOT NULL)')
        con.execute('BEGIN IMMEDIATE')
        row=con.execute('SELECT data FROM workshop WHERE id=1').fetchone()
        state=json.loads(win32crypt.CryptUnprotectData(row[0],None,None,None,1)[1].decode()) if row else dict(items={},jobs=[])
        result=operate(state,cmd,value)
        if cmd in ('kaynak ekle','kaynak sil','demirbaş ekle','bakım tamamla','sayaç gir'):
            con.execute('INSERT OR REPLACE INTO workshop VALUES (1,?)',(protect(json.dumps(state,ensure_ascii=False)),))
        return result


def service_pdf(code,record,photos,destination):
    """Create a dated service record with two local, metadata-stripped photos."""
    import os
    from reportlab.pdfgen.canvas import Canvas
    from reportlab.lib.utils import ImageReader
    from reportlab.pdfbase import pdfmetrics
    from reportlab.pdfbase.ttfonts import TTFont
    from PIL import Image,ImageOps
    from io import BytesIO
    font=Path(os.environ.get('WINDIR','C:/Windows'))/'Fonts/arial.ttf' if os.name=='nt' else Path('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf')
    pdfmetrics.registerFont(TTFont('ServiceTR',str(font)))
    buf=BytesIO()
    page=Canvas(buf,pagesize=(595,842))
    page.setTitle('Servis tutanağı '+code)
    page.setFillColorRGB(.03,.11,.18)
    page.rect(0,720,595,122,fill=1,stroke=0)
    page.setFillColorRGB(.3,.95,1)
    page.setFont('ServiceTR',12)
    page.drawString(36,802,'J.A.R.V.I.S.    /    TEKNİK SERVİS')
    page.setFillColorRGB(1,1,1)
    page.setFont('ServiceTR',22)
    page.drawString(36,753,'Bakım ve teslim tutanağı')
    page.setFillColorRGB(.03,.13,.18)
    page.setFont('ServiceTR',11)
    page.drawString(36,690,'Demirbaş  •  '+code)
    page.drawRightString(559,690,date.today().isoformat())
    from reportlab.lib.utils import simpleSplit
    for i,line in enumerate(simpleSplit(record,'ServiceTR',11,520)[:8]):
        page.drawString(36,664-15*i,line)
    for i,path in enumerate(photos):
        x=36+268*i
        page.setFont('ServiceTR',13)
        page.drawString(x,517,['Öncesi','Sonrası'][i])
        with Image.open(path) as img:
            if img.width*img.height>40000000:raise ValueError()
            img.thumbnail((1400,1400))
            image=ImageOps.exif_transpose(img).convert('RGB')
            page.drawImage(ImageReader(image),x,218,250,285,preserveAspectRatio=True)
    page.setFont('ServiceTR',11)
    page.drawString(36,152,'Teslim eden')
    page.drawString(304,152,'Teslim alan')
    page.line(36,82,274,82)
    page.line(304,82,550,82)
    page.save()
    with Path(destination).open('xb') as out:out.write(buf.getvalue())
