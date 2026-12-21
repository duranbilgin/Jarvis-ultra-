"""Thin binding to the same offline intent, reasoning and retrieval engine as Android."""
from functools import lru_cache
import ctypes
import json
from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parents[1]
if getattr(sys, 'frozen', False):
    HOME = Path(sys._MEIPASS)
    MODEL, LIBRARY = HOME/'yanki.nlp', HOME/'yanki.dll'
else:
    MODEL = ROOT/'android/app/src/main/assets/yanki.nlp'
    LIBRARY = ROOT/'build/native'/('Release/yanki.dll' if sys.platform=='win32' else 'libyanki.so')


@lru_cache(maxsize=1)
def load():
    lib = ctypes.CDLL(str(LIBRARY))
    lib.yanki_init.argtypes = [ctypes.c_char_p,ctypes.c_size_t]
    lib.yanki_init.restype = ctypes.c_int
    lib.yanki_request.argtypes = [ctypes.c_char_p,ctypes.c_size_t,ctypes.c_void_p,ctypes.c_size_t]
    lib.yanki_request.restype = ctypes.c_int
    weights = MODEL.read_bytes()
    if not lib.yanki_init(weights, len(weights)):
        raise ValueError('Model okunamadı.')
    return lib


def query(op, text='', **params):
    data = json.dumps(dict(op=op,text=text,**params), ensure_ascii=False,allow_nan=False).encode('utf-8')
    out = ctypes.create_string_buffer(1024*1024)
    n = load().yanki_request(data,len(data),out,len(out))
    if not n:
        raise ValueError('İstek işlenemedi.')
    return json.loads(out[:n])
