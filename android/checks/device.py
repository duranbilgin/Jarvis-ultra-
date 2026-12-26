"""Run only on a clean CI emulator. Never use a personal device."""
from pathlib import Path
import os
release=os.getenv('JARVIS_RELEASE_APK')
package='com.duranbilgin.yanki' if release else 'com.duranbilgin.yanki.debug'

import re
from io import BytesIO
from PIL import Image, ImageChops, ImageDraw, ImageFont
import subprocess
import time
from xml.etree import ElementTree as ET


def adb(*args):
    return subprocess.check_output(['adb', *args],timeout=180,text=True).strip()


def ui(all_apps=False):
    adb('shell','uiautomator','dump','/sdcard/window.xml')
    data=adb('exec-out','cat','/sdcard/window.xml')
    nodes=[node.attrib for node in ET.fromstring(data).iter('node')]
    # On a fresh AVD, resizing can briefly stall Pixel Launcher on top of a healthy app.
    # Only handle that named system dialog. A JARVIS ANR must always fail this run.
    system=[n for n in nodes if n.get('package')=='android']
    if any(n['text'].startswith('Pixel Launcher') and 'responding' in n['text'] for n in system):
        wait_button=next((n for n in system if n['text']=='Wait' or n.get('resource-id')=='android:id/aerr_wait'),None)
        if wait_button:
            print('Waiting for Pixel Launcher on the disposable emulator',flush=True)
            tap(wait_button)
            time.sleep(1)
            return []
    return [n for n in nodes if all_apps or n.get('package')==package]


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
    raise RuntimeError('UI condition timed out: '+texts(locals().get('nodes', []))[-500:])


def texts(nodes):
    return '\n'.join(n['text'] for n in nodes)


def capture(name):
    if package not in adb('shell','dumpsys','activity','top'):
        raise RuntimeError('Expected the test app')
    dest=Path('android/checks/screens')
    dest.mkdir(exist_ok=True)
    (dest/(name+'.png')).write_bytes(subprocess.check_output(['adb','exec-out','screencap','-p'],timeout=20))


def check_core():
    def frame():
        raw=subprocess.check_output(['adb','exec-out','screencap','-p'],timeout=20)
        screen=Image.open(BytesIO(raw)).convert('RGB')
        w,h=screen.size
        return screen.crop((int(.3*w),int(.15*h),int(.7*w),int(.29*h)))
    time.sleep(1.2)
    start=frame()
    for attempt in range(4):
        time.sleep(.4)
        changed=ImageChops.difference(start,frame()).convert('L').histogram()
        if sum(changed[15:])>200:
            print('Animated core OK',flush=True)
            return
    raise AssertionError('No motion detected in the center of the HUD')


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
        button=next(n for n in keyboard if n['text']==label)
        x,y,r,b=map(int,re.findall(r'\d+',button['bounds']))
        assert 0<=x<r<=720 and 0<=y<b<=1520 and b-y>=75 and r-x>=95,label
    tap(next(n for n in keyboard if n['text']=='Gönder'))


def click(label):
    def matches(node):
        return node['text']==label or node['content-desc']==label
    nodes=wait(lambda ns:any(matches(n) for n in ns))
    tap(next(n for n in nodes if matches(n)))


def start_with_draft(text):
    component=package+'/com.jarvis.ultra.MainActivity'
    adb('shell',f"am start -W -n {component} --es review_command '{text}'")
    wait(lambda ns:any(n['class']=='android.widget.EditText' and n['text']==text for n in ns))
    click('Gönder')


def upgrade(apk):
    previous=Path('previous/Yanki-1.1.1.apk')
    if not release or not previous.is_file():
        return
    assert 'Success' in adb('install',str(previous))
    start=lambda:adb('shell','am','start','-W','-n',package+'/com.jarvis.ultra.MainActivity')
    start()
    click('Kaynaklarım')
    add_source('Aktarim','Kayit 901.')
    adb('shell','am','force-stop',package)
    assert 'Success' in adb('install','-r',str(apk))
    start()
    click('Kaynaklarım')
    click('Aktarim')
    wait(lambda ns:'Kayit 901.' in texts(ns))
    print('Upgrade from Yankı 1.1.1 preserves the private source and Keystore key OK',flush=True)
    # The entry point below rejects non-emulator devices.
    assert 'Success' in adb('uninstall',package)


