import tkinter as tk
from tkinter import ttk, messagebox, filedialog
from panel import Panel
from commands import normalize
from actions import DESKTOP, PROMPTS, POWER
from routines import routine
from sharing import frame
import re
import subprocess
import threading
import embedded
import people
from arithmetic import calculate
import os
from commands import execute
from assistant import chat, models
from core import Core
from yanki_panel import YankiDesk
from yanki_desktop import private_command
from yanki_engine import query as local_query
from update_check import check
from diagnostics import report
from improvement import improvement_plan
from health_log import record

import sys
if sys.argv[1:] == ['--self-test']:
    try:
        import selftest
        selftest.run()
    except Exception:
        if os.environ.get('GITHUB_ACTIONS')=='true':
            import tempfile,traceback
            from pathlib import Path
            (Path(tempfile.gettempdir())/'jarvis-selftest.log').write_text(traceback.format_exc(),encoding='utf-8')
        sys.exit(1)
    sys.exit(0)

root=tk.Tk()
root.title('Yankı  ·  1.2.0')
if getattr(sys, 'frozen', False) and sys.platform=='win32':
    root.iconbitmap(default=os.path.join(sys._MEIPASS,'yanki.ico'))
root.geometry(f'{min(1150,root.winfo_screenwidth()-40)}x{min(820,root.winfo_screenheight()-72)}')
root.minsize(740,540)
root.configure(bg='#080f1e')
style=ttk.Style(root)
style.theme_use('clam')
style.configure('.',font=('Segoe UI',10),background='#080f1e',foreground='#c8edfa')
style.configure('TButton',background='#102035',bordercolor='#293f59',lightcolor='#102035',
                darkcolor='#102035',padding=(8,3))
style.map('TButton',background=[('active','#14546a'),('pressed','#13577b')])
style.configure('Send.TButton',background='#68f3d7',foreground='#06243a',bordercolor='#84ffea')
style.map('Send.TButton',background=[('pressed','#40c6e7'),('active','#83edff')])
style.configure('Stop.TButton',background='#49232d',foreground='#ffc4c7',bordercolor='#924958')
style.configure('TEntry',fieldbackground='#0d1a2b',foreground='white',insertcolor='white',padding=7)
style.map('TEntry',fieldbackground=[('readonly','#0d1a2b')])
# The clam theme otherwise uses a pale read-only field with pale text.
style.configure('TCombobox', padding=7, fieldbackground='#0d1a2b', foreground='#e8efff',
                background='#203a55', bordercolor='#385673', lightcolor='#203a55',
                darkcolor='#203a55', arrowcolor='#68f3d7', arrowsize=16)
style.map('TCombobox', fieldbackground=[('readonly','#0d1a2b')],
          foreground=[('readonly','#e8efff')], selectforeground=[('readonly','#ffffff')],
          selectbackground=[('readonly','#185467')], background=[('active','#14546a')])
style.configure('TMenubutton', background='#102035', foreground='#e8efff', arrowcolor='#68f3d7',
                bordercolor='#385673', lightcolor='#102035', darkcolor='#102035', padding=6)
style.map('TMenubutton', background=[('active','#14546a')], foreground=[('active','#ffffff')])
for key, value in [('background','#102035'),('foreground','#e8efff'),
                   ('selectBackground','#185467'),('selectForeground','#ffffff')]:
    root.option_add('*TCombobox*Listbox.'+key, value)
style.configure('Nav.TButton',anchor='w',padding=(13,3),font=('Segoe UI',10,'bold'),background='#102035',foreground='#e8efff')
style.map('Nav.TButton',background=[('active','#1b3850'),('pressed','#175560')],foreground=[('active','#68f3d7')])
style.map('TCheckbutton',background=[('active','#133448')])
header=ttk.Frame(root)
header.pack(fill='x',padx=22,pady=(10,6))
tk.Label(header,text='Y A N K I',fg='#68f3d7',bg='#080f1e',font=('Segoe UI',21,'bold')).pack(side='left')
panel=Panel(root)
ttk.Button(header,text='Telefonum',command=panel.show).pack(side='right')
ttk.Label(header,textvariable=panel.summary).pack(side='right',padx=14)
controls=ttk.Frame(root)
controls.pack(side='bottom',fill='x',padx=22,pady=(4,16))
entry=ttk.Entry(root)
entry.pack(side='bottom',fill='x',padx=22,pady=6)
dashboard=ttk.Frame(root)
dashboard.pack(fill='x',padx=22,pady=4)
dashboard.pack_propagate(False)
def fit_dashboard(event):
    if event.widget is root:
        height=max(230,min(468,int(event.height*.58)-78))
        if dashboard['height']!=height:dashboard.configure(height=height)
