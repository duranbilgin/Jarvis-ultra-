from io import BytesIO
from PIL import ImageGrab, Image
from assistant import chat


def frame():
    image = ImageGrab.grab()
    image.thumbnail((1280, 720), Image.Resampling.BILINEAR)
    if image.mode != "RGB":
        image = image.convert("RGB")
    for quality in (65, 40, 25):
        buffer = BytesIO()
        image.save(buffer, format='JPEG', quality=quality)
        if buffer.tell() <= 270000:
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