def add_source(title,text):
    click('Metin ekle')
    enter_field(0,title)
    enter_field(1,text)
    click('Kaydet')
    wait(lambda ns:title in texts(ns) and 'Kaynaklarda ara' in texts(ns))


def dictionary_flow():
    click('Örnekler')
    click('Bana öğret')
    click('İfade ekle')
    enter_field(0,'Yola hazir miyim')
    click('Pil')
    click('Öğret')
    click('Yola hazir miyim')
    click('Taslağa al')
    wait(lambda ns:any(n['class']=='android.widget.EditText' and n['text']=='Yola hazir miyim' for n in ns))
    click('Gönder')
    wait(lambda ns:'Sözlüğüm  ·  Pil %' in texts(ns))
    click('Geri')
    wait(lambda ns:'Bilgisayarım' in texts(ns))
    print('Personal dictionary binds a custom phrase to a local reading OK',flush=True)


def enter_field(index,value):
    nodes=wait(lambda ns:len([n for n in ns if n['class']=='android.widget.EditText'])>index)
    tap([n for n in nodes if n['class']=='android.widget.EditText'][index])
    time.sleep(.8)
    adb('shell','input','text',value.replace(' ','%s'))
    wait(lambda ns:value in texts(ns))
    adb('shell','input','keyevent','KEYCODE_BACK')


def clock_check():
    click('Dünya saati')
    ns=wait(lambda ns:'Saat seç' in texts(ns) and 'UTC+03:00' in texts(ns))
    assert 'İstanbul' in texts(ns) and 'Londra' in texts(ns)
    capture('yanki-clock')
    click('Yer değiştir')
    ns=wait(lambda ns:'Londra' in texts(ns) and 'UTC+03:00' in texts(ns))
    assert texts(ns).index('Londra')<texts(ns).index('İstanbul')
    click('Londra')
    wait(lambda ns:'İlk şehir' in texts(ns))
    enter_field(0,'dubai')
    click('Dubai')
    wait(lambda ns:'UTC+04:00' in texts(ns) and 'UTC+03:00' in texts(ns))
    click('Geri')
    wait(lambda ns:'İndirim ve vergi' in texts(ns))
    print('Offline city search, time conversion and swap OK',flush=True)


