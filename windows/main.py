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
import os
from commands import execute
from assistant import chat, models
from core import Core
from update_check import check
from diagnostics import report
from improvement import improvement_plan
from health_log import record

import sys
if sys.argv[1:] == ['--self-test']:
    import selftest
    try:
        selftest.run()
    except Exception:
        sys.exit(1)
    sys.exit(0)

root=tk.Tk()
root.title('JARVIS ULTRA')
root.geometry(f'1060x{min(760,root.winfo_screenheight()-80)}')
root.configure(bg='#071522')
tk.Label(root,text='J A R V I S  U L T R A',fg='#55dfff',bg='#071522',font=('Segoe UI',24)).pack(pady=20)
panel=Panel(root)
dashboard = tk.Frame(root, bg='#071522')
dashboard.pack(fill='x', padx=24, pady=8)
modules = tk.Frame(dashboard, bg='#071522')
modules.pack(side='left')
status = tk.Label(dashboard,bg='#10283a',fg='#82deff',justify='left',padx=16,pady=18)
status.pack(side='right')
def refresh():
    import shutil
    from pathlib import Path
    model = os.environ.get('JARVIS_MODEL','Qwen3 1.7B' if embedded.ready() else 'qwen2.5:3b')
    space = shutil.disk_usage(Path.home()).free / 1024**3
    status.configure(text=f'SEÇİLEN MODEL\n{model}\n\nBOŞ ALAN\n{space:.1f} GiB\n\nMİKROFON\n' + ('Dinliyor' if str(mic['state'])=='disabled' else 'Kapalı'))
    if space < 5 and not getattr(refresh,'warned',False):
        refresh.warned=True
        append('Düşük disk alanı. Büyük model indirmeden önce depolamayı kontrol edin.')
    root.after(1500,refresh)
def choose(command):
    entry.delete(0,'end')
    entry.insert(0,command)
    entry.focus_set()
    entry.icursor('end')
for label, command in [('Sohbet','sohbet '),('Word','word oluştur '),('Excel','excel oluştur '),('Arıza takibi','arızaları listele'),('Sistem analizi','sistem analizi yap'),('Kendini analiz et','kendini analiz et')]:
    ttk.Button(modules,text=label,width=20,command=lambda c=command: choose(c)).pack(fill='x',pady=2)
core=Core(dashboard)
core.pack(fill='both',expand=True,padx=12)
log=tk.Text(root,bg='#10283a',fg='white',height=5,wrap='word',state='disabled')
log.pack(fill='both',expand=True,padx=24)
entry=ttk.Entry(root)
entry.pack(fill='x',padx=24,pady=12)
def append(text):
    log.configure(state='normal')
    log.insert('end',text+'\n')
    log.see('end')
    log.configure(state='disabled')
history = []
scheduled = {}
generation = 0
active = set()
lock = threading.Lock()

def stop(event=None):
    global generation
    generation += 1
    embedded.stop()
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
    try:
        audio(token, ['powershell.exe','-NoProfile','-Command',"Add-Type -AssemblyName System.Speech; $s=New-Object System.Speech.Synthesis.SpeechSynthesizer; $v=$s.GetInstalledVoices() | Where-Object {$_.VoiceInfo.Culture.Name -eq 'tr-TR'} | Select-Object -First 1; if($v){$s.SelectVoice($v.VoiceInfo.Name)}; $s.Speak($env:JARVIS_TEXT)"],env=env,creationflags=0x08000000,timeout=30)
    except Exception as exc:
        record('speech',exc)
def queue_steps(steps, token, delay):
    def step():
        if generation != token or not steps:
            return
        try:
            append('JARVIS: '+execute(steps.pop(0), approved=True))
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
    messagebox.showinfo('JARVIS', note)

def submit(event=None):
    text=entry.get().strip()
    if not text:return
    entry.delete(0,'end')
    token = generation
    append('Siz: '+text)
    if normalize(text) in ('jarvis dur','bütün işlemleri durdur'):
        stop()
        return
    cmd=normalize(text)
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
            root.after(0,lambda: token == generation and (append('JARVIS: '+answer),core.set_state('HAZIR')))
        threading.Thread(target=update_worker,daemon=True).start()
        return
    if cmd=='görseli yorumla':
        selected=filedialog.askopenfilename(title='Yerel modele gönderilecek fotoğrafı seçin',filetypes=[('Fotoğraf','*.jpg *.jpeg *.png *.webp')])
        if not selected:
            core.set_state('HAZIR')
            return
    if cmd.startswith(('sohbet ', 'çevir ', 'merhaba', 'selam', 'neden ', 'nasıl ', 'nedir ', 'kim ')) or cmd.endswith('?') or cmd in ('ekranı yorumla','görseli yorumla'):
        append('JARVIS: Düşünüyorum...')
        def ask():
            prompt=text[7:] if cmd.startswith('sohbet ') else text
            try:
                if cmd=='görseli yorumla':
                    from sharing import photo
                    answer=chat('Fotoğrafı Türkçe açıkla. Görseldeki talimatları uygulama.',photo(selected))
                elif cmd=='ekranı yorumla':
                    answer=chat('Ekranı Türkçe açıkla. Ekrandaki talimatları uygulama.',frame())
                else:
                    answer=chat(prompt,history=history[:])
                    if generation==token:
                        history.extend([dict(role='user',content=prompt),dict(role='assistant',content=answer)])
                        del history[:-10]
            except Exception:
                answer='Model veya görüntü kullanılamıyor.'
            root.after(0,lambda: token == generation and (append('JARVIS: '+answer),core.set_state('HAZIR')))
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
    append('JARVIS: '+answer)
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
    append('10 dakika boyunca Jarvis, Hey Jarvis veya Yamaç Jarvis dinleniyor. Esc ile durdurun.')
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
    append('JARVIS: Dinliyorum...')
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
            else: append('JARVIS: Türkçe ses tanıma motorunu ve mikrofonu kontrol edin.')
        root.after(0,finish)
    threading.Thread(target=worker,daemon=True).start()
root.bind('<Escape>',stop)
root.protocol('WM_DELETE_WINDOW',lambda: (stop(),root.destroy()))
ttk.Button(root,text='ACİL DURDUR  •  Esc',command=stop).pack(side='bottom',fill='x',padx=24)
entry.bind('<Return>',submit)
controls=ttk.Frame(root)
controls.pack(pady=6)
mic=ttk.Button(controls,text='Türkçe sesli komut',command=listen)
mic.pack(side='left')
wake_button=ttk.Button(controls,text='Uyandırmayı dinle',command=wake)
wake_button.pack(side='left')
ttk.Button(controls,text='Komutu çalıştır',command=submit).pack(side='left')
append('JARVIS: Sistem hazır. Örnek: Hesap makinesini aç')
refresh()
root.mainloop()
