import subprocess
import os
import webbrowser
import unicodedata

def normalize(text):
    return text.replace('İ','i').replace('I','ı').lower().strip()

def execute(text):
    command=normalize(text)
    apps={'hesap makinesini aç':'calc.exe','not defterini aç':'notepad.exe','dosyaları aç':'explorer.exe'}
    if command in apps:
        subprocess.Popen([apps[command]])
        return 'Uygulama açıldı.'
    if command=='ayarları aç':
        os.startfile('ms-settings:')
        return 'Ayarlar açıldı.'
    if command=='tarayıcıyı aç':
        webbrowser.open('https://www.google.com')
        return 'Tarayıcı açıldı.'
    if command=='saat kaç':
        from datetime import datetime
        return datetime.now().strftime('%H:%M')
    return 'Bu komut henüz desteklenmiyor.'
