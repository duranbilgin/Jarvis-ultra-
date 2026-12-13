"""Fetch pinned llama.cpp and verify the official Apache-2.0 Qwen GGUF."""
import hashlib
from pathlib import Path
import subprocess

root = Path(__file__).resolve().parents[1]
vendor = root/'native/vendor'
commit = '4762ad7316dcdec20016ab5985fb46a27902204d'
if not vendor.exists():
    subprocess.run(['git','clone','--depth','1','--branch','b6000',
                    'https://github.com/ggml-org/llama.cpp.git',str(vendor)], check=True)
if subprocess.check_output(['git','rev-parse','HEAD'],cwd=vendor,text=True).strip()!=commit:
    raise RuntimeError('llama.cpp revision mismatch')
target = root/'android/app/src/main/assets/qwen.gguf'
url = ('https://huggingface.co/Qwen/Qwen3-0.6B-GGUF/resolve/'
       '23749fefcc72300e3a2ad315e1317431b06b590a/Qwen3-0.6B-Q8_0.gguf')
digest = '9465e63a22add5354d9bb4b99e90117043c7124007664907259bd16d043bb031'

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
