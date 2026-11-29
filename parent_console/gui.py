"""Local desktop control panel for the simulated device."""
import argparse
import json
import tkinter as tk
from dataclasses import asdict
from pathlib import Path
from tkinter import ttk
from mock_device.device import MockDevice
from mock_device.persistent import PersistentDevice
from parent_console.analysis import UsageWindow
from parent_console.tablet_analysis import TabletAnalysis
from parent_console.family import FamilyUI
from parent_console.tablet_preview import TabletPreview, LocationPreview
from tkinter import messagebox, simpledialog
from parent_console.design import Card, icon
from parent_console.paths import application_root
from parent_console.lan_bridge import Bridge, start_lan_server
import math
import subprocess
import sys
import time
import socket
import hashlib
import ssl


def capable_approval(data):return data.get("protocol")==3

class Panel:
    def __init__(self, window, device=None, log_path=None, *, bridge=None, server_factory=None):
        self.tray = None
        self.last_result_id = None
        self.window = window
        self.device = device if device is not None else MockDevice()
        self.log_path = log_path if log_path is not None else application_root() / "logs" / "panel.log"
        self.family = None
        self.management = None
        self.tablet_preview = None
        self.location_preview = None
        self.saved = 0
        self.shown = 0
        self.closed = False
        self.lan = bridge if bridge is not None else Bridge(application_root() / "data" / "lan")
        try:
            self.lan_server = (server_factory or start_lan_server)(self.lan)
        except OSError:
            self.lan_server = None
        self.lan_started_at = time.time()
        self.lan_device = None
        self.after_id = None
        window.report_callback_exception = self.callback_error
        window.title("Atlaskid — Ebeveyn Paneli")
        window.geometry("1400x900")
        window.minsize(900, 730)
        window.configure(bg="#FAF9F7")
        style = ttk.Style(window)
        style.theme_use("clam")
        style.configure("TFrame", background="#FAF9F7")
        style.configure("TLabel", background="#FAF9F7", foreground="#202039", font=("Segoe UI", 10))
        style.configure("Title.TLabel", font=("Segoe UI", 25, "bold"))
        style.configure("Sub.TLabel", foreground="#77758D", font=("Segoe UI", 9))
        style.configure("TButton", font=("Segoe UI", 11, "bold"), background="#EEEAF5", foreground="#27233D", padding=(16,12), borderwidth=0)
        style.map("TButton", background=[("active", "#E3DDF1")], foreground=[("disabled", "#8C879B")])
        for name,color,fg,hover in [("Primary", "#9478DA", "#FFFFFF", "#8264CD"), ("Peach", "#FDE7DB", "#733B23", "#F8DACC"), ("Lilac", "#EEE7FC", "#493677", "#E2D8F7"), ("White", "#FFFFFF", "#292640", "#F3EFFA")]:
            style.configure(name+".TButton", background=color, foreground=fg)
            style.map(name+".TButton", background=[("disabled", "#ECE8F1"), ("active", hover)], foreground=[("disabled", "#858095")])
        self.remaining = tk.StringVar()
        self.status = tk.StringVar()
        self.notice = tk.StringVar(value="Hazır olduğunuzda cihazı açarak başlayabilirsiniz.")
        self.log_notice = tk.StringVar()
        self.ring_total = self.device.remaining
        shell = tk.Frame(window, bg="#F7F6FA")
        shell.pack(fill="both", expand=True)
        sidebar = tk.Frame(shell, bg="#211E30", width=188, padx=18, pady=24)
        sidebar.pack(side="left", fill="y")
        sidebar.pack_propagate(False)
        tk.Label(sidebar, text="ATLAS / KID", bg="#211E30", fg="#E5DFFF", font=("Segoe UI", 12, "bold"), anchor="w").pack(fill="x")
        tk.Label(sidebar, text="AİLENİN ALANI", bg="#211E30", fg="#AAA4BC", font=("Segoe UI", 8, "bold"), anchor="w").pack(fill="x", pady=(8,28))
        def nav(label, command):
            tk.Button(sidebar, text=label, command=command, bg="#211E30", fg="#F0EDF8", activebackground="#39344D", activeforeground="#FFFFFF", relief="flat", bd=0, anchor="w", padx=12, pady=10, font=("Segoe UI",10), cursor="hand2").pack(fill="x", pady=2)
        nav("Genel bakış", lambda: self.window.lift())
        nav("Ekran zamanı", self.adjust_time)
        nav("Akademi ve aile", self.open_family)
        nav("Analiz", self.show_usage)
        nav("Yönetim ve güvenlik", self.show_management)
        nav("Tablet bağlantısı", self.show_connection)
        nav("Yetkiler", self.show_capabilities)
        tk.Label(sidebar, text="ATLAS DESIGN  /  ÖNİZLEME", bg="#211E30", fg="#AAA4BC", font=("Segoe UI", 8), anchor="w").pack(side="bottom", fill="x")
        body = ttk.Frame(shell, padding=(22,18))
        body.pack(side="left", fill="both", expand=True)
        body.columnconfigure(0,weight=1)
        body.rowconfigure(4,weight=1)
        header = ttk.Frame(body)
        header.grid(row=0,column=0,sticky="ew",pady=(0,14))
        mascot = tk.Canvas(header,width=60,height=60,bg="#FAF9F7",highlightthickness=0)
        mascot.pack(side="left",padx=(0,12))
        mascot.create_oval(2,2,58,58,fill="#E4DCF6",outline="")
        for x in (19,38):
            mascot.create_oval(x,23,x+5,28,fill="#635188",outline="")
        mascot.create_arc(21,25,42,43,start=195,extent=150,style="arc",width=2,outline="#635188")
        for x in (11,43):
            mascot.create_oval(x,31,x+9,36,fill="#EEC3CE",outline="")
        heading=ttk.Frame(header)
        heading.pack(side="left")
        ttk.Label(heading,text="Atlaskid",style="Title.TLabel").pack(anchor="w")
        ttk.Label(heading,text="Küçük adımlar, dengeli ekran zamanı.",style="Sub.TLabel").pack(anchor="w")
        ttk.Label(header,text="TABLET",background="#EAF1EB",foreground="#50705D",padding=12,font=("Segoe UI",9)).pack(side="right")
        ttk.Button(header, text="Yetkiler", command=self.show_capabilities).pack(side="right")
        ttk.Button(header, text="Tablet bağlantısı", command=self.show_connection).pack(side="right")
        self.usage_window=None
        ttk.Button(header,text="Süre belirle",command=self.adjust_time).pack(side="right",padx=4)
        ttk.Button(header,text="Tepsi",command=self.hide_to_tray).pack(side="right")
        self.usage_button=ttk.Button(header,text="▥  Ebeveyn Analiz",style="Lilac.TButton",command=self.show_usage)
        self.usage_button.pack(side="right",padx=10)
        ttk.Button(header,text="Yönetim",command=self.show_management).pack(side='right',padx=3)
        top=ttk.Frame(body)
        top.grid(row=1,column=0,sticky="ew")
        top.columnconfigure(0,weight=1,uniform="top")
        top.columnconfigure(1,weight=1,uniform="top")
        self.hero=Card(top,color="#F1ECFC",padding=12,height=370)
        self.hero.grid(row=0,column=0,sticky="nsew",padx=(0,6))
        self.ring=tk.Canvas(self.hero.content,bg="#F1ECFC",highlightthickness=0)
        self.ring.pack(fill="both",expand=True)
        self.ring.bind("<Configure>",lambda event:self.draw_ring())
        controls=Card(top,padding=20,height=370)
        controls.grid(row=0,column=1,sticky="nsew",padx=(6,0))
        container=controls.content
        tk.Label(container,text="Birlikte denge kuralım",bg="#FFFFFF",fg="#202039",font=("Segoe UI",16,"bold")).pack(anchor="w")
        tk.Label(container,text="Ekran zamanı onların bugünü, daha parlak yarınları için.",bg="#FFFFFF",fg="#77758D",font=("Segoe UI",9),wraplength=400,justify="left").pack(anchor="w",pady=(5,12))
        approval_row=ttk.Frame(container);approval_row.pack(fill="x",pady=(0,7))
        self.unlock_button=ttk.Button(approval_row,text="Cihazı aç                         →",style="Primary.TButton",command=lambda:self.live_or_demo("open_device", "unlock"))
        self.lock_button=ttk.Button(container,text="Mola ver · Kilitle                →",command=lambda:self.live_or_demo("pause_lock", "lock"))
        self.bonus_button=ttk.Button(container,text="+15 dk hediye                     →",style="Peach.TButton",command=lambda:self.live_or_demo("gift_minutes", "bonus", 15))
        self.internet_button=ttk.Button(container,style="White.TButton",command=lambda:self.live_or_demo("cut_internet", "internet"))
        self.unlock_button.pack(side="left",fill="x",expand=True)
        self.reject_button=ttk.Button(approval_row,text="Reddet",command=self.deny_request);self.reject_button.pack(side="right",padx=(6,0))
        for button in (self.lock_button,self.bonus_button,self.internet_button):
            button.pack(fill="x",pady=(0,7))
        ttk.Separator(container).pack(fill="x",pady=(1,6))
        self.notice_label=tk.Label(container,textvariable=self.notice,bg="#FFFFFF",fg="#78708F",font=("Segoe UI",9),wraplength=380,justify="left")
        self.notice_label.pack(anchor="w")
        self.live_status = tk.StringVar(value="Canlı tablet: bağlantı bekleniyor")
        tk.Label(container, textvariable=self.live_status, bg="#FFFFFF", fg="#397552", font=("Segoe UI", 9, "bold"), anchor="w").pack(fill="x", pady=(12, 0))
        live_actions = tk.Frame(container, bg="#FFFFFF")
        live_actions.pack(fill="x", pady=(5, 0))
        for label, action, minutes in (("Tableti aç", "open_device", 0), ("Mola / kilitle", "pause_lock", 0), ("+15 dk hediye", "gift_minutes", 15)):
            tk.Button(live_actions, text=label, command=lambda a=action, m=minutes: self.send_live(a, m), bg="#F3EFFA", fg="#292640", relief="flat").pack(side="left", padx=(0, 5))
        container.bind("<Configure>",lambda e:self.notice_label.configure(wraplength=max(100,e.width-4)))
        quick_header=ttk.Frame(body)
        quick_header.grid(row=2,column=0,sticky="ew",pady=(14,8))
        ttk.Label(quick_header,text="Hızlı işlemler",font=("Segoe UI",13,"bold")).pack(side="left")
        ttk.Label(quick_header,text="Sık kullandığınız işlemlere hızla ulaşın.",style="Sub.TLabel").pack(side="right")
        quick=ttk.Frame(body)
        quick.grid(row=3,column=0,sticky="ew",pady=(0,12))
        entries=[("list","Günlük görevler",self.open_family,"#EEE7FC","#7855BC"),("pin","Tablet konumu",self.show_location,"#E3F1E6","#397552"),("child","Çocuk uygulaması",lambda:self.live_or_demo("open_child_app", "show_tablet"),"#FDEADB","#C87542"),("stop","AtlasKid dışında\nkullanımı engelle",lambda:self.live_or_demo("limit_apps", "stop"),"#EEE7FC","#7855BC"),("power","Ekranı kilitle",lambda:self.live_or_demo("screen_lock", "power"),"#FBE0E5","#C94B65")]
        for column,(kind,title,command,bg,fg) in enumerate(entries):
            quick.columnconfigure(column,weight=1,uniform="quick")
            card=Card(quick,padding=10,height=112)
            card.grid(row=0,column=column,sticky="ew",padx=(0,5) if column<4 else (0,0))
            emblem=icon(card.content,kind,bg,fg)
            emblem.pack(anchor="w")
            button=tk.Button(card.content,text=title,command=command,font=("Segoe UI",9,"bold"),fg="#292640",bg="#FFFFFF",activebackground="#F3EFFA",relief="flat",bd=0,anchor="w",justify="left",cursor="hand2",wraplength=145)
            button.pack(fill="both",expand=True,pady=(3,0))
            emblem.bind("<Button-1>",lambda event,action=command:action())
            if kind=="stop":self.block_button=button
            if kind=="power":
                self.power_button=button
        history=Card(body,padding=16,height=140)
        history.grid(row=4,column=0,sticky="nsew")
        tk.Label(history.content,text="Bu oturumda neler oldu?",bg="#FFFFFF",fg="#202039",font=("Segoe UI",13,"bold")).pack(anchor="w")
        tk.Label(history.content,text="İşlemleriniz burada görünür · Saatler UTC",bg="#FFFFFF",fg="#77758D",font=("Segoe UI",9)).pack(anchor="w",pady=(2,8))
        event_frame=tk.Frame(history.content,bg="#FFFFFF")
        event_frame.pack(fill="both",expand=True)
        self.events=tk.Text(event_frame,height=2,wrap="word",font=("Segoe UI",10),fg="#726A88",bg="#FFFFFF",state="disabled",relief="flat",highlightthickness=0,spacing1=3,spacing3=6)
        scrollbar=ttk.Scrollbar(event_frame,command=self.events.yview)
        self.events.configure(yscrollcommand=scrollbar.set)
        scrollbar.pack(side="right",fill="y")
        self.events.pack(side="left",fill="both",expand=True)
        ttk.Label(body,textvariable=self.log_notice,foreground="#A12A25").grid(row=5,column=0,sticky="w")
        ttk.Label(body,text="Canlı tablet · Süre ve onay durumu cihazdan alınır.",style="Sub.TLabel").grid(row=6,column=0,sticky="w")
        window.protocol("WM_DELETE_WINDOW", self.request_close)
        self.refresh()
        self.schedule()

    def show_management(self):
        from parent_console.management import ManagementWindow
        if self.management and self.management.window.winfo_exists():self.management.window.lift()
        else:self.management=ManagementWindow(self)

    def callback_error(self, error_type, error, traceback):
        self.notice.set("Panel hatası: "+str(error))
        messagebox.showerror("AtlasKid panel hatası",str(error),parent=self.window)
        self.close()

    def draw_ring(self):
        c=self.ring
        c.delete("all")
        w,h=max(c.winfo_width(),250),max(c.winfo_height(),280)
        cx,cy=w/2,h/2-3
        radius=min(w*.30,(h-115)/2)
        c.create_oval(w-100,-70,w+80,90,fill="#EAE1FB",outline="")
        c.create_oval(-60,h-60,90,h+80,fill="#EAE1FB",outline="")
        c.create_text(cx,19,text="Bugünün ekran molası",font=("Segoe UI",11),fill="#35304F")
        bounds=(cx-radius,cy-radius,cx+radius,cy+radius)
        c.create_oval(*bounds,outline="#DDD3F2",width=14)
        shown_seconds = getattr(self, 'display_seconds', self.device.remaining)
        fraction=min(1,max(0,shown_seconds/max(3600,self.ring_total)))
        if fraction>0:
            c.create_arc(*bounds,start=90,extent=-359.9*fraction,style="arc",outline="#B9A5E4",width=14)
        angle=math.pi/2-2*math.pi*fraction
        x,y=cx+radius*math.cos(angle),cy-radius*math.sin(angle)
        c.create_oval(x-8,y-8,x+8,y+8,fill="#9679D7",outline="#FFFFFF",width=2)
        c.create_text(cx,cy-7,text=self.remaining.get(),font=("Segoe UI",36,"bold"),fill="#252039")
        c.create_text(cx,cy+30,text="kalan dakika : saniye",font=("Segoe UI",9),fill="#77708F")
        bottom=h-28
        for x1,x2,text,color in [(12,cx-5,getattr(self,'display_device','Bağlantı bekleniyor'),"#DFF0E5"),(cx+5,w-12,getattr(self,'display_network','Durum bilinmiyor'),"#E2E4F4")]:
            c.create_rectangle(x1,bottom-17,x2,bottom+17,fill=color,outline="")
            c.create_text((x1+x2)/2,bottom,text=text,font=("Segoe UI",10,"bold"),fill="#3F4656")

    def adjust_time(self):
        minutes=simpledialog.askinteger("Süre belirle", "Yeni toplam dakika (0–1440). Oturum durdurulur; yeniden onay gerekir.",parent=self.window,minvalue=0,maxvalue=1440)
        if minutes is not None:self.send_live('set_time',minutes)

    def open_family(self):
        self.show_management()
        self.management.book.select(self.management.pages['tasks'])

    def hide_to_tray(self):
        if self.tray is None:
            try:
                from parent_console.tray import ParentTray
                self.tray=ParentTray(self)
            except Exception as e:
                self.notice.set('Tepsi başlatılamadı: '+str(e));return
        self.window.withdraw()

    def request_close(self):
        self.hide_to_tray()

    def deny_request(self):
        try:
            if not self.lan_device:raise ValueError('Tablet çevrimdışı.')
            self.lan.decide(self.lan_device,False)
        except ValueError as e:messagebox.showinfo('Onay isteği',str(e),parent=self.window)
        self.refresh()

    def show_capabilities(self):
        data=self.live_data
        caps=data.get('capabilities',{})
        lines=['Son bildirilen yetkiler (eskiyse çevrimdışı kabul edin):']+[f'{k}: {v}' for k,v in caps.items()]
        popup=tk.Toplevel(self.window);popup.title('AtlasKid · Cihaz yetkileri')
        ttk.Label(popup,text='\n'.join(lines) if caps else 'Bu bilgi için yeni APK gerekli.',padding=20,wraplength=640).pack()
        ttk.Button(popup,text='Tableti yeniden başlat' if caps.get('reboot')=='available' else 'Yeniden başlatma: Device Owner gerekli',command=lambda:self.send_live('reboot'),state='normal' if caps.get('reboot')=='available' else 'disabled').pack(padx=20,pady=10)



    def show_tablet(self):
        if self.family is not None and not self.family.store.data.get("password"):
            if not self.family.authorize():
                return
        if self.tablet_preview is not None and self.tablet_preview.window.winfo_exists():
            self.tablet_preview.window.lift()
            return
        self.tablet_preview = TabletPreview(self)

    def show_location(self):
        if self.location_preview is not None and self.location_preview.window.winfo_exists():
            self.location_preview.window.lift()
            return
        self.location_preview = LocationPreview(self)

    def show_connection(self):
        """Show the embedded server details without starting a second bridge process."""
        if self.lan_server is None:
            messagebox.showwarning("Tablet bağlantısı", "Canlı servis başlatılamadı; 8765 portunu kullanan eski bağlantı penceresini kapatın ve paneli yeniden açın.", parent=self.window)
            return
        with self.lan.lock:
            if time.monotonic() >= self.lan.expires or self.lan.attempts >= 10:
                self.lan.renew()
        addresses = sorted({i[4][0] for i in socket.getaddrinfo(socket.gethostname(), None, socket.AF_INET) if not i[4][0].startswith("127.")})
        cert = application_root() / "data" / "lan" / "cert.pem"
        fingerprint = hashlib.sha256(ssl.PEM_cert_to_DER_cert(cert.read_text(encoding="utf-8"))).hexdigest() if cert.exists() else ""
        if not addresses or not fingerprint:
            messagebox.showwarning("Tablet bağlantısı", "Yerel ağ adresi veya sertifika bulunamadı.", parent=self.window)
            return
        try:
            import qrcode
            from PIL import Image, ImageTk
        except ImportError:
            messagebox.showerror("Tablet bağlantısı", "QR bileşeni bulunamadı. requirements.txt bağımlılıklarını yükleyin.", parent=self.window)
            return
        dialog = tk.Toplevel(self.window)
        dialog.title("Güvenli tablet eşleştirme")
        ttk.Label(dialog, text="Tabletinizde ebeveyn ayarlarından QR kodu okutun.").pack(padx=20, pady=10)
        address = tk.StringVar(value=addresses[0])
        ttk.Combobox(dialog, textvariable=address, values=addresses, state="readonly").pack(padx=20, fill="x")
        qr_label = ttk.Label(dialog)
        qr_label.pack(padx=20, pady=10)
        status = ttk.Label(dialog)
        status.pack(padx=20, pady=5)
        def render(*_):
            with self.lan.lock:
                if time.monotonic() >= self.lan.expires or self.lan.attempts >= 10:
                    self.lan.renew()
                payload = json.dumps({"v":1,"url":f"https://{address.get()}:8765","pin":fingerprint,"code":self.lan.code}, separators=(",", ":"))
            image = qrcode.make(payload).resize((330,330), Image.Resampling.NEAREST)
            qr_label.image = ImageTk.PhotoImage(image, master=dialog)
            qr_label.configure(image=qr_label.image)
            status.configure(text="Tek kullanımlık kod en fazla 5 dakika geçerlidir. Kimseyle paylaşmayın.")
        address.trace_add("write", render)
        def renew_code():
            with self.lan.lock:
                self.lan.renew()
            render()
        ttk.Button(dialog, text="Yeni kod oluştur", command=renew_code).pack(pady=8)
        def pair_parent():
            if self.family is None or not self.family.authorize():return
            with self.lan.lock:parent_code=self.lan.parents.begin()
            messagebox.showinfo("Ebeveyn cihazı eşleştirme",f"Adres: https://{address.get()}:8765\nSertifika SHA-256: {fingerprint}\nEbeveyn kodu: {parent_code}\n\nKod tek kullanımlıktır ve 5 dakika geçerlidir.",parent=dialog)
        ttk.Button(dialog,text="Ebeveyn telefonu eşleştir",command=pair_parent).pack(pady=8)
        ttk.Button(dialog,text="PC ebeveyn şifresini kurtar",command=lambda: self.family.recover_password(self.lan)).pack(pady=8)

        ttk.Button(dialog, text="Kapat", command=dialog.destroy).pack(pady=8)
        render()

    def live_or_demo(self, live_action, demo_action, minutes=0):
        if self.lan_device:
            self.send_live(live_action, minutes)
        else:
            self.notice.set('Tablet çevrimdışı; komut gönderilmedi.')

    def parent_action(self, action):
        if action == "stop":
            self.device.stop_apps()
            self.notice.set("Simüle uygulamalar kapatıldı; cihaz kilitlendi.")
        elif self.device.powered:
            self.device.shutdown()
            self.notice.set("Simüle tablet kapalı. Gerçek cihaz etkilenmedi.")
        else:
            self.device.power_on()
            self.notice.set("Simüle tablet yeniden başlatıldı.")
        self.refresh()

    def show_usage(self):
        self.show_management()
        self.management.book.select(self.management.pages['analytics'])

    def act(self, action):
        if action == "unlock":
            allowed = self.device.unlock()
            self.notice.set("Sayaç çalışıyor." if allowed else "Süre bitti. Önce bonus ekleyin.")
        elif action == "lock":
            self.device.lock()
            self.notice.set("Cihaz kilitlendi; süre tüketimi durdu.")
        elif action == "bonus":
            self.device.bonus()
            self.ring_total=max(self.ring_total,self.device.remaining)
            self.notice.set("15 dakika eklendi. Kilitliyse Cihazı aç düğmesini kullanın.")
        elif action == "internet":
            self.device.set_internet(not self.device.internet)
            self.notice.set("Simüle internet durumu değiştirildi.")
        self.refresh()

    def send_live(self, action, minutes=0):
        if not self.lan_device:
            self.notice.set("Bağlı fiziksel tablet bulunamadı.")
            return
        if self.lan.devices[self.lan_device].get('protocol') != 3:
            self.notice.set('Bu özellik için yeni APK gerekli.')
            return
        try:
            if action == 'open_device':
                self.lan.send_command(self.lan_device,'open_device')
            else:
                self.lan.send_command(self.lan_device, action, minutes)
            self.notice.set("Komut kuyruğa alındı; tabletin alması bekleniyor.")
        except (KeyError, ValueError) as error:
            self.notice.set(str(error))
        self.refresh()

    def refresh(self):
        with self.lan.lock:
            latest = max(self.lan.devices.items(), key=lambda item: item[1].get('last_seen', 0), default=(None, {}))
            device_id, data = latest[0], dict(latest[1])
        online = bool(device_id and time.time() - data.get('last_seen', 0) < 20 and self.lan_server is not None)
        self.lan_device = device_id if online else None
        self.live_data = data
        self.display_seconds = int(data.get('remaining_ms', 0)) // 1000
        approved = bool(data.get('approved'))
        pending = bool(data.get('pending'))
        command_pending = bool(data.get('command'))
        minutes, seconds = divmod(self.display_seconds, 60)
        self.remaining.set(f'{minutes:02d}:{seconds:02d}' if device_id else '--:--')
        self.display_device = ('Süre açık' if approved else 'Onay bekliyor') if online else 'Çevrimdışı'
        self.display_network = 'PC bağlantısı açık' if online else 'Son alınan süre'
        self.status.set(self.display_device)
        self.live_status.set(f"Tablet {device_id[:8]} · {'Çevrimiçi' if online else 'Çevrimdışı'}" if device_id else 'Henüz eşleşmiş tablet yok')
        if self.lan_server is None:
            self.notice.set('Bağlantı servisi başlatılamadı; diğer panel penceresini kapatın.')
        elif not online:
            self.notice.set('Tablet bekleniyor. Gösterilen süre son alınan bilgidir.')
        elif command_pending:
            self.notice.set('Komut kuyruğa alındı; tabletin alması bekleniyor.')
        elif pending:
            self.notice.set('Çocuğun açma talebi var. Cihazı aç ile onaylayabilirsiniz.')
        else:
            self.notice.set('Tablet verisi alındı. ' + ('Sayaç çalışıyor.' if approved else 'Sayaç ebeveyn onayını bekliyor.'))
        self.unlock_button.state(['!disabled' if online and capable_approval(data) and (pending or (data.get('policy_client') and data.get('profile_id'))) and not command_pending and not approved and self.display_seconds > 0 else 'disabled'])
        self.reject_button.state(['!disabled' if online and capable_approval(data) and pending and not command_pending else 'disabled'])
        self.lock_button.state(['!disabled' if online and not command_pending and approved else 'disabled'])
        self.bonus_button.state(['!disabled' if online and not command_pending else 'disabled'])
        blocked = data.get('internet_state') == 'blocked'
        ready = data.get('vpn_ready', False)
        capable = data.get('protocol') == 3
        self.internet_button.configure(text='İnterneti aç' if blocked else 'İnterneti kapat' if ready else 'Tablette VPN izni gerekli', command=lambda:self.send_live('restore_internet' if self.live_data.get('internet_state') == 'blocked' else 'cut_internet'))
        self.internet_button.state(['!disabled' if online and capable and not command_pending and (ready or blocked) else 'disabled'])
        if data.get('internet_state') in ('error', 'revoked', 'permission_required'):
            self.notice.set('İnternet kontrolü uygulanmadı. Tablette VPN iznini kontrol edin.')
        if blocked: self.display_network = 'İnternet engelli · PC açık'

        caps=data.get('capabilities',{})
        self.block_button.configure(text='AtlasKid dışında kullanımı engelle' if caps.get('kiosk')=='available' else 'Kiosk: Device Owner gerekli')
        self.power_button.configure(text='Ekranı kilitle' if caps.get('screen_lock')=='available' else 'Ekran kilidi: yönetici izni gerekli',state='normal' if online and capable and not command_pending else 'disabled')
        result=data.get('last_result')
        if result and result.get('id')!=self.last_result_id:
            self.events.configure(state='normal');self.events.insert('end',f"{result['status']}: {result['message']}\n");self.events.configure(state='disabled');self.last_result_id=result.get('id')
        if result and online and not pending and not command_pending:self.notice.set(result['status']+': '+result['message'])
        if online and not capable:self.notice.set('Yeni güvenli APK gerekli. Bu panel eski sürüme kontrol komutu göndermez.')
        if self.tray:self.tray.update(device_id if online else None,data.get('request') if pending else None)
        self.draw_ring()

    def save_events(self):
        if self.saved == len(self.device.events):
            return
        try:
            self.log_path.parent.mkdir(parents=True, exist_ok=True)
            with self.log_path.open("a", encoding="utf-8") as stream:
                for event in self.device.events[self.saved:]:
                    stream.write(json.dumps(asdict(event), ensure_ascii=False) + "\n")
            self.saved = len(self.device.events)
            self.log_notice.set("")
        except OSError:
            self.log_notice.set("Olay dosyası yazılamıyor. Kayıtlar bu pencerede tutuluyor.")

    def schedule(self):
        if self.tray:self.tray.drain()
        if not self.closed:
            self.refresh()
            if self.family is not None:
                self.family.tick()
            self.after_id = self.window.after(200, self.schedule)

    def close(self):
        if self.closed:return
        self.closed = True
        if self.management and self.management.window.winfo_exists():self.management.close()
        if self.tray:self.tray.close()
        if self.after_id is not None:
            self.window.after_cancel(self.after_id)
        if hasattr(self.device, "release"):
            self.device.release()
        if self.lan_server is not None:
            if hasattr(self.lan_server, "discovery_stop"):
                self.lan_server.discovery_stop.set()
            self.lan_server.shutdown(); self.lan_server.server_close()
        self.lan.close()
        self.window.destroy()


