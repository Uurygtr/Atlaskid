"""Isolated visual QA harness. Never starts a server or reads production device records."""
import os
os.environ['ATLASKID_TEST_MODE']='1'
import socket
def no_network(*args,**kwargs):raise RuntimeError('Visual test cannot use a real transport')
socket.socket.connect=no_network;socket.socket.connect_ex=no_network;socket.socket.bind=no_network;socket.socket.sendto=no_network
import tempfile
import tkinter as tk
from pathlib import Path
from types import SimpleNamespace
from parent_console.lan_bridge import Bridge
from parent_console.management import ManagementWindow

def main():
    with tempfile.TemporaryDirectory(prefix='atlaskid-ui-test-') as folder:
        bridge=Bridge(Path(folder));pair=bridge.pair(bridge.code);device=pair['device_id']
        bridge.policies.set_profile(device,{'name':'Arayüz test profili','birthYear':2018})
        bridge.policies.ingest_inventory(device,[{'package':'test.reading','label':'Örnek okuma uygulaması','version':'1.0','usageToday':600000},{'package':'test.game','label':'Örnek oyun','version':'2.0'}])
        bridge.policies.ingest_usage(device,{'permission':True,'days':[{'date':'2026-09-15','apps':[{'package':'test.reading','foreground_ms':600000}]},{'date':'2026-09-16','apps':[{'package':'test.reading','foreground_ms':1200000}]}]})
        root=tk.Tk();root.withdraw();panel=SimpleNamespace(window=root,lan=bridge,lan_device=device,management=None)
        view=ManagementWindow(panel);view.window.title('AtlasKid · YALITILMIŞ ARAYÜZ TESTİ')
        view.window.protocol('WM_DELETE_WINDOW',lambda:(view.close(),root.destroy()))
        try:root.mainloop()
        finally:bridge.close()
if __name__=='__main__':main()