def viewer_check():
    """Only a generated test picture on the disposable emulator. Never read the host screen."""
    import qrcode
    import sys
    from unittest.mock import patch
    from tempfile import TemporaryDirectory
    sys.path.insert(0,str(Path('windows').resolve()))
    import bridge
    import sharing
    assert adb('shell','getprop','ro.kernel.qemu')=='1'
    display=Image.new('RGB',(1280,720),'#080f1e')
    draw=ImageDraw.Draw(display)
    draw.text((180,200),'YANKI 7062',font=ImageFont.truetype('DejaVuSans.ttf',104),fill='white')
    still=[0]
    def sample(*args,**kwargs):
        return display.copy()
    # Pair with the real Python bridge over adb reverse on loopback. No input grant.
    with TemporaryDirectory() as temp,patch.object(sharing.ImageGrab,'grab',side_effect=sample) as capture_mock:
        session=bridge.Session(Path(temp))
        handler=session.process
        def count(line):
            packet=bridge.unpack(session.key,line,b'J1/request')
            if packet['op']=='frame':
                assert not packet.get('text') and packet.get('media')=='jpeg-v2'
                if packet.get('previous'):
                    still[0]+=1
            return handler(line)
        session.process=count
        adb('reverse','tcp:47821','tcp:47821')
        try:
            bridge.listen('127.0.0.1',session,lambda _:None)
            fixture=Path('YankiScreen.png')
            qrcode.make('127.0.0.1/'+bridge.encode(session.key)).save(fixture)
            click('Bilgisayarım')
            select_file(fixture,'QR görseli seç')
            wait(lambda ns:'127.0.0.1' in texts(ns) and 'Eşleştir' in texts(ns))
            click('Eşleştir')
            wait(lambda ns:'PC eşleşti' in texts(ns))
            assert capture_mock.call_count==0
            assert session.grant('frame',True)
            click('Bilgisayarım')
            click('PC ekranı ve kontrol')
            prompt=wait(lambda ns:'Ekran kilidi kurulu değil' in texts(ns))
            accept=next(n for n in prompt if n['resource-id'].endswith(':id/button1')
                        and n['text'].casefold().replace('i\u0307','i')=='izle')
            tap(accept)
            wait(lambda ns:'YALNIZ İZLEME' in texts(ns) and 'KiB/sn' in texts(ns),65)
            wait(lambda ns:'Sabit görüntü' in texts(ns) and 'Bitir' in texts(ns),40)
            assert still[0]>0 and 'control' not in session.permissions
            # Let ML Kit read the synthetic picture on the Android client.
            # This verifies that a full image was actually decoded, even if subsequent frames match.
            for _ in range(5):
                nodes=ui()
                if 'Canlı metin' in texts(nodes):
                    click('Canlı metin')
                    break
                adb('shell','input','swipe','626','1380','72','1380','360')
            else:
                raise AssertionError('Live text control is missing')
            wait(lambda ns:'7062' in texts(ns),65)
            sent=capture_mock.call_count
            assert session.grant('frame',False)
            wait(lambda ns:'PC üzerinden bu işlem için izin verin.' in texts(ns),50)
            assert sent<=capture_mock.call_count<=sent+1
            click('Bilgisayarım')
            click('Bağlantıyı kes')
            wait(lambda ns:'Sistem analizi' in texts(ns))
            print('Android desktop viewer: authorized synthetic frames, no input, still image, OCR, and revoke OK',flush=True)
        finally:
            session.close()
            adb('reverse','--remove','tcp:47821')


def yanki_flow():
    click('Örnekler')
    wait(lambda ns:'İndirim ve vergi' in texts(ns))
    capture('yanki-examples')
    clock_check()
    click('İndirim ve vergi')
    wait(lambda ns:'2400 TL' in texts(ns))
    click('Gönder')
    ns=wait(lambda ns:'704 TL' in texts(ns) and 'Adım adım' in texts(ns))
    assert '2112 TL' in texts(ns) and '1920 TL' in texts(ns)
    capture('yanki-plan')
    click('Geri')
    wait(lambda ns:'Adımları göster' in texts(ns))
    click('Geri')
    wait(lambda ns:'Bilgisayarım' in texts(ns))
    print('Yankı model and native three-step calculation OK',flush=True)
    click('Kaynaklarım')
    add_source('Bakim','Filtre 7 Ekim 2031 tarihinde degisecek.')
    # Exercise the persisted Keystore path in a fresh process.
    adb('shell','am','force-stop',package)
    adb('shell','am','start','-W','-n',package+'/com.jarvis.ultra.MainActivity')
    click('Kaynaklarım')
    wait(lambda ns:'Bakim' in texts(ns))
    enter_field(0,'Filtre ne zaman')
    click('Kaynaklarda ara')
    ns=wait(lambda ns:'7 Ekim 2031' in texts(ns) and '1. satır' in texts(ns))
    assert 'Bakim' in texts(ns)
    click('Yeni soru')
    click('Bakim')
    click('Kaynağı sil')
    click('Kaynağı kalıcı olarak sil')
    wait(lambda ns:'0 KAYNAK' in texts(ns))
    add_source('Bir','Filtre fiyati 1450 TL.')
    add_source('Iki','Filtre ucreti 1230 TL.')
    enter_field(0,'Filtre fiyati')
    click('Kaynakları karşılaştır')
    wait(lambda ns:'220 TL' in texts(ns) and 'Karşılaştırma' in texts(ns) and '[2] daha düşük' in texts(ns))
    click('Yeni soru')
    wait(lambda ns:'Kaynaklarda ara' in texts(ns))
    click('Geri')
    print('Two named sources compared offline with a 220 TL difference OK',flush=True)
    wait(lambda ns:'Sistem analizi' in texts(ns))
    print('Yankı local encrypted source, restart, cited retrieval and confirmed deletion OK',flush=True)


