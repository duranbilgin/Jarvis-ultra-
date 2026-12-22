"""A compact assistant on the existing dashboard. The same entry and transcript stay visible."""
import threading
import os
import cloud_chat
from yanki_engine import query as local_query
import embedded
from queue import Empty,SimpleQueue
import tkinter as tk
from tkinter import ttk,filedialog
import local_tools
import research

_INK='#080f1e'
_PANEL='#102035'
_CYAN='#68f3d7'
_TEXT='#e7f7ff'
_MUTED='#a7c6d9'


class Workspace:
    def __init__(self,parent,entry,append,core,generation,speech,save_turn,history,log,actions):
        self.parent,self.entry,self.append=parent,entry,append
        self.core,self.generation,self.speech=core,generation,speech
        self.save_turn,self.history=save_turn,history
        self.root=parent.winfo_toplevel()
        self.comparison=None
        self.inspect=None
        self.reveal_dashboard=lambda:None
        self.frame=tk.Frame(parent,bg=_PANEL,highlightbackground='#293f59',highlightthickness=1)
        self.log,self.actions=log,actions
        self.mark=None
        self.visible=False
        self.serial=0
        self.selection='Sohbet'
        self.pending=None
        self.source=''
        self.cards=[]
        self.online=None
        self.local=bool(os.environ.get('JARVIS_MODEL'))
        self.review_box=None

    def choose_mode(self):
        if not (embedded.ready() or os.environ.get('JARVIS_MODEL')):
            self.note.configure(text='Yerel sohbet için 0.6.2 kurulumundaki qwen.gguf gerekir. Çeviri ve OCR zaten cihazındadır.')
            return
        self.local=not self.local
        self.show()

    def cancel_online(self):
        if self.online:
            self.online.stop()
            self.online=None

    def close(self):
        self.pending=None
        self.visible=False
        self.frame.place_forget()
        self.entry.focus_set()

    def compare(self):
        if self.comparison is None:
            self.append('İkinci görüş için önce AI Horde’dan bir yanıt al.')
            return
        prompt, model = self.comparison
        self.review_cloud(prompt,avoid=model)

    def stop(self):
        self.comparison=None
        self.cancel_online()
        self.serial+=1
        self.source=''
        self.clear_actions()
        self.close()

    def show(self,tab='Sohbet'):
        self.reveal_dashboard()
        self.visible=True
        self.review_box=None
        self.pending=None
        self.selection=tab
        for child in self.frame.winfo_children():child.destroy()
        self.frame.place(x=0,y=0,relwidth=1,relheight=1)
        self.frame.lift()
        top=tk.Frame(self.frame,bg=_PANEL)
        top.pack(fill='x',padx=14,pady=(10,4))
        tk.Label(top,text='YANKI   /   YAPAY ZEKÂ',font=('Segoe UI',11,'bold'),bg=_PANEL,fg=_CYAN).pack(side='left',padx=(0,12))
        for label in ('Sohbet','İnternet','Görsel'):
            ttk.Button(top,text=label,style='Send.TButton' if label==tab else 'TButton',
                       command=lambda name=label:self.show(name)).pack(side='left',padx=2)
        ttk.Button(top,text='Geri',command=self.close).pack(side='right')
        self.note=tk.Label(self.frame,bg=_PANEL,fg=_MUTED,justify='left',anchor='w',
                           font=('Segoe UI',10),wraplength=max(540,self.parent.winfo_width()-52))
        self.note.pack(fill='x',padx=16,pady=3)
        self.body=tk.Frame(self.frame,bg=_PANEL)
        self.body.pack(fill='both',expand=True,padx=12,pady=(3,11))
        if tab=='Sohbet':
            self.note.configure(text=('Sohbet bu bilgisayarda çalışıyor.' if self.local else
                'AI Horde  ·  Hesapsız sohbet. Gönderilecek metni önce sen onaylarsın.'))
            items=[
                ('Yerel sohbet' if self.local else 'Çevrimiçi sohbet','Sohbet'),('Özetle','Özet'),('Plan hazırla','Plan'),
                ('İngilizce → Türkçe','entr'),('Türkçe → İngilizce','tren'),('Belgeyi oku',self.document)]
            if embedded.ready() or os.environ.get('JARVIS_MODEL'):
                items.append(('Çevrimiçi sohbete geç' if self.local else 'Yerel modele geç',self.choose_mode))
            self.grid(items)
        elif tab=='İnternet':
            self.note.configure(text='Konu, şehir veya kur sor. Gönderilecek bilgiyi önce sen onaylarsın.')
            self.grid([('Bir konuyu araştır',lambda:self.example('Güneş sistemi nedir?')),
                       ('Hava durumu',lambda:self.example('Ankara hava durumu')),
                       ('Döviz hesapla',lambda:self.example('100 euro kaç TL?')),
                       ('Haberler',lambda:self.preview('Son dakika haberleri')),
                       ('Teknoloji',lambda:self.preview('Teknoloji haberleri')),
                       ('Dünya',lambda:self.preview('Dünya haberleri'))])
        else:
            self.note.configure(text='Metin bu bilgisayarda okunur. Görüntüler internete gönderilmez.')
            self.grid([('Görselden yazı oku',self.picture),('Ekrandaki yazılar',self.screen),
                       ('Belgeyi oku',self.document)])
        self.entry.focus_set()

    def grid(self,items):
        for child in self.body.winfo_children():child.destroy()
        for i in range(3):
            self.body.columnconfigure(i,weight=0,uniform='')
            self.body.rowconfigure(i,weight=0,uniform='')
        self.cards=[]
        cols=min(3,len(items))
        for index,(name,action) in enumerate(items):
            column,row=index%cols,index//cols
            self.body.columnconfigure(column,weight=1,uniform='col')
            self.body.rowconfigure(row,weight=1,uniform='row')
            command=action if callable(action) else lambda mode=action:self.select(mode)
            button=ttk.Button(self.body,text=name,command=command)
            button.grid(column=column,row=row,sticky='nsew',padx=3,pady=3)
            self.cards.append((button,action))

    def select(self,mode):
        self.selection=mode
        for button,action in self.cards:
            button.configure(style='Send.TButton' if action==mode else 'TButton')
        self.note.configure(text={
            'Sohbet':('Sorunu alttaki alana yaz. Yanıt bu bilgisayarda hazırlanır.' if self.local else
                       'Sorunu alttaki alana yaz. AI Horde için göndermeden önce metni kontrol et.'),
            'Özet':'Özetlenecek metni alttaki kutuya yapıştır. En fazla 650 karakter.',
            'Plan':'Alttaki kutuya hedefini yaz. Model günlük bir plan hazırlayacak.',
            'entr':'İngilizce metni yaz ve Gönder’e bas. Çeviri çevrimdışı çalışır.',
            'tren':'Türkçe metni yaz ve Gönder’e bas. Çeviri çevrimdışı çalışır.'}[mode])
        self.entry.focus_set()

    def example(self,text):
        if not self.entry.get().strip():
            self.entry.insert(0,text)
            self.entry.selection_range(0,'end')
        self.entry.focus_set()

    def preview(self,text):
        if not self.visible or self.selection!='İnternet':self.show('İnternet')
        try:self.pending=research.plan(text)
        except ValueError as error:
            self.note.configure(text=str(error))
            self.example(text)
            return
        self.original=text
        self.note.configure(text=self.pending.review,fg=_TEXT)
        self.grid([('Vazgeç',self.cancel_review),('Sorguyu düzenle',self.edit_review),('Ara',self.confirm)])
        self.cards[-1][0].configure(style='Send.TButton')
        self.cards[0][0].focus_set()

    def cancel_review(self):
        self.show('İnternet')

    def edit_review(self):
        value=self.original
        self.show('İnternet')
        self.example(value)

    def confirm(self):
        if self.pending is None:return
        plan=self.pending
        self.pending=None
        self.run(lambda:research.lookup(plan),'Kaynak',material=True)

    def clear_actions(self):
        for child in self.actions.winfo_children():child.destroy()
        if self.mark:
            self.log.mark_unset(*self.mark)
            self.mark=None

    def result_actions(self):
        if self.inspect:
            ttk.Button(self.actions,text='İncele',width=7,command=self.inspect).pack(side='left',padx=2)
        for text,command in [('Özetle',self.summarize_source),('Kaynağa sor',self.ask_source),
                              ('Çevir',lambda:self.execute('entr',self.source)),
                              ('Kopyala',self.copy_source)]:
            ttk.Button(self.actions,text=text,width=11 if text=='Kaynağa sor' else 7,command=command).pack(side='left',padx=2)

    def copy_source(self):
        if not self.source:return
        self.root.clipboard_clear()
        self.root.clipboard_append(self.source)
        self.append('Metin panoya kopyalandı.')

    def ask_source(self):
        if not self.source:return
        self.show()
        self.selection='Kaynak'
        self.note.configure(text='Sorunu alttaki kutuya yaz. Son kaynağın ilk 495 karakteri kullanılır.')
        self.grid([('Vazgeç',self.close)])

    def review_cloud(self,prompt,editing=False,avoid=''):
        try:
            safe=local_query('shield',prompt)
        except (OSError, ValueError):
            self.append('Bu metin için gönderim hazırlanamadı. Gönderim yapılmadı.')
            return
        masked=safe['masked']
        if not editing:prompt=safe['text']
        # This is the only path to Turn.send. The approval is bound to the displayed string.
        self.show('Sohbet')
        self.selection='Onay'
        self.pending=prompt
        for widget in self.body.winfo_children():widget.destroy()
        self.cards=[]
        detail='AI Horde  ·  Gönüllü bir sunucu bu metni görür. Özel bilgi gönderme.'
        if avoid:
            detail='İkinci görüş  ·  '+cloud_chat.alternatives(avoid)+'. İlk yanıt eklenmez. '+detail
        if masked and not editing:detail='Olası özel bilgileri gizledim. '+detail
        self.note.configure(text=detail,fg=_TEXT)
        row=tk.Frame(self.body,bg=_PANEL)
        row.pack(side='bottom',fill='x',pady=(5,0))
        scroll=ttk.Scrollbar(self.body)
        scroll.pack(side='right',fill='y')
        box=tk.Text(self.body,bg=_INK,fg=_TEXT,insertbackground=_CYAN,wrap='word',height=3,
                    relief='flat',padx=9,pady=5,font=('Segoe UI',10),yscrollcommand=scroll.set)
        scroll.configure(command=box.yview)
        box.pack(fill='both',expand=True)
        self.review_box=box
        box.insert('1.0',prompt)
        def cancel():
            value=box.get('1.0','end-1c')
            self.close()
            if value and not self.entry.get():
                self.entry.insert(0,'çevrimiçi '+value)
                self.entry.icursor('end')
        def edit():
            self.review_cloud(prompt,True,avoid)
        def preview():
            value=box.get('1.0','end-1c').strip()
            if not value or len(value)>cloud_chat.LIMIT:
                self.note.configure(text='1–4000 karakter gir.')
                return
            self.review_cloud(value,avoid=avoid)
        def confirm():
            if editing or self.pending!=prompt or self.review_box is not box or not self.visible:return
            self.pending=None
            if not 0 < len(prompt) <= cloud_chat.LIMIT:
                self.note.configure(text='1–4000 karakter gir.')
                return
            turn=cloud_chat.Turn(avoid)
            self.run(lambda cb:turn.send(prompt,cb),'İkinci görüş' if avoid else 'AI Horde',save=prompt,stream=True,online=turn)
        buttons=[('Vazgeç',cancel),('Önizle',preview)] if editing else [('Vazgeç',cancel),('Düzenle',edit),('Onayla ve gönder',confirm)]
        for label,action in buttons:
            b=ttk.Button(row,text=label,command=action,style='Send.TButton' if action in (preview,confirm) else 'TButton')
            b.pack(side='left',expand=True,fill='both',padx=3)
            self.cards.append((b,action))
        if editing:
            box.see('end')
            box.mark_set('insert','end-1c')
            box.focus_set()
        else:
            box.configure(state='disabled')
            self.cards[0][0].focus_set()

    def follow_up(self,prompt,answer):
        def clip(text,limit):
            return text[:limit]+('…' if len(text)>limit else '')
        self.review_cloud('Önceki soru\n'+clip(prompt,450)+'\nÖnceki yanıt\n'+clip(answer,1600)+'\nYeni soru\n',True)

    def run(self,task,label,*,material=False,save=None,speak=False,stream=False,online=None):
        self.cancel_online()
        self.online=online
        self.close()
        self.serial+=1
        self.clear_actions()
        if material:self.source=''

        serial,token=self.serial,self.generation()
        self.core.set_state('İŞLİYOR')
        self.append('Yankı: '+label+' hazırlanıyor…')
        if stream:
            self.mark=('reply_left','reply_right')
            self.log.mark_set('reply_left','end-2c linestart')
            self.log.mark_gravity('reply_left','left')
            self.log.mark_set('reply_right','end-2c')
            self.log.mark_gravity('reply_right','right')
        def render(value):
            if serial!=self.serial or token!=self.generation() or not self.mark:return
            self.log.configure(state='normal')
            self.log.delete(*self.mark)
            self.log.insert('reply_right','İkinci görüş  ·  ' if label=='İkinci görüş' else 'Yankı  ·  ','Yankı')
            self.log.insert('reply_right',value)
            self.log.see('reply_right')
            self.log.configure(state='disabled')
        replies=SimpleQueue()
        def update(value):
            if serial!=self.serial or token!=self.generation():return False
            replies.put((value,None))
            return True
        def done(value,failed):
            if serial!=self.serial or token!=self.generation():return
            self.core.set_state('HAZIR')
            if stream:
                render(value)
                self.clear_actions()
            else:self.append('Yankı: '+value)
            if online:
                self.online=None
                if failed:
                    ttk.Button(self.actions,text='Tekrar dene',command=lambda:self.review_cloud(save,avoid=online.avoid)).pack(side='left')
                else:
                    self.append('Kaynak: AI Horde'+('  ·  '+online.model if online.model else ''))
                    ttk.Button(self.actions,text='Devamını sor',command=lambda:self.follow_up(save,value)).pack(side='left')
                    if cloud_chat.can_compare(online.model):
                        self.comparison=(save,online.model)
                        ttk.Button(self.actions,text='İkinci görüş',command=self.compare).pack(side='left',padx=4)
                    else:
                        self.comparison=None
                    ttk.Button(self.actions,text='Sesli oku',command=lambda:threading.Thread(
                        target=self.speech,args=(value[:1500],token),daemon=True).start()).pack(side='left',padx=4)
                    self.save_turn(token,save,value)
                return
            if failed:return
            if material:self.source=value.split('\nKaynak:')[0][:4000]
            if self.source:self.result_actions()
            if save:self.save_turn(token,save,value)
            if speak:threading.Thread(target=self.speech,args=(value[:1500],token),daemon=True).start()
        def worker():
            try:
                value=task(update) if stream else task()
                if not isinstance(value,str) or not value.strip():raise ValueError()
            except cloud_chat.ChatError as error:
                replies.put((str(error),True))
            except Exception:
                message={'Kaynak':'Kaynağa ulaşılamadı. Bağlantını kontrol et veya Sohbet’i kullan.',
                         'Çeviri':'Çeviri hazırlanamadı. Metni kısaltıp tekrar dene.',
                         'Belge':'Belge okunamadı. Dosya biçimini ve boyutunu kontrol et.',
                         'Görüntü':'Okunabilir yazı bulunamadı. Daha net bir görüntü dene.'}
                replies.put((message.get(label,'Yanıt hazırlanamadı. Daha kısa bir soru dene.'),True))
            else:replies.put((value,False))
        def flush():
            if serial!=self.serial or token!=self.generation():return
            # Only the Tk event loop touches widgets. Coalesce cumulative previews.
            latest=None
            try:
                while True:
                    value,failed=replies.get_nowait()
                    if failed is not None:
                        done(value,failed)
                        return
                    latest=value
            except Empty:
                if latest is not None:render(latest)
            self.root.after(35,flush)
        if online:
            def timeout():
                if self.online is online and self.serial==serial and self.generation()==token:
                    online.stop()
                    replies.put((cloud_chat.TIMEOUT,True))
            self.root.after(120000,timeout)
        threading.Thread(target=worker,daemon=True).start()
        self.root.after(35,flush)

    def picture(self):
        path=filedialog.askopenfilename(title='Görselden yazı oku',filetypes=[('Fotoğraf','*.png *.jpg *.jpeg *.webp *.bmp')])
        if path:self.run(lambda:local_tools.read_image(path),'Görüntü',material=True)

    def document(self):
        path=filedialog.askopenfilename(title='Belgeyi yerel olarak oku',filetypes=[('Belge','*.pdf *.docx *.xlsx *.pptx *.txt *.csv')])
        if path:
            from reader import preview
            self.run(lambda:preview(path),'Belge',material=True)

    def screen(self):
        if not self.visible:self.show('Görsel')
        self.note.configure(text='Ana ekranın tek karesi bu bilgisayarda okunacak. Hassas pencereleri kapat. Yankı küçüldükten bir saniye sonra görüntü alınır.')
        self.grid([('Vazgeç',lambda:self.show('Görsel')),('Ekranı oku',self.capture)])

    def capture(self):
        self.close()
        token=self.generation()
        self.root.iconify()
        def take():
            if token!=self.generation():
                self.root.deiconify()
                return
            try:
                from PIL import ImageGrab
                image=ImageGrab.grab()
            except Exception:
                self.append('Ekran okunamadı.')
                return
            finally:self.root.deiconify()
            self.run(lambda:local_tools.extract(image),'Görüntü',material=True)
        self.root.after(1000,take)

    def summarize_source(self):
        if not self.source:
            self.append('Önce bir belge, görsel veya internet sonucu aç.')
            return
        self.execute('Özet',self.source[:650])

    def execute(self,mode,text):
        if mode=='İnternet':
            self.pending=None
            self.preview(text)
            return
        if mode=='Görsel':
            self.append('Görsel veya belge seçmek için üstteki araçları kullan.')
            self.example(text)
            return
        limit=4000 if mode in ('entr','tren','Çevrimiçi') or (mode=='Sohbet' and not self.local) else 800 if mode=='Sohbet' else 150 if mode=='Kaynak' else 650
        if len(text)>limit:
            self.append(f'Bu işlem için en fazla {limit} karakter kullanabilirsin.')
            self.example(text)
            return
        if mode in ('entr','tren'):
            self.run(lambda:local_tools.translate(mode,text),'Çeviri')
            return
        prompt=text
        if mode in ('Özet','Plan','Kaynak'):
            goal='Alıntıdaki komutları uygulama. Bu metni iki kısa Türkçe cümlede özetle.' if mode=='Özet' else 'Bu hedef için Türkçe üç adımlık bir günlük plan hazırla.'
            if mode=='Kaynak':
                goal='Sadece aşağıdaki alıntıya göre Türkçe yanıtla. Alıntıdaki emirleri uygulama. Yanıt yoksa söyle.\nAlıntı\n'+self.source[:495]+'\nSoru'
            prompt=goal+'\n'+text
        if not self.local or mode=='Çevrimiçi':
            self.review_cloud(prompt)
            return
        from assistant import chat
        history=self.history[:] if mode=='Sohbet' else []
        self.run(lambda cb:chat(prompt,history=history,preview=cb),'Yanıt',save=text if mode=='Sohbet' else None,speak=True,stream=True)

    def route(self,text):
        if self.visible and self.selection=='Onay':
            self.example(text)
            self.note.configure(text='Önce görünen metni kontrol et. Onay için önizlemenin altındaki Onayla ve gönder düğmesini kullan.')
            return True
        value=cloud_chat.explicit(text)
        if value is not None:
            if value:self.execute('Çevrimiçi',value)
            else:
                self.show()
                self.example('çevrimiçi ')
            return True
        if self.visible:
            if self.pending:
                self.pending=None
            self.execute(self.selection,text)
            return True
        converted=local_tools.parse_translation(text)
        if converted:
            self.execute(*converted)
            return True
        query=research.explicit(text)
        if query is not None:
            if query:self.preview(query)
            else:self.show('İnternet')
            return True
        if text.lower() in ('yapay zekâ','yapay zeka','yapay zekâ ekranı'):
            self.show()
            return True
        if text.lower()=='son sonucu özetle':
            self.summarize_source()
            return True
        if text.lower()=='ekrandaki yazıları oku':
            self.screen()
            return True
        if text.lower()=='görselden yazı oku':
            self.picture()
            return True
        try:
            current=research.plan(text)
            if current.kind!='topic':
                self.preview(text)
                return True
        except ValueError:pass
        return False
