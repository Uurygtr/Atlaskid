"""Windows tray integration. Worker callbacks only enqueue; Tk stays on its thread."""
import queue

class ParentTray:
    def __init__(self,panel):
        import pystray
        from PIL import Image,ImageDraw
        self.panel=panel;self.queue=queue.Queue();self.request=None
        picture=Image.new('RGB',(64,64),'#EDE5FF');draw=ImageDraw.Draw(picture)
        draw.ellipse((8,8,56,56),fill='#9FD9DE');draw.ellipse((20,24,25,29),fill='#242344');draw.ellipse((39,24,44,29),fill='#242344');draw.arc((20,25,44,46),0,180,fill='#242344',width=3)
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
