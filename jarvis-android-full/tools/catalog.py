"""Generate the bundled offline catalog. Formulas use bounded postfix arithmetic."""
from pathlib import Path
import json,math
units={}
def group(name,entries):
    units[name]={k:[v,0] if isinstance(v,(float,int)) else v for k,v in entries.items()}
group('Uzunluk',dict(pm=1e-12,nm=1e-9,µm=1e-6,mm=.001,cm=.01,dm=.1,m=1,dam=10,hm=100,km=1000,inch=.0254,ft=.3048,yd=.9144,mil=1609.344,nmi=1852,fathom=1.8288,chain=20.1168,furlong=201.168,au=149597870700,ly=9460730472580800,pc=3.085677581491367e16,pt=.0254/72))
group('Alan',{'mm²':1e-6,'cm²':1e-4,'dm²':.01,'m²':1,'km²':1e6,'ar':100,'dönüm':1000,'ha':1e4,'in²':.0254**2,'ft²':.3048**2,'yd²':.9144**2,'acre':4046.8564224,'mi²':1609.344**2})
group('Hacim',{'mm³':1e-9,'mL':1e-6,'cL':1e-5,'dL':1e-4,'L':.001,'hL':.1,'m³':1,'km³':1e9,'in³':.0254**3,'ft³':.3048**3,'yd³':.9144**3,'gal-US':.003785411784,'gal-UK':.00454609,'qt-US':.003785411784/4,'pint-US':.003785411784/8,'cup-US':.003785411784/16,'floz-US':.003785411784/128,'tsp-US':.003785411784/768,'tbsp-US':.003785411784/256,'bbl':.003785411784*42})
group('Kütle',dict(ng=1e-12,µg=1e-9,mg=1e-6,g=.001,kg=1,ton=1000,kental=100,ct=.0002,lb=.45359237,oz=.45359237/16,stone=6.35029318,grain=.00006479891,ozt=.0311034768,tonUS=907.18474,tonUK=1016.0469088))
group('Süre',dict(ns=1e-9,µs=1e-6,ms=.001,s=1,dk=60,saat=3600,gün=86400,hafta=604800,yıl365=31536000))
group('Sıcaklık',{'°C':[1,273.15],'°F':[5/9,459.67*5/9],'K':1,'°R':5/9})
group('Hız',{'m/s':1,'km/sa':1/3.6,'cm/s':.01,'km/s':1000,'m/dk':1/60,'mph':.44704,'knot':1852/3600,'ft/s':.3048,'ft/dk':.3048/60})
group('Basınç',dict(Pa=1,hPa=100,kPa=1000,MPa=1e6,GPa=1e9,bar=1e5,mbar=100,atm=101325,psi=6894.757293168,torr=101325/760,mmHg=133.322387415,cmH2O=98.0665,inHg=3386.389,kgfcm2=98066.5))
group('Enerji',dict(mJ=.001,J=1,kJ=1000,MJ=1e6,GJ=1e9,Wh=3600,kWh=3.6e6,MWh=3.6e9,cal=4.184,kcal=4184,BTU=1055.05585262,erg=1e-7,eV=1.602176634e-19,ftlb=1.355817948))
group('Güç',{'µW':1e-6,'mW':.001,'W':1,'kW':1000,'MW':1e6,'GW':1e9,'hp':745.69987158,'PS':735.49875,'BTU/h':.29307107,'kcal/h':4184/3600,'TR':3516.85284})
group('Kuvvet',dict(mN=.001,N=1,kN=1000,MN=1e6,dyn=1e-5,kgf=9.80665,gf=.00980665,lbf=4.44822161526))
group('Debi',{'L/s':.001,'L/dk':.001/60,'L/sa':.001/3600,'m³/s':1,'m³/dk':1/60,'m³/sa':1/3600,'ft³/s':.3048**3,'CFM':.3048**3/60,'GPM-US':.003785411784/60})
group('Açı',{'°':math.pi/180,'rad':1,'grad':math.pi/200,'tur':2*math.pi,'arcmin':math.pi/10800,'arcsec':math.pi/648000})
group('Frekans',dict(Hz=1,kHz=1e3,MHz=1e6,GHz=1e9,THz=1e12,rpm=1/60))
for title,symbol in [('Akım','A'),('Gerilim','V'),('Direnç','Ω'),('Kapasitans','F'),('Endüktans','H')]:
    group(title,{p+symbol:10**e for p,e in zip(['p','n','µ','m','','k','M','G'],range(-12,10,3))})
