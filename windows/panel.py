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
                    self.session = None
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
        self.code.set('Bağlantı kapalı')