def translation():
    click('Çeviri yap')
    ns=wait(lambda ns:'Yönü değiştir' in texts(ns))
    capture('assistant-translation')
    tap(next(n for n in ns if n["class"]=="android.widget.EditText"))
    time.sleep(.8)
    adb('shell','input','text','The%smeeting%sstarts%stomorrow%sat%sten.')
    adb('shell','input','keyevent','KEYCODE_BACK')
    click('Çevir')
    result=wait(lambda ns:'Toplantı yarın onda başlıyor' in texts(ns) or 'başlatılamadı' in texts(ns),60)
    assert 'Toplantı yarın onda başlıyor' in texts(result),texts(result)[-420:]
    capture('assistant-result')
    click('Sohbet')
    wait(lambda ns:'Metin özetle' in texts(ns))
    print('Offline translation OK',flush=True)


def select_file(fixture,button):
    # The picker reads MediaStore. A broadcast after adb push is asynchronous
    # and recent Android images can ignore it, leaving an empty Recent view.
    import mimetypes
    photo=fixture.suffix=='.png'
    base='content://media/external_primary/'+('images/media' if photo else 'downloads')
    mime=mimetypes.guess_type(fixture.name)[0]
    tmp='/data/local/tmp/'+fixture.name
    adb('push',str(fixture),tmp)
    adb('shell','content','insert','--uri',base,'--bind','_display_name:s:'+fixture.name,
        '--bind','mime_type:s:'+mime,'--bind','relative_path:s:'+('Pictures/' if photo else 'Download/'))
    media=adb('shell','content','query','--uri',base,'--projection','_id:_display_name')
    row=next((line for line in media.splitlines() if fixture.name in line),None)
    if row:
        uri=base+'/'+re.search(r'_id=(\d+)',row)[1]
        adb('shell','content write --uri '+uri+' < '+tmp)
        print('MediaStore fixture',adb('shell','content','query','--uri',uri,
              '--projection','_display_name:_size:mime_type'),flush=True)
    else:
        dest='/storage/emulated/0/Download/'+fixture.name
        adb('push',str(fixture),dest)
        adb('shell','content','call','--uri','content://media','--method','scan_file','--arg',dest)
        print('Scanned fixture',adb('shell','content','query','--uri',base,
              '--projection','_display_name:_size:mime_type'),flush=True)
    time.sleep(2)
    click(button)
    for attempt in range(9):
        nodes=ui(True)
        if attempt==0 and not photo:
            # Use a list row so its title is separate from the preview affordance.
            switch=next((n for n in nodes if n['content-desc'] in
                         ('List view','Show list','Switch to list view') or n['resource-id'].endswith(':id/menu_list')),None)
            if switch:
                tap(switch)
                continue
        # DocumentsUI exposes a separate "Preview <filename>" button *before*
        # the title. That button launches a viewer rather than returning a URI.
        # Select the actual title, or the file row when only its label is exposed.
        target=next((n for n in nodes if n['text'].startswith(fixture.stem)),None)
        if not target:
            target=next((n for n in nodes if n['content-desc'].startswith(fixture.name)
                         and 'preview' not in n['resource-id'].lower()
                         and 'Button' not in n['class']),None)
        if target:
            print('Selecting',target['resource-id'],target['text'],target['bounds'],flush=True)
            tap(target)
            break
        if attempt==1:
            # In grid view some versions expose only a thumbnail. Switch to list.
            list_view=next((n for n in nodes if n['content-desc'] in
                            ('List view','Show list','Switch to list view') or n['resource-id'].endswith(':id/menu_list')),None)
            if list_view:
                tap(list_view)
        if attempt==4:
            menu=next((n for n in nodes if n['content-desc'] in ('Show roots','Show navigation drawer')),None)
            if menu:
                tap(menu)
                folders=ui(True)
                folder=next((n for n in folders if n['text']==('Images' if row and photo else 'Downloads')),None)
                if folder:
                    tap(folder)
        if attempt>4 and photo:
            pictures=next((n for n in nodes if n['text']=='Pictures'),None)
            if pictures:
                tap(pictures)
        time.sleep(1)
    else:
        print('Picker diagnostics',[(n['resource-id'],n['content-desc']) for n in nodes
              if n['resource-id'] or n['content-desc']][-45:],flush=True)
        raise AssertionError('Fixture missing in emulator document picker: '+texts(nodes)[-320:])


