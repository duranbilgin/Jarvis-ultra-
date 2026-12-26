from io import BytesIO
from PIL import ImageGrab, Image
from assistant import chat


SIZES = {480:854,720:1280,1080:1920,1440:2560,2160:3840}


def extra_monitors():
    import win32api
    result={}
    for handle,_,_ in win32api.EnumDisplayMonitors():
        info=win32api.GetMonitorInfo(handle)
        if not info["Flags"] & 1:
            result[info["Device"]]=tuple(info["Monitor"])
    return result


def frame(height=720,monitor=None):
    width=SIZES[height]
    if monitor is None:
        image=ImageGrab.grab()
    else:
        name,bounds=monitor
        if extra_monitors().get(name)!=bounds:
            raise ValueError("Display changed")
        image=ImageGrab.grab(all_screens=True,bbox=bounds)
    # Area-average whole pixel blocks before the final fractional resize. This
    # avoids an extra high-resolution filtering pass for 4K -> 1080p and 720p.
    image.thumbnail((width, height), Image.Resampling.BILINEAR, reducing_gap=1.0)
    if image.mode != "RGB":
        image = image.convert("RGB")
    limit=270000 if height<=720 else 2050000
    for candidate in sorted(SIZES,reverse=True):
        if candidate>height:
            continue
        if candidate<height:
            image.thumbnail((SIZES[candidate],candidate),Image.Resampling.BILINEAR)
        for quality in (65,40,25):
            buffer=BytesIO()
            image.save(buffer,format='JPEG',quality=quality)
            if buffer.tell()<=limit:
                return buffer.getvalue()
    raise ValueError('frame too large')


def answer(text):
    if not isinstance(text, str) or not 0 < len(text.strip()) <= 4000:
        raise ValueError('message length')
    return chat(text)[:12000]


def photo(path):
    from PIL import Image, ImageOps
    with Image.open(path) as source:
        if source.width * source.height > 40000000:
            raise ValueError('image too large')
        source.thumbnail((1280,1280))
        image = ImageOps.exif_transpose(source).convert('RGB')
        buffer=BytesIO()
        image.save(buffer,format='JPEG',quality=85)
        return buffer.getvalue()
