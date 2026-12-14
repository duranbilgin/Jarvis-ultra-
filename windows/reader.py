"""Extract a bounded preview of a user-selected local document."""
from pathlib import Path
from zipfile import ZipFile


def preview(path):
    p=Path(path)
    if p.stat().st_size>16*1024*1024:
        raise ValueError('16 MiB')
    ext=p.suffix.lower()
    if ext in ('.docx','.xlsx','.pptx'):
        with ZipFile(p) as z:
            if sum(f.file_size for f in z.infolist())>64*1024*1024:
                raise ValueError()
    if ext=='.docx':
        from docx import Document
        lines=(a.text for a in Document(p).paragraphs)
    elif ext=='.pptx':
        from pptx import Presentation
        lines=(s.text for slide in Presentation(p).slides for s in slide.shapes if s.has_text_frame)
    elif ext=='.xlsx':
        import openpyxl
        book=openpyxl.load_workbook(p,read_only=True,data_only=True,keep_links=False)
        try:
            lines=[' | '.join(str(v)[:160] for v in row if v is not None)
                   for row in book.active.iter_rows(values_only=True,max_row=150,max_col=20)]
        finally:
            book.close()
    elif ext=='.pdf':
        from pypdf import PdfReader
        doc=PdfReader(p)
        lines=(doc.pages[i].extract_text() for i in range(min(10,len(doc.pages))))
    elif ext in ('.txt','.csv'):
        with p.open(encoding='utf-8-sig') as f:
            return f.read(8000)
    else:
        raise ValueError()
    out=''
    for line in lines:
        if line:
            out+=line[:8000]+'\n'
        if len(out)>=8000:
            break
    return out[:8000].strip()
