"""One explicitly selected item in each direction, in memory only."""
from base64 import b64decode,b64encode
from hashlib import sha256
from uuid import uuid4
import re

LIMIT=16*1024*1024
CHUNK=32768


def name_of(name):
    return re.sub(r'[^\w .()-]', '_',name)[:100].strip('. ') or 'Jarvis.bin'


class Mailbox:
    def __init__(self):
        self.outgoing=None
        self.incoming=None
        self.partial=None

    def offer(self,name,data,kind):
        if not 0<len(data)<=LIMIT or kind=='text' and len(data)>65536:
            raise ValueError()
        self.outgoing=(dict(name=name_of(name),size=len(data),kind=kind,
                       token=str(uuid4()),digest=sha256(data).hexdigest()),data)

    def handle(self,r):
        action=r['action']
        if action=='offer':
            if not self.outgoing:
                return dict(error='PC’de Dosya sun veya Pano sun seçin.')
            return self.outgoing[0]
        if action=='read':
            if not self.outgoing or self.outgoing[0]['token']!=r['token']:
                raise ValueError()
            pos=r['offset']
            if type(pos)!=int or not 0<=pos<self.outgoing[0]['size']:
                raise ValueError()
            return dict(data=b64encode(self.outgoing[1][pos:pos+CHUNK]).decode())
        if self.incoming:
            return dict(error='Önce PC’de gelen öğeyi alın veya temizleyin.')
        if action=='begin':
            kind=r['kind']
            size=r['size']
            if kind not in ('file','text') or type(size)!=int or not 0<size<=(LIMIT if kind=='file' else 65536):
                raise ValueError()
            token=str(uuid4())
            self.partial=(token,name_of(r['name']),kind,size,r['digest'],bytearray())
            return dict(token=token)
        if action=='write' and self.partial:
            token,name,kind,size,digest,data=self.partial
            if token!=r['token'] or r['offset']!=len(data):
                raise ValueError()
            part=b64decode(r['data'],validate=True)
            if not 0<len(part)<=min(CHUNK,size-len(data)):
                raise ValueError()
            data.extend(part)
            if len(data)==size:
                self.partial=None
                if sha256(data).hexdigest()!=digest:
                    raise ValueError()
                if kind=='text':
                    data.decode()
                self.incoming=(name,kind,bytes(data))
            return dict(offset=len(data))
        raise ValueError()
