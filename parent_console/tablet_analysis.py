"""Live parent view of authenticated tablet usage snapshots and education requests."""
import time
from datetime import datetime
import tkinter as tk
from tkinter import ttk, messagebox

class TabletAnalysis:
    def __init__(self, panel):
        self.panel = panel
        self.window = tk.Toplevel(panel.window)
        self.window.title('AtlasKid · Tablet analizi ve çalışmalar')
        self.window.geometry('1000x730')
        body = ttk.Frame(self.window, padding=20); body.pack(fill='both', expand=True)
        ttk.Label(body, text='Tablet analizi', font=('Segoe UI',22,'bold')).pack(anchor='w')
        self.status = tk.StringVar(); ttk.Label(body,textvariable=self.status,wraplength=930).pack(anchor='w',pady=8)
        self.tree = ttk.Treeview(body,columns=('day','app','minutes'),show='headings',height=10)
        for col,label,width in [('day','Tablet tarihi',120),('app','Uygulama paket adı',570),('minutes','Ön planda (dk)',150)]:
            self.tree.heading(col,text=label);self.tree.column(col,width=width)
        self.tree.pack(fill='both',expand=True)
        ttk.Label(body,text='Android yaklaşık süreleri · Son 7 gün · Yenilenen özetler üst üste eklenmez. Web ve video içeriği toplanmaz.',wraplength=930).pack(anchor='w',pady=8)
        ttk.Label(body,text='Eğitim/görev onayı',font=('Segoe UI',16,'bold')).pack(anchor='w')
        self.review = tk.Text(body,height=9,wrap='word');self.review.pack(fill='both',expand=True)
        row=ttk.Frame(body);row.pack(fill='x',pady=10)
        self.approve=ttk.Button(row,text='İnceledim · Görev ödülünü onayla',command=lambda:self.decide(True));self.approve.pack(side='left')
        self.reject=ttk.Button(row,text='Reddet',command=lambda:self.decide(False));self.reject.pack(side='left',padx=8)
        self.device_id=None;self.signature=None;self.job=None
        self.window.protocol('WM_DELETE_WINDOW',self.close)
        self.refresh()

    def refresh(self):
        with self.panel.lan.lock:
            device_id,data=max(self.panel.lan.devices.items(),key=lambda item:item[1].get('last_seen',0),default=(None,{}))
            data=dict(data)
        self.device_id=device_id
        online=bool(device_id and time.time()-data.get('last_seen',0)<20)
        telemetry=data.get('telemetry',{})
        permission=telemetry.get('permission',False)
        stamp=telemetry.get('sampled_at',0)
        summary='Kullanım paylaşımı veya Android kullanım erişimi kapalı.'
        if permission:
            summary=f"Son ölçüm: {datetime.fromtimestamp(stamp/1000):%d.%m %H:%M:%S} · Tablet saat dilimi: {telemetry.get('timezone','')}"
        if not telemetry: summary='Bu APK henüz analiz verisi bildirmedi.'
        self.status.set(f"{device_id[:8] if device_id else 'Tablet yok'} · {'Çevrimiçi' if online else 'Çevrimdışı — son kayıt'}\n{summary}")
        with self.panel.lan.lock:
            pending_attempts=self.panel.lan.rewards.pending(device_id) if device_id else []
        submission=None
        if pending_attempts:
            item=pending_attempts[0]
            submission={'id':item['id'],'title':item['title'],'answers':str(item['answers'])+'\nPuan: '+str(item['score'])+'\nSunucu soruları: '+str(item['questions'])}
        self.attempt_id=submission['id'] if submission else None
        signature=(stamp,str(submission),data.get('reviewed_education'))
        if signature!=self.signature:
            self.tree.delete(*self.tree.get_children())
            for day in telemetry.get('days',[]) if permission else []:
                for app in day['apps']:
                    self.tree.insert('', 'end',values=(day['date'],app['package'],f"{app['foreground_ms']/60000:.1f}"))
            self.review.configure(state='normal');self.review.delete('1.0','end')
            self.review.insert('end',f"{submission['title']}\n\n{submission['answers']}" if submission else 'İncelenecek yeni çalışma yok.')
            self.review.configure(state='disabled');self.signature=signature
        enabled=online and submission and submission['id']!=data.get('reviewed_education') and not data.get('command')
        for button in (self.approve,self.reject):button.state(['!disabled' if enabled else 'disabled'])
        self.job=self.window.after(2000,self.refresh)

    def decide(self,approved):
        try:self.panel.lan.review_attempt(self.device_id,self.attempt_id,approved)
        except (KeyError,ValueError) as e:messagebox.showerror('Çalışma onayı',str(e),parent=self.window)

    def close(self):
        if self.job:self.window.after_cancel(self.job)
        self.window.destroy()
