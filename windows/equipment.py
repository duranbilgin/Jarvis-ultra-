import subprocess
import os
from pathlib import Path
import shutil


def inspect_system():
    import psutil
    lines=[f'CPU • %{psutil.cpu_percent(interval=.3)}',f'RAM • %{psutil.virtual_memory().percent}']
    for disk in psutil.disk_partitions():
        try:
            if 'cdrom' in disk.opts:continue
            space=shutil.disk_usage(disk.mountpoint)
            lines.append(f'{disk.mountpoint} • {space.free/2**30:.1f} GiB boş'+(' • Düşük alan' if space.free<space.total*.1 else ''))
        except OSError:pass
    for name,exe,args in [
            ('GPU',Path(os.environ.get('SystemRoot','C:/Windows'))/'System32/nvidia-smi.exe',
             ['--query-gpu=name,temperature.gpu,utilization.gpu,memory.used','--format=csv']),
            ('Disk sağlığı',Path(os.environ.get('SystemRoot','C:/Windows'))/'System32/WindowsPowerShell/v1.0/powershell.exe',
             ['-NoProfile','-NonInteractive','-Command','[Console]::OutputEncoding=[System.Text.Encoding]::UTF8; Get-PhysicalDisk | Select-Object FriendlyName,HealthStatus,OperationalStatus | Format-Table -AutoSize | Out-String'])]:
        try:
            info=subprocess.run([str(exe),*args],capture_output=True,timeout=10,check=True,creationflags=0x08000000).stdout.decode('utf-8','replace').strip()
            lines.append(name+' • '+(info or 'Ölçüm yok'))
        except (OSError,ValueError,subprocess.SubprocessError):
            lines.append(name+' • Ölçüm desteklenmiyor')
    return '\n'.join(lines)


def large_downloads():
    folder=Path.home()/'Downloads'
    rows=[]
    for p in folder.iterdir():
        try:
            if not p.is_symlink() and p.is_file() and p.stat().st_size>=100*1024**2:
                rows.append((p.stat().st_size,p.name))
        except OSError:pass
    return '\n'.join(f'{n/2**20:.0f} MiB • {name}' for n,name in sorted(rows,reverse=True)[:25]) or 'İndirilenlerde 100 MiB üstünde dosya yok.'
