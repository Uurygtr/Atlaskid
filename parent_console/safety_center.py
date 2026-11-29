"""Read-only Safety Center view of authenticated tablet reports.

Absent fields stay unknown and an old report is never labelled live.
No location, microphone or camera access is requested here.
"""
from datetime import datetime

TEXT = {
    "tr": {"online":"Çevrimiçi", "offline":"Çevrimdışı", "unknown":"Bilinmiyor", "yes":"Evet", "no":"Hayır", "not_reported":"Cihazdan bildirilmedi", "unavailable":"Henüz kullanılamıyor", "pending":"Onay bekliyor", "active":"Etkin", "idle":"Etkin değil", "never":"Henüz eşzamanlanmadı"},
    "en": {"online":"Online", "offline":"Offline", "unknown":"Unknown", "yes":"Yes", "no":"No", "not_reported":"Not reported by device", "unavailable":"Not available yet", "pending":"Awaiting approval", "active":"Active", "idle":"Not active", "never":"Not yet synchronized"},
}

def safety_snapshot(state, now, language="tr"):
    """Make a display-only snapshot; no stale reading is called live."""
    t=TEXT.get(language,TEXT["tr"])
    seen=state.get("last_seen")
    seen=seen if type(seen) in (int,float) and 0 < seen <= now else None
    online=seen is not None and now-seen < 20
    caps=state.get("capabilities") if isinstance(state.get("capabilities"),dict) else {}
    def boolean(key):
        v=caps.get(key)
        return t["yes"] if v is True else t["no"] if v is False else t["unknown"]
    remaining=state.get("remaining_ms")
    remaining=(f"{remaining/60000:.1f} dk" if language=="tr" else f"{remaining/60000:.1f} min") if type(remaining) is int and remaining>=0 else t["unknown"]
    session_labels={
        "tr":{"CHILD_ACTIVE":"Kullanım açık","WAITING_FOR_PARENT":"Ebeveyn bekleniyor","APPROVAL_PENDING":"Onay bekleniyor","TIME_EXPIRED":"Süre doldu","PAUSED_BY_PARENT":"Ebeveyn duraklattı","LOCKED_BY_PARENT":"Ebeveyn kilitledi","OFFLINE_LOCKED":"Çevrimdışı kilitli"},
        "en":{"CHILD_ACTIVE":"Session active","WAITING_FOR_PARENT":"Waiting for parent","APPROVAL_PENDING":"Awaiting approval","TIME_EXPIRED":"Time expired","PAUSED_BY_PARENT":"Paused by parent","LOCKED_BY_PARENT":"Locked by parent","OFFLINE_LOCKED":"Offline and locked"},
    }
    status=state.get("device_status") if isinstance(state.get("device_status"),dict) else {}
    status_seen=state.get("device_status_received_at")
    status_fresh=type(status_seen) in (int,float) and 0<status_seen<=now and now-status_seen<20 and online
    # Do not present last week's battery as a current value just because an old client synced.
    if not status_fresh:status={}
    percent=status.get("battery_percent")
    battery=f"%{percent}" if type(percent) is int and 0<=percent<=100 else t["not_reported"]
    charging=status.get("charging")
    charging=t["yes"] if charging is True else t["no"] if charging is False else t["not_reported"]
    networks={"tr":{"wifi":"Wi-Fi","cellular":"Mobil ağ","ethernet":"Ethernet","other":"Diğer ağ","none":"Bağlantı yok"},"en":{"wifi":"Wi-Fi","cellular":"Cellular","ethernet":"Ethernet","other":"Other network","none":"No connection"}}
    network=networks.get(language,networks["tr"]).get(status.get("network"),t["not_reported"])
    if status.get("network_validated") is False:network += " · " + ("internet doğrulanmadı" if language=="tr" else "internet not validated")
    raw_session=state.get("state")
    session=session_labels.get(language,session_labels["tr"]).get(raw_session,raw_session or t["unknown"])
    result=state.get("policy_result") if isinstance(state.get("policy_result"),dict) else {}
    return {
        "connection":t["online"] if online else t["offline"],
        "last_seen":datetime.fromtimestamp(seen).strftime("%d.%m.%Y %H:%M:%S") if seen else t["never"],
        "session":str(session),
        "remaining":remaining,
        "owner":t["yes"] if caps.get("device_owner")=="available" else t["no"] if caps.get("device_owner")=="requires Device Owner" else t["unknown"],
        "managed":boolean("managed_enabled"),
        "kiosk":boolean("lock_task_active"),
        "policy":str(result.get("message") or t["not_reported"]),
        "battery":battery, "charging":charging, "network":network,
        "location":t["unavailable"], "calls":t["unavailable"],
        "stale":not online,
    }


