"""Check public, stable Yankı desktop releases. Never install an update automatically."""
import json
import re
import urllib.request
import webbrowser

CURRENT_VERSION = (1, 2, 0)
RELEASES = 'https://github.com/duranbilgin/Jarvis-ultra-/releases'
API = 'https://api.github.com/repos/duranbilgin/Jarvis-ultra-/releases?per_page=50'


def check():
    req = urllib.request.Request(API, headers={'Accept':'application/vnd.github+json','User-Agent':'Yanki/1.2.0'})
    try:
        with urllib.request.urlopen(req,timeout=10) as response:
            releases = json.loads(response.read(2**20))
        versions = {}
        for release in releases:
            if release.get('draft') or release.get('prerelease'):
                continue
            tag = release.get('tag_name','')
            match = re.fullmatch(r'v?(\d+)\.(\d+)\.(\d+)-yanki-windows', tag)
            if match:
                versions[tuple(map(int,match.groups()))] = tag
        if versions and max(versions) > CURRENT_VERSION:
            return 'Yankı için yeni sürüm mevcut. '+versions[max(versions)]+' sürümünü GitHub’da inceleyebilirsin.'
        return 'Herkese açık daha yeni bir Yankı Windows sürümü bulunamadı.'
    except Exception:
        return 'Güncelleme bilgisi alınamadı. Sürümler sayfasını kontrol et.'


def open_releases():
    webbrowser.open(RELEASES)
    return 'Resmi proje sürümleri açıldı.'
