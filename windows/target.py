"""Bind a delayed shortcut to a specific visible window before sending it."""
from tkinter import messagebox
import os


def identify():
    import win32gui
    import win32process
    handle = win32gui.GetForegroundWindow()
    if not handle or not win32gui.IsWindowVisible(handle):
        return None
    _, process = win32process.GetWindowThreadProcessId(handle)
    title = win32gui.GetWindowText(handle)
    if not title or process == os.getpid():
        return None
    return handle, process, title


def confirm(root, command, valid, run, report):
    try:
        import win32gui
        target = identify()
        if not target:
            report('Hedef pencere bulunamadı. İşlem iptal edildi.')
            return
        if not messagebox.askyesno('Hedefi doğrula', command+' → '+target[2]+
                                   '\nAynı pencereye dönün. Başka bir pencerede işlem yapılmayacak.',
                                   parent=root, default='no') or not valid():
            return
        try:
            win32gui.SetForegroundWindow(target[0])
        except Exception:
            pass

        def dispatch():
            if not valid():
                return
            try:
                if identify() != target:
                    report('Hedef pencere değişti. İstek iptal edildi.')
                    return
                if command in ('sol tık','sağ tık'):
                    under = win32gui.WindowFromPoint(win32gui.GetCursorPos())
                    if under != target[0] and not win32gui.IsChild(target[0],under):
                        report('İmleç hedef pencerenin dışında. Tıklama iptal edildi.')
                        return
                run()
            except Exception:
                report('Hedef doğrulanamadı.')
        root.after(1500,dispatch)
    except Exception:
        report('Hedef belirlenemedi.')
