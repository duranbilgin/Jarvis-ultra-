"""Temporary loopback server for the JVM client integration test."""
from pathlib import Path
from tempfile import TemporaryDirectory
import sys
import bridge

with TemporaryDirectory() as directory:
    session = bridge.Session(Path(directory))
    session.box.offer("fixture.bin",bytes(range(256))*300,"file")
    bridge.listen('127.0.0.1',session,lambda _: None)
    print('127.0.0.1/'+bridge.encode(session.key),flush=True)
    sys.stdin.readline()
    session.close()
