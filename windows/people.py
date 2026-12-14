"""Source-backed Turkish identity questions. Never send a name without a local decision."""
import json
import re
import unicodedata
from pathlib import Path
from urllib.parse import quote
import urllib.request

DATA = Path(__file__).with_name('people.json')
if not DATA.exists():
    DATA = Path(__file__).resolve().parents[1]/'android/app/src/main/assets/people.json'
MISSING = 'Bu kişi hakkında doğrulayabildiğim bilgi yok. Adı ve soyadını kontrol edebilirsin.'


def key(value):
    return ' '.join(''.join(c for c in unicodedata.normalize('NFD', value.lower().replace('ı','i'))
                            if not unicodedata.combining(c)).split())


def subject(text):
    text = re.sub(r'^(?:(?:hey |yamaç )?jarvis[, ]+)?(?:sohbet )?(?:bana )?', '', text.strip(), flags=re.I)
    text = text.rstrip(' .?!')
    match = re.fullmatch(r'(.+?)\s+(?:kim(?:dir|di)?|hakkında bilgi ver|ne iş yapıyor)|kimdir\s+(.+)', text, re.I)
    if match:
        return (match[1] or match[2]).strip()
    return None


def offline(name):
    try:
        entries = json.loads(DATA.read_text(encoding='utf-8'))
        matches = [(title, body) for title, body in entries if key(title)==key(name)]
        if len(matches)==1:
            title, body = matches[0]
            return f'{title}, {body}\nKaynak: Türkçe Vikipedi • {title}'
    except (OSError, ValueError, TypeError):
        pass
    return None


def valid(name):
    return bool(re.fullmatch(r"[^\W\d_][^\W\d_.'’\-]*(?: [^\W\d_][^\W\d_.'’\-]*){1,5}",name)) and len(name)<=90


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self,*args):
        return None


def lookup(name):
    if not valid(name):
        return MISSING
    title = '_'.join(word[0].replace('i','İ').upper()+word[1:].replace('I','ı').replace('İ','i').lower()
                     for word in name.split())
    req = urllib.request.Request('https://tr.wikipedia.org/api/rest_v1/page/summary/'+quote(title),
                                 headers={'User-Agent':'JarvisUltra/0.3 (https://github.com/duranbilgin/Jarvis-ultra-)'})
    try:
        with urllib.request.build_opener(NoRedirect()).open(req,timeout=7) as response:
            data=json.loads(response.read(262144))
        if (data.get('type')!='standard' or key(data['title'])!=key(name) or not data.get('wikibase_item')
                or not isinstance(data['extract'],str) or not data['extract'].strip()):
            return MISSING
        return data['extract'][:700]+'\nKaynak: Türkçe Vikipedi • '+data['title']+' (CC BY-SA 4.0)'
    except (OSError, ValueError, KeyError, TypeError, AttributeError):
        return MISSING
