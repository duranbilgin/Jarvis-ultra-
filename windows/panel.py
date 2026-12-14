import tkinter as tk
from tkinter import ttk, simpledialog, messagebox
import bridge


class Panel:
    def __init__(self, root):
        self.root = root
        self.session = None
        self.summary=tk.StringVar(value='Bağlantı kapalı')
        self.window=tk.Toplevel(root)
        self.window.withdraw()
        self.window.title('Telefonum • yerel oturum')
        self.window.geometry('950x230')
        self.window.configure(bg='#06111f')
        self.window.protocol('WM_DELETE_WINDOW',self.window.withdraw)
        row = ttk.Frame(self.window)
        row.pack(fill='x', padx=18, pady=18)
        self.code = tk.StringVar(value='Bağlantı kapalı')
        ttk.Button(row, text='Eşleştir', command=self.start).pack(side='left')
        ttk.Entry(row, textvariable=self.code, state='readonly').pack(side='left', fill='x', expand=True)
        ttk.Button(row, text='Telefonda ayarları iste', command=self.request).pack(side='left')
        ttk.Button(row, text='Bağlantıyı kes', command=self.stop).pack(side='left')

        permissions = ttk.Frame(self.window)
        permissions.pack(fill='x', padx=24)
        self.flags = {}
        for op, label in [('frame','Ana ekranı telefonla paylaş'), ('chat','PC modeli'), ('pad','Ortak notu oku/yaz')]:
            flag = tk.BooleanVar()
            self.flags[op] = flag
            ttk.Checkbutton(permissions, text=label, variable=flag,
                            command=lambda action=op: self.toggle(action)).pack(side='left')
        ttk.Button(permissions, text='Ortak not', command=self.edit_pad).pack(side='left')
        control = self.flags['control'] = tk.BooleanVar()
        ttk.Checkbutton(self.window, text='Fare ve klavyeye izin ver', variable=control,
                        command=lambda: self.toggle('control')).pack(anchor='w', padx=24)
        self.indicator = tk.Label(permissions, fg='white', bg='#922c28')
        self.indicator.pack(side='right')

        tools=ttk.Frame(self.window)
        tools.pack(fill='x',padx=24,pady=5)
        ttk.Button(tools,text='QR göster',command=self.qr).pack(side='left')
        ttk.Button(tools,text='Sunshine • harici yayın',command=self.sunshine).pack(side='left')

    def sunshine(self):
        import webbrowser
        if messagebox.askyesno('Sunshine', 'Harici yayın için Sunshine ve telefonda Moonlight gerekir. Sunshine zaten kuruluysa yerel yönetim panelini açmak ister misiniz?',parent=self.window):
            webbrowser.open('https://localhost:47990')

    def qr(self):
        if not self.session or self.session.paired:
            messagebox.showinfo('QR','Önce yeni bir eşleştirme başlatın.',parent=self.window)
            return
        from PIL import ImageTk
        import qrcode
        window=tk.Toplevel(self.window)
        window.title('Tek kullanımlık • gizli tutun')
        picture=ImageTk.PhotoImage(qrcode.make(self.code.get()).get_image())
        label=tk.Label(window,image=picture)
        label.image=picture
        label.pack()
        session=self.session
        def check():
            if self.session is not session or session.paired:
                window.destroy()
            else:
                window.after(200,check)
        check()

    def show(self):
        self.window.deiconify()
        self.window.lift()

    def refresh_summary(self):
        if self.session is None:
            self.summary.set('Bağlantı kapalı')
        elif self.flags['control'].get():
            self.summary.set('● UZAK KONTROL AÇIK')
        elif self.flags['frame'].get():
            self.summary.set('● EKRAN PAYLAŞIMI AÇIK')
        elif self.session.paired:
            self.summary.set('Telefon eşleşti')
        else:
            self.summary.set('Eşleşme bekleniyor')

    def edit_pad(self):
        from pad import exchange
        try:
            current = exchange()
            editor = tk.Toplevel(self.root)
            editor.title('Ortak not • yalnız izin verdiğiniz telefonla paylaşılır')
            area = tk.Text(editor, width=64, height=14, wrap='word')
            area.pack(fill='both', expand=True)
            area.insert('1.0', current['body'])
            def save_pad():
                value = area.get('1.0', 'end-1c')
                if not value and not messagebox.askyesno('Sil', 'Ortak not silinsin mi?',default='no',parent=editor):
                    return
                try:
                    result = exchange(dict(body=value, version=current['version']))
                except Exception:
                    messagebox.showerror('Kayıt', 'Kayıt başarısız. En fazla 4000 karakter girin.',parent=editor)
                    return
                if result['conflict']:
                    if messagebox.askyesno('Sürüm çakışması','Güncel not:\n'+result['body']+
                                         '\nTaslağı koruyup yeni sürümün üzerine kaydetmeye hazırlansın mı?',parent=editor,default='no'):
                        current.update(result)
                    return
                editor.destroy()
            ttk.Button(editor, text='Kaydet', command=save_pad).pack()
        except Exception:
            messagebox.showerror('Ortak not','Not açılamadı.')

    def toggle(self, op):
        flag = self.flags[op]
        if op == 'frame' and not flag.get():
            self.flags['control'].set(False)
        if op == 'control' and flag.get():
            if not self.flags['frame'].get() or not messagebox.askyesno(
                'Uzak kontrol', 'Eşleşmiş telefon açık uygulamalara yazabilir ve tıklayabilir. Yalnız güvendiğiniz telefona izin verin. Devam edilsin mi?', default='no', parent=self.window):
                flag.set(False)
                return
        if not self.session or not self.session.grant(op, flag.get()):
            flag.set(False)
            messagebox.showwarning('İzin', 'Önce telefonu eşleştirin.')
        self.refresh_summary()
        self.indicator.config(text=' EKRAN PAYLAŞIMI AÇIK ' if self.flags['frame'].get() else '')

    def start(self):
        if self.session:
            return
        ip = simpledialog.askstring('Telefonum', 'PC yerel IPv4 veya Tailscale IPv4 adresi\nEşleşen telefon 15 dakika boyunca Word, Excel, PDF ve sunum dosyaları oluşturup alabilir.')
        if not ip:
            return
        session = bridge.Session()
        def update(text):
            if self.session is session:
                self.code.set(text)
                self.refresh_summary()
                if text == 'Kapalı':
                    self.stop()
        try:
            bridge.listen(ip.strip(), session, lambda text: self.root.after(0, update, text))
        except (OSError, ValueError):
            messagebox.showerror('Bağlantı', 'Yerel IPv4 adresini ve 47821 portunu kontrol edin.')
            return
        self.session = session
        self.refresh_summary()
        self.code.set(ip.strip() + '/' + bridge.encode(session.key))

    def request(self):
        if self.session and self.session.request_settings():
            messagebox.showinfo('İstek', 'Telefonda İstek al seçeneğine dokunun ve işlemi inceleyin.')
        else:
            messagebox.showwarning('İstek', 'Önce telefonu eşleştirin.')

    def stop(self):
        if self.session:
            self.session.close()
            self.session = None
        for flag in self.flags.values():
            flag.set(False)
        self.indicator.config(text='')
        self.code.set('Bağlantı kapalı')
        self.refresh_summary()
