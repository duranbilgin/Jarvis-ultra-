import base64
import ipaddress
import json
import os
import socket
import threading
import time
from uuid import UUID, uuid4
from cryptography.hazmat.primitives.ciphers.aead import AESGCM
from documents import save
import sharing
import pad


def encode(data):
    return base64.b64encode(data).decode('ascii')


def seal(key, obj, direction):
    nonce = os.urandom(12)
    return encode(nonce + AESGCM(key).encrypt(nonce, json.dumps(obj).encode(), direction))


def unpack(key, line, direction):
    raw = base64.b64decode(line, validate=True)
    return json.loads(AESGCM(key).decrypt(raw[:12], raw[12:], direction))


class Session:
    def __init__(self, folder=None):
        self.folder = folder
        self.key = os.urandom(32)
        self.until = time.monotonic() + 120
        self.paired = False
        self.pending = None
        self.seen = set()
        self.permissions = {}
        self.documents = 0
        self.lock = threading.Lock()

    def grant(self, op, enabled):
        with self.lock:
            if op not in ('frame', 'chat', 'pad') or not self.paired or time.monotonic() >= self.until:
                return False
            if enabled:
                self.permissions[op] = object()
            else:
                self.permissions.pop(op, None)
            return True

    def close(self):
        with self.lock:
            self.until = 0
            self.permissions.clear()
            self.key = None
            self.pending = None

    def request_settings(self):
        with self.lock:
            if self.paired and time.monotonic() < self.until:
                self.pending = str(uuid4())
                return True
            return False

    def process(self, line):
        with self.lock:
            if time.monotonic() >= self.until:
                raise ValueError('expired')
            key = self.key
            req = unpack(key, line, b'J1/request')
            task = str(UUID(req['id']))
            if task in self.seen or len(self.seen) >= 3000:
                raise ValueError('duplicate or full')
            op = req['op']
            reply = {'id': task}
            if not self.paired and op == 'pair':
                self.key = os.urandom(32)
                self.paired = True
                self.until = time.monotonic() + 900
                reply['key'] = encode(self.key)
            elif self.paired and op in ('word', 'xlsx', 'pdf', 'pptx'):
                text = req['text']
                if not isinstance(text, str) or len(text)>4000 or self.documents >= 99:
                    raise ValueError()
                self.documents += 1
                path = save('docx' if op=='word' else op, text, self.folder)
                reply['file'] = encode(path.read_bytes())
            elif self.paired and op == 'pad':
                if op not in self.permissions:
                    reply['error'] = 'PC üzerinden ortak not izni gerekli.'
                else:
                    reply.update(pad.exchange(json.loads(req['text']) if req['text'] else None))
            elif self.paired and op in ('frame', 'chat'):
                permission = self.permissions.get(op)
                if not permission:
                    reply['error'] = 'PC üzerinden bu işlem için izin verin.'
            elif self.paired and op == 'poll':
                reply['settings'] = self.pending or ''
                self.pending = None
            else:
                raise ValueError('unsupported')
            self.seen.add(task)
            if op not in ('frame', 'chat') or 'error' in reply:
                return seal(key, reply, b'J1/response')
        # Keep the stop button responsive during capture and model inference.
        try:
            if op == 'frame':
                reply['jpeg'] = encode(sharing.frame())
            else:
                reply['answer'] = sharing.answer(req.get('text'))
        except Exception:
            reply['error'] = 'PC işlemi tamamlanamadı.'
        with self.lock:
            if time.monotonic() >= self.until or self.permissions.get(op) is not permission:
                raise ValueError('revoked')
            return seal(key, reply, b'J1/response')


def listen(host, session, status):
    address = ipaddress.IPv4Address(host)
    if not address.is_private or address.is_unspecified or address.is_multicast:
        raise ValueError('Özel yerel IP gerekli')
    server = socket.socket()
    try:
        server.bind((host, 47821))
        server.listen(3)
        server.settimeout(1)
    except Exception:
        server.close()
        raise

    def serve():
        with server:
            while time.monotonic() < session.until:
                try:
                    conn, _ = server.accept()
                except socket.timeout:
                    continue
                with conn:
                    conn.settimeout(4)
                    try:
                        with conn.makefile('rb') as stream:
                            line = stream.readline(65537)
                        if not line.endswith(b'\n'):
                            continue
                        response = session.process(line[:-1])
                        conn.sendall(response.encode() + b'\n')
                        if len(session.seen) == 1:
                            status('Telefon eşleşti')
                    except Exception:
                        continue
        session.close()
        status('Kapalı')
    threading.Thread(target=serve, daemon=True).start()