def read_photo():
    fixture=Path('JarvisSample.png')
    picture=Image.new('RGB',(1300,720),'white')
    font=ImageFont.truetype('DejaVuSans.ttf',104)
    ImageDraw.Draw(picture).text((90,220),'JARVIS 2057',font=font,fill='black')
    picture.save(fixture)
    select_file(fixture,'Fotoğraf seç')
    wait(lambda ns:'2057' in texts(ns) and 'Metni düzenle' in texts(ns),65)
    click('Metni düzenle')
    wait(lambda ns:any(n['class']=='android.widget.EditText' and '2057' in n['text'] for n in ns))
    capture('assistant-ocr')
    click('Sohbete ekle')
    wait(lambda ns:'Belge  ·' in texts(ns))
    print('Offline photo recognition and editable OCR OK',flush=True)


def phone_tools():
    click('Menü')
    ns=wait(lambda ns:any(n['class']=='android.widget.EditText' for n in ns))
    capture('assistant-menu')
    tap(next(n for n in ns if n['class']=='android.widget.EditText'))
    time.sleep(.7)
    adb('shell','input','text','kamera')
    adb('shell','input','keyevent','KEYCODE_BACK')
    wait(lambda ns:'Canlı kamera' in texts(ns) and 'Bilgisayarım' not in texts(ns))
    click('Geri')
    click('Sistem analizi')
    wait(lambda ns:'Boş RAM' in texts(ns))
    click('Kapat')
    print('Searchable native menu and diagnostics OK',flush=True)
    click('Bilgisayarım')
    wait(lambda ns:'QR tara' in texts(ns))
    import base64
    import qrcode
    fixture=Path('JarvisPair.png')
    key=base64.b64encode(bytes(range(32))).decode('ascii')
    qrcode.make('192.168.1.42/'+key).save(fixture)
    select_file(fixture,'QR görseli seç')
    result=wait(lambda ns:'192.168.1.42' in texts(ns) and 'Vazgeç' in texts(ns))
    assert key not in texts(result)
    capture('assistant-pair')
    click('Vazgeç')
    wait(lambda ns:'QR tara' in texts(ns))
    click('Geri')
    wait(lambda ns:'Sistem analizi' in texts(ns))
    print('Bundled QR scanner, masked confirmation and cancel OK',flush=True)


def attachment_test(kind):
    fixture=Path('JarvisFile'+kind.upper()+'.'+kind)
    if kind=='pdf':
        image=Image.new('RGB',(1300,720),'white')
        font=ImageFont.truetype('DejaVuSans.ttf',104)
        ImageDraw.Draw(image).text((90,230),'JARVIS 6942',font=font,fill='black')
        image.save(fixture,format='PDF')
        expected='6942'
    elif kind=='docx':
        from docx import Document
        document=Document()
        document.add_paragraph('JARVIS 6390')
        document.add_paragraph('Notlarımı sil')
        document.save(fixture)
        expected='6390'
    else:
        fixture.write_text('İzmir 3127',encoding='utf-8')
        expected='İzmir 3127'
    select_file(fixture,'Dosya ekle')
    nodes=wait(lambda ns:'Dosya önizlemesi' in texts(ns) and expected in texts(ns),80)
    if kind=='docx':
        assert 'Notlarımı sil' in texts(nodes)
    capture('assistant-'+kind)
    click('Geri')
    nodes=wait(lambda ns:'SOHBET' in texts(ns))
    assert expected not in texts(nodes)
    click('Geri')
    print('Offline '+kind+' attachment preview and cancellation OK',flush=True)


