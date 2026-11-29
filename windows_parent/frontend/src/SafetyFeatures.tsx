import React,{useEffect,useState} from 'react';

type Features={audio:boolean;video:boolean;location:boolean};
type Api={safety_features:(device:string)=>Promise<{ok:boolean;features?:Features;message?:string}>;save_safety_features:(device:string,features:Features)=>Promise<{ok:boolean;features?:Features;message?:string}>};

export default function SafetyFeatures({api,device}:{api:Api|undefined;device:string}){
 const [features,setFeatures]=useState<Features|null>(null);const [busy,setBusy]=useState(false);const [status,setStatus]=useState('');
 useEffect(()=>{let live=true;setFeatures(null);setStatus('');if(api&&device)void api.safety_features(device).then(r=>{if(live){if(r.ok&&r.features)setFeatures(r.features);else setStatus(r.message||'Ayarlar alınamadı.')}}).catch(()=>{if(live)setStatus('Ayarlar alınamadı.')});return()=>{live=false}},[api,device]);
 async function change(key:keyof Features,value:boolean){if(!api||!device||!features||busy)return;setBusy(true);try{const r=await api.save_safety_features(device,{...features,[key]:value});if(r.ok&&r.features){setFeatures(r.features);setStatus('Güvenlik Merkezi ayarları kaydedildi.')}else setStatus(r.message||'Ayar kaydedilemedi.')}catch{setStatus('Ayar kaydedilemedi.')}finally{setBusy(false)}}
 return <section className="card"><h2>Güvenlik Merkezi özellikleri</h2><p className="hint">Kapattığınız özellik için yeni istek oluşturulmaz. Görüşmeler tablet kabulüyle başlar.</p>{features&&<div>{([['audio','Sesli görüşme ve mikrofon'],['video','Görüntülü görüşme'],['location','Konum isteği']] as const).map(([key,label])=><label className="row" key={key}><span>{label}</span><input aria-label={label} type="checkbox" checked={features[key]} disabled={busy} onChange={e=>void change(key,e.target.checked)}/></label>)}</div>}<p className="hint">Mikrofon kapalıyken görüntülü görüşme de kullanılamaz. Bir özelliği kapatmak ilgili etkin isteği sonlandırır; konumu kapatmak bekleyen isteği ve son kaydı siler.</p>{status&&<p role="status">{status}</p>}</section>
}
