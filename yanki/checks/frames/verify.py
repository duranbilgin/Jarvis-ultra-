"""Loopback-only synthetic frame transfer. No desktop capture, shell control or outside network."""
import hashlib
import os
from pathlib import Path
import subprocess
import sys
import tempfile
from unittest.mock import patch

from PIL import Image, ImageDraw

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
JAVA = ROOT / 'android/app/src/main/java/com/jarvis/ultra'
sys.path.insert(0, str(ROOT / 'windows'))
import bridge
import sharing

JAR_HASH = '3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed'


def sample():
    # Soft gradient, thin lines and a changing central marker. The source is always synthetic.
    image = Image.new('RGB', (3840, 2160))
    draw = ImageDraw.Draw(image)
    for y in range(2160):
        draw.line((0, y, 3839, y), fill=(8, 18 + y//48, 34 + y//64))
    for x in range(0, 3800, 120):
        draw.line((x, 0, x, 2159), fill=(30, 60, 70))
    for i in range(15):
        r = 80 + 48 * i
        draw.ellipse((1920-r,1080-r,1920+r,1080+r), outline=(82, 225, 215), width=3)
    return image


def run(jar):
    if hashlib.sha256(jar.read_bytes()).hexdigest() != JAR_HASH:
        raise ValueError('Use the org.json:json:20240303 JAR from Maven Central.')
    base = sample()
    with tempfile.TemporaryDirectory() as directory:
        subprocess.run(['java', '-m', 'jdk.compiler/com.sun.tools.javac.Main', '-encoding', 'UTF-8',
                        '-cp', str(jar), '-d', directory, str(JAVA/'Bridge.java'),
                        str(JAVA/'StreamQuality.java'), str(HERE/'FrameCheck.java')], check=True)
        session = bridge.Session(Path(directory))
        frame_number = 0

        def synthetic(*args, **kwargs):
            nonlocal frame_number
            frame_number += 1
            result = base.copy()
            shade = 225 if frame_number % 2 == 0 else 35
            ImageDraw.Draw(result).rectangle((1760, 920, 2080, 1240), fill=(shade, 155, 132))
            return result

        with patch.object(sharing.ImageGrab, 'grab', side_effect=synthetic):
            bridge.listen('127.0.0.1', session, lambda _: None)
            proc = subprocess.Popen(['java','-Djava.awt.headless=true','-Xmx480m','-cp',
                                     directory + os.pathsep + str(jar),'com.jarvis.ultra.FrameCheck'],
                                    stdin=subprocess.PIPE,stdout=subprocess.PIPE,encoding='ascii')
            def send(line):
                proc.stdin.write(line+'\n')
                proc.stdin.flush()
            try:
                send('127.0.0.1/'+bridge.encode(session.key))
                assert proc.stdout.readline().strip() == 'NO_FRAME_BEFORE_PERMISSION'
                assert frame_number == 0
                if not session.grant('frame', True):
                    raise RuntimeError('No fixture session')
                send('ready')
                rows = [proc.stdout.readline().strip() for _ in sharing.SIZES]
                assert proc.stdout.readline().strip() == 'READY_TO_REVOKE'
                assert frame_number == 33 * len(sharing.SIZES)
                if not session.grant('frame', False):
                    raise RuntimeError('Cannot revoke')
                send('revoked')
                assert proc.stdout.readline().strip() == 'NO_FRAME_AFTER_REVOCATION'
                assert frame_number == 33 * len(sharing.SIZES)
                assert proc.wait(timeout=10) == 0
                print('height,frames,mean_jpeg_bytes,median_loopback_ms,p95_loopback_ms')
                print(*rows, sep='\n')
            finally:
                session.close()
                if proc.poll() is None:
                    proc.kill()
                proc.communicate(timeout=10)


if __name__ == '__main__':
    if not __debug__:
        raise SystemExit('Run Python with assertions enabled.')
    run(Path(sys.argv[1]).resolve())
