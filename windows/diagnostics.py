import json
import platform
import shutil
import socket
from pathlib import Path
import os

def report():
    folder=Path(os.environ.get('LOCALAPPDATA',str(Path.home())))/'JarvisUltra'
    folder.mkdir(parents=True,exist_ok=True)
    try:
        with socket.create_connection(('127.0.0.1',11434),timeout=1):
            ai=True
    except OSError:
        ai=False
    disk=shutil.disk_usage(folder)
    data={'os':platform.system(),'version':platform.release(),'architecture':platform.machine(),'free_disk_gb':round(disk.free/1024**3,1),'local_ai_port_available':ai,'recommendations':[]}
    if not ai and os.environ.get('JARVIS_MODEL'):data['recommendations'].append('Ollama yerel model hizmetini kontrol edin.')
    if disk.free<5*1024**3:data['recommendations'].append('Disk alanını kontrol edin.')
    if not data['recommendations']:data['recommendations'].append('Temel kontrollerde sorun bulunmadı.')
    target=folder/'diagnostics.json'
    target.write_text(json.dumps(data,ensure_ascii=False,indent=2),encoding='utf-8')
    return 'Tanılama tamamlandı. '+ ' '.join(data['recommendations'])+' Rapor: '+str(target)
