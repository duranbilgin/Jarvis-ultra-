"""Embedded tools for text, photos and screenshots. No network access."""
from io import BytesIO
import json
from pathlib import Path
import re
import sys
import threading

BUNDLE=Path(getattr(sys,'_MEIPASS',Path(__file__).resolve().parent))
TRANSLATION=BUNDLE/'translation'
VISION=BUNDLE/'vision'
if not getattr(sys,'frozen',False):
    TRANSLATION=BUNDLE.parent/'android/app/src/main/assets/translation'
    VISION=BUNDLE.parent/'native/vision'
_SCRIPTS=('setup.js','runtime/translator-worker.js','wasm.js','runtime/bergamot-translator-worker.js','run.js')
_LOCK=threading.Lock()


def parse_translation(text):
    match=re.fullmatch(r"(?:(?:şunu )?([tiİ][^\s]+)\s+[çc]evir|[çc]evir\s+([tiİ][^\s]+))\s*[:：]?\s+(.+)",text.strip(),re.I|re.S)
    if not match:return None
    from people import key
    direction={'turkceye':'entr','ingilizceye':'tren'}.get(key(match[1] or match[2]))
    return (direction,match[3].strip()) if direction else None


def translate(pair,text):
    if pair not in ('entr','tren') or not text.strip() or len(text)>4000:raise ValueError('translation')
    from py_mini_racer import MiniRacer
    files={'wasm':'bergamot-translator-worker.wasm','lex':f'lex.50.50.{pair}.s2t.bin',
           'model':f'model.{pair}.intgemm.alphas.bin','vocab':f'vocab.{pair}.spm'}
    script='\n;\n'.join((TRANSLATION/name).read_text(encoding='utf-8') for name in _SCRIPTS)
    # No source interpolation of user text. V8 receives an array buffer just as Android does.
    with _LOCK,MiniRacer() as js:
        js.eval('const blobs={}; const android={consumeNamedDataAsArrayBuffer:async key=>blobs[key]};')
        for key in ('input',*files):
            data=text.encode('utf-16le') if key=='input' else (TRANSLATION/'runtime'/files[key]).read_bytes()
            view=js.eval(f'blobs.{key}=new ArrayBuffer({len(data)})')
            view[:]=data
            del view
        js.eval('"use strict";\n'+script,timeout_sec=15)
        language=json.dumps({'from':pair[:2],'to':pair[2:]})
        result=js.eval('translateOnDevice('+language+')',timeout_sec=12).get(timeout=35)
        if not isinstance(result,str) or not result.strip() or len(result)>16000:raise ValueError('response')
        return result.strip()


def extract(image):
    import tesserocr
    from PIL import Image,ImageOps
    if image.width*image.height>40_000_000:raise ValueError('image')
    with _LOCK:
        image.thumbnail((2400,2400),Image.Resampling.LANCZOS)
        pixels=ImageOps.exif_transpose(image).convert('L')
        if pixels.resize((1,1)).getpixel((0,0))<115:
            pixels=ImageOps.invert(pixels)
        with tesserocr.PyTessBaseAPI(path=str(VISION),lang='tur+eng',psm=tesserocr.PSM.AUTO) as ocr:
            ocr.SetImage(pixels)
            value=ocr.GetUTF8Text().strip()
            if not value:
                ocr.SetPageSegMode(tesserocr.PSM.SINGLE_BLOCK)
                ocr.SetImage(pixels)
                value=ocr.GetUTF8Text().strip()
        return value[:4000]


def read_image(source):
    from PIL import Image
    with Image.open(BytesIO(source) if isinstance(source,bytes) else source) as image:
        return extract(image)


def read_screen():
    from PIL import ImageGrab
    with ImageGrab.grab() as screen:
        return extract(screen)
