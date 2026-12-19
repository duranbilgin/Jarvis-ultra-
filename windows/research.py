"""Reviewed public lookups. User text can select a topic but never a destination."""
from dataclasses import dataclass
from datetime import date,datetime,timedelta,timezone
from decimal import Decimal,ROUND_HALF_UP
from email.utils import parsedate_to_datetime
import json
import math
import re
from urllib.parse import quote_plus,urlsplit
from urllib.request import Request,build_opener
from xml.etree import ElementTree

from people import key,NoRedirect

_FEEDS={
    'Son dakika':('sondakika_articles','son-dakika'),
    'Türkiye':('gundem_articles','turkiye'),
    'Dünya':('dunya_articles','dunya'),
    'Teknoloji':('bilim_teknoloji_articles','teknoloji'),
    'Ekonomi':('ekonomi_articles','ekonomi'),
}
_NEWS={'www.trthaber.com':'TRT Haber','www.ntv.com.tr':'NTV'}
_FX={'usd':'USD','dolar':'USD','abd dolari':'USD','euro':'EUR','avro':'EUR','eur':'EUR','sterlin':'GBP','gbp':'GBP',
     'isvicre frangi':'CHF','chf':'CHF','japon yeni':'JPY','jpy':'JPY'}
_PREFIX=re.compile(r'^(?:çevrimiçi|çevrim içi|cevrimici|araştır|arastir|internetten araştır|internette ara|internetten ara|vikipedi)(?:\s+|$)',re.I)


@dataclass(frozen=True)
class Plan:
    kind:str
    term:str
    amount:Decimal|None=None
    person:bool=False

    @property
    def review(self):
        if self.kind=='weather':
            return f'Open-Meteo’ya şehir adı ve bulunan şehir koordinatları gönderilsin mi?\n{self.term}'
        if self.kind=='rate':
            return f'Frankfurter’a yalnızca {self.term} ve TRY kur kodları gönderilsin mi?\n{self.amount} {self.term} tutarı burada hesaplanacak.'
        if self.kind=='news':
            return f'TRT Haber ve NTV’den {self.term} başlıkları alınsın mı?\nYalnızca bölüm seçimi gönderilir.'
        return 'Yalnızca şu başlık Türkçe Vikipedi’ye gönderilsin mi?\n'+self.term


def explicit(text):
    match=_PREFIX.match(text.strip())
    return None if not match else text.strip()[match.end():].strip()


