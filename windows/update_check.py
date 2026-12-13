import json
import urllib.request
import re
import webbrowser

CURRENT_VERSION=(0,1,0)
RELEASES='https://github.com/duranbilgin/Jarvis-ultra-/releases'
API='https://api.github.com/repos/duranbilgin/Jarvis-ultra-/releases/latest'

def check():
    req=urllib.request.Request(API,headers={'Accept':'application/vnd.github+json','User-Agent':'JarvisUltra'})
    try:
        with urllib.request.urlopen(req,timeout=10) as response:
            release=json.loads(response.read(262144))
        tag=release.get('tag_name','')
        match=re.fullmatch(r'v?(\d+)\.(\d+)\.(\d+)',tag)
        if not match:return 'Sürüm numarası doğrulanamadı.'
        version=tuple(map(int,match.groups()))
        if version>CURRENT_VERSION:return 'Yeni sürüm mevcut: '+tag+'. Sürümleri aç komutuyla inceleyin.'
        return 'Daha yeni kararlı sürüm bulunamadı.'
    except Exception:
        return 'Güncelleme bilgisi alınamadı. Sürümler sayfasını kontrol edin.'

def open_releases():
    webbrowser.open(RELEASES)
    return 'Resmi proje sürümleri açıldı.'