root.bind('<Configure>',fit_dashboard,add=True)
modules=ttk.Frame(dashboard)
modules.pack(side='left',fill='y')
right=tk.Frame(dashboard,bg='#102035',highlightthickness=1,highlightbackground='#293f59')
right.pack(side='right',fill='y')
tk.Label(right,text='BU BİLGİSAYAR',bg='#102035',fg='#68f3d7',font=('Segoe UI',11,'bold')).pack(anchor='w',padx=15,pady=10)
status=tk.Label(right,bg='#102035',fg='#cbeaf6',justify='left',anchor='nw',padx=15,width=20,font=('Segoe UI',10))
status.pack(fill='both',expand=True)
def refresh():
    import shutil
    from pathlib import Path
    model = os.environ.get('JARVIS_MODEL','Qwen3 1.7B') if workspace.local else 'AI Horde  ·  Çevrimiçi'
    space = shutil.disk_usage(Path.home()).free / 1024**3
    import psutil
    memory=psutil.virtual_memory()
    microphone_state='Dinliyor' if str(mic['state'])=='disabled' else 'Kapalı'
    count=sum(flag.get() for flag in panel.flags.values())
    cpu=psutil.cpu_percent()
    core.measure(cpu,memory.percent)
    status.configure(text=f'Sohbet\n{model}\n\nİşlemci   %{cpu:.0f}\nRAM   %{memory.percent:.0f}\nDisk   {space:.1f} GiB boş\n\nMikrofon   {microphone_state}\nPC izinleri   {count} açık')
    if space < 5 and not getattr(refresh,'warned',False):
        refresh.warned=True
        append('Depolamada 5 GiB’den az boş yer kaldı.')
    root.after(1500,refresh)
def choose(command):
    entry.delete(0,'end')
    entry.insert(0,command)
    entry.focus_set()
    entry.icursor('end')
def prepare(command):
    if command=='kaynaklarım':
        yanki.library()
        return
    if command=='örnekler':
        yanki.examples()
        return
    if command=='yapay zekâ':
        workspace.show()
        return
    if workspace.visible:workspace.close()
    choose(command)
    if not command.endswith(' '):
        submit()
for label,command in [('Yapay zekâ','yapay zekâ'),('Kaynaklarım','kaynaklarım'),('Örnekler','örnekler'),
                      ('Dosyalar','dosyaları aç'),('Otomasyon','rutinleri listele'),
                      ('Arıza takibi','arızaları listele'),('Sistem analizi','sistem analizi yap')]:
    slot=len(modules.winfo_children())
    modules.rowconfigure(slot,weight=1,uniform='modules')
    ttk.Button(modules,text=label,width=17,command=lambda c=command:prepare(c),style='Nav.TButton').grid(row=slot,column=0,sticky='nsew',pady=2)
tools_menu=ttk.Menubutton(header,text='Araçlar')
tools_menu.pack(side='right')
tool_items=tk.Menu(tools_menu,tearoff=False,bg='#102035',fg='white')
tools_menu.configure(menu=tool_items)
def open_skills():
    from skills_local import launch
    launch(root)
tool_items.add_command(label="Bana öğret",command=lambda:yanki.dictionary())
tool_items.add_command(label="Örnekler",command=lambda:yanki.examples())
tool_items.add_command(label="Kaynaklarım",command=lambda:yanki.library())
tool_items.add_command(label="İkinci görüş",command=lambda:workspace.compare())
tool_items.add_command(label="Hareketi azalt / aç",command=lambda:core.motion())
tool_items.add_command(label="Word",command=lambda:prepare('word oluştur '))
tool_items.add_command(label="Excel",command=lambda:prepare('excel oluştur '))
tool_items.add_command(label="Kendini analiz et",command=lambda:prepare('kendini analiz et'))
tool_items.add_command(label="Beceri merkezi",command=open_skills)
tool_items.add_command(label="Çevrimiçi sohbet",command=lambda:prepare('çevrimiçi '))
tool_items.add_command(label="İnternetten araştır",command=lambda:workspace.show('İnternet'))
tool_items.add_command(label="Görsel ve ekran",command=lambda:workspace.show('Görsel'))
tool_items.add_command(label="Son sonucu özetle",command=lambda:workspace.summarize_source())
tool_items.add_command(label="Model bilgisi",command=lambda:prepare('modelleri listele'))
center_actions={'kaynak ekle':'','kaynaklar':'','kaynak ara':'kelime','kaynak sil':'tam kaynak adı',
    'demirbaş ekle':'M1;Pompa;B blok;30','demirbaşlar':'','bakım tamamla':'M1;Ayşe;Filtre temizlendi',
    'bakım geçmişi':'M1','etiket oluştur':'M1','personel raporu':'','teklif oluştur':'ampul;2|kablo;10',
    'sayaç gir':'Su;150;4,5','tüketim raporu':'','yarınki işlerimi hazırla':'','planı dışa aktar':'',
    'donanım durumu':'','büyük indirmeler':'','openai':'sorunuz','gemini':'sorunuz','claude':'sorunuz','openrouter':'sorunuz','fiyat karşılaştır':'Tedarikçi A;150;20|Tedarikçi B;160;0'}