def main():
    parser = argparse.ArgumentParser(description="Atlaskid masaüstü paneli")
    parser.add_argument("--minutes", type=float, default=None)
    args = parser.parse_args()
    try:
        device = MockDevice(args.minutes * 60) if args.minutes is not None else PersistentDevice(application_root() / "data" / "device.json")
    except (ValueError, OSError, KeyError) as error:
        # OneDrive can temporarily lock the simulation file; keep the live LAN panel usable.
        device = MockDevice()
        print(f"Simülasyon kaydı kullanılamadı; canlı tablet modu açık: {error}")
    except TypeError:
        parser.error("minutes must be a positive finite number")
    window = tk.Tk()
    panel = Panel(window, device)
    try:
        panel.family = FamilyUI(panel, application_root() / "data" / "family.json")
    except (OSError, ValueError, KeyError) as error:
        messagebox.showerror("Ayarlar açılamadı", "Aile ayarları okunamadı. Dosya değiştirilmedi.\n" + str(error), parent=window)
        panel.close()
        return
    try:
        from parent_console.tray import ParentTray
        panel.tray=ParentTray(panel)
    except Exception as e:panel.notice.set('Tepsi bildirimi kullanılamıyor: '+str(e))
    window.mainloop()


if __name__ == "__main__":
    main()
