import React,{useEffect,useState} from 'react';

type Api={location_request:(id:string)=>Promise<any>;location_status:(id:string)=>Promise<any>;location_delete:(id:string)=>Promise<any>;location_map:(id:string)=>Promise<any>};
export default function LocationPanel({api,device,online}:{api?:Api;device:string;online:boolean}){
 const [value,setValue]=useState<any>(null);const [message,setMessage]=useState('');const [busy,setBusy]=useState(false);
 async function update(){if(!api||!device)return;try{const r=await api.location_status(device);if(r.ok)setValue(r);else setMessage(r.message)}catch{setMessage('Konum durumu alınamadı.')}}
 useEffect(()=>{void update();const id=setInterval(()=>void update(),4000);return()=>clearInterval(id)},[api,device]);
 async function act(action:()=>Promise<any>){setBusy(true);try{const r=await action();if(!r.ok)setMessage(r.message||'İşlem tamamlanamadı.');else{setMessage('');await update()}}catch{setMessage('İşlem tamamlanamadı.')}finally{setBusy(false)}}
 const loc=value?.location;
 return <section className="card"><h2>Konum paylaşımı</h2><p>Her ölçüm tablet üzerinde ayrıca kabul edilir; sürekli takip yapılmaz. Sonuç yalnızca bellekte, en fazla {Math.round((value?.retentionSeconds||3600)/60)} dakika tutulur ve sunucu kapanınca silinir.</p>
 <p>{value?.request?'Tablet yanıtı bekleniyor.':loc?(value.status==='current'?'Güncel ölçüm':'Son bilinen / güncel olmayabilir'):'Paylaşılmış konum yok.'}</p>
 {loc&&<div><p>Enlem {loc.latitude.toFixed(5)} · Boylam {loc.longitude.toFixed(5)}</p><p>Doğruluk ±{Math.round(loc.accuracy)} m · {new Date(loc.timestamp).toLocaleString()} · {loc.permission==='fine'?'Hassas':'Yaklaşık'} izin</p></div>}
 {value?.outcome&&value.outcome!=='received'&&<p>Son sonuç: {value.outcome}</p>}{message&&<p role="status">{message}</p>}
 <div className="actions"><button disabled={!api||!device||!online||busy||!!value?.request} onClick={()=>api&&act(()=>api.location_request(device))}>Konum iste</button><button disabled={!api||!loc||busy} onClick={()=>api&&window.confirm('Haritayı açarsanız konum OpenStreetMap ile paylaşılır. Devam edilsin mi?')&&act(()=>api.location_map(device))}>Haritada aç</button><button disabled={!api||busy||(!loc&&!value?.request)} onClick={()=>api&&act(()=>api.location_delete(device))}>Konumu sil / isteği iptal et</button></div>
 </section>
}
