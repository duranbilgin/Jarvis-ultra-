"""Pin the APK's offline translation engine and models. No downloads on the phone."""
import hashlib
import io
from pathlib import Path
import subprocess
import tarfile
from tempfile import TemporaryDirectory

DEST = Path(__file__).resolve().parents[1] / 'android/app/src/main/assets/translation/runtime'
ENGINE = 'https://registry.npmjs.org/@browsermt/bergamot-translator/-/bergamot-translator-0.4.9.tgz'
ENGINE_HASH = '9011be93222d839d7448ffdf00549d53ce8f541fd782ffc79779d1756397c41f'
CDN = 'https://firefox-settings-attachments.cdn.mozilla.net/main-workspace/translations-models/'
MODELS = {
    'lex.50.50.entr.s2t.bin': (
        'ed96fb89-d560-415b-9391-e5dc8edd13fa.bin',
        '3aba0be842bd4c192659c781e6fdce8eb9b2b1fff29a40d22f75da369d59f46f'),
    'lex.50.50.tren.s2t.bin': (
        '0c8e7a90-9172-4987-aab2-ed027e0ff3aa.bin',
        'd3374ab5267a73ee1aa1d926a298bd349426835f40856991ee959bc5cd4f9fce'),
    'model.entr.intgemm.alphas.bin': (
        'f48948a5-06b1-465b-a0dc-ea1a1a52323d.bin',
        'ea3cd4ee09de190df265c78d84260e277a9a8a3ddff05eb55d72afe7fc0fdbf4'),
    'model.tren.intgemm.alphas.bin': (
        '553d0a23-6940-49f5-8b2e-155b08897db7.bin',
        'bd18594ac5a7f1d9997e7ea5bd80272082219cf8b1ce604766e4f207eb86abbf'),
    'vocab.entr.spm': (
        '462a6fc1-0f2d-4b61-ae3f-147bd9f9d588.spm',
        'a220363d60391f7ce3df8ec9785424dbc00c24d5786d1a4308cf8ca3ed3385c2'),
    'vocab.tren.spm': (
        'b99302c1-af69-4781-930f-d8dec82b8ec9.spm',
        'ed328e589a3ccd70fd3ce7773fc3c01d8b7b18c687464cacf17fd40a8c0daadd'),
}


def checked(url, expected):
    with TemporaryDirectory() as folder:
        source = Path(folder) / 'translation.bin'
        subprocess.run(['curl', '--proto', '=https', '-fsSL', '--max-time', '120',
                        '--max-filesize', '26000000', '--retry', '3', '-o', str(source), url], check=True)
        data = source.read_bytes()
    if hashlib.sha256(data).hexdigest() != expected:
        raise ValueError(f'Unexpected digest from {url}')
    return data


def prepare():
    DEST.mkdir(parents=True, exist_ok=True)
    with tarfile.open(fileobj=io.BytesIO(checked(ENGINE, ENGINE_HASH)), mode='r:gz') as archive:
        for name in ('translator-worker.js', 'bergamot-translator-worker.js', 'bergamot-translator-worker.wasm'):
            with archive.extractfile('package/worker/' + name) as stream:
                (DEST / name).write_bytes(stream.read())
    for name, (path, digest) in MODELS.items():
        dest = DEST / name
        if dest.is_file() and hashlib.sha256(dest.read_bytes()).hexdigest() == digest:
            continue
        dest.write_bytes(checked(CDN + path, digest))


if __name__ == '__main__':
    prepare()
