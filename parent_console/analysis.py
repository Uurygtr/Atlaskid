"""Date-filtered parent analytics. Demo and measured PC usage never mix."""
import calendar
from datetime import datetime, date, timedelta, timezone
import tkinter as tk
from tkinter import ttk
from parent_console.usage import UsageWindow as DetailWindow

COLORS={"Oyun":"#8F78D4", "YouTube":"#EDB28D", "İnternet":"#7BB89F", "PC simülasyonu":"#78A4D2"}


def period_range(anchor, period):
    if period=="Günlük":
        start=anchor
        end=start+timedelta(days=1)
    elif period=="Haftalık":
        start=anchor-timedelta(days=anchor.weekday())
        end=start+timedelta(days=7)
    elif period=="Aylık":
        start=anchor.replace(day=1)
        end=(start.replace(day=28)+timedelta(days=4)).replace(day=1)
    else:
        start=date(anchor.year,1,1)
        end=date(anchor.year+1,1,1)
    return start,end


def demo_rows(today):
    rows=[]
    for offset in range(730):
        day=today-timedelta(days=offset)
        for kind,hour,base in (("Oyun",17,22),("YouTube",16,16),("İnternet",18,10)):
            minutes=base+(day.toordinal()*7+hour)%19
            rows.append((datetime(day.year,day.month,day.day,hour,tzinfo=timezone.utc),kind,minutes))
    return rows


def aggregate(rows, anchor, period):
    start,end=period_range(anchor,period)
    count=24 if period=="Günlük" else 12 if period=="Yıllık" else (end-start).days
    buckets=[{} for _ in range(count)]
    totals={}
    selected=[]
    for timestamp,kind,minutes in rows:
        if start<=timestamp.date()<end:
            index=timestamp.hour if period=="Günlük" else timestamp.month-1 if period=="Yıllık" else (timestamp.date()-start).days
            buckets[index][kind]=buckets[index].get(kind,0)+minutes
            totals[kind]=totals.get(kind,0)+minutes
            selected.append((timestamp,kind,minutes))
    return start,end,buckets,totals,selected


