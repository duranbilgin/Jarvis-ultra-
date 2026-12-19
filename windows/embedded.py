"""CPU-only text generation. Weights are separate to avoid unzipping 1 GiB at each launch."""
import ctypes
import hashlib
import os
from pathlib import Path
import sys
import threading

DIGEST='b139949c5bd74937ad8ed8c8cf3d9ffb1e99c866c823204dc42c0d91fa181897'
folder=Path(sys.executable).parent if getattr(sys,'frozen',False) else Path(__file__).resolve().parents[1]/'native'
weights=folder/'qwen.gguf'
# An existing full installation can continue serving explicitly local requests.
if getattr(sys,'frozen',False) and not weights.is_file() and os.environ.get('LOCALAPPDATA'):
    legacy=Path(os.environ['LOCALAPPDATA'])/'JarvisUltraApp'/'qwen.gguf'
    if legacy.is_file():weights=legacy
library=Path(getattr(sys,'_MEIPASS',folder))/'jarvis.dll'
lock=threading.Lock()
engine=None
verified=None


def ready():
    return weights.is_file() and library.is_file()


def stop():
    if engine is not None:
        engine.jarvis_stop()


_Preview=ctypes.CFUNCTYPE(ctypes.c_bool,ctypes.c_void_p,ctypes.c_void_p,ctypes.c_int)


def answer(text,history=(),preview=None):
    global engine,verified
    if not ready():
        raise FileNotFoundError('Offline model unavailable')
    with lock:
        if engine is None:
            dll=ctypes.CDLL(str(library))
            dll.jarvis_answer.argtypes=[ctypes.c_char_p,ctypes.c_char_p,ctypes.c_void_p,ctypes.c_int,ctypes.c_int]
            dll.jarvis_answer.restype=ctypes.c_int
            dll.jarvis_stream.argtypes=[*dll.jarvis_answer.argtypes,_Preview]
            dll.jarvis_stream.restype=ctypes.c_int
            dll.jarvis_stop.restype=None
            engine=dll
        ticket=engine.jarvis_epoch()
        stamp=weights.stat().st_mtime_ns
        if stamp!=verified:
            with weights.open('rb') as data:
                if hashlib.file_digest(data,'sha256').hexdigest()!=DIGEST:
                    return 'Yerel model doğrulanamadı. Özgün qwen.gguf dosyasını geri yükleyin.'
            verified=stamp
        def clean(value):
            return value.replace('<|','').replace('\x00','')
        prompt='<|im_start|>system\nYou are a helpful multilingual assistant. Answer briefly in Turkish.<|im_end|>\n'
        for item in history[-2:]:
            if item['role'] in ('user','assistant'):
                prompt+=f"<|im_start|>{item['role']}\n{clean(item['content'])[:180]}<|im_end|>\n"
        prompt+='<|im_start|>user\n'+clean(text)+' /no_think<|im_end|>\n<|im_start|>assistant\n<think>\n\n</think>\n\n'
        output=ctypes.create_string_buffer(16384)
        args=str(weights).encode(),prompt.encode(),output,len(output),ticket
        if preview is None:
            n=engine.jarvis_answer(*args)
        else:
            @_Preview
            def emit(_,data,size):
                try:
                    # A token can stop halfway through a UTF-8 character.
                    part=ctypes.string_at(data,size).decode('utf-8','ignore')
                    return not part or preview(part) is not False
                except Exception:
                    return False
            n=engine.jarvis_stream(*args,emit)
        if n==-3:
            return 'Soru bağlam sınırını aşıyor. Lütfen kısaltın.'
        if n<=0:
            return 'Yanıt alınamadı veya işlem durduruldu.'
        return output.raw[:n].decode(errors='replace').strip()
