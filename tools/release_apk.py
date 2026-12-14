"""Offline signing for this project's unsigned APKs, Android v2, min API 26.

See https://source.android.com/docs/security/features/apksigning/v2
The CI runner can build and verify but never receives the private key.
"""
import base64
import hashlib
import struct
import sys
from pathlib import Path
from cryptography import x509
from cryptography.hazmat.primitives import hashes,serialization
from cryptography.hazmat.primitives.asymmetric import padding

cert=x509.load_pem_x509_certificate(Path(__file__).with_name('android-release.crt').read_bytes())
algorithm=struct.pack('<I',0x0103)


def u32(n):
    return struct.pack('<I',n)


def u64(n):
    return struct.pack('<Q',n)


def blob(data):
    return u32(len(data))+data


def signed_data(digest):
    if len(digest)!=32:
        raise ValueError('Expected a SHA-256 digest')
    return (blob(blob(algorithm+blob(digest)))+
            blob(blob(cert.public_bytes(serialization.Encoding.DER)))+blob(b''))


def sections(source):
    source.seek(0,2)
    size=source.tell()
    source.seek(max(0,size-65557))
    tail=source.read()
    offset=tail.rfind(b'PK\x05\x06')
    if offset<0:raise ValueError('Missing EOCD')
    end=tail[offset:]
    length,central,comment=struct.unpack_from('<IIH',end,12)
    if len(end)!=22+comment or central+length+len(end)!=size:
        raise ValueError('Unsupported ZIP layout')
    source.seek(central-16)
    if source.read(16)==b'APK Sig Block 42':
        raise ValueError('Expected unsigned APK')
    source.seek(0)
    parts=[]
    for remaining in (central,length,len(end)):
        while remaining:
            chunk=source.read(min(remaining,1024*1024))
            if not chunk:raise EOFError()
            parts.append(hashlib.sha256(b'\xa5'+u32(len(chunk))+chunk).digest())
            remaining-=len(chunk)
    digest=hashlib.sha256(b'\x5a'+u32(len(parts))+b''.join(parts)).digest()
    return digest,central,length,end


def block(digest,signature):
    data=signed_data(digest)
    key=cert.public_key()
    key.verify(signature,data,padding.PKCS1v15(),hashes.SHA256())
    public=key.public_bytes(serialization.Encoding.DER,serialization.PublicFormat.SubjectPublicKeyInfo)
    signer=blob(data)+blob(blob(algorithm+blob(signature)))+blob(public)
    value=blob(blob(signer))
    pair=u64(4+len(value))+u32(0x7109871a)+value
    # Preserve page alignment of the central directory.
    pad=(-(len(pair)+32+12))%16384
    pair+=u64(4+pad)+u32(0x42726577)+bytes(pad)
    length=u64(len(pair)+24)
    return length+pair+length+b'APK Sig Block 42'


def assemble(path,dest,signature):
    with open(path,'rb') as source:
        digest,central,length,end=sections(source)
        addition=block(digest,signature)
        source.seek(0)
        with open(dest,'xb') as out:
            for count in (central,length):
                while count:
                    chunk=source.read(min(1048576,count))
                    if not chunk:raise EOFError()
                    out.write(chunk)
                    count-=len(chunk)
                if source.tell()==central:out.write(addition)
            out.write(end[:16]+u32(central+len(addition))+end[20:])


if __name__=='__main__':
    op,*args=sys.argv[1:]
    if op=='digest':
        with open(args[0],'rb') as source:
            print('RELEASE_DIGEST='+sections(source)[0].hex())
    elif op=='sign':
        digest=bytes.fromhex(args[0])
        private=serialization.load_pem_private_key(Path(args[1]).read_bytes(),password=None)
        sig=private.sign(signed_data(digest),padding.PKCS1v15(),hashes.SHA256())
        block(digest,sig)
        print(base64.b64encode(sig).decode())
    elif op=='assemble':
        assemble(args[0],args[1],base64.b64decode(args[2],validate=True))
    else:
        raise ValueError('Unknown operation')