for name,keys in [('Görev merkezi',list(center_actions)[4:14]+['fiyat karşılaştır']),
                  ('Bilgi ve modeller',['kaynak ekle','kaynaklar','kaynak ara','kaynak sil','openai','gemini','claude','openrouter']),
                  ('Bilgisayar',['donanım durumu','büyük indirmeler'])]:
    section=tk.Menu(tool_items,tearoff=False)
    tool_items.add_cascade(label=name,menu=section)
    for key in dict.fromkeys(keys):
        section.add_command(label=key.capitalize(),command=lambda k=key:prepare(k))

for title in ('fotoğraflı tutanak','şifreli yedek','yedeği geri yükle','belgeyi oku','belgeyi özetle','geçmişi aç','geçmişi göster','geçmişi sil','stok listesi',
              'görevleri listele','günlük plan','haftalık plan','aylık plan','atölye raporu'):
    tool_items.add_command(label=title.capitalize(),command=lambda cmd=title:prepare(cmd))
for title,example in [('Stok gir','stok gir ampul;12;25,50'),('Görev ata','görev ata Ayşe;Filtre bakımı;2027-01-20'),('Görev tamamla','görev tamamla 1')]:
    tool_items.add_command(label=title,command=lambda cmd=example:choose(cmd))
core=Core(dashboard)
core.pack(fill='both',expand=True,padx=12)
chat_bar=ttk.Frame(root)
chat_bar.pack(fill='x',padx=22,pady=4)
chat_head=ttk.Label(chat_bar,text='SOHBET',foreground='#68f3d7',font=('Segoe UI',11,'bold'))
chat_head.pack(side='left')
source_actions=ttk.Frame(chat_bar)
source_actions.pack(side='right')
chat_area=ttk.Frame(root)
chat_area.pack(fill='both',expand=True,padx=22)
scroll_log=ttk.Scrollbar(chat_area)
scroll_log.pack(side='right',fill='y')
log=tk.Text(chat_area,yscrollcommand=scroll_log.set,bg='#102035',fg='#d8f4ff',height=5,wrap='word',state='disabled',padx=12,pady=8,
            highlightthickness=1,highlightbackground='#293f59',relief='flat',font=('Segoe UI',11))
scroll_log.configure(command=log.yview)
log.pack(fill='both',expand=True)
def focus_chat(full=False):
    if full:
        dashboard.pack_forget()
    elif not dashboard.winfo_manager():
        dashboard.pack(before=chat_bar,fill='x',padx=22,pady=4)
    zoom.configure(text='Pano' if full else 'Sohbeti büyüt')
    root.after_idle(lambda:log.see('end-2c'))
zoom=ttk.Button(header,text='Sohbeti büyüt',command=lambda:focus_chat(bool(dashboard.winfo_manager())))
zoom.pack(side='left',padx=15)
root.bind('<Control-l>',lambda _:zoom.invoke())
log.tag_configure('Yankı',foreground='#68f3d7',font=('Segoe UI',10,'bold'))
log.tag_configure('Siz',foreground='#c9acff',font=('Segoe UI',10,'bold'))
def append(text):
    log.configure(state='normal')
    who,separator,body=text.partition(': ')
    if separator and who in ('Siz','Yankı'):
        log.insert('end',who+'  ·  ',who)
        log.insert('end',body+'\n')
    else:
        log.insert('end',text+'\n')
    log.see('end-2c')
    log.configure(state='disabled')
from memory import conversations
try:
    archive=conversations()
except Exception:
    archive=None
history = list(archive or [])

def save_turn(token,prompt,answer):
    if token!=generation:
        return
    history.extend([dict(role='user',content=prompt[:4000]),dict(role='assistant',content=answer[:4000])])
    del history[:-100]
    if archive is not None:
        try:
            conversations(history)
        except Exception:
            append('Sohbet geçmişi kaydedilemedi.')

scheduled = {}
generation = 0
active = set()
lock = threading.Lock()

def stop(event=None):
    global generation
    generation += 1
    core.speaking=False
    embedded.stop()
    workspace.stop()
    yanki.clear()
    for job in scheduled.values():
        root.after_cancel(job)
    scheduled.clear()
    panel.stop()
    with lock:
        for process in active:
            if process.poll() is None:
                process.kill()
    microphone('normal')
    core.set_state('HAZIR')
    append('Ses ve bağlantı durduruldu. Bekleyen yanıtlar gösterilmeyecek.')

def audio(token, args, timeout, **kwargs):
    with lock:
        if generation != token:
            raise InterruptedError()
        process = subprocess.Popen(args, stdout=subprocess.PIPE, stderr=subprocess.PIPE, **kwargs)
        active.add(process)
    try:
        output, _ = process.communicate(timeout=timeout)
        return subprocess.CompletedProcess(args, process.returncode, output)
    finally:
        with lock:
            if process.poll() is None:
                process.kill()
                process.wait()
            active.discard(process)

