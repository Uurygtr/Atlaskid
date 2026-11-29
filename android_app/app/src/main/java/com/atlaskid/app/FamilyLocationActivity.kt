package com.atlaskid.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONObject
import java.util.concurrent.Executors

/** One request, one explicit consent, one foreground-only location measurement. */
class FamilyLocationActivity:Activity(){
 private val io=Executors.newSingleThreadExecutor();private val handler=Handler(Looper.getMainLooper())
 private lateinit var status:TextView;private lateinit var share:Button;private lateinit var decline:Button
 private var requestId="";private var permissionDialog=false;private var fetching=false;private var finishedRequest=false;private var visible=false
 private var cancel:CancellationSignal?=null;private var listener:LocationListener?=null
 private fun post(route:String,body:JSONObject,ok:(JSONObject)->Unit,failed:()->Unit={status.text="Bağlantı kurulamadı."}){
  io.execute{try{val r=LanClient.location(this,route,body);runOnUiThread{if(!isFinishing && visible)ok(r) else if(route=="/child/location/decide" && body.optBoolean("accept"))fail("cancelled","Konum paylaşımı iptal edildi.")}}catch(_:Exception){runOnUiThread{if(!isFinishing && visible)failed()}}}
 }
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
  val layout=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(48,60,48,48);setBackgroundColor(Color.rgb(246,243,255));gravity=Gravity.CENTER_VERTICAL}
  fun text(value:String,size:Float)=TextView(this).apply{text=value;textSize=size;setTextColor(Color.rgb(35,34,65));setPadding(10,12,10,12)}
  layout.addView(text("Konum paylaşma isteği",28f).apply{setTypeface(null,Typeface.BOLD)})
  layout.addView(text("Ebeveynin bir kez konumunu istiyor. Kabul edersen tablet konumu, ölçüm zamanı ve doğruluğu yalnızca eşleştirilmiş aile paneline gönderilir. İstediğinde reddedebilirsin. Sürekli takip açılmaz.",17f))
  status=text("İstek kontrol ediliyor…",16f);layout.addView(status)
  fun button(label:String)=Button(this).apply{text=label;isAllCaps=false;textSize=16f;setTextColor(Color.WHITE);background=GradientDrawable().apply{setColor(Color.rgb(101,83,210));cornerRadius=28f};setPadding(20,16,20,16);isEnabled=false}
  share=button("Bir kez paylaş");decline=button("Reddet");layout.addView(share);layout.addView(decline);setContentView(layout)
  share.setOnClickListener{share.isEnabled=false;decline.isEnabled=false;val id=requestId;post("/child/location/decide",JSONObject().put("requestId",id).put("accept",true),{
    if(checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED||checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)readLocation()
    else{permissionDialog=true;requestPermissions(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION,Manifest.permission.ACCESS_FINE_LOCATION),7403)}
   })}
  decline.setOnClickListener{share.isEnabled=false;decline.isEnabled=false;post("/child/location/decide",JSONObject().put("requestId",requestId).put("accept",false),{finishedRequest=true;requestId="";status.text="Konum paylaşılmadı."})}
  post("/child/location/incoming",JSONObject(),{val r=it.optJSONObject("request");if(r==null||r.optString("state")!="pending")status.text="Bekleyen konum isteği yok." else{requestId=r.optString("id");status.text="Onayını bekliyor.";share.isEnabled=true;decline.isEnabled=true}})
 }
 @Deprecated("Android permission callback") override fun onRequestPermissionsResult(requestCode:Int,permissions:Array<out String>,grantResults:IntArray){
  super.onRequestPermissionsResult(requestCode,permissions,grantResults);if(requestCode!=7403)return;permissionDialog=false
  if(checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED||checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)readLocation()
  else fail("permission_denied","Konum izni verilmedi; konum gönderilmedi.")
 }
 @SuppressLint("MissingPermission") private fun readLocation(){
  if(requestId.isEmpty()||finishedRequest||!visible)return
  val manager=getSystemService(LOCATION_SERVICE) as LocationManager
  val fine=checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED
  val providers=try{manager.getProviders(true).filter{it==LocationManager.NETWORK_PROVIDER||(fine&&it==LocationManager.GPS_PROVIDER)}}catch(_:Exception){emptyList()}
  if(providers.isEmpty()){fail("unavailable","Konum servisi kullanılamıyor.");return}
  val provider=if(LocationManager.NETWORK_PROVIDER in providers)LocationManager.NETWORK_PROVIDER else providers.first();fetching=true;status.text="Tek seferlik konum ölçülüyor…"
  val fallback={if(fetching){fetching=false;cancel?.cancel();listener?.let{try{manager.removeUpdates(it)}catch(_:Exception){}};val last=providers.mapNotNull{try{manager.getLastKnownLocation(it)}catch(_:Exception){null}}.filter{it.time>0&&System.currentTimeMillis()-it.time<=30L*86400000L}.maxByOrNull{it.time};if(last!=null)send(last,"last_known",fine)else fail("unavailable","Konum alınamadı; konum gönderilmedi.")}}
  handler.postDelayed(fallback,15000)
  try{
   if(Build.VERSION.SDK_INT>=30){cancel=CancellationSignal();manager.getCurrentLocation(provider,cancel,mainExecutor){location->if(fetching){fetching=false;if(location!=null)send(location,"current",fine)else{fetching=true;fallback()}}}}
   else{listener=object:LocationListener{override fun onLocationChanged(location:Location){if(fetching){fetching=false;manager.removeUpdates(this);send(location,"current",fine)}}};manager.requestSingleUpdate(provider,listener!!,Looper.getMainLooper())}
  }catch(_:Exception){fallback()}
 }
 private fun send(location:Location,source:String,fine:Boolean){
  if(!visible || !location.hasAccuracy() || !location.accuracy.isFinite()){fail("unavailable","Doğruluğu bilinen konum alınamadı; konum gönderilmedi.");return}
  val fix=JSONObject().put("latitude",location.latitude).put("longitude",location.longitude).put("accuracy",location.accuracy.toDouble()).put("timestamp",location.time).put("permission",if(fine)"fine" else "coarse").put("source",source)
  val id=requestId;post("/child/location/submit",JSONObject().put("requestId",id).put("fix",fix),{finishedRequest=true;requestId="";status.text=if(source=="current")"Konum bir kez paylaşıldı." else "Son bilinen konum bir kez paylaşıldı."},{status.text="Konum gönderilemedi."})
 }
 private fun fail(reason:String,message:String){val id=requestId;finishedRequest=true;requestId="";status.text=message;if(id.isNotEmpty())io.execute{try{LanClient.location(this,"/child/location/fail",JSONObject().put("requestId",id).put("reason",reason))}catch(_:Exception){}}}
 override fun onStart(){super.onStart();visible=true}
 override fun onStop(){super.onStop();visible=false;if(!permissionDialog&&!finishedRequest&&requestId.isNotEmpty()){fetching=false;cancel?.cancel();listener?.let{try{(getSystemService(LOCATION_SERVICE) as LocationManager).removeUpdates(it)}catch(_:Exception){}};fail("cancelled","Konum paylaşımı iptal edildi.")}}
 override fun onDestroy(){handler.removeCallbacksAndMessages(null);cancel?.cancel();io.shutdown();super.onDestroy()}
}