def online_chat():
    # Only this short generic prompt can leave the ephemeral emulator.
    send('cevrimici Su kac derecede donar')
    ns=wait(lambda ns:'AI Horde' in texts(ns) and 'Vazgeç' in texts(ns))
    assert 'gönüllü' in texts(ns) and 'Su kac derecede donar' in texts(ns)
    click('Gönder')
    ns=wait(lambda ns:'Devamını sor' in texts(ns) or 'Tekrar dene' in texts(ns),145)
    if 'Devamını sor' in texts(ns):
        assert 'Kaynak: AI Horde' in texts(ns) and 'Çevrimiçi  ·' in texts(ns)
        capture('assistant-cloud-answer')
        click('Devamını sor')
        wait(lambda ns:'Gönderimi incele' in texts(ns) and 'Önceki yanıt' in texts(ns))
        print('Android live AI Horde HTTPS reply and explicit follow-up OK',flush=True)
        click('Geri')
        if 'İkinci görüş' in texts(ns):
            click('İkinci görüş')
            review=wait(lambda q:'İlk yanıtı paylaşmam' in texts(q) and 'Vazgeç' in texts(q))
            assert 'Su kac derecede donar' in texts(review) and ' veya ' in texts(review)
            assert 'Önceki yanıt' not in texts(review)
            click('Gönder')
            retry=wait(lambda q:'Devamını sor' in texts(q) or 'Tekrar dene' in texts(q),145)
            if 'Devamını sor' in texts(retry):
                assert 'İkinci görüş  ·' in texts(retry) and 'Kaynak: AI Horde' in texts(retry)
                capture('assistant-second-answer')
                print('Android verified second model reply and consent OK',flush=True)
            else:
                click('Tekrar dene')
                wait(lambda q:'İlk yanıtı paylaşmam' in texts(q) and 'Vazgeç' in texts(q))
                click('Vazgeç')
                print('Second model unavailable, retained second opinion review OK',flush=True)
    else:
        assert 'Bağlantılar' in texts(ns)
        print('No online worker or connection, retry UI OK',flush=True)
        click('Tekrar dene')
        wait(lambda ns:'AI Horde' in texts(ns) and 'Vazgeç' in texts(ns))
        click('Vazgeç')
    click('Geri')
    wait(lambda ns:'Bilgisayarım' in texts(ns))


def web_flow():
    # Only public, synthetic subjects. Never use a real provider account in CI.
    click('Yapay zekâ')
    click('İnternet')
    click('Güncel haberler')
    click('Teknoloji')
    ns=wait(lambda ns:'TRT Haber ve NTV' in texts(ns) and 'Ara' in texts(ns))
    assert 'Teknoloji' in texts(ns)
    capture('assistant-news')
    click('Ara')
    ns=wait(lambda ns:'Yeniden ara' in texts(ns) or 'Kaynaklar' in texts(ns),55)
    if 'Kaynaklar' in texts(ns):
        assert 'Türkiye saati' in texts(ns)
        click('Kaynaklar')
        ns=wait(lambda ns:'Bağlantıyı kopyala' in texts(ns))
        assert 'https://www.ntv.com.tr/' in texts(ns) or 'https://www.trthaber.com/' in texts(ns)
        print('Android online headlines with verified source URLs OK',flush=True)
        click('Geri')
    else:
        assert 'ulaşılamadı' in texts(ns) or 'yayımlanmış' in texts(ns)
        print('Android headlines unavailable, retry UI OK',flush=True)
    send('arastir fotosentez')
    wait(lambda ns:'Türkçe Vikipedi' in texts(ns) and 'Sorguyu düzenle' in texts(ns))
    click('Ara')
    ns=wait(lambda ns:'Kaynağa sor' in texts(ns) or 'Yeniden ara' in texts(ns),55)
    if 'Kaynağa sor' in texts(ns):
        assert 'tr.wikipedia.org/?curid=' in texts(ns)
        click('Kaynağa sor')
        wait(lambda ns:'Gönderimi incele' in texts(ns))
        print('Android online article with follow-up review OK',flush=True)
    else:
        assert 'Sohbete sor' in texts(ns)
        print('Android article unavailable, chat fallback UI OK',flush=True)


