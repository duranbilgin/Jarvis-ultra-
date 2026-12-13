import logging
from logging.handlers import RotatingFileHandler
from pathlib import Path
import os
import json

def folder():
    p=Path(os.environ.get('LOCALAPPDATA',str(Path.home())))/'JarvisUltra'
    p.mkdir(parents=True,exist_ok=True)
    return p

def record(component,error):
    logger=logging.getLogger('jarvis.health')
    if not logger.handlers:
        handler=RotatingFileHandler(folder()/'health.log',maxBytes=131072,backupCount=2,encoding='utf-8')
        handler.setFormatter(logging.Formatter('%(asctime)s %(message)s'))
        logger.addHandler(handler)
        logger.setLevel(logging.WARNING)
        logger.propagate=False
    logger.warning('%s %s',component,type(error).__name__)

def recent():
    p=folder()/'health.log'
    if not p.exists():return []
    return p.read_text(encoding='utf-8',errors='replace').splitlines()[-30:]