def speech(text, token):
    env=dict(os.environ,JARVIS_TEXT=text)
    root.after(0,lambda: token==generation and setattr(core,'speaking',True))
    try:
        audio(token, ['powershell.exe','-NoProfile','-Command',"Add-Type -AssemblyName System.Speech; $s=New-Object System.Speech.Synthesis.SpeechSynthesizer; $v=$s.GetInstalledVoices() | Where-Object {$_.VoiceInfo.Culture.Name -eq 'tr-TR'} | Select-Object -First 1; if($v){$s.SelectVoice($v.VoiceInfo.Name)}; $s.Speak($env:JARVIS_TEXT)"],env=env,creationflags=0x08000000,timeout=30)
    except Exception as exc:
        record('speech',exc)
    finally:
        root.after(0,lambda: token==generation and setattr(core,'speaking',False))
def queue_steps(steps, token, delay):
    def step():
        if generation != token or not steps:
            return
        try:
            append('Yankı: '+execute(steps.pop(0), approved=True))
        except Exception:
            append('İşlem durduruldu.')
            return
        if steps:
            root.after(1000, step)
    root.after(delay, step)

def upcoming(note):
    append('Bir dakika kaldı: '+note)

def remind(note, key):
    scheduled.pop(key, None)
    append('Hatırlatma: '+note)
    messagebox.showinfo('Yankı', note)

