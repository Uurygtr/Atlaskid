"""Child-screen and location prototypes; no real device or location access."""
import tkinter as tk
from tkinter import ttk


class TabletPreview:
    def __init__(self, panel):
        self.panel = panel
        self.window = tk.Toplevel(panel.window)
        self.window.title("Atlaskid — Çocuk uygulaması (PC demosu)")
        self.window.geometry("480x400")
        self.window.minsize(440, 360)
        body = ttk.Frame(self.window, padding=28)
        body.pack(fill="both", expand=True)
        ttk.Label(body, text="Merhaba, küçük kaşif!", font=("Segoe UI", 21, "bold")).pack(pady=16)
        ttk.Label(body, text="Burası tabletteki çocuk uygulamasının örnek ekranı.", wraplength=380).pack(pady=12)
        self.state = tk.StringVar()
        ttk.Label(body, textvariable=self.state, wraplength=380, font=("Segoe UI", 14)).pack(pady=16)
        ttk.Label(body, text="Uygulamadan çıkmak için ebeveyn şifresi gerekir.", wraplength=380).pack(pady=12)
        self.exit_button = ttk.Button(body, text="Uygulamadan çık", command=self.request_exit)
        self.exit_button.pack(pady=12)
        self.window.protocol("WM_DELETE_WINDOW", self.request_exit)
        self.render()

    def render(self):
        if not self.window.winfo_exists():
            return
        device = self.panel.device
        if not device.powered:
            self.state.set("Tablet kapalı · DEMO")
        elif device.locked:
            self.state.set("Şimdi mola zamanı.")
        else:
            self.state.set("Ekran zamanın başladı. İyi eğlenceler!")

    def request_exit(self):
        if self.panel.family is None or not self.panel.family.authorize():
            return
        self.panel.device.lock()
        self.panel.device._record("Çocuk uygulamasından ebeveyn şifresiyle çıkıldı (demo).")
        self.window.destroy()
        self.panel.refresh()


class LocationPreview:
    """Animated fictional street map, no network or real location collection."""
    def __init__(self, panel):
        self.panel = panel
        self.window = tk.Toplevel(panel.window)
        self.window.title("Atlaskid — Canlı konum demosu")
        self.window.geometry("740x650")
        self.window.minsize(640, 580)
        self.after_id = None
        self.step = 0
        self.active = True
        body = ttk.Frame(self.window, padding=20)
        body.pack(fill="both", expand=True)
        ttk.Label(body, text="Tablet nerede?", style="Title.TLabel").pack(anchor="w")
        ttk.Label(body, text="CANLI DEMO · Şematik örnek harita, gerçek GPS değildir.", foreground="#76501D", wraplength=600).pack(anchor="w", pady=10)
        self.canvas = tk.Canvas(body, background="#F3F0E8", highlightthickness=0, height=350)
        self.canvas.pack(fill="both", expand=True)
        self.canvas.bind("<Configure>", lambda event: self.draw())
        self.state = tk.StringVar()
        ttk.Label(body, textvariable=self.state, wraplength=600).pack(anchor="w", pady=12)
        actions = ttk.Frame(body)
        actions.pack(fill="x")
        ttk.Button(actions, text="Demoyu sürdür", command=self.show_sample).pack(side="left")
        ttk.Button(actions, text="Sinyali kes (demo)", command=self.clear).pack(side="left", padx=8)
        self.window.protocol("WM_DELETE_WINDOW", self.close)
        self.update_position()

    def draw(self):
        c = self.canvas
        c.delete("all")
        w, h = max(c.winfo_width(), 400), max(c.winfo_height(), 240)
        def box(x1,y1,x2,y2,color):
            c.create_rectangle(x1*w,y1*h,x2*w,y2*h,fill=color,outline="")
        box(.04,.08,.3,.34,"#DCEAD7")
        box(.4,.08,.63,.34,"#E7DFF0")
        box(.75,.08,.95,.34,"#F4DFCD")
        box(.04,.59,.3,.91,"#E6DFC9")
        box(.4,.59,.63,.91,"#DCEAD7")
        box(.75,.59,.95,.91,"#D8E8EE")
        for x in (.35,.69):
            c.create_line(x*w,0,x*w,h,fill="#FFFFFF",width=25)
            c.create_line(x*w,0,x*w,h,fill="#D9D5CA",dash=(5,8))
        c.create_line(0,.47*h,w,.47*h,fill="#FFFFFF",width=30)
        c.create_line(0,.47*h,w,.47*h,fill="#D9D5CA",dash=(5,8))
        for x,y,text in ((.17,.2,"Park"),(.51,.2,"Okul"),(.85,.2,"Ev"),(.17,.74,"Kütüphane"),(.51,.74,"Bahçe"),(.85,.74,"Spor alanı")):
            c.create_text(x*w,y*h,text=text,fill="#666476",font=("Segoe UI",11))
        # Reversible route on the horizontal road, constant speed.
        fraction = self.step % 100
        progress = fraction / 50 if fraction <= 50 else (100-fraction)/50
        self.x = .12 + .76 * progress
        x,y=self.x*w,.47*h
        color = "#726298" if self.active else "#898989"
        c.create_oval(x-23,y-23,x+23,y+23,outline=color,width=2)
        c.create_oval(x-10,y-10,x+10,y+10,fill=color,outline="#FFFFFF",width=3)
        c.create_text(x,y-35,text="Tablet · DEMO" if self.active else "Son örnek konum",fill=color,font=("Segoe UI",10,"bold"))
        c.create_text(10,h-10,text="Şematik harita · Yerler ve rota kurgusaldır",anchor="sw",fill="#666476",font=("Segoe UI",9))

    def update_position(self):
        from datetime import datetime
        self.after_id = None
        if not self.active:
            return
        self.draw()
        self.state.set(f"Hareketli örnek konum · 41.00000, {29 + self.x/100:.5f}\nDemo güncellemesi: {datetime.now():%H:%M:%S} · Gerçek cihaz konumu değildir.")
        self.step += 1
        self.after_id = self.window.after(1000, self.update_position)

    def clear(self):
        self.active = False
        if self.after_id is not None:
            self.window.after_cancel(self.after_id)
            self.after_id = None
        self.draw()
        self.state.set("Sinyal yok (DEMO). Son örnek nokta sabit tutuluyor; canlı konum alınmıyor.")

    def show_sample(self):
        if self.after_id is not None:
            self.window.after_cancel(self.after_id)
        self.active = True
        self.update_position()

    def close(self):
        if self.after_id is not None:
            self.window.after_cancel(self.after_id)
        self.window.destroy()
