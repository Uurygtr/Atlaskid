"""Parent-owned management UI. Every read/write is scoped to the selected paired device."""
import json
import time
import tkinter as tk
from tkinter import ttk, messagebox
from parent_console.policy_store import TYPES
from parent_console.reward_engine import CATEGORIES
from parent_console.safety_center import SafetyCenter

class ManagementWindow:
    def __init__(self,panel):
        self.panel=panel;self.bridge=panel.lan
        self.window=tk.Toplevel(panel.window);self.window.title('AtlasKid · Yönetim');self.window.geometry('1180x820');self.window.minsize(920,650)
        style=ttk.Style(self.window);style.theme_use('clam')
        self.window.configure(bg='#FAF9F7');style.configure('TFrame',background='#FAF9F7');style.configure('TLabel',background='#FAF9F7',foreground='#27233D')
        style.configure('Management.TNotebook',background='#FAF9F7',borderwidth=0)
        style.configure('Management.TNotebook.Tab',padding=(12,10),font=('Segoe UI',11),background='#EEE7FC')
        style.map('Management.TNotebook.Tab',background=[('selected','#DCCEF8')])
        style.configure('Management.Treeview',font=('Segoe UI',10),rowheight=32,background='#FFFFFF',fieldbackground='#FFFFFF',foreground='#27233D')
        style.configure('Management.Treeview.Heading',font=('Segoe UI',10,'bold'),background='#EEE7FC',padding=8)
        style.configure('Title.TLabel',font=('Segoe UI',25,'bold'),foreground='#27233D')
        self.device=tk.StringVar(value=panel.lan_device or '')
        top=ttk.Frame(self.window,padding=12);top.pack(fill='x')
        ttk.Label(top,text='AtlasKid',style='Title.TLabel').pack(side='left')
        self.selector=ttk.Combobox(top,textvariable=self.device,state='readonly',width=30);self.selector.pack(side='right')
        self.selector.bind('<<ComboboxSelected>>',lambda e:self.refresh(True))
        self.notice=tk.StringVar();ttk.Label(self.window,textvariable=self.notice,wraplength=1100).pack(fill='x',padx=16,pady=6)
        self.book=ttk.Notebook(self.window,style='Management.TNotebook');self.book.pack(fill='both',expand=True,padx=12,pady=12)
        self.pages={}
        for key,label in [('overview','Genel bakış'),('safety','Güvenlik Merkezi'),('analytics','Analiz'),('apps','Uygulamalar'),('web','Siteler'),('tasks','Görevler'),('children','Çocuklar'),('devices','Cihazlar'),('settings','Ayarlar')]:
            page=ttk.Frame(self.book,padding=14);self.book.add(page,text=label);self.pages[key]=page
        self.overview=self.text(self.pages['overview'])
        self.safety=SafetyCenter(self.pages['safety'])
        self.analysis_summary=tk.StringVar();ttk.Label(self.pages['analytics'],textvariable=self.analysis_summary,wraplength=1000).pack(fill='x')
        self.chart_kind=tk.StringVar(value='Günlük kullanım')
        kind=ttk.Combobox(self.pages['analytics'],textvariable=self.chart_kind,state='readonly',values=['Günlük kullanım','Uygulama süreleri','Görev kategorileri','Görev başarısı','Engellenen DNS sorguları'])
        kind.pack(anchor='w',pady=8);kind.bind('<<ComboboxSelected>>',lambda e:self.refresh())
        self.chart=tk.Canvas(self.pages['analytics'],height=310,bg='#FAF9F7',highlightthickness=0);self.chart.pack(fill='both',expand=True)
        self.analytics_text=self.text(self.pages['analytics'],height=9)
        self.apps=self.tree(self.pages['apps'],('Ad','Paket','Sürüm','Durum','Bugün (dk)','Kurallar','Askıda'))
        self.apps.bind('<<TreeviewSelect>>',self.select_app)
        self.policy_form(self.pages['apps'],False)
        self.web=self.tree(self.pages['web'],('Alan adı','Kural','Öncelik','Etkin','Bitiş'))
        self.web.bind('<<TreeviewSelect>>',self.select_web)
        ttk.Label(self.pages['web'],text='DNS denetimi: HTTPS içeriği okunmaz. Tarayıcı DoH, özel DNS, önbellek ve doğrudan IP erişimi tam olarak filtrelenmez.',wraplength=1050).pack(fill='x',pady=8)
        self.policy_form(self.pages['web'],True)
        self.tasks=self.tree(self.pages['tasks'],('Görev','Kategori','Ödül (dk)','Doğrulama','Etkin'))
        self.tasks.bind('<<TreeviewSelect>>',self.select_task)
        self.task_form()
        self.profile_form()
        self.device_status=tk.StringVar();ttk.Label(self.pages['devices'],textvariable=self.device_status,wraplength=1000).pack(fill='x',pady=8)
        self.devices_tree=self.tree(self.pages['devices'],('Özellik','Durum'))
        self.devices_text=self.text(self.pages['devices'],height=8)
        self.text(self.pages['settings'],text='Bağlantı: panelin içindeki HTTPS hizmeti ve anlık değişiklik kanalı.\nEşleştirme ve cihaz yetkileri ana panelden yönetilir.\n\nÇocuk yeni süre veya onay üretemez. Kurallar PC’de saklanır ve tablete doğrulanmış olarak iletilir.\n\nDevice Owner kurulumu bu panelden otomatik yapılmaz. Fabrika ayarı veya hesap silme komutu gönderilmez.\n\nGörev takvimleri PC yerel saatini, uygulama saat kuralları tablet yerel saatini kullanır. Cihazların saat dilimini aynı tutun.\nBu masaüstü yönetim ekranı mobil web arayüzü değildir.')
        self.loaded=None;self.task_id=None;self.task_content_kind=None;self.app_policy_id=None;self.web_policy_id=None
        self.window.protocol('WM_DELETE_WINDOW',self.close);self.timer=None
        self.refresh(True);self.schedule()
    def text(self,parent,text='',height=20):
        w=tk.Text(parent,wrap='word',height=height,font=('Segoe UI',11),bg='#FAF9F7',fg='#27233D',relief='flat');w.pack(fill='both',expand=True);self.set_text(w,text);return w
    def set_text(self,w,value):w.configure(state='normal');w.delete('1.0','end');w.insert('1.0',value);w.configure(state='disabled')
    def tree(self,parent,columns):
        frame=ttk.Frame(parent);frame.pack(fill='both',expand=True)
        w=ttk.Treeview(frame,columns=columns,show='headings',height=9,style='Management.Treeview')
        for col in columns:w.heading(col,text=col);w.column(col,width=150,minwidth=80)
        scroll=ttk.Scrollbar(frame,orient='vertical',command=w.yview);w.configure(yscrollcommand=scroll.set)
        scroll.pack(side='right',fill='y');w.pack(fill='both',expand=True);return w
    def rows(self,w,rows):
        selected=w.selection();w.delete(*w.get_children())
        for key,values in rows:w.insert('','end',iid=key,values=values)
        for key in selected:
            if w.exists(key):w.selection_set(key)
    def field(self,frame,label,var,column,row=0,values=None):
        ttk.Label(frame,text=label).grid(row=row,column=column,sticky='w',padx=4)
        w=ttk.Combobox(frame,textvariable=var,values=values,state='readonly',width=22) if values else ttk.Entry(frame,textvariable=var,width=24)
        w.grid(row=row+1,column=column,sticky='ew',padx=4,pady=(2,8));frame.columnconfigure(column,weight=1);return w
    def policy_form(self,page,web):
        f=ttk.Frame(page);f.pack(fill='x',pady=8)
        values={'target':'','type':'WEB_BLOCK' if web else 'APP_BLOCK','priority':'100','dailyLimit':'30','allowedFrom':'00:00','allowedUntil':'00:00','weekDays':'1,2,3,4,5,6,7','temporary':'0'}
        variables={k:tk.StringVar(value=v) for k,v in values.items()};variables['enabled']=tk.BooleanVar(value=True)
        setattr(self,'web_vars' if web else 'app_vars',variables)
        self.field(f,'Alan adı' if web else 'Paket',variables['target'],0)
        self.field(f,'Kural',variables['type'],1,values=['WEB_BLOCK','WEB_ALLOW'] if web else ['APP_BLOCK','APP_ALLOW','APP_DAILY_LIMIT','APP_TIME_WINDOW'])
        self.field(f,'Öncelik (eşitse engel kazanır)',variables['priority'],2)
        self.field(f,'Geçerlilik (dk, 0 = sürekli)' if web else 'Günlük sınır (dk)',variables['temporary' if web else 'dailyLimit'],3)
        self.field(f,'Başlangıç',variables['allowedFrom'],0,3);self.field(f,'Bitiş (aynı = tüm gün)',variables['allowedUntil'],1,3)
        self.field(f,'Günler (1=Pzt, 7=Paz)',variables['weekDays'],2,3)
        ttk.Checkbutton(f,text='Etkin',variable=variables['enabled']).grid(row=4,column=3)
        ttk.Button(f,text='Kuralı kaydet ve gönder',command=lambda:self.save_policy(web)).grid(row=5,column=0,columnspan=2,sticky='ew',pady=8)
        ttk.Button(f,text='Yeni kural',command=lambda:self.new_policy(web)).grid(row=5,column=2,columnspan=2,sticky='ew')
    def new_policy(self,web):
        setattr(self,'web_policy_id' if web else 'app_policy_id',None)
        self.notice.set('Yeni kural: hedefi ve kural türünü seçin.')
    def select_app(self,event=None):
        chosen=self.apps.selection()
        if chosen:self.app_vars['target'].set(chosen[0]);self.app_policy_id=None
    def select_web(self,event=None):
        chosen=self.web.selection()
        if not chosen:return
        rule=next((p for p in self.snapshot['policies'] if p['id']==chosen[0]),None)
        if rule:
            self.web_policy_id=rule['id']
            for k,v in self.web_vars.items():
                if k in rule:v.set(','.join(map(str,rule[k])) if k=='weekDays' else rule[k])
            self.web_vars['temporary'].set(max(0,round((rule.get('expiresAt',0)-time.time()*1000)/60000)))
    def save_policy(self,web):
        def action():
            v=self.web_vars if web else self.app_vars
            p={k:x.get() for k,x in v.items() if k not in ('temporary','dailyLimit')};p['priority']=int(p['priority']);p['weekDays']=[int(d.strip()) for d in p['weekDays'].split(',') if d.strip()]
            if p['type']=='APP_DAILY_LIMIT':p['dailyLimit']=int(v['dailyLimit'].get())
            p['expiresAt']=int(time.time()*1000)+int(v['temporary'].get())*60000 if web and int(v['temporary'].get())>0 else 0
            key=self.web_policy_id if web else self.app_policy_id
            # Reusing the same target/type edits its existing rule, preserving unrelated rules.
            if not key:key=next((r['id'] for r in self.snapshot['policies'] if r['target']==p['target'] and r['type']==p['type']),None)
            if key:p['id']=key
            self.bridge.update_policy(self.require_device(),p)
        self.run(action)
    def profile_form(self):
        page=self.pages['children'];self.profile_vars={k:tk.StringVar() for k in ('name','birthYear','dailyMinutes','newAppPolicy','allowedFrom','allowedUntil')}
        for i,(k,label) in enumerate([('name','Ad'),('birthYear','Doğum yılı'),('dailyMinutes','Günlük süre (dk)'),('newAppPolicy','Yeni uygulama davranışı'),('allowedFrom','Kullanım başlangıcı'),('allowedUntil','Kullanım bitişi')]):
            self.field(page,label,self.profile_vars[k],i%2,(i//2)*3,values=['DEFAULT_ALLOW','DEFAULT_BLOCK','REQUIRE_PARENT_APPROVAL'] if k=='newAppPolicy' else None)
        ttk.Button(page,text='Profili ve politikayı kaydet',command=self.save_profile).grid(row=10,column=0,columnspan=2,sticky='ew',pady=15)
        ttk.Label(page,text='Günlük süre değişikliği sonraki sunucu süre yenilemesinde geçerlidir. Anlık süreyi ana paneldeki “Süre belirle” ile değiştirin.',wraplength=800).grid(row=11,column=0,columnspan=2,sticky='w')
        self.modes={}
        for row,kind,label,start,end in [(13,'BEDTIME','Uyku modu','21:00','07:00'),(17,'SCHOOL_MODE','Okul modu','09:00','15:00')]:
            values={'enabled':tk.BooleanVar(value=False),'allowedFrom':tk.StringVar(value=start),'allowedUntil':tk.StringVar(value=end)};self.modes[kind]=values
            ttk.Checkbutton(page,text=label,variable=values['enabled']).grid(row=row,column=0,sticky='w')
            self.field(page,'Başlangıç',values['allowedFrom'],0,row+1);self.field(page,'Bitiş',values['allowedUntil'],1,row+1)
        ttk.Button(page,text='Uyku / okul kurallarını kaydet',command=self.save_modes).grid(row=21,column=0,columnspan=2,sticky='ew',pady=8)
    def save_modes(self):
        def action():
            for kind,values in self.modes.items():
                rule={k:v.get() for k,v in values.items()};rule.update(type=kind,target='*',priority=1000,weekDays=list(range(1,8)) if kind=='BEDTIME' else list(range(1,6)))
                old=next((p for p in self.snapshot['policies'] if p['type']==kind),None)
                if old:rule['id']=old['id']
                self.bridge.update_policy(self.require_device(),rule)
        self.run(action)
    def save_profile(self):
        def action():
            p={k:v.get() for k,v in self.profile_vars.items()};p['birthYear']=int(p['birthYear']) if p['birthYear'].strip() else None;p['dailyMinutes']=int(p['dailyMinutes']);self.bridge.update_profile(self.require_device(),p)
        self.run(action)
    def task_form(self):
        f=ttk.Frame(self.pages['tasks']);f.pack(fill='x',pady=8)
        self.task_vars={k:tk.StringVar(value=v) for k,v in {'title':'','category':'özel görev','minutes':'10','validation':'parent','difficulty':'1','questionCount':'5','minimumCorrect':'4','maxRewardsPerDay':'1','weekDays':'1,2,3,4,5,6,7'}.items()};self.task_vars['enabled']=tk.BooleanVar(value=True)
        for i,(k,label) in enumerate([('title','Görev'),('category','Kategori'),('minutes','Ödül dakika'),('validation','Doğrulama'),('difficulty','Zorluk 1–10'),('questionCount','Soru sayısı'),('minimumCorrect','Gerekli doğru'),('weekDays','Günler 1–7'),('maxRewardsPerDay','Günlük ödül sınırı')]):
            self.field(f,label,self.task_vars[k],i%4,(i//4)*3,values=list(CATEGORIES) if k=='category' else ['parent','automatic'] if k=='validation' else None)
        self.template=tk.StringVar(value='reading');templates=ttk.Combobox(f,textvariable=self.template,values=['math-5','reading','room','reading-story','language','exercise','custom'],state='readonly');templates.grid(row=9,column=0,sticky='ew');templates.bind('<<ComboboxSelected>>',lambda e:self.use_template())
        ttk.Checkbutton(f,text='Etkin',variable=self.task_vars['enabled']).grid(row=9,column=1)
        ttk.Button(f,text='Görevi kaydet',command=self.save_task).grid(row=9,column=2)
        ttk.Button(f,text='Bekleyen sonuçları incele',command=self.review).grid(row=9,column=3)
        self.reward_zone=tk.StringVar(value='Europe/Istanbul')
        self.field(f,'Ödül saat dilimi (IANA)',self.reward_zone,0,12)
        ttk.Button(f,text='Saat dilimini kaydet',command=self.save_reward_zone).grid(row=13,column=1,sticky='ew')
    def save_reward_zone(self):
        def action():
            with self.bridge.lock:self.bridge.rewards.set_reward_timezone(self.require_device(),self.reward_zone.get().strip())
        self.run(action)

    def use_template(self):
        with self.bridge.lock:t=next(x for x in self.bridge.rewards.templates() if x['id']==self.template.get())
        self.task_id=None;self.task_content_kind=t.get('contentKind');self.fill_task(t)
    def fill_task(self,t):
        self.task_vars['maxRewardsPerDay'].set(str(t.get('maxRewardsPerDay',1)))
        for k,v in self.task_vars.items():
            if k in t:v.set(','.join(map(str,t[k])) if k=='weekDays' else t[k])
    def select_task(self,event=None):
        chosen=self.tasks.selection()
        if chosen:
            self.task_id=chosen[0];task=next(t for t in self.task_rows if t['id']==chosen[0]);self.task_content_kind=task.get('contentKind');self.fill_task(task)
    def save_task(self):
        def action():
            t={k:v.get() for k,v in self.task_vars.items()}
            for k in ('minutes','difficulty','questionCount','minimumCorrect','maxRewardsPerDay'):t[k]=int(t[k])
            t['weekDays']=[int(d.strip()) for d in t['weekDays'].split(',') if d.strip()]
            if self.task_id:t['id']=self.task_id
            if self.task_content_kind and t['category']=='okuma':t['contentKind']=self.task_content_kind
            with self.bridge.lock:self.bridge.rewards.configure(self.require_device(),t)
        self.run(action)
    def review(self):
        device=self.require_device()
        with self.bridge.lock:pending=self.bridge.rewards.pending(device)
        popup=tk.Toplevel(self.window);popup.title('Görev doğrulama');popup.geometry('750x500')
        if not pending:ttk.Label(popup,text='Bekleyen görev sonucu yok.').pack(padx=20,pady=20);return
        for attempt in pending:
            frame=ttk.LabelFrame(popup,text=attempt['title'],padding=12);frame.pack(fill='x',padx=12,pady=8)
            detail='\n'.join(q['prompt']+'  Yanıt: '+attempt['answers'].get(q['id'],'')+'  Doğru: '+q['expected'] for q in attempt['questions']) or attempt['answers'].get('declaration','')
            ttk.Label(frame,text=detail,wraplength=680).pack(anchor='w')
            for approved,label in [(True,'Onayla'),(False,'Reddet')]:ttk.Button(frame,text=label,command=lambda a=attempt['id'],ok=approved:self.run(lambda:(self.bridge.review_attempt(device,a,ok),popup.destroy()))).pack(side='left',padx=4)
    def require_device(self):
        d=self.device.get()
        if d not in self.bridge.devices:raise ValueError('Önce eşleştirilmiş bir tablet seçin.')
        return d
    def run(self,action):
        try:action();self.refresh();self.notice.set('Kaydedildi. Tabletten gelen uygulama sonucu Cihazlar bölümünde izlenir.')
        except (ValueError,KeyError,RuntimeError) as e:messagebox.showerror('AtlasKid',str(e),parent=self.window)
    def refresh(self,profile=False):
        with self.bridge.lock:
            self.selector['values']=list(self.bridge.devices)
            d=self.device.get()
            if d not in self.bridge.devices:
                self.notice.set('Eşleştirilmiş bir tablet seçin.');return
            state=dict(self.bridge.devices[d]);self.snapshot=self.bridge.policies.snapshot(d);apps=self.bridge.policies.apps(d);a=self.bridge.policies.analytics(d)
            self.task_rows=self.bridge.rewards.catalog(d,True);progress=self.bridge.rewards.progress(d);a['tasks']=self.bridge.rewards.analytics(d)
        if profile or self.loaded!=d:
            for k,v in self.profile_vars.items():v.set(self.snapshot['profile'].get(k) if self.snapshot['profile'].get(k) is not None else '')
            for kind,values in self.modes.items():
                rule=next((p for p in self.snapshot['policies'] if p['type']==kind),{})
                for k,v in values.items():
                    if k in rule:v.set(rule[k])
            with self.bridge.lock:self.reward_zone.set(self.bridge.rewards.reward_timezone(d))
            self.loaded=d
        self.safety.update(state,time.time())
        online=time.time()-state.get('last_seen',0)<20
        self.notice.set(('Çevrimiçi' if online else 'Çevrimdışı')+' · '+state.get('state','Durum bekleniyor')+' · Politika v'+str(self.snapshot['version']))
        self.rows(self.apps,[(r['package'],(r.get('label',''),r['package'],r.get('version',''),'Yüklü' if r['installed'] else 'Kaldırılmış','—' if r.get('usageToday') is None else round(r['usageToday']/60000,1),', '.join(p['type'].replace('APP_','') for p in self.snapshot['policies'] if p['target']==r['package'] and p['enabled']) or self.snapshot['profile']['newAppPolicy'],'Evet' if r.get('suspended') is True else 'Hayır' if r.get('suspended') is False else '—')) for r in apps])
        self.rows(self.web,[(r['id'],(r['target'],r['type'],r['priority'],r['enabled'],time.strftime('%d.%m %H:%M',time.localtime(r['expiresAt']/1000)) if r['expiresAt'] else 'Sürekli')) for r in self.snapshot['policies'] if r['type'].startswith('WEB_')])
        self.rows(self.tasks,[(r['id'],(r['title'],r['category'],r['minutes'],r.get('validation','parent'),r.get('enabled',True))) for r in self.task_rows])
        caps=state.get('capabilities',{});labels={'device_owner':'Cihaz sahipliği','kiosk':'Kilitli çocuk ekranı','screen_lock':'Ekran kilidi','reboot':'Yeniden başlatma','shutdown':'Cihazı tamamen kapatma','force_stop_all':'Tüm işlemleri zorla sonlandırma','usage_access':'Kullanım erişimi','vpn':'VPN izni','notifications':'Bildirimler','managed_enabled':'Yönetilen mod','lock_task_active':'Kiosk şu anda etkin','maintenance':'Ebeveyn bakım modu','runtime_error':'Son cihaz hatası'}
        meanings={'available':'Kullanılabilir','requires Device Owner':'Device Owner gerekli','permission missing':'İzin gerekli','unsupported by Android/OEM':'Android tarafından desteklenmiyor','True':'Evet','False':'Hayır','':'Yok'}
        self.rows(self.devices_tree,[(k,(label,meanings.get(str(caps.get(k,'')),str(caps.get(k,'Bilgi bekleniyor'))))) for k,label in labels.items()])
        for key,label in [('appBlocking','Uygulama denetimi'),('webBlocking','Alan adı denetimi'),('background','Arka plan hizmeti')]:
            value=caps.get('engine',{}).get(key,'Bilgi bekleniyor')
            meaning={'APP_BLOCKING_AVAILABLE':'Kullanılabilir (yönetilen mod gerekir)','DEVICE_OWNER_REQUIRED':'Device Owner gerekli','DNS_ONLY_ACTIVE':'Sistem DNS denetimi açık (sınırlı)','DNS_ONLY_AVAILABLE':'Sistem DNS denetimi başlatılabilir','PERMISSION_REQUIRED':'İzin gerekli','BACKGROUND_MONITORING_AVAILABLE':'Hizmet çalışıyor','ERROR':'Hata / hizmet duruyor','UNSUPPORTED':'Desteklenmiyor'}.get(value,value)
            self.devices_tree.insert('','end',iid=key,values=(label,meaning))
        result=state.get('policy_result') or {};self.device_status.set(('Çevrimiçi' if online else 'Çevrimdışı')+f' · İstenen politika v{self.snapshot["version"]} · Tablet sonucu v{result.get("version","—")}\n'+result.get('message','Henüz uygulama sonucu yok.'))
        self.set_text(self.devices_text,'APK: '+state.get('app_version','Sürüm bilgisi bekleniyor')+'\n\nYeni uygulamalar:\n'+'\n'.join(state.get('new_apps',[]))+'\n\nSon komut: '+str((state.get('last_result') or {}).get('message','Henüz sonuç yok.')))
        self.set_text(self.overview,f"{self.snapshot['profile']['name'] or 'Çocuk profili'}\n\nKalan süre: {state.get('remaining_ms',0)/60000:.1f} dakika\nDurum: {state.get('state','Bilinmiyor')}\nOnay bekliyor: {'Evet' if state.get('pending') else 'Hayır'}\nTamamlanan ödüllü görev: {progress['completed']}\nKazanılan toplam süre: {progress['minutes_earned']} dakika\n\nYeni algılanan uygulamalar: {len(state.get('new_apps',[]))}\n\nKurallar tabletten gelen uygulama sonucuyla doğrulanır. Çevrimdışı cihaz için başarı gösterilmez.")
        total=sum(r['milliseconds'] for r in a['apps'])
        summary=f"{a['usageDay']}: {total/60000:.1f} dakika uygulama kullanımı raporlandı." if a['usageDay'] else 'Henüz kullanım verisi yok. Tablette paylaşım ve Usage Access gerekir.'
        if a['apps']:summary+=' En çok kullanılan: '+next((r.get('label',r['package']) for r in apps if r['package']==a['apps'][0]['package']),a['apps'][0]['package'])+'.'
        if len(a['daily'])>1 and a['daily'][1]['milliseconds']:
            from datetime import date
            if (date.fromisoformat(a['daily'][0]['day'])-date.fromisoformat(a['daily'][1]['day'])).days==1:
                change=100*(total-a['daily'][1]['milliseconds'])/a['daily'][1]['milliseconds'];summary+=f" Önceki güne göre %{abs(change):.0f} {'daha fazla' if change>=0 else 'daha az'}."
        self.analysis_summary.set(summary)
        lines=[f"{r['package']}: {r['milliseconds']/60000:.1f} dk ({100*r['milliseconds']/total:.0f}%)" for r in a['apps'][:8]] if total else []
        lines+=['\nOlay sayıları (UTC):']+[f"{r['day']} · {r['type']}: {r['count']}" for r in a['events'][:12]]
        sessions=sum(r['count'] for r in a['events'] if r['type']=='SESSION_ENDED');duration=sum(r['milliseconds'] for r in a['durations'] if r['type']=='SESSION_ENDED')
        if sessions:lines+=[f'Kayıtlı tamamlanan oturum: {sessions} · Ortalama: {duration/sessions/60000:.1f} dk']
        completed=sum(r['completed'] for r in a['tasks']['daily']);correct=sum(r['correct'] for r in a['tasks']['daily']);questions=sum(r['questions'] for r in a['tasks']['daily'])
        lines+=[f'Son 30 kayıtlı günde tamamlanan görev: {completed} · Kazanılan süre: {sum(r["minutes"] for r in a["tasks"]["rewards"])} dk']
        if questions:lines+=[f'Soru doğruluğu: {correct}/{questions} (%{100*correct/questions:.0f})']
        for skill in a['tasks']['skills']:
            if skill['questions']:
                lines.append(f"{skill['category']}: {skill['correct']}/{skill['questions']} doğru · {skill['completed']} onaylı görev")
        if a['tasks']['timedAttempts']:
            lines.append(f"Tahmini görev süresi: {a['tasks']['elapsedSeconds']/60:.1f} dk · {a['tasks']['timedAttempts']} deneme (başlangıç–gönderim arası, molalar dahil)")
        else:lines.append('Görev süresi: henüz kaydedilmedi.')
        if a['hourly']:
            day=a['hourly'][0]['day'];lines+=['Saatlik kullanım (UTC, '+day+'): '+', '.join(f'{r["hour"]:02d}:00 {r["milliseconds"]/60000:.1f} dk' for r in a['hourly'] if r['day']==day)]
        lines+=['İlk / son uygulama açılışları (UTC):']+[r['package']+' · '+time.strftime('%H:%M',time.gmtime(r['firstUse']/1000))+' / '+time.strftime('%H:%M',time.gmtime(r['lastUse']/1000)) for r in a['activity'][:8]]
        lines+=['\nDPM engel denemelerinin tamamı Android tarafından raporlanmaz. Video izleme geçmişi veya HTTPS içerikleri görünmez.']
        self.set_text(self.analytics_text,'\n'.join(lines));self.draw(a)
    def draw(self,data):
        c=self.chart;c.delete('all');width=max(c.winfo_width(),850);height=max(c.winfo_height(),220)
        kind=self.chart_kind.get()
        if kind!='Günlük kullanım':
            if kind=='Uygulama süreleri':rows=[(r['package'],r['milliseconds']/60000) for r in data['apps'][:6]];unit='dk'
            elif kind=='Görev kategorileri':rows=[(r['category'],r['completed']) for r in data['tasks']['categories'][:6]];unit='görev'
            elif kind=='Görev başarısı':rows=[(r['day'],r['completed']) for r in data['tasks']['daily'][:6]];unit='görev'
            else:rows=[(r['day'],r['count']) for r in data['events'] if r['type']=='DOMAIN_BLOCK_ATTEMPT'][:6];unit='sorgu'
            c.create_text(24,18,text=kind,anchor='w',fill='#493677',font=('Segoe UI',12,'bold'))
            if not rows:c.create_text(width/2,height/2,text='Henüz kayıt yok',fill='#77758D');return
            maximum=max(1,max(value for _,value in rows));step=max(25,min(36,(height-50)/len(rows)))
            for i,(label,value) in enumerate(rows):
                y=50+i*step;c.create_text(20,y,text=label,anchor='w',fill='#493677',font=('Segoe UI',10));end=270+(width-380)*value/maximum
                c.create_rectangle(265,y-10,end,y+10,fill='#B9A5EA',outline='');c.create_text(end+10,y,text=f'{value:.0f} {unit}',anchor='w',fill='#493677')
            return
        rows=list(reversed(data['daily']));c.create_text(24,18,text='Günlük kullanım · son 30 kayıtlı gün',anchor='w',fill='#493677',font=('Segoe UI',12,'bold'))
        if not rows:c.create_text(width/2,height/2,text='Veri bekleniyor',fill='#77758D');return
        maximum=max(1,max(r['milliseconds'] for r in rows));points=[]
        for i,r in enumerate(rows):
            x=45+i*(width-90)/max(1,len(rows)-1);y=height-45-(height-95)*r['milliseconds']/maximum;points.extend([x,y]);c.create_oval(x-4,y-4,x+4,y+4,fill='#9478DA',outline='')
            if i in (0,len(rows)-1):c.create_text(x,height-20,text=r['day'][5:],fill='#493677')
        if len(points)>2:c.create_line(*points,fill='#9478DA',width=3)
    def schedule(self):
        if self.window.winfo_exists():self.refresh();self.timer=self.window.after(5000,self.schedule)
    def close(self):
        if self.timer:self.window.after_cancel(self.timer)
        self.window.destroy();self.panel.management=None