class SafetyCenter:
    """Native read-only dashboard; it intentionally has no unimplemented actions."""
    LABELS={
        "tr":{"title":"Ailenin güvenlik merkezi", "subtitle":"Eşleştirilmiş tabletin son doğrulanmış raporu", "stale":"Çevrimdışı: değerler son rapora aittir; canlı durumu göstermeyebilir.", "live":"Değerler tabletin son eşzamanlama raporundan alınmıştır.", "connection":"Bağlantı", "last_seen":"Son eşzamanlama", "session":"Oturum durumu", "remaining":"Kalan süre", "owner":"Cihaz sahipliği", "managed":"Yönetilen mod", "kiosk":"Kiosk kilidi", "policy":"Son politika sonucu", "battery":"Pil", "charging":"Şarj durumu", "network":"Tablet ağı", "location":"Konum paylaşımı", "calls":"Sesli ve görüntülü görüşme", "privacy":"Konum ve arama özellikleri henüz uygulanmadı. Kamera veya mikrofon açılmaz, konum istenmez."},
        "en":{"title":"Family safety center", "subtitle":"Latest authenticated report from the paired tablet", "stale":"Offline: values are from the last report and may not reflect the current state.", "live":"Values come from the tablet's latest synchronization report.", "connection":"Connection", "last_seen":"Last synchronization", "session":"Session state", "remaining":"Time remaining", "owner":"Device owner", "managed":"Managed mode", "kiosk":"Kiosk lock", "policy":"Last policy result", "battery":"Battery", "charging":"Charging", "network":"Tablet network", "location":"Location sharing", "calls":"Audio and video calls", "privacy":"Location and calls are not implemented yet. No camera, microphone or location access is requested."},
    }
    def __init__(self, parent):
        import tkinter as tk
        from tkinter import ttk
        self.tk=tk; self.parent=parent; self.language=tk.StringVar(value="Türkçe"); self.state={}; self.now=0
        header=ttk.Frame(parent);header.pack(fill="x",pady=(0,12))
        self.title=tk.StringVar();self.subtitle=tk.StringVar();self.notice=tk.StringVar();self.privacy=tk.StringVar()
        ttk.Label(header,textvariable=self.title,style="Title.TLabel").pack(side="left")
        language=ttk.Combobox(header,textvariable=self.language,values=("Türkçe","English"),state="readonly",width=12)
        language.pack(side="right");language.bind("<<ComboboxSelected>>",lambda _e:self.update(self.state,self.now))
        ttk.Label(parent,textvariable=self.subtitle).pack(anchor="w")
        ttk.Label(parent,textvariable=self.notice,wraplength=950).pack(anchor="w",pady=(4,12))
        grid=ttk.Frame(parent);grid.pack(fill="both",expand=True)
        self.names={};self.values={}
        fields=("connection","last_seen","session","remaining","owner","managed","kiosk","policy","battery","charging","network","location","calls")
        for i,key in enumerate(fields):
            card=tk.Frame(grid,bg="#FFFFFF",highlightbackground="#E9E3F3",highlightthickness=1,padx=16,pady=12)
            card.grid(row=i//3,column=i%3,sticky="nsew",padx=5,pady=5)
            grid.columnconfigure(i%3,weight=1,uniform="cards")
            self.names[key]=tk.StringVar();self.values[key]=tk.StringVar()
            tk.Label(card,textvariable=self.names[key],bg="#FFFFFF",fg="#77718A",font=("Segoe UI",10),anchor="w").pack(fill="x")
            tk.Label(card,textvariable=self.values[key],bg="#FFFFFF",fg="#27233D",font=("Segoe UI",12,"bold"),anchor="w",justify="left",wraplength=280).pack(fill="x",pady=(5,0))
        ttk.Label(parent,textvariable=self.privacy,wraplength=1000).pack(anchor="w",pady=(12,0))
        self.update({},0)
    def update(self,state,now):
        self.state=state;self.now=now;lang="en" if self.language.get()=="English" else "tr";labels=self.LABELS[lang];data=safety_snapshot(state,now,lang)
        self.title.set(labels["title"]);self.subtitle.set(labels["subtitle"]);self.notice.set(labels["stale"] if data["stale"] else labels["live"]);self.privacy.set(labels["privacy"])
        for key in self.names:self.names[key].set(labels[key]);self.values[key].set(data[key])
