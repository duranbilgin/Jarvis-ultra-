#!/usr/bin/env python3
"""Generate a JARVIS release manifest from a verified APK; this script never publishes or installs it."""
import argparse
import hashlib
import json
import re
import subprocess
from pathlib import Path
from urllib.parse import urlparse

p = argparse.ArgumentParser()
p.add_argument('--apk', type=Path, required=True)
p.add_argument('--apk-url', required=True)
p.add_argument('--notes-file', type=Path, required=True)
p.add_argument('--sdk-build-tools', type=Path, required=True)
p.add_argument('--release-cert-sha256', required=True)
p.add_argument('--out', type=Path, required=True)
a = p.parse_args()
url = urlparse(a.apk_url)
if url.scheme != 'https' or not url.hostname or not re.fullmatch(r'[a-z][a-z0-9.-]+\.[a-z]{2,24}', url.hostname) or url.port not in (None,443) or url.username or url.password or url.query or url.fragment:
    p.error('APK URL must be HTTPS without credentials, query or fragment.')
aapt = a.sdk_build_tools / 'aapt'
apksigner = a.sdk_build_tools / 'apksigner'
certs = subprocess.check_output([str(apksigner), 'verify', '--print-certs', str(a.apk)],text=True)
signers = re.findall(r'certificate SHA-256 digest: ([0-9a-fA-F]{64})', certs)
if len(signers) != 1 or signers[0].lower() != a.release_cert_sha256.strip().replace(':','').lower():
    p.error('APK signer does not match the configured release certificate.')
identity = subprocess.check_output([str(aapt), 'dump','badging',str(a.apk)], text=True).splitlines()[0]
id_match = re.search(r"package: name='([^']+)' versionCode='([0-9]+)' versionName='([^']+)'",identity)
if not id_match:
    p.error('Could not determine package/version.')
size = a.apk.stat().st_size
notes = a.notes_file.read_text(encoding='utf-8').strip()
if size < 1024 or size > 150*1024*1024 or len(notes)>4300:
    p.error('APK size or notes length invalid.')
with a.apk.open('rb') as f:
    digest = hashlib.sha256()
    for block in iter(lambda: f.read(1024*1024),b''):
        digest.update(block)
package, number, name = id_match.groups()
if not package.startswith('com.jarvis.ultra') or not re.fullmatch(r'[0-9][A-Za-z0-9._-]{0,49}',name):
    p.error('Unexpected JARVIS package or version name.')
doc = {'package':package,'versionCode':int(number),'versionName':name,'sizeBytes':size,
       'apk':a.apk_url,'sha256':digest.hexdigest(),'notes':notes}
a.out.write_text(json.dumps(doc,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
