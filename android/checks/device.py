"""Run only on a clean CI emulator. Never use a personal device."""
from pathlib import Path
import re
import subprocess
import time
from xml.etree import ElementTree as ET


def adb(*args):
    return subprocess.check_output(['adb', *args],timeout=180,text=True).strip()


def ui():
    adb('shell','uiautomator','dump','/sdcard/window.xml')
    data=adb('exec-out','cat','/sdcard/window.xml')
    return [node.attrib for node in ET.fromstring(data).iter('node') if node.get('package')=='com.jarvis.ultra']


def wait(test,seconds=35):
    until=time.monotonic()+seconds
    while time.monotonic()<until:
        try:
            nodes=ui()
            if test(nodes):
                return nodes
        except (ET.ParseError, subprocess.CalledProcessError):
            pass
        time.sleep(1)
    raise RuntimeError('UI condition timed out')


def texts(nodes):
    return '\n'.join(n['text'] for n in nodes)


def tap(node):
    x,y,r,b=map(int,re.findall(r'\d+',node['bounds']))
    assert x<r and y<b
    adb('shell','input','tap',str((x+r)//2),str((y+b)//2))


def send(command):
    tap(next(n for n in ui() if n['class']=='android.widget.EditText'))
    time.sleep(1)
    adb('shell','input','text',command.replace(' ','%s'))
    keyboard=ui()
    for label in ['Mikrofon','Gönder','Durdur']:
        assert any(n['text']==label for n in keyboard),label
    tap(next(n for n in keyboard if n['text']=='Gönder'))


if adb('shell','getprop','ro.kernel.qemu')!='1':
    raise RuntimeError('CI emulator required')
apk=next(Path('android/app/build/outputs/apk/debug').glob('*.apk'))
try:
    assert 'Success' in adb('install','-r',str(apk))
    adb('shell','wm','size','720x1520')
    adb('shell','wm','density','320')
    adb('shell','settings','put','secure','show_ime_with_hard_keyboard','1')
    adb('shell','am','start','-W','-n','com.jarvis.ultra/.MainActivity')
    wait(lambda ns:'Bilgisayarım' in texts(ns))
    send('watsap ac')
    result=wait(lambda ns:'Uygulama bulunamadı' in texts(ns))
    assert 'sohbet watsap' not in texts(result)
    print('Offline app routing OK',flush=True)
    send('7+8')
    wait(lambda ns:'·  15' in texts(ns))
    print('Local arithmetic OK',flush=True)
    send('Aras bulut iynemli kimdir')
    result=wait(lambda ns:'oyuncudur' in texts(ns) and 'Vikipedi' in texts(ns))
    assert 'şarkıcısıdır' not in texts(result)
    print('Offline biography OK',flush=True)
    send('sohbet What is the capital of France')
    result=wait(lambda ns:'Paris' in texts(ns),300)
    print('Embedded inference OK',flush=True)
finally:
    print(adb('logcat','-b','crash','-d')[-3000:])
