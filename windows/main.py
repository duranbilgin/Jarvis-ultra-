import tkinter as tk
from tkinter import ttk
import subprocess
import threading

root=tk.Tk()
root.title('JARVIS ULTRA')
root.geometry('720x480')
root.configure(bg='#071522')
status=tk.StringVar(value='Sistem hazır')
tk.Label(root,text='J A R V I S  U L T R A',fg='#55dfff',bg='#071522',font=('Segoe UI',24)).pack(pady=40)
tk.Label(root,textvariable=status,fg='white',bg='#071522').pack(pady=20)
def speak():
    status.set('Sesli yanıt deneniyor')
    def worker():
        try:
            subprocess.run(['powershell.exe','-NoProfile','-Command',"Add-Type -AssemblyName System.Speech; $s=New-Object System.Speech.Synthesis.SpeechSynthesizer; $s.Speak('Merhaba, sistem hazır.')"],check=True,creationflags=0x08000000)
        except Exception:
            pass
    threading.Thread(target=worker,daemon=True).start()
ttk.Button(root,text='Ses testi',command=speak).pack(pady=10)
root.mainloop()
