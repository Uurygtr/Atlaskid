"""Windows tray integration. Worker callbacks only enqueue; Tk stays on its thread."""
import queue

class ParentTray:
    def __init__(self,panel):
        import pystray
        from PIL import Image
        from pathlib import Path
        import sys
        self.panel=panel;self.queue=queue.Queue();self.request=None
        base = Path(getattr(sys, '_MEIPASS', Path(__file__).resolve().parent.parent))
        image = base / 'assets' / 'atlas-icon.png' if getattr(sys, 'frozen', False) else base / 'windows_parent' / 'assets' / 'atlas-icon.png'
        picture = Image.open(image).convert('RGBA')
        self.api=pystray
        self.icon=pystray.Icon('AtlasKid',picture,'AtlasKid — Ebeveyn Paneli',self.menu())
        self.icon.run_detached()
    def menu(self):
        item=self.api.MenuItem
        request=self.request
        return self.api.Menu(item('Paneli aç',lambda *_:self.queue.put(('open',None)),default=True),
            item('Onayla',lambda *_:self.queue.put(('approve',request)),enabled=request is not None),
            item('Reddet',lambda *_:self.queue.put(('deny',request)),enabled=request is not None),
            item('Paneli ve bağlantıyı kapat',lambda *_:self.queue.put(('close',None))))
    def update(self,device,request):
        key=(device,request) if device and request else None
        if key==self.request:return
        self.request=key;self.icon.menu=self.menu();self.icon.update_menu()
        if key:self.icon.notify('Tablet kullanım isteği geldi. Panelden veya tepsi menüsünden Onayla / Reddet seçin.','AtlasKid — Tablet kullanım isteği')
    def drain(self):
        while not self.queue.empty():
            action,value=self.queue.get_nowait()
            if action=='open':self.panel.window.deiconify();self.panel.window.lift()
            elif action=='close':self.panel.close();return
            elif value:
                device,request=value
                try:
                    with self.panel.lan.lock:
                        data=self.panel.lan.devices[device]
                        if data.get('request')!=request or not data.get('pending'):raise ValueError('İstek artık geçerli değil.')
                        self.panel.lan.decide(device,action=='approve')
                except (KeyError,ValueError) as e:self.panel.notice.set(str(e));self.panel.window.deiconify()
    def close(self):self.icon.stop()
