import ctypes
import os
import re
import subprocess
import webbrowser
from urllib.parse import quote, urlencode
from pathlib import Path
from uuid import uuid4

KEYS = {'sonraki şarkı': 176, 'önceki şarkı': 177, 'medyayı durdur': 178,
        'oynat duraklat': 179, 'sesi aç kapat': 173, 'sesi azalt': 174, 'sesi yükselt': 175}
SHORTCUTS = {'yeni sekme': (17, 84), 'sekmeyi kapat': (17, 87), 'sonraki sekme': (17, 9),
             'masaüstünü göster': (91, 68), 'pencere değiştir': (18, 9),
             'pencereyi büyüt': (91, 38), 'pencereyi küçült': (91, 40),
             'aşağı kaydır': (34,), 'yukarı kaydır': (33,), 'kopyala': (17, 67),
             'yapıştır': (17, 86), 'tümünü seç': (17, 65)}
POWER = {'bilgisayarı kapat': '/s', 'bilgisayarı yeniden başlat': '/r'}
MOUSE = {'fare sağa': (80, 0), 'fare sola': (-80, 0), 'fare yukarı': (0, -80), 'fare aşağı': (0, 80)}
DESKTOP = set(SHORTCUTS) | set(MOUSE) | {'sol tık', 'sağ tık'}
PROMPTS = {**{k:'Üç saniye içinde hedef pencereye geçin. İşlem uygulansın mı?' for k in DESKTOP},
           **{k:'Bilgisayar 60 saniye içinde kapatılacak veya yeniden başlatılacak. Kaydedilmemiş işler kaybolabilir. Onaylıyor musunuz?' for k in POWER},
           'ekran görüntüsü al':'Ana ekran JPEG olarak Belgeler klasörüne kaydedilsin mi?',
           'ekranı yorumla':'Ana ekran görüntüsü yerel görsel modele gönderilsin mi?',
           'bilgisayarı kilitle':'Oturum kilitlensin mi?'}


def send_keys(keys):
    user = ctypes.windll.user32
    for key in keys:
        user.keybd_event(key, 0, 0, 0)
    for key in reversed(keys):
        user.keybd_event(key, 0, 2, 0)


def desktop(command):
    if command in SHORTCUTS:
        send_keys(SHORTCUTS[command])
    elif command in MOUSE:
        ctypes.windll.user32.mouse_event(1, *MOUSE[command], 0, 0)
    elif command in ('sol tık', 'sağ tık'):
        flag = 2 if command == 'sol tık' else 8
        for event in (flag, flag*2):
            ctypes.windll.user32.mouse_event(event, 0, 0, 0, 0)
    else:
        raise ValueError()
    return 'Giriş isteği gönderildi. Hedef pencereyi kontrol edin.'


def link(url):
    return 'Açma isteği gönderildi.' if webbrowser.open(url) else 'Bağlantı açılamadı.'


def action(command, text):
    if command=='kamerayı aç':
        os.startfile('microsoft.windows.camera:')
        return 'Kamera uygulaması istendi.'
    if command in KEYS:
        send_keys((KEYS[command],))
        return 'Medya komutu gönderildi.'
    if command in POWER:
        args = [POWER[command], '/t', '0']
        result = subprocess.run([str(Path(os.environ['SystemRoot'])/'System32/shutdown.exe'), *args],
                                creationflags=0x08000000, timeout=5)
        if result.returncode:
            return 'Güç işlemi başarısız.'
        return 'Windows güç isteğini aldı.'
    if command == 'ekran görüntüsü al':
        from PIL import ImageGrab
        folder = Path.home()/'Documents'/'JarvisUltra'
        folder.mkdir(parents=True, exist_ok=True)
        target = folder / f'{uuid4()}.jpg'
        ImageGrab.grab().convert('RGB').save(target, quality=92)
        return 'Kaydedildi: '+str(target)
    if command.startswith('youtube ara '):
        return link('https://www.youtube.com/results?'+urlencode({'search_query':text[12:]}))
    if command.startswith('whatsapp mesaj '):
        number, _, body = text[15:].partition(' ')
        if not re.fullmatch(r'\+?[0-9]{8,15}', number) or not body.strip():
            return 'Örnek: whatsapp mesaj 905551234567 Merhaba'
        return link('https://wa.me/'+number.lstrip('+')+'?'+urlencode({'text':body}))
    if command.startswith('posta yaz '):
        address, _, body = text[10:].partition(' ')
        if not re.fullmatch(r'[\w.+-]+@[\w.-]+\.[a-zA-Z]{2,}', address):
            return 'E-posta adresini kontrol edin.'
        return link('mailto:'+address+'?body='+quote(body, safe=''))
    urls = {'shorts aç':'https://www.youtube.com/shorts/', 'reels aç':'https://www.instagram.com/reels/',
            'tiktok aç':'https://www.tiktok.com/', 'youtube aç':'https://www.youtube.com/'}
    if command in urls:
        return link(urls[command])
    settings = {'ağ ayarlarını aç':'network-status', 'güç ayarlarını aç':'powersleep',
                'kamera izinlerini aç':'privacy-webcam', 'pil ayarlarını aç':'batterysaver'}
    if command in settings:
        os.startfile('ms-settings:'+settings[command])
        return 'Ayarlar istendi.'