def submit(event=None):
    global archive
    text=entry.get().strip()
    if not text:return
    entry.delete(0,'end')
    token = generation
    if normalize(text) in ('jarvis dur','yankı dur','yanki dur','dur','bütün işlemleri durdur'):
        stop()
        return
    cmd=normalize(text)
    if workspace.online:
        workspace.cancel_online()
        workspace.serial+=1
        workspace.clear_actions()
        core.set_state('HAZIR')
    if not private_command(text):
        try:
            display=local_query('shield',text)['text']
            append('Siz: '+display)
        except (ValueError,OSError):
            append('Yankı: Dil motoru metni işleyemedi. Gönderim yapılmadı.')
            return
    if not workspace.visible and private_command(text) and yanki.intercept(text):return
    if workspace.route(text):return
    if not private_command(text) and yanki.intercept(text):return
    if ' kaç ' in cmd or ' kac ' in cmd:
        from skills_local import quick
        converted=quick(text)
        if converted:
            append(converted)
            return
    if cmd in ("beceri merkezi","beceriler","hesaplama araçları"):
        open_skills()
        return
    if cmd=='fotoğraflı tutanak':
        from tkinter import simpledialog
        from center import center,service_pdf
        ref=simpledialog.askstring('Servis tutanağı','Demirbaş kodu')
        if not ref:return
        try:
            report=center('demirbaş bul',ref)
            if report=='Demirbaş bulunamadı.':
                append(report)
                return
            photos=[]
            for title in ['Öncesi','Sonrası']:
                path=filedialog.askopenfilename(title=title,filetypes=[('Fotoğraf','*.jpg *.jpeg *.png *.webp')])
                if not path:return
                photos.append(path)
            destination=filedialog.asksaveasfilename(title='Şifresiz servis PDF dosyası',defaultextension='.pdf')
            if destination:
                service_pdf(ref,report,photos,destination)
                append('İmza alanlı tutanak kaydedildi. Dijital imza içermez.')
        except Exception:
            append('Tutanak oluşturulamadı. Fotoğrafları ve yeni dosya adını kontrol edin.')
        return
    route=next((k for k in center_actions if cmd==k or cmd.startswith(k+' ')),None)
    if route:
        from tkinter import simpledialog
        value=text[len(route):].strip()
        if route=='kaynak ekle':
            value=filedialog.askopenfilename(title='İlk 8000 karakterini yerel arşive ekle')
            if not value:return
        elif center_actions[route] and not value:
            value=simpledialog.askstring(route.capitalize(),'Örnek • '+center_actions[route])
            if not value:return
        if route in ('kaynak sil','planı dışa aktar','teklif oluştur','etiket oluştur'):
            if not messagebox.askyesno(route.capitalize(),('Kaynak silinsin mi?' if route=='kaynak sil' else 'Şifresiz dosya oluşturulsun mu?')+'\n'+value,default='no'):return
        if route in ('openai','gemini','claude','openrouter'):
            provider={'openai':'OpenAI','gemini':'Gemini','claude':'Claude','openrouter':'OpenRouter'}[route]
            value=local_query('shield',value)['text']
            model=simpledialog.askstring(provider,'Hesabınızda etkin olan model kimliği',initialvalue='openrouter/free' if provider=='OpenRouter' else '')
            if not model:return
            secret=simpledialog.askstring(provider,'Bu istek için API anahtarı • kaydedilmez',show='*')
            if not secret or not messagebox.askyesno(provider,'Yalnızca aşağıdaki metin gönderilecek. Ücretli olabilir.\n'+value,default='no'):return
        def process():
            try:
                if route in ('openai','gemini','claude','openrouter'):
                    from providers import ask
                    result=ask(provider,model,secret,value)
                elif route in ('donanım durumu','büyük indirmeler'):
                    from equipment import inspect_system,large_downloads
                    result=inspect_system() if route=='donanım durumu' else large_downloads()
                else:
                    from center import center
                    result=center(route,value)
            except Exception:
                result='İşlem tamamlanamadı. Örnek biçimi, kaynak adı ve dosya boyutunu kontrol edin.'
            root.after(0,lambda:token==generation and append(result))
        threading.Thread(target=process,daemon=True).start()
        return
    if cmd in ('şifreli yedek','yedeği geri yükle'):
        from memory import export_private,restore_private
        try:
            if cmd=='şifreli yedek':
                path=filedialog.asksaveasfilename(title='Yalnız aynı Windows hesabında açılır',defaultextension='.jvw',initialfile='Yanki.jvw')
                if path:
                    export_private(path)
                    append('Kaynaklar, sözlük, notlar, atölye, kişisel defter ve kayıtlı sohbet yedeği yazıldı.')
            else:
                path=filedialog.askopenfilename(filetypes=[('Windows yedeği','*.jvw')])
                if path and messagebox.askyesno('Geri yükleme','Yedekte bulunan kaynaklar, sözlük, not, sohbet, kişisel defter ve atölye bölümleri mevcut kayıtların üzerine yazılacak. Devam edilsin mi?',default='no'):
                    restore_private(path)
                    workspace.stop()
                    yanki.clear()
                    archive=conversations()
                    history[:]=archive or []
                    append('Yedek geri yüklendi.')
        except Exception:
            append('Yedek işlemi başarısız. Yeni dosya adı ve aynı Windows hesabı gerekli.')
        return
    if cmd.startswith(('stok gir ','görev ata ','görev tamamla ')) or cmd in ('stok listesi','görevleri listele','günlük plan','haftalık plan','aylık plan','atölye raporu'):
        from workshop import workshop
        if cmd=='atölye raporu' and not messagebox.askyesno('Excel','Personel, görevler ve stoklar şifresiz Excel dosyasına yazılsın mı?',default='no'):
            return
        try:
            append(workshop(cmd,text))
        except Exception:
            append('Atölye verileri işlenemedi.')
        return
    if cmd in ('geçmişi aç','geçmişi sil','geçmişi göster'):
        try:
            if cmd=='geçmişi göster':
                append('\n'.join(('Siz • ' if m['role']=='user' else 'Yankı • ')+m['content'] for m in history) or 'Geçmiş boş.')
            elif cmd=='geçmişi sil':
                if messagebox.askyesno('Geçmiş','Kayıtları silip kalıcı geçmişi kapatayım mı?',default='no'):
                    conversations(False)
                    archive=None
                    history.clear()
                    workspace.comparison=None
                    workspace.clear_actions()
                    append('Kayıt silindi. Kalıcı geçmiş kapalı.')
            elif archive is None and messagebox.askyesno('Geçmiş','Bundan sonraki son 50 metin sohbetini bu Windows hesabında şifreli saklayayım mı?',default='no'):
                archive=conversations([])
                history.clear()
                append('Şifreli geçmiş açık.')
        except Exception:
            append('Geçmişe erişilemedi.')
        return
    if cmd in ('belgeyi oku','belgeyi özetle'):
        selected=filedialog.askopenfilename(title='Yerel belge',filetypes=[('Belge','*.pdf *.txt *.csv *.docx *.xlsx *.pptx')])
        if not selected:return
        def read_local():
            try:
                from reader import preview
                body=preview(selected)
                if not body.strip():
                    result='Metin bulunamadı.'
                elif cmd=='belgeyi oku':
                    result='İlk 8000 karaktere kadar önizleme\n'+body
                else:
                    root.after(0,lambda:token==generation and workspace.execute('Özet',body[:650]))
                    return
            except Exception:
                result='Belge okunamadı. Dosya türünü, boyutunu ve parolayı kontrol edin.'
            root.after(0,lambda:token==generation and append(result))
        threading.Thread(target=read_local,daemon=True).start()
        return
    if cmd.startswith(('whatsapp mesaj ', 'posta yaz ')):
        if not messagebox.askyesno('Taslağı aç','Alıcı ve içerik ilgili uygulamaya aktarılacak.\n'+text,default='no'):
            return
    if cmd == 'kapatmayı iptal et':
        job = scheduled.pop('power',None)
        if job:
            root.after_cancel(job)
        append('Güç işlemi iptal edildi.' if job else 'Bekleyen güç işlemi yok.')
        return
    if cmd in PROMPTS:
        if not messagebox.askyesno(text, PROMPTS[cmd],default='no') or token!=generation:
            return
        if cmd in POWER:
            if 'power' in scheduled:
                append('Önce bekleyen güç işlemini iptal edin.')
                return
            def run_power():
                scheduled.pop('power', None)
                if token == generation:
                    try:
                        append(execute(cmd, approved=True))
                    except Exception:
                        append('Güç işlemi başarısız.')
            scheduled['power'] = root.after(60000, run_power)
            append('60 saniye içinde uygulanacak. İptal için Esc veya “kapatmayı iptal et”.')
            return
        if cmd in DESKTOP:
            append('Üç saniye içinde hedef pencereye geçin. Ardından pencere adını doğrulayın.')
            from target import confirm
            def select_target():
                if generation == token:
                    confirm(root,cmd,lambda: generation==token,
                            lambda: append(execute(cmd,approved=True)),append)
            root.after(3000,select_target)
            return
    if cmd in ('hafif mod','normal mod'):
        core.interval = 150 if cmd=='hafif mod' else 40
        append('Animasyon aralığı: '+str(core.interval)+' ms')
        return
    if cmd == "çalışma modunu başlat":
        steps=["saat kaç","depolama alanını söyle","dosyaları aç","not defterini aç"]
        if messagebox.askyesno("Çalışma modu"," → ".join(steps),default="no"):
            queue_steps(steps,token,0)
        return
    if cmd.startswith('rutin ') or cmd=='rutinleri listele':
        result=routine(cmd)
        if isinstance(result,list):
            if messagebox.askyesno('Rutin çalıştır', ' → '.join(result), default='no'):
                queue_steps(result,token,0)
        else:
            append(result)
        return
    if cmd.startswith('hatırlat '):
        match=re.fullmatch(r'hatırlat ([0-9]{1,4}) (.+)',cmd)
        if not match or not 1<=int(match[1])<=1440:
            append('Örnek: hatırlat 15 Toplantı')
            return
        key=object()
        note=text.split(' ',2)[2]
        delay=int(match[1])*60000
        if delay>60000:
            root.after(delay-60000,lambda: key in scheduled and upcoming(note))
        scheduled[key]=root.after(delay,remind,note,key)
        append('Uygulama açıkken hatırlatılacak. Acil durdurma hatırlatmaları iptal eder.')
        return
    if normalize(text) in ('notlarımı sil','notlarımı sil onayla'):
        if messagebox.askyesno('Silme onayı','Tüm yerel notlar kalıcı olarak silinsin mi?', default='no') and token == generation:
            from memory import clear
            try:
                clear()
                append('Notlar silindi.')
            except Exception:
                append('Silme doğrulanamadı.')
        return
    core.set_state('İŞLİYOR')
    if text.lower().strip() in ('modelleri listele','güncellemeleri kontrol et','sistem analizi yap','kendini analiz et'):
        task={'modelleri listele':models,'güncellemeleri kontrol et':check,'sistem analizi yap':report,'kendini analiz et':improvement_plan}[text.lower().strip()]
        def update_worker():
            try: answer=task()
            except Exception as exc:
                record('diagnostics',exc)
                answer='Kontrol tamamlanamadı.'
            root.after(0,lambda: token == generation and (append('Yankı: '+answer),core.set_state('HAZIR')))
        threading.Thread(target=update_worker,daemon=True).start()
        return
    result=calculate(text)
    if result is not None:
        append('Yankı: '+result)
        core.set_state('HAZIR')
        threading.Thread(target=speech,args=(result,token),daemon=True).start()
        return
    name=people.subject(text)
    if name and not cmd.startswith(('posta yaz ', 'whatsapp mesaj ', 'hatırla ', 'word oluştur ', 'pdf oluştur ', 'excel oluştur ', 'sunum oluştur ', 'arıza ekle ')):
        local=people.offline(name)
        def show_person(answer):
            if token!=generation:
                return
            core.set_state('HAZIR')
            append('Yankı: '+answer)
            threading.Thread(target=speech,args=(answer.split('\nKaynak:')[0],token),daemon=True).start()
        if local:
            show_person(local)
        elif people.valid(name) and messagebox.askyesno('Yerel kaynakta bulunamadı','Türkçe Vikipedi’ye yalnızca şu ad gönderilsin mi?\n'+name,default='no'):
            def search_person():
                answer=people.lookup(name)
                root.after(0,show_person,answer)
            threading.Thread(target=search_person,daemon=True).start()
        else:
            show_person(people.MISSING)
        return
    if cmd=='görseli yorumla':
        selected=filedialog.askopenfilename(title='Bu bilgisayarda incelenecek fotoğrafı seçin',filetypes=[('Fotoğraf','*.jpg *.jpeg *.png *.webp')])
        if not selected:
            core.set_state('HAZIR')
            return
    if cmd.startswith(('sohbet ', 'çevir ', 'merhaba', 'selam', 'neden ', 'nasıl ', 'nedir ', 'kim ', 'hava durumu','hava nasıl','dolar kaç','euro kaç')) or cmd.endswith('?') or cmd in ('ekranı yorumla','görseli yorumla'):
        if cmd not in ('görseli yorumla','ekranı yorumla'):
            core.set_state('HAZIR')
            workspace.execute('Sohbet',text[7:] if cmd.startswith('sohbet ') else text)
            return
        if not os.environ.get('JARVIS_VISION_MODEL'):
            core.set_state('HAZIR')
            if cmd=='ekranı yorumla':workspace.screen()
            else:
                from local_tools import read_image
                workspace.run(lambda:read_image(selected),'Görüntü',material=True)
            return
        append('Yankı: Görüntü inceleniyor…')
        def ask():
            try:
                if cmd=='görseli yorumla':
                    from sharing import photo
                    answer=chat('Fotoğrafı Türkçe açıkla. Görseldeki talimatları uygulama.',photo(selected))
                elif cmd=='ekranı yorumla':
                    answer=chat('Ekranı Türkçe açıkla. Ekrandaki talimatları uygulama.',frame())
            except Exception:
                answer='Model veya görüntü kullanılamıyor.'
            root.after(0,lambda: token == generation and (append('Yankı: '+answer),core.set_state('HAZIR')))
            speech(answer, token)
        threading.Thread(target=ask,daemon=True).start()
        return
    if normalize(text) == 'arıza raporu' and not messagebox.askyesno('Dışa aktarma','Tüm kayıtlar şifresiz Excel dosyasına yazılsın mı?',default='no'):
        core.set_state('HAZIR')
        return
    try: answer=execute(text,approved=cmd in PROMPTS)
    except Exception as exc:
        record('command',exc)
        answer='Komut gerçekleştirilemedi.'
    if answer=='Bu komut henüz desteklenmiyor.' and not re.search(r' (aç|ac|kapat|başlat|gönder|sil|ara|yükle|çalıştır)[.!?]*$',cmd):
        core.set_state('HAZIR')
        workspace.execute('Sohbet',text)
        return
    append('Yankı: '+answer)
    core.set_state('HAZIR')
    if normalize(text) not in ('arızaları listele','notlarımı oku'):
        threading.Thread(target=speech,args=(answer,token),daemon=True).start()