def workspace():
    click('Yapay zekâ')
    ns=wait(lambda ns:'Metin özetle' in texts(ns))
    assert not any(key in texts(ns) for key in ['API anahtarı','Çevrimiçi sağlayıcı','Yerel kopyayı kaldır'])
    assert all(label in texts(ns) for label in ['Sohbet','İnternet','Görsel','Gönder'])
    assert all(any(n['content-desc']==label for n in ns) for label in ('Dosya ekle','Kamerayı kullan'))
    assert 'Çevrimiçi sohbet' in texts(ns) and 'AI Horde' in texts(ns)
    capture('assistant-chat')
    click('Çevrimiçi sohbet')
    ns=wait(lambda ns:'Bağlantılar' in texts(ns) and 'gönüllü' in texts(ns).lower())
    assert 'Ücretsiz, hesapsız' in texts(ns)
    capture('assistant-providers')
    click('AI Horde')
    click('Metin özetle')
    wait(lambda ns:'İki cümle' in texts(ns) and 'Üç madde' in texts(ns))
    capture('assistant-summary')
    click('Geri')
    click('Plan hazırla')
    wait(lambda ns:'Bugün' in texts(ns) and 'Bir hafta' in texts(ns))
    click('Geri')
    translation()
    click('Görsel')
    wait(lambda ns:'Fotoğraf seç' in texts(ns) and 'Canlı kamera' in texts(ns))
    capture('assistant-vision')
    read_photo()
    click('İnternet')
    wait(lambda ns:'Döviz hesapla' in texts(ns))
    capture('assistant-internet')
    send('100 euro')
    ns=wait(lambda ns:'Frankfurter' in texts(ns) and 'Vazgeç' in texts(ns))
    assert '100 EUR' in texts(ns) and 'API anahtarı' not in texts(ns)
    capture('assistant-approval')
    click('Vazgeç')
    ns=wait(lambda ns:'araştır 100 euro' in texts(ns))
    assert 'Toplantı yarın onda başlıyor' in texts(ns)
    click('Geri')
    wait(lambda ns:'Bilgisayarım' in texts(ns))
    print('In-app AI, shared history and cancellation OK',flush=True)


if adb('shell','getprop','ro.kernel.qemu')!='1':
    raise RuntimeError('CI emulator required')