def plan(raw):
    value=' '.join(raw.split()).rstrip('.?!').strip()
    if not 1<=len(value)<=180:raise ValueError('Kısa bir konu, şehir veya kur girin.')
    normalized=key(value)
    rate=re.fullmatch(r'(?:bugun )?(?:([0-9]{1,10}(?:[.,][0-9]{1,4})?) )?('+'|'.join(_FX)+r')(?: kuru| fiyati)?(?: (?:bugun )?(?:kac|ne kadar)(?: (?:tl|turk lirasi|lira))?(?: eder)?)?',normalized)
    if rate:
        return Plan('rate',_FX[rate[2]],Decimal((rate[1] or '1').replace(',','.')))
    section=re.sub(r'^(?:(?:bana|bugun|bugunun|gunun|guncel) )+','',normalized)
    section=re.sub(r' (?:oku|getir|goster|anlat|neler)$','',section)
    if section in ('haberler','haberleri','haberlerini','gundem','gundemde ne var','son dakika','mansetler'):
        return Plan('news','Son dakika')
    for name in _FEEDS:
        if re.fullmatch(key(name)+r' haberler(?:i|ini)?',section):
            return Plan('news',name)
    if re.fullmatch('(?:(?:bugun|yarin) )?hava(?: durumu| nasil| kac derece)?',normalized):
        raise ValueError('Şehir ekleyin. Örnek • Ankara hava durumu')
    weather=re.fullmatch(r"(?:(?:bugün|yarın) )?(.+?)(?:[’'](?:da|de|ta|te))? (?:bugün |yarın )?hava(?:sı)? (?:durumu(?: nasıl(?: olacak)?)?|nasıl(?: olacak)?|kaç derece(?: olacak)?)",value,re.I)
    if not weather:weather=re.fullmatch(r'(?:bugün |yarın )?hava(?: durumu| nasıl)?(?: için)? (.+)',value,re.I)
    if weather:
        city=weather[1].strip()
        if not 2<=len(city)<=80 or not all(c.isalpha() or c in " .’'-" for c in city):
            raise ValueError('Şehir adını kontrol edin.')
        return Plan('weather',city)
    person=bool(re.search(r' (?:kim|kimdir|kimdi)$|^kimdir ',normalized))
    term=re.sub(r'^(?:(?:bana|lütfen|kısaca|nedir|kimdir) )+','',value,flags=re.I)
    direct=re.fullmatch(r'(.+?) (?:kısaca |basitçe )?(?:anlat(?:ır mısın)?|açıkla(?:r mısın)?|özetle(?:r misin)?)',term,re.I)
    if direct:
        term=direct[1]
        term=re.sub(r"['’]y?[ıiuü]$","",term,flags=re.I) if "'" in term or '’' in term else re.sub(
            r'(?<=[aeıioöuü])[yn][ıiuü]$|(?<=[^aeıioöuü ])[ıiuü]$','',term,flags=re.I)
        if key(direct[1]) in ('uzayi','ayi','cayi'):term=direct[1][:-1]
    else:
        term=re.sub(r' (?:kimdir|kim|kimdi|nedir|ne demek|nasıl çalışır|hakkında(?: (?:kısaca )?bilgi ver(?:ir misin)?)?)$','',term,flags=re.I)
    term=re.sub(r' gezegeni$','',term,flags=re.I).strip()
    if not any(c.isalnum() for c in term) or re.search(r'[:|#<>]',term):raise ValueError('Tek bir başlık yazın.')
    return Plan('topic',term,person=person)


def download(url):
    site=urlsplit(url)
    allowed={'tr.wikipedia.org','api.frankfurter.dev','geocoding-api.open-meteo.com','api.open-meteo.com',*_NEWS}
    if site.scheme!='https' or site.netloc not in allowed:raise ValueError('domain')
    req=Request(url,headers={'User-Agent':'JarvisUltra/0.7.0 (https://github.com/duranbilgin/Jarvis-ultra-)'})
    with build_opener(NoRedirect()).open(req,timeout=9) as response:
        data=response.read(262145)
        if response.status!=200 or len(data)>262144:raise ValueError('response')
        return data.decode('utf-8-sig')


def headlines(xml,host,now):
    if '<!DOCTYPE' in xml or '<!ENTITY' in xml or len(xml)>262144:raise ValueError()
    xml=ElementTree.fromstring(xml)
    rss=host=='www.trthaber.com'
    rows=xml.findall('./channel/item' if rss else './{*}entry')
    found={}
    for row in rows:
        try:
            title=' '.join(row.findtext('{*}title','').split())
            if rss:
                stamp=parsedate_to_datetime(row.findtext('pubDate'))
                url=row.findtext('link','').strip()
            else:
                stamp=datetime.fromisoformat(row.findtext('{*}published'))
                url=row.find("{*}link[@rel='alternate']").get('href','').strip()
            if not now-timedelta(hours=36)<=stamp<=now+timedelta(minutes=10):continue
            loc=urlsplit(url)
            if loc.scheme!='https' or loc.netloc!=host or len(loc.path)<2 or len(url)>512 or not 1<=len(title)<=260:continue
            when=stamp.astimezone(timezone(timedelta(hours=3))).strftime('%d.%m %H:%M')
            found[url]=f'{_NEWS[host]} • {when}  {title}'
            if len(found)>=2:break
        except (TypeError,ValueError,AttributeError,OverflowError):
            continue
    return found


