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
        for op, label in [('frame','Ana ekranı telefonla paylaş'), ('chat','PC modelini telefona aç')]:
            flag = tk.BooleanVar()
            self.flags[op] = flag
            ttk.Checkbutton(permissions, text=label, variable=flag,
                            command=lambda action=op: self.toggle(action)).pack(side='left')
        self.indicator = tk.Label(permissions, fg='white', bg='#922c28')
        self.indicator.pack(side='right')

    def toggle(self, op):
        flag = self.flags[op]
        if not self.session or not self.session.grant(op, flag.get()):
            flag.set(False)
            messagebox.showwarning('İzin', 'Önce telefonu eşleştirin.')
        self.indicator.config(text=' EKRAN PAYLAŞIMI AÇIK ' if self.flags['frame'].get() else '')

    def start(self):
        if self.session:
            return
        ip = simpledialog.askstring('Telefonum', 'Güvenilir ağdaki PC IPv4 adresi\nEşleşen telefon 15 dakika boyunca Word belgesi oluşturup alabilir.')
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
