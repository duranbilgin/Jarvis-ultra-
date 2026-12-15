"""Bundle the pinned Tesseract 5 language data at build time only."""
from hashlib import sha256
from pathlib import Path
from prepare_translations import checked

DEST = Path(__file__).resolve().parent / 'vision'
SOURCE = 'https://raw.githubusercontent.com/tesseract-ocr/tessdata_fast/87416418657359cb625c412a48b6e1d6d41c29bd/'
CHECKS = {
    'tur.traineddata': '7393381111e1152420fc4092cb44eef4237580d21b92bf30d7d221aad192c6b7',
    'eng.traineddata': '7d4322bd2a7749724879683fc3912cb542f19906c83bcc1a52132556427170b2',
    'LICENSE': 'cfc7749b96f63bd31c3c42b5c471bf756814053e847c10f3eb003417bc523d30',
}


if __name__=='__main__':
    DEST.mkdir(exist_ok=True)
    for file,digest in CHECKS.items():
        destination=DEST/file
        if not destination.is_file() or sha256(destination.read_bytes()).hexdigest()!=digest:
            destination.write_bytes(checked(SOURCE+file,digest))
