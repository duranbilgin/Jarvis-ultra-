from io import BytesIO
from PIL import ImageGrab, Image
from assistant import chat


SIZES = {480:854,720:1280,1080:1920,1440:2560,2160:3840}


def frame(height=720):
    width=SIZES[height]
    image = ImageGrab.grab()
    image.thumbnail((width, height), Image.Resampling.BILINEAR)
    if image.mode != "RGB":
        image = image.convert("RGB")
    for quality in (65, 40, 25):
        buffer = BytesIO()
        image.save(buffer, format='JPEG', quality=quality)
        if buffer.tell() <= (270000 if height<=720 else 2050000):
            return buffer.getvalue()
    image.thumbnail((854,480))
    buffer=BytesIO()
    image.save(buffer,format='JPEG',quality=35)
    return buffer.getvalue()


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