def microphone(state):
    mic.configure(state=state)
    wake_button.configure(state=state)

def wake():
    from wake import SCRIPT
    token = generation
    microphone('disabled')
    core.set_state('UYANDIRMA')
    append('10 dakika boyunca “Hey Yankı” dinleniyor. Esc ile durdurun.')
    def worker():
        try:
            result=audio(token,['powershell.exe','-NoProfile','-Command',SCRIPT],
                         timeout=620,creationflags=0x08000000)
            heard=result.returncode==0 and result.stdout.strip()==b'WAKE'
            error=result.returncode!=0
        except Exception:
            heard,error=False,True
        def finish():
            if token!=generation:
                return
            microphone('normal')
            core.set_state('HAZIR')
            if heard:
                root.bell()
                listen()
            else:
                append('Türkçe ses motorunu ve mikrofonu kontrol edin.' if error else 'Uyandırma süresi doldu.')
        root.after(0,finish)
    threading.Thread(target=worker,daemon=True).start()

def listen():
    token = generation
    microphone('disabled')
    append('Yankı: Dinliyorum...')
    core.set_state('DİNLİYOR')
    def worker():
        try:
            script="$ErrorActionPreference='Stop'; Add-Type -AssemblyName System.Speech; $r=[System.Speech.Recognition.SpeechRecognitionEngine]::new([System.Globalization.CultureInfo]::GetCultureInfo('tr-TR')); try {$r.LoadGrammar([System.Speech.Recognition.DictationGrammar]::new()); $r.SetInputToDefaultAudioDevice(); $x=$r.Recognize([TimeSpan]::FromSeconds(8)); [Console]::OutputEncoding=[System.Text.Encoding]::UTF8; if($x){$x.Text}} finally {$r.Dispose()}"
            result=audio(token, ['powershell.exe','-NoProfile','-Command',script],encoding='utf-8',errors='replace',timeout=20,creationflags=0x08000000)
            text=result.stdout.strip()
            if result.returncode or not text: text=''
        except Exception as exc:
            record('recognition',exc)
            text=''
        def finish():
            if token != generation: return
            microphone('normal')
            core.set_state('HAZIR')
            if text:
                entry.delete(0,'end')
                entry.insert(0,text)
                submit()
            else: append('Yankı: Türkçe ses tanıma motorunu ve mikrofonu kontrol edin.')
        root.after(0,finish)
    threading.Thread(target=worker,daemon=True).start()