def lookup(review,get=download,now=None):
    term=review.term
    if review.kind=='news':
        results={}
        sources=0
        for host,slug in zip(_NEWS,_FEEDS[term]):
            try:items=headlines(get(f'https://{host}/{slug}.rss'),host,now or datetime.now(timezone.utc))
            except (OSError,ValueError,ElementTree.ParseError):continue
            if items:sources+=1
            results.update(items)
        if not results:raise OSError('no recent stories')
        answer=term+' • Türkiye saati\n'+'\n'.join(results.values())
        if sources<2:answer+='\nİkinci kaynaktan güncel başlık alınamadı.'
        return answer+'\nKaynak: '+'\n'.join(results)
    if review.kind=='weather':
        geo=json.loads(get('https://geocoding-api.open-meteo.com/v1/search?count=1&language=tr&name='+quote_plus(term)))
        if not geo.get('results'):return 'Şehir bulunamadı.'
        place=geo['results'][0]
        lat,lon=float(place['latitude']),float(place['longitude'])
        if not (abs(lat)<=90 and abs(lon)<=180):raise ValueError()
        body=json.loads(get('https://api.open-meteo.com/v1/forecast?timezone=auto&forecast_days=2&current=temperature_2m,wind_speed_10m&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max'+f'&latitude={lat}&longitude={lon}'))
        current,daily=body['current'],body['daily']
        t,w,lo,hi,rain=map(float,[current['temperature_2m'],current['wind_speed_10m'],daily['temperature_2m_min'][1],
                                   daily['temperature_2m_max'][1],daily['precipitation_probability_max'][1]])
        if not all(map(math.isfinite,[t,w,lo,hi,rain])) or not 0<=rain<=100:raise ValueError()
        at=datetime.fromisoformat(current['time']).strftime('%d.%m.%Y %H:%M')
        return (f"{place['name']}, {place.get('country','')} • {at}\n{t:g} °C • rüzgâr {w:g} km/sa\n"
                f"Yarın {lo:g}–{hi:g} °C • yağış olasılığı %{rain:g}\nKaynak: Open-Meteo • https://open-meteo.com/")
    if review.kind=='rate':
        if term not in _FX.values():raise ValueError()
        data=json.loads(get(f'https://api.frankfurter.dev/v1/latest?base={term}&symbols=TRY'),parse_float=Decimal)
        rate=Decimal(data['rates']['TRY'])
        if data['base']!=term or data['amount']!=1 or not rate.is_finite() or not 0<rate<10**10:raise ValueError()
        total=(review.amount*rate).quantize(Decimal('.01'),rounding=ROUND_HALF_UP)
        stamp=date.fromisoformat(data['date']).strftime('%d.%m.%Y')
        return (f'{review.amount} {term} = {total} TL'.replace('.',',')+
                f'\n{stamp} tarihli referans kur. Banka fiyatı değişebilir.\nKaynak: Frankfurter • https://frankfurter.dev/')
    if review.kind!='topic':raise ValueError()
    base=('https://tr.wikipedia.org/w/api.php?action=query&format=json&formatversion=2'
          '&prop=extracts%7Cpageprops&ppprop=disambiguation&exintro=1&explaintext=1&exchars=1080&redirects=1')
    for search,prefix in enumerate(('&titles=','&generator=search&gsrnamespace=0&gsrlimit=1&gsrsearch=')):
        pages=json.loads(get(base+prefix+quote_plus(term))).get('query',{}).get('pages',[])
        if len(pages)!=1:continue
        page=pages[0]
        if page.get('ns')!=0 or page.get('pageid',0)<=0 or 'disambiguation' in page.get('pageprops',{}):continue
        if any(x in page for x in ('invalid','missing')) or not isinstance(page.get('extract'),str):continue
        title=page['title'].strip()
        if not page['extract'].strip() or not title:continue
        if key(term)!=key(title) and (review.person or (search and not key(title).startswith(key(term)+' ('))):continue
        return (page['extract'].strip()[:1200]+'\nKaynak: Türkçe Vikipedi • '+title+
                ' (CC BY-SA 4.0)\nhttps://tr.wikipedia.org/?curid='+str(int(page['pageid'])))
    return 'Bu başlık için doğrulanmış bir eşleşme bulamadım.'
