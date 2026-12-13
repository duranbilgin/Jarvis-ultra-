from datetime import datetime
from pathlib import Path
from uuid import uuid4
from io import BytesIO
from zipfile import ZipFile


def document(kind, text):
    if not text.strip() or len(text) > (1000000 if kind == 'xlsx' else 4000):
        raise ValueError("Metin 1–4000 karakter olmalı")
    buf = BytesIO()
    if kind == 'docx':
        from docx import Document
        doc = Document()
        doc.add_heading('Teknik Hizmetler', 0)
        doc.add_paragraph(datetime.now().strftime('%d.%m.%Y %H:%M'))
        doc.add_paragraph(text)
        doc.save(buf)
    elif kind == 'xlsx':
        from openpyxl import Workbook
        book = Workbook()
        sheet = book.active
        for row, line in enumerate(text.split('|'), 1):
            for col, value in enumerate(line.split(';'), 1):
                cell = sheet.cell(row, col)
                cell.value = value.strip()
                cell.data_type = 's'
        book.save(buf)
    elif kind == 'pptx':
        from pptx import Presentation
        slides = Presentation()
        for part in text.split('|'):
            slide = slides.slides.add_slide(slides.slide_layouts[1])
            title, _, body = part.partition(';')
            slide.shapes.title.text = title
            slide.placeholders[1].text = body
        slides.save(buf)
    elif kind == 'pdf':
        from reportlab.pdfgen.canvas import Canvas
        from reportlab.pdfbase import pdfmetrics
        from reportlab.pdfbase.ttfonts import TTFont
        from reportlab.lib.utils import simpleSplit
        import os
        font = Path(os.getenv('WINDIR', 'C:/Windows'))/'Fonts/arial.ttf'
        if os.name != 'nt':
            font = Path('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf')
        pdfmetrics.registerFont(TTFont('TR', str(font)))
        page = Canvas(buf, pagesize=(595, 842))
        y = 790
        for line in simpleSplit(text, 'TR', 12, 495):
            while line:
                n = len(line)
                while pdfmetrics.stringWidth(line[:n], 'TR', 12) > 495:
                    n -= 1
                page.setFont('TR', 12)
                page.drawString(50, y, line[:n])
                line = line[n:]
                y -= 18
                if y < 50:
                    page.showPage()
                    y = 790
        page.save()
        if not buf.getvalue().startswith(b'%PDF'):
            raise IOError
        return buf.getvalue()
    else:
        raise ValueError(kind)
    with ZipFile(buf) as archive:
        if archive.testzip():
            raise IOError
    return buf.getvalue()


def save(kind, text, folder=None):
    folder = folder or Path.home()/'Documents'/'JarvisUltra'
    folder.mkdir(parents=True, exist_ok=True)
    path = folder / f'{uuid4()}.{kind}'
    data = document(kind, text)
    with path.open('xb') as output:
        output.write(data)
    if path.read_bytes() != data:
        raise IOError
    return path
