"""Fetch pinned llama.cpp and verify the official Apache-2.0 Qwen GGUF."""
import argparse
import hashlib
from pathlib import Path
import subprocess

parser = argparse.ArgumentParser()
parser.add_argument('--engine-only', action='store_true', help='Do not download, unpack or bundle model weights')
args = parser.parse_args()
root = Path(__file__).resolve().parents[1]
vendor = root/'native/vendor'
commit = '4762ad7316dcdec20016ab5985fb46a27902204d'
if not vendor.exists():
    subprocess.run(['git','clone','--depth','1','--branch','b6000',
                    'https://github.com/ggml-org/llama.cpp.git',str(vendor)], check=True)
if subprocess.check_output(['git','rev-parse','HEAD'],cwd=vendor,text=True).strip()!=commit:
    raise RuntimeError('llama.cpp revision mismatch')
if args.engine_only:
    raise SystemExit(0)

target = root/'native/qwen.gguf'
url = ('https://huggingface.co/unsloth/Qwen3-1.7B-GGUF/resolve/'
       'd7f544eead698dbd1f15126ef60b45a1e1933222/Qwen3-1.7B-Q4_K_M.gguf')
digest = 'b139949c5bd74937ad8ed8c8cf3d9ffb1e99c866c823204dc42c0d91fa181897'

def valid(path):
    if not path.exists():
        return False
    with path.open('rb') as f:
        return hashlib.file_digest(f,'sha256').hexdigest()==digest

if not valid(target):
    tmp = target.with_suffix('.part')
    subprocess.run(['curl','-fL','--retry','3','--max-time','600','-o',str(tmp),url],check=True)
    if not valid(tmp):
        raise RuntimeError('GGUF digest mismatch')
    tmp.replace(target)

# Keep individual assets within the Gradle compressor's memory budget.
folder=root/'android/app/src/offline/assets/model'
folder.mkdir(exist_ok=True,parents=True)
with target.open('rb') as stream:
    for part in range(128):
        chunk=stream.read(32*1024*1024)
        if not chunk:
            break
        (folder/f'{part:03d}.gguf').write_bytes(chunk)
for old in folder.glob('*.gguf'):
    if int(old.stem)>=part:
        old.unlink()