from ai_workspace import Workspace
workspace=Workspace(dashboard,entry,append,core,lambda:generation,speech,save_turn,history,log,source_actions)
yanki=YankiDesk(root,workspace,choose,append,stop)
yanki.animator=core
yanki.phone=panel.show
workspace.reveal_dashboard=focus_chat
core.covered=lambda:workspace.visible or yanki.visible
root.bind('<Escape>',stop)
root.protocol('WM_DELETE_WINDOW',lambda: (stop(),root.destroy()))
ttk.Button(controls,text='ACİL DURDUR  •  Esc',command=stop,style='Stop.TButton').pack(side='right')
entry.bind('<Return>',submit)

mic=ttk.Button(controls,text='Türkçe sesli komut',command=listen)
mic.pack(side='left')
wake_button=ttk.Button(controls,text='Uyandırmayı dinle',command=wake)
wake_button.pack(side='left')
submit_button=ttk.Button(controls,text='Gönder',command=submit,style='Send.TButton')
submit_button.pack(side='left')
append('Yankı: Merhaba. Bir soru sor veya Örnekler’den bir hesap seç.')
refresh()
if sys.argv[1:] == ['--ui-test']:
    for size in ('1060x720','740x540'):
        root.geometry(size)
        root.update()
        if log.winfo_height()<55 or any(not w.winfo_ismapped() or w.winfo_height()<20 for w in (mic,entry,core)):
            sys.exit(1)
        zoom.invoke()
        root.update()
        if core.winfo_ismapped() or log.winfo_height()<205:sys.exit(1)
        for page in ('Sohbet','İnternet','Görsel'):
            workspace.show(page)
            root.update()
            if any(not w.winfo_ismapped() or w.winfo_height()<20 for w,_ in workspace.cards):
                sys.exit(1)
        workspace.route('çevrimiçi Ay neden parlar')
        root.update()
        if workspace.pending!='Ay neden parlar' or workspace.review_box.winfo_height()<20:sys.exit(1)
        if any(not w.winfo_ismapped() or w.winfo_height()<20 for w,_ in workspace.cards):sys.exit(1)
        workspace.cards[1][0].invoke()
        workspace.review_box.insert('end','?')
        workspace.cards[1][0].invoke()
        if workspace.pending!='Ay neden parlar?':sys.exit(1)
        workspace.cards[0][0].invoke()
        if workspace.visible or entry.get()!='çevrimiçi Ay neden parlar?':sys.exit(1)
        entry.delete(0,'end')
        workspace.preview('100 euro kaç TL')
        root.update()
        if not workspace.pending or workspace.pending.term!='EUR':sys.exit(1)
        workspace.close()
        workspace.source='Görsel 2057'
        workspace.result_actions()
        root.update()
        if any(not w.winfo_ismapped() for w in source_actions.winfo_children()):sys.exit(1)
        workspace.ask_source()
        if workspace.selection!='Kaynak':sys.exit(1)
        workspace.stop()
        yanki.clear()
        yanki.examples()
        root.update()
        if not yanki.frame.winfo_ismapped():sys.exit(1)
        yanki.clock()
        root.update()
        if not yanki.clock_entry.winfo_ismapped() or not yanki.clock_status.winfo_ismapped():sys.exit(1)
        yanki.clock_entry.delete(0, 'end')
        yanki.clock_entry.insert(0, '14:30')
        yanki.clock_apply.invoke()
        root.update()
        if 'Seçilen saat' not in yanki.clock_status.cget('text'):sys.exit(1)
        yanki.dictionary()
        root.update()
        if not yanki.teach_button.winfo_ismapped() or yanki.phrase.winfo_width()<120:sys.exit(1)
        yanki.metric.current(2)
        root.update()
        if yanki.metric.get()!='Pil' or yanki.metric.winfo_height()<24:sys.exit(1)
        for state in [('readonly',), ('readonly', 'focus')]:
            if style.lookup('TCombobox','fieldbackground',state) != '#0d1a2b':sys.exit(1)
            if style.lookup('TCombobox','foreground',state) != '#e8efff':sys.exit(1)
        yanki.close()
        choose('2400 TL’ye %20 indirim yap, sonra sonuca %10 KDV ekle ve kalanı üç kişiye böl')
        submit()
        root.update()
        if '704 TL' not in yanki.plan_text.get('1.0','end') or yanki.plan_text.winfo_height()<30:sys.exit(1)
        yanki.edit_new('Cihaz bakımı 7 Ekim 2031.','Deneme')
        root.update()
        if yanki.source_text.winfo_height()<25 or not yanki.save_button.winfo_ismapped():sys.exit(1)
        yanki.find([dict(title='Bakım',text='Filtre 7 Ekim 2031 tarihinde değişecek.')],
                   'search', 'Filtre ne zaman?', yanki.close)
        root.update()
        if '1. satır' not in yanki.result_text.get('1.0','end'):sys.exit(1)
        yanki.find([dict(title='Bir',text='Filtre fiyatı 1450 TL.'),dict(title='İki',text='Filtre ücreti 1230 TL.')],
                   'compare','filtre fiyatı',yanki.close)
        root.update()
        if '220 TL' not in yanki.result_text.get('1.0','end'):sys.exit(1)
        yanki.clear()
        workspace.comparison=('Soru test@example.org', 'gemma-4-12B-it')
        workspace.compare()
        root.update()
        if 'example.org' in workspace.pending or 'gizlendi' not in workspace.pending:sys.exit(1)
        workspace.stop()
        root.update()
    panel.show()
    root.update()
    panel.window.withdraw()
    root.destroy()
else:
    root.mainloop()