class UsageWindow:
    def __init__(self,parent,device=None):
        self.device=device
        self.anchor=datetime.now(timezone.utc).date()
        self.window=tk.Toplevel(parent)
        self.window.title("Atlaskid — Ebeveyn Analiz")
        self.window.geometry("1080x780")
        self.window.minsize(900,680)
        body=ttk.Frame(self.window,padding=22)
        body.pack(fill="both",expand=True)
        ttk.Label(body,text="Ebeveyn Analiz",style="Title.TLabel").pack(anchor="w")
        ttk.Label(body,text="Ekran zamanını dönemlere göre keşfedin.",style="Sub.TLabel").pack(anchor="w",pady=(2,12))
        controls=ttk.Frame(body)
        controls.pack(fill="x")
        self.period=tk.StringVar(value="Haftalık")
        self.source=tk.StringVar(value="DEMO")
        for text in ("Günlük","Haftalık","Aylık","Yıllık"):
            ttk.Radiobutton(controls,text=text,variable=self.period,value=text,command=self.refresh).pack(side="left",padx=5)
        source=ttk.Combobox(controls,textvariable=self.source,values=("DEMO","PC simülasyonu"),state="readonly",width=18)
        source.pack(side="right")
        source.bind("<<ComboboxSelected>>",lambda e:self.refresh())
        nav=ttk.Frame(body)
        nav.pack(fill="x",pady=10)
        ttk.Button(nav,text="‹ Önceki",command=lambda:self.move(-1)).pack(side="left")
        self.range=tk.StringVar()
        ttk.Label(nav,textvariable=self.range).pack(side="left",padx=14)
        ttk.Button(nav,text="Sonraki ›",command=lambda:self.move(1)).pack(side="left")
        ttk.Button(nav,text="Bugün",command=self.today).pack(side="right")
        self.disclosure=tk.StringVar()
        ttk.Label(body,textvariable=self.disclosure,foreground="#826135",wraplength=960).pack(anchor="w",pady=(0,10))
        cards=ttk.Frame(body)
        cards.pack(fill="x")
        self.metrics=[]
        for title,color in (("Toplam ekran süresi","#EAE3F8"),("Günlük ortalama","#E2F0E6"),("En çok kullanılan","#FCE7DC")):
            card=tk.Frame(cards,bg=color,padx=14,pady=12)
            card.pack(side="left",fill="x",expand=True,padx=4)
            value=tk.StringVar()
            tk.Label(card,textvariable=value,bg=color,fg="#43375F",font=("Segoe UI",20,"bold")).pack(anchor="w")
            tk.Label(card,text=title,bg=color,fg="#665D76",font=("Segoe UI",10)).pack(anchor="w")
            self.metrics.append(value)
        self.chart=tk.Canvas(body,height=265,bg="#FFFFFF",highlightthickness=0)
        self.chart.pack(fill="both",expand=True,pady=14)
        self.chart.bind("<Configure>",lambda e:self.draw())
        self.chart.bind("<Motion>",self.hover)
        self.hint=tk.StringVar(value="Çubukların üzerine gelerek süreleri görün.")
        ttk.Label(body,textvariable=self.hint,style="Sub.TLabel").pack(anchor="w")
        self.table=ttk.Treeview(body,columns=("time","kind","minutes"),show="headings",height=4)
        for col,title in (("time","Kayıt zamanı (UTC)"),("kind","Kategori"),("minutes","Süre (dk)")):
            self.table.heading(col,text=title)
        self.table.pack(fill="x",pady=8)
        footer=ttk.Frame(body)
        footer.pack(fill="x")
        ttk.Button(footer,text="Örnek içerik ayrıntıları",command=lambda:DetailWindow(self.window)).pack(side="left")
        ttk.Button(footer,text="Yenile",command=self.refresh).pack(side="right")
        self.data=None
        self.refresh()

    def today(self):
        self.anchor=datetime.now(timezone.utc).date()
        self.refresh()

    def move(self,direction):
        start,end=period_range(self.anchor,self.period.get())
        self.anchor=start-timedelta(days=1) if direction<0 else end
        self.refresh()

    def refresh(self):
        if self.source.get()=="DEMO":
            rows=demo_rows(datetime.now(timezone.utc).date())
            self.disclosure.set("DEMO · Kurgusal veriler. YouTube, İnternet kategorisinden ayrıdır; toplamda iki kez sayılmaz.")
        else:
            records=getattr(self.device,"usage",{})
            rows=[(datetime.strptime(key,"%Y-%m-%dT%H").replace(tzinfo=timezone.utc),"PC simülasyonu",value/60) for key,value in records.items()]
            self.disclosure.set("PC simülasyonu · Yalnızca panel çalışırken ölçülen açık cihaz süresi. Gerçek tablet/oyun geçmişi değildir.")
        self.data=aggregate(rows,self.anchor,self.period.get())
        start,end,buckets,totals,selected=self.data
        self.range.set(f"{start:%d.%m.%Y} – {end-timedelta(days=1):%d.%m.%Y} · UTC")
        total=sum(totals.values())
        elapsed=max(1,min((end-start).days,(datetime.now(timezone.utc).date()-start).days+1))
        self.metrics[0].set(f"{total/60:.1f} saat" if total>=60 else f"{total:.1f} dk")
        self.metrics[1].set(f"{total/elapsed:.1f} dk")
        self.metrics[2].set(max(totals,key=totals.get) if totals else "Veri yok")
        for item in self.table.get_children():
            self.table.delete(item)
        for timestamp,kind,minutes in sorted(selected,reverse=True)[:100]:
            self.table.insert("","end",values=(timestamp.strftime("%d.%m.%Y %H:%M"),kind,f"{minutes:.1f}"))
        self.hint.set("Son 100 kayıt aşağıda. Grafik ve toplamlar seçili dönemin tüm kayıtlarını içerir.")
        self.draw()

    def draw(self):
        if self.data is None:
            return
        c=self.chart
        c.delete("all")
        w,h=max(750,c.winfo_width()),max(250,c.winfo_height())
        start,end,buckets,totals,selected=self.data
        c.create_text(18,20,text="Zamana göre kullanım · dakika",anchor="w",font=("Segoe UI",11,"bold"),fill="#43375F")
        if not selected:
            c.create_text(w/2,h/2,text="Bu dönem için kayıt yok",fill="#827991",font=("Segoe UI",16))
            self.bars=[]
            return
        left,right,top,bottom=48,w*.70,52,h-45
        maximum=max(1,max(sum(b.values()) for b in buckets))
        for i in range(5):
            y=bottom-(bottom-top)*i/4
            c.create_line(left,y,right,y,fill="#EEEAF4")
            c.create_text(left-6,y,text=f"{maximum*i/4:.0f}",anchor="e",fill="#827991",font=("Segoe UI",8))
        width=(right-left)/len(buckets)
        self.bars=[]
        for i,bucket in enumerate(buckets):
            x=left+i*width+2
            y=bottom
            for kind,minutes in bucket.items():
                height=minutes/maximum*(bottom-top)
                c.create_rectangle(x,y-height,x+max(2,width-5),y,fill=COLORS[kind],outline="")
                y-=height
            self.bars.append((x,x+width,i,bucket))
            if len(buckets)<=12 or i%3==0:
                label=str(i) if self.period.get()=="Günlük" else str(i+1)
                c.create_text(x+width/2,bottom+14,text=label,fill="#827991",font=("Segoe UI",8))
        c.create_text((left+right)/2,h-8,text="Saat" if self.period.get()=="Günlük" else "Ay" if self.period.get()=="Yıllık" else "Dönemdeki gün",fill="#827991",font=("Segoe UI",8))
        cx,cy=w*.85,105
        total=sum(totals.values())
        angle=90
        for kind,minutes in totals.items():
            extent=minutes/total*360 if total else 0
            c.create_arc(cx-53,cy-53,cx+53,cy+53,start=angle,extent=-extent,fill=COLORS[kind],outline="#FFFFFF",style="pieslice")
            angle-=extent
        c.create_oval(cx-33,cy-33,cx+33,cy+33,fill="#FFFFFF",outline="")
        c.create_text(cx,cy,text="Dağılım",fill="#65587D",font=("Segoe UI",9,"bold"))
        for i,(kind,minutes) in enumerate(totals.items()):
            y=175+i*21
            c.create_oval(w*.74,y-4,w*.74+8,y+4,fill=COLORS[kind],outline="")
            c.create_text(w*.74+14,y,text=f"{kind} %{minutes/total*100:.0f}",anchor="w",fill="#65587D",font=("Segoe UI",9))

    def hover(self,event):
        for x1,x2,index,bucket in getattr(self,"bars",[]):
            if x1<=event.x<=x2:
                self.hint.set(f"Dilim {index+1}: "+(" · ".join(f"{kind}: {minutes:.1f} dk" for kind,minutes in bucket.items()) or "Kayıt yok"))
                break
