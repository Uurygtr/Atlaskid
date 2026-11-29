"""Import existing family state without deleting or overwriting either copy."""
from pathlib import Path
import os
import shutil
import socket
import sqlite3
import tempfile


def import_family(source_root,destination_root,*,check_listener=True):
    source=(Path(source_root)/'data').resolve();destination=Path(destination_root).resolve()
    if not source.is_dir():raise ValueError('Kaynak projede data klasörü bulunamadı.')
    if destination.exists():raise FileExistsError('Hedef zaten var; hiçbir dosya değiştirilmedi.')
    if source==destination or source in destination.parents or destination in source.parents:raise ValueError('Kaynak ve hedef ayrı olmalı.')
    if check_listener:
        with socket.socket(socket.AF_INET,socket.SOCK_STREAM) as connection:
            connection.settimeout(.3)
            if connection.connect_ex(('127.0.0.1',8765))==0:raise RuntimeError('Önce açık ebeveyn panelini kapatın.')
    for path in source.rglob('*'):
        if path.is_symlink():raise ValueError('Kaynakta sembolik bağlantı var; güvenli içe aktarma durduruldu.')
    destination.parent.mkdir(parents=True,exist_ok=True)
    stage=Path(tempfile.mkdtemp(prefix='.atlaskid-import-',dir=destination.parent))
    try:
        target=stage/'data';target.mkdir()
        for item in source.rglob('*'):
            relative=item.relative_to(source);output=target/relative
            if item.is_dir():output.mkdir(parents=True,exist_ok=True);continue
            if not item.is_file() or item.name.endswith(('-wal','-shm','.tmp')):continue
            output.parent.mkdir(parents=True,exist_ok=True)
            if item.suffix.lower() in ('.sqlite','.sqlite3','.db'):
                old=sqlite3.connect(item.as_uri()+'?mode=ro',uri=True);new=sqlite3.connect(output)
                try:old.backup(new)
                finally:new.close();old.close()
            else:shutil.copy2(item,output)
        stage.rename(destination)
    except Exception:
        shutil.rmtree(stage,ignore_errors=True);raise
    return destination
