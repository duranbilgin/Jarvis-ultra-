import subprocess
import os
import webbrowser
import unicodedata

def normalize(text):
    return text.replace('İ','i').replace('I','ı').lower().strip()

def execute(text, approved=False):
    command=normalize(text)
    from actions import action, PROMPTS, DESKTOP, desktop
    if command in PROMPTS and not approved:
        return 'Ekrandan onay gerekli.'
    if command in DESKTOP:
        return desktop(command)
    result=action(command,text.strip())
    if result is not None:
        return result
    if command.startswith(('arıza ekle ', 'arıza kapat ')) or command in ('arızaları listele','arıza raporu'):
        from service import service
        return service(command,text)
    for name, kind in [('word','docx'), ('excel','xlsx'), ('sunum','pptx'), ('pdf','pdf')]:
        if command.startswith(name+' oluştur '):
            from documents import save
            return 'Kaydedildi: '+str(save(kind,text.strip().split(' ',2)[2]))
    apps={'hesap makinesini aç':'calc.exe','not defterini aç':'notepad.exe','dosyaları aç':'explorer.exe'}
    if command in apps:
        subprocess.Popen([apps[command]])
        return 'Uygulama başlatma isteği gönderildi.'
    if command=='ayarları aç':
        os.startfile('ms-settings:')
        return 'Ayarlar istendi.'
    if command=='tarayıcıyı aç':
        webbrowser.open('https://www.google.com')
        return 'Tarayıcı açıldı.'
    if command.startswith('hatırla '):
        from memory import remember
        remember(text.strip()[8:])
        return 'Not kaydedildi.'
    if command=='notlarımı oku':
        from memory import recall
        return '\n'.join(recall()) or 'Henüz kayıtlı not yok.'
    if command=='notlarımı sil':
        return 'Notları silmek için notlarımı sil onayla yazın.'
    if command=='notlarımı sil onayla':
        return 'Notları silmek için ekrandaki onay gereklidir.'
    if command=='sürümleri aç':
        from update_check import open_releases
        return open_releases()
    if command in ('görev yöneticisini aç','denetim masasını aç','sistem bilgilerini aç'):
        subprocess.Popen([{'görev yöneticisini aç':'taskmgr.exe','denetim masasını aç':'control.exe','sistem bilgilerini aç':'msinfo32.exe'}[command]])
        return 'Sistem aracı istendi.'
    if command in ('bluetooth ayarlarını aç','wifi ayarlarını aç','ses ayarlarını aç','ekran ayarlarını aç'):
        os.startfile({'bluetooth ayarlarını aç':'ms-settings:bluetooth','wifi ayarlarını aç':'ms-settings:network-wifi','ses ayarlarını aç':'ms-settings:sound','ekran ayarlarını aç':'ms-settings:display'}[command])
        return 'Ayarlar istendi.'
    if command=='bilgisayarı kilitle':
        import ctypes
        return 'Kilit komutu gönderildi.' if ctypes.windll.user32.LockWorkStation() else 'Kilit komutu başarısız.'
    if command.startswith('internette ara '):
        from urllib.parse import urlencode
        webbrowser.open('https://www.google.com/search?'+urlencode({'q':text.strip()[14:]}))
        return 'Arama açıldı.'
    if command=='depolama alanını söyle':
        import shutil
        free=shutil.disk_usage(os.path.expanduser('~')).free
        return f'Kullanıcı diskinde {free/1024**3:.1f} GiB boş alan var.'
    if command=='saat kaç':
        from datetime import datetime
        return datetime.now().strftime('%H:%M')
    return 'Bu komut henüz desteklenmiyor.'