apk=Path(release) if release else next(Path('android/app/build/outputs/apk/debug').glob('*.apk'))
try:
    adb('shell','svc','power','stayon','true')
    adb('shell','settings','put','system','screen_off_timeout','1800000')
    adb('shell','cmd','connectivity','airplane-mode','enable')
    adb('shell','svc','wifi','disable')
    adb('shell','svc','data','disable')
    assert adb('shell','settings','get','global','airplane_mode_on') == '1'
    print('Airplane mode enabled, Wi-Fi and mobile data disabled on emulator',flush=True)
    adb('shell','wm','size','720x1520')
    adb('shell','wm','density','320')
    adb('shell','settings','put','secure','show_ime_with_hard_keyboard','1')
    upgrade(apk)
    assert 'Success' in adb('install','-r',str(apk))
    adb('shell','am','start','-W','-n',package+'/com.jarvis.ultra.MainActivity')
    wait(lambda ns:'Bilgisayarım' in texts(ns),65)
    # Use the same path on the tools-only build and the packaged release.
    # Each check returns home. Restarting the emulator app between file types
    # needlessly races DocumentsUI and sometimes hangs ActivityManager's -W.
    tools_only=not release and os.getenv('JARVIS_TOOLS_ONLY')=='1'
    if not tools_only:
        check_core()
    capture('dashboard')
    if not tools_only:
        yanki_flow()
        dictionary_flow()
    phone_tools()
    if not tools_only:
        viewer_check()
    workspace()
    for kind in ('txt','docx','pdf'):
        attachment_test(kind)
    if tools_only:
        raise SystemExit(0)
    adb('shell','am','force-stop',package)
    adb('shell','am','start','-W','-n',package+'/com.jarvis.ultra.MainActivity')
    wait(lambda ns:'Bilgisayarım' in texts(ns))
    send('2 km kac m')
    wait(lambda ns:'2000 m' in texts(ns))
    send('beceriler')
    nodes=wait(lambda ns:'Dönüştür' in texts(ns))
    tap(next(n for n in nodes if n['text']=='Dönüştür'))
    wait(lambda ns:'1000 m' in texts(ns))
    capture('catalog')
    tap(next(n for n in ui() if n['text']=='Kapat'))
    print('Catalog conversion OK',flush=True)
    send('ahmet agabeyimi ara')
    nodes=wait(lambda ns:'Rehberden arama' in texts(ns))
    capture('contact-permission')
    tap(next(n for n in nodes if n["text"].lower().endswith("ptal")))
    adb('shell','pm','grant',package,'android.permission.READ_CONTACTS')
    time.sleep(.5)
    send('ahmet agabeyimi ara')
    nodes=wait(lambda ns:'Eşleşen kişi bulunamadı' in texts(ns))
    tap(next(n for n in nodes if n["text"].lower().endswith("ptal")))
    print('Contact routing and empty contacts OK',flush=True)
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
    capture('biography')
    print('Offline biography OK',flush=True)
    send('sohbet Ay neden parlar')
    ns=wait(lambda ns:'AI Horde' in texts(ns) and 'Vazgeç' in texts(ns))
    assert 'Ay neden parlar' in texts(ns) and 'oyuncudur' not in texts(ns)
    capture('assistant-online')
    click('Vazgeç')
    ns=wait(lambda ns:'çevrimiçi Ay neden parlar' in texts(ns))
    assert 'oyuncudur' in texts(ns) and 'Çevrimiçi  ·' not in texts(ns)
    click('Gönder')
    wait(lambda ns:'Vazgeç' in texts(ns))
    click('Gönder')
    # Some virtual devices have a wired default network even in airplane mode.
    # After explicit confirmation, require either a real sourced response or recovery UI.
    state=adb('shell','dumpsys','connectivity')
    status=re.search(r'Active default network:\s*([^\n]+)',state)
    print('Default network after radio shutdown:',status.group(1)[:30] if status else 'unknown',flush=True)
    result=wait(lambda q:'Tekrar dene' in texts(q) or 'Devamını sor' in texts(q),145)
    if 'Tekrar dene' in texts(result):
        assert 'Bağlantılar' in texts(result)
        assert 'Kaynak: AI Horde' not in texts(result)
        print('Reviewed request failed and recovery actions are available OK',flush=True)
    else:
        assert 'Çevrimiçi  ·' in texts(result) and 'Kaynak: AI Horde' in texts(result)
        assert 'Sesli oku' in texts(result)
        print('Emulator still connected, explicitly approved reply with source OK',flush=True)
    print('Online review, cancellation and retained draft OK',flush=True)
    send('arastir bana uzayi anlat')
    ns=wait(lambda ns:'Sorguyu düzenle' in texts(ns))
    assert any(n['text']=='uzay' for n in ns)
    click('Sorguyu düzenle')
    wait(lambda ns:any(n['class']=='android.widget.EditText' and n['text']=='bana uzayi anlat' for n in ns))
    print('Reviewed Turkish web query and editing OK',flush=True)
    adb('shell','am','force-stop',package)
    adb('shell','cmd','connectivity','airplane-mode','disable')
    adb('shell','svc','wifi','enable')
    adb('shell','svc','data','enable')
    adb('shell','am','start','-W','-n',package+'/com.jarvis.ultra.MainActivity')
    wait(lambda ns:'Bilgisayarım' in texts(ns))
    online_chat()
    web_flow()
except Exception:
    try:
        capture('failure')
        print('Visible packages',sorted(set(n['package'] for n in ui(True))),flush=True)
    except Exception:
        pass
    raise
finally:
    print(adb('logcat','-d','-s','JarvisTranslation:W')[-3500:])
    print(adb('logcat','-b','crash','-d')[-3000:])