data={'bit':1,'B':8}
for n,p in enumerate('KMGTPE',1):
    for suffix,f in [('bit',1),('B',8)]:
        data[p+suffix]=1000**n*f
        data[p+'i'+suffix]=1024**n*f
group('Veri',data)
group('Aktarım hızı',{k+'/s':v for k,v in data.items()})
formulas=[]
def add(category,title,fields,unit,expr,example):
    assert len(fields.split('|'))==len(example.split())
    formulas.append(dict(category=category,title=title,fields=fields.split('|'),unit=unit,expr=expr.split(),example=example.split()))
def register(category,rows):
    for line in rows.strip().splitlines():
        add(category,*line.split(';'))
register('Bütçe ve ticaret','''
KDV dahil;Net TL|KDV %;TL;a 1 b 100 / + *;100 20
KDV hariç;Brüt TL|KDV %;TL;a 1 b 100 / + /;120 20
İndirimli fiyat;Etiket TL|İndirim %;TL;a 1 b 100 / - *;250 15
İndirim oranı;İlk fiyat|Yeni fiyat;%;a b - a / 100 *;250 200
Zamlı tutar;Eski tutar|Zam %;TL;a 1 b 100 / + *;100 25
Kâr marjı;Maliyet|Satış;%;b a - b / 100 *;80 100
Başabaş satış;Sabit maliyet|Birim fiyat|Birim gider;adet;a b c - / ceil;1200 80 50
Birim maliyet;Alım TL|Nakliye TL|Adet;TL;a b + c /;1200 150 15
Hesap bölüşme;Hesap TL|Bahşiş %|Kişi;TL;a 1 b 100 / + * c /;900 10 3
Aylık birikim;Gelir|Sabit gider|Değişken gider;TL;a b - c -;50000 18000 12000
Hedefe kalan süre;Hedef|Mevcut|Aylık tasarruf;ay;a b - 0 max c / ceil;100000 25000 5000
Basit faiz getirisi;Anapara|Yıllık %|Gün;TL;a b * 100 / c * 365 /;10000 35 90
Bileşik toplam;Anapara|Dönem %|Dönem sayısı;TL;a 1 b 100 / + c pow *;1000 2 12
Vardiya ücreti;Saat|Saatlik TL|Ek mesai saat|Mesai katsayısı;TL;a c d * + b *;8 150 2 1.5
Kur çevir;Döviz miktarı|Elle girilen TL kuru;TL;a b *;100 40
Taksit tutarı;Toplam TL|Peşinat TL|Taksit sayısı;TL;a b - c /;24000 4000 10
''')
register('Araç ve yolculuk','''
Yol masrafı;Mesafe km|Litre/100 km|TL/litre|Geçiş ücreti;TL;a b * 100 / c * d +;250 6.5 45 100
Ortalama tüketim;Litre|Mesafe km;L/100km;a 100 * b /;35 500
Menzil;Kalan litre|Litre/100 km;km;a 100 * b /;40 7
Sürüş süresi;Mesafe km|Ortalama km/sa|Mola dk;dk;a b / 60 * c +;250 100 20
Elektrikli araç şarjı;Batarya kWh|Başlangıç %|Hedef %|Güç kW|Verim %;saat;a c b - * d / e /;60 20 80 11 90
Kilometre maliyeti;Yakıt TL|Bakım TL|Mesafe km;TL/km;a b + c /;800 200 500
Ortalama hız;Mesafe km|Dakika;km/sa;a 60 * b /;90 75
Yıllık yakıt gideri;Aylık km|Litre/100 km|Litre fiyatı;TL;a 12 * b * 100 / c *;1000 7 45
''')
register('Yapı ve ölçüm','''
Duvar boyası;En m|Boy m|Yükseklik m|Açıklık m²|Kat|Kaplama m²/L;L;a b + 2 * c * d - 0 max e * f /;4 5 3 4 2 10
Seramik adedi;Alan m²|En cm|Boy cm|Fire %;adet;a 10000 * b c * / 1 d 100 / + * ceil;20 60 60 10
Parke paketi;Alan m²|Paket m²|Fire %;paket;a 1 c 100 / + * b / ceil;25 2.2 8
Beton hacmi;En m|Boy m|Kalınlık cm;m³;a b * c * 100 /;4 6 15
Silindir hacmi;Çap cm|Yükseklik cm;L;a 2 / 2 pow pi * b * 1000 /;100 150
Dikdörtgen alanı;En m|Boy m;m²;a b *;4 5
Üçgen alanı;Taban m|Yükseklik m;m²;a b * 2 /;4 3
Daire alanı;Yarıçap m;m²;a 2 pow pi *;2
Çevre uzunluğu;En m|Boy m;m;a b + 2 *;4 5
Çapraz uzunluk;En m|Boy m;m;a 2 pow b 2 pow + sqrt;3 4
Eğim;Yükselme m|Yatay mesafe m;%;a b / 100 *;2 10
Havuz hacmi;En m|Boy m|Ortalama derinlik m;L;a b * c * 1000 *;4 8 1.5
Dolum süresi;Hacim L|Debi L/dk;dk;a b /;500 25
Havalandırma debisi;Alan m²|Yükseklik m|Saatlik değişim;m³/sa;a b * c *;40 3 4
Yalıtım bedeli;Alan m²|Malzeme TL/m²|İşçilik TL/m²;TL;a b c + *;50 250 140
''')
register('Enerji ve teknoloji','''
Aylık elektrik gideri;Watt|Saat/gün|Gün|TL/kWh;TL;a b * c * d * 1000 /;120 8 30 3
Enerji tüketimi;Watt|Saat;kWh;a b * 1000 /;1500 2
Pil enerjisi;Kapasite mAh|Volt;Wh;a b * 1000 /;5000 3.7
Tahmini pil süresi;Enerji Wh|Tüketim W|Verim %;saat;a b / c * 100 /;60 8 90
Güneş üretimi;Kurulu kW|Eşdeğer güneş saati|Verim %;kWh;a b * c * 100 /;5 4 80
İndirme süresi;Dosya GB|Hız Mbit/s;dk;a 8000 * b / 60 /;1.2 100
Video boyutu;Süre dk|Toplam Mbit/s;GB;a 60 * b * 8000 /;60 8
Piksel yoğunluğu;Yatay piksel|Dikey piksel|Köşegen inç;PPI;a 2 pow b 2 pow + sqrt c /;1920 1080 24
Kare süresi;FPS;ms;1000 a /;60
Veri kotası;Kota GB|Günlük MB;gün;a 1000 * b /;20 650
Su gideri;İlk endeks|Son endeks|TL/m³;TL;b a - c *;125 142 18
''')
aliases={'kilometre':'km','metre':'m','santimetre':'cm','milimetre':'mm','inç':'inch','feet':'ft','fit':'ft','deniz mili':'nmi',
         'metrekare':'m²','kilometrekare':'km²','santimetrekare':'cm²','hektar':'ha','dekar':'dönüm','litre':'L','mililitre':'mL','metreküp':'m³',
         'kilo':'kg','kilogram':'kg','gram':'g','miligram':'mg','pound':'lb','saniye':'s','dakika':'dk','milisaniye':'ms',
         'santigrat':'°C','celsius':'°C','fahrenheit':'°F','kelvin':'K','derece':'°','radyan':'rad','watt':'W','kilowatt':'kW',
         'megabayt':'MB','gigabayt':'GB','terabayt':'TB','bayt':'B','kilobayt':'KB','kilobit':'Kbit','megabit':'Mbit','gigabit':'Gbit',
         'volt':'V','amper':'A','ohm':'Ω','pascal':'Pa','beygir':'PS','kilovat':'kW','kilovatsaat':'kWh','kalori':'cal','kilokalori':'kcal'}
dest=Path(__file__).resolve().parents[1]/'android/app/src/main/assets/catalog.json'
dest.write_text(json.dumps(dict(units=units,formulas=formulas,aliases=aliases),ensure_ascii=False,indent=1)+'\n',encoding='utf8')
print(len(units),sum(map(len,units.values())),sum(len(g)*(len(g)-1) for g in units.values()),len(formulas))
