import tkinter as tk
from tkinter import ttk, simpledialog, messagebox
import bridge


class Panel:
    def __init__(self, root):
        self.root = root
        self.session = None
        row = ttk.Frame(root)
        row.pack(fill='x', padx=24)
        self.code = tk.StringVar(value='Bağlantı kapalı')
        ttk.Button(row, text='Telefonum', command=self.start).pack(side='left')
        ttk.Entry(row, textvariable=self.code, state='readonly').pack(side='left', fill='x', expand=True)
        ttk.Button(row, text='Telefonda ayarları iste', command=self.request).pack(side='left')
        ttk.Button(row, text='Bağlantıyı kes', command=self.stop).pack(side='left')

        permissions = ttk.Frame(root)
        permissions.pack(fill='x', padx=24)
        self.flags = {}
        for op, label in [('frame','Ana ekranı telefonla paylaş'), ('chat','PC modeli'), ('pad','Ortak notu oku/yaz')]:
            flag = tk.BooleanVar()
            self.flags[op] = flag
            ttk.Checkbutton(permissions, text=label, variable=flag,
                            command=lambda action=op: self.toggle(action)).pack(side='left')
        ttk.Button(permissions, text='Ortak not', command=self.edit_pad).pack(side='left')
        self.indicator = tk.Label(permissions, fg='white', bg='#922c28')
        self.indicator.pack(side='right')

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
        if not self.session or not self.session.grant(op, flag.get()):
            flag.set(False)
            messagebox.showwarning('İzin', 'Önce telefonu eşleştirin.')
        self.indicator.config(text=' EKRAN PAYLAŞIMI AÇIK ' if self.flags['frame'].get() else '')

    def start(self):
        if self.session:
            return
        ip = simpledialog.askstring('Telefonum', 'Güvenilir ağdaki PC IPv4 adresi\nEşleşen telefon 15 dakika boyunca Word, Excel, PDF ve sunum dosyaları oluşturup alabilir.')
        if not ip:
            return
        session = bridge.Session()
        def update(text):
            if self.session is session:
                self.code.set(text)
                if text == 'Kapalı':
                    self.stop()
        try:
            bridge.listen(ip.strip(), session, lambda text: self.root.after(0, update, text))
        except (OSError, ValueError):
            messagebox.showerror('Bağlantı', 'Yerel IPv4 adresini ve 47821 portunu kontrol edin.')
            return
        self.session = session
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
