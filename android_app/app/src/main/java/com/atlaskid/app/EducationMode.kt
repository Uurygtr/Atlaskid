package com.atlaskid.app

import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
fun MonitoringSetup() {
    val c=LocalContext.current
    val prefs=remember { c.getSharedPreferences("setup",0) }
    var share by remember { mutableStateOf(prefs.getBoolean("share_usage",false)) }
    var message by remember { mutableStateOf("") }
    val vpn=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        message=if(VpnService.prepare(c)==null) "İnternet kontrolü hazır." else "VPN izni verilmedi."
    }
    Text("Analiz ve internet kontrolü", fontWeight=FontWeight.Bold)
    Text("Uygulama listesi eşleşmiş ebeveyn PC’sine gönderilir. Kullanım paylaşımı açıkken yaklaşık süreler de iletilir. Site kuralları açıksa engellenen alan adları kaydedilir; sayfa içeriği ve video geçmişi okunmaz.", fontSize=13.sp)
    Row { Switch(checked=share,onCheckedChange={share=it;prefs.edit().putBoolean("share_usage",it).apply()}); Text("Kullanım özetini ebeveyn paneliyle paylaş",Modifier.padding(8.dp)) }
    TextButton(onClick={c.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))}) {Text("Android kullanım erişimini aç")}
    Text("İnternet molasında yerel VPN diğer uygulamaların bağlantısını engeller. AtlasKid, ebeveyn komutlarını almak için bağlantıda kalır. Paket içerikleri saklanmaz.", fontSize=13.sp)
    Button(onClick={val intent=VpnService.prepare(c);if(intent!=null)vpn.launch(intent) else message="İnternet kontrolü hazır."}) {Text("İnternet kontrolüne izin ver")}
    if(message.isNotEmpty())Text(message)
}

@Composable
fun EducationMode(preview: Boolean, onExitPreview: () -> Unit) {
 val c=LocalContext.current
 val prefs=remember{c.getSharedPreferences("child_session",0)}
 val scope=rememberCoroutineScope()
 var catalog by remember{mutableStateOf(org.json.JSONArray())}
 var progress by remember{mutableStateOf(JSONObject())}
 var feedback by rememberSaveable{mutableStateOf("")}
 var attempt by remember{mutableStateOf(prefs.getString("active_attempt",null)?.let{JSONObject(it)})}
 var message by remember{mutableStateOf("")}
 var busy by remember{mutableStateOf(false)}
 var status by remember{mutableStateOf(prefs.getString("attempt_status","") ?: "")}
 LaunchedEffect(Unit){
  if(!preview)SessionGate.event(c,ChildStateMachine.Event.TASK)
  while(true){
   try{
    val reply=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO){LanClient.task(c,"/tasks",JSONObject())}
    catalog=reply.getJSONArray("tasks")
    progress=reply.optJSONObject("progress") ?: JSONObject()
    message=""
    val recent=reply.optJSONObject("latestAttempt")
    if(recent!=null&&recent.optString("id")==attempt?.optString("attemptId"))status=recent.optString("status")
   }catch(e:Exception){message="Bağlantı gerekli: ${e.message}"}
   delay(5000)
  }
 }
 Column(verticalArrangement=Arrangement.spacedBy(14.dp)){
  Surface(color=Color(0xFFEDE5FF),shape=RoundedCornerShape(26.dp)){
   Column(Modifier.fillMaxWidth().padding(24.dp)){
    Text("AtlasKid Akademi",fontSize=28.sp,fontWeight=FontWeight.Bold)
    Text(if(preview)"Test görünümü · süren değişmez." else "Süren tamamlandı.",fontSize=22.sp)
    Text("Öğren, keşfet ve yeni süre kazan.",fontSize=17.sp)
    if(progress.has("completed"))Text("Tamamlanan: ${progress.optInt("completed")} etkinlik  ·  Kazanılan: ${progress.optInt("minutes_earned")} dk",fontSize=15.sp,modifier=Modifier.padding(top=10.dp))
   }
  }
  if(preview)TextButton(onClick=onExitPreview){Text("Test görünümünü kapat")}
  if(feedback.isNotEmpty())Text(feedback,fontSize=17.sp,fontWeight=FontWeight.SemiBold)
  if(status=="PENDING_PARENT")Text("Çalışman ulaştı. Ebeveyninin incelemesi bekleniyor.",fontSize=18.sp)
  else {
   if(status=="RETRY_REQUIRED")Text("Biraz daha çalışalım. Görevdeki doğru cevap hedefine ulaşmayı dene.")
   if(status=="REJECTED")Text("Ebeveynin yeniden denemeni istedi.")
   if(status=="APPROVED")Text("Ödül onaylandı. Sürenin güncellenmesi bekleniyor.")
   for(i in 0 until catalog.length()){
    val task=catalog.getJSONObject(i)
    FilledTonalButton(enabled=!busy,onClick={scope.launch{
     busy=true
     try{val reply=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO){LanClient.task(c,"/attempts",JSONObject().put("taskId",task.getString("id")))}
      attempt=reply;status="STARTED";feedback="";prefs.edit().putString("active_attempt",reply.toString()).putString("attempt_status",status).commit();message=""
     }catch(e:Exception){message="Başlatılamadı: ${e.message}"}finally{busy=false}
    }},modifier=Modifier.fillMaxWidth().heightIn(min=85.dp),shape=RoundedCornerShape(24.dp)){
     Column{Text(task.getString("title"),fontSize=22.sp);Text("${if(task.optString("validation")=="automatic") "Cevapların doğrulanınca" else "Ebeveyn onayıyla"} ${task.getInt("minutes")} dakika")}
    }
   }
  }
  if(message.isNotEmpty())Text(message)
  TextButton(onClick={SessionGate.request(c);message="Açma isteğin kaydedildi. Bağlantı varsa ebeveyne gönderilecek."}){Text("Ebeveynden kullanım onayı iste")}
 }
 if(attempt!=null&&status=="STARTED"){
  val current=attempt!!
  val questions=current.getJSONArray("questions")
  val answers=remember(current.optString("attemptId")){mutableStateListOf<String>().apply{repeat(questions.length()){add("")}}}
  var declared by remember(current.optString("attemptId")){mutableStateOf(false)}
  AlertDialog(onDismissRequest={status=""},title={Text(current.getString("title"))},text={
   Column(Modifier.heightIn(max=400.dp).verticalScroll(rememberScrollState())){
    if(!current.isNull("passage")){
     Text("Okuma zamanı",fontWeight=FontWeight.Bold,fontSize=18.sp)
     Text(current.getString("passage"),modifier=Modifier.padding(vertical=12.dp),fontSize=16.sp,lineHeight=24.sp)
    }
    for(i in 0 until questions.length()){
     val question=questions.getJSONObject(i)
     val choices=question.optJSONArray("choices")
     if(choices==null)OutlinedTextField(answers[i],{answers[i]=it.take(100)},label={Text(question.getString("prompt"))})
     else {
      Text("${i+1}. ${question.getString("prompt")}",fontWeight=FontWeight.SemiBold,modifier=Modifier.padding(top=12.dp))
      for(j in 0 until choices.length()){
       val option=choices.getJSONObject(j);val id=option.getString("id")
       Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){
        RadioButton(selected=answers[i]==id,onClick={answers[i]=id},modifier=Modifier.semantics { contentDescription=option.getString("text") })
        Text(option.getString("text"))
       }
      }
     }
    }
    if(questions.length()==0)Row{Checkbox(declared,{declared=it});Text("Görevimi tamamladım.")}
    if(message.isNotEmpty())Text(message)
   }
  },confirmButton={Button(enabled=!busy&&(if(questions.length()==0)declared else answers.all{it.isNotBlank()}),onClick={scope.launch{
   busy=true
   try{val data=JSONObject();if(questions.length()==0)data.put("declaration","Tamamladım") else for(i in answers.indices)data.put(questions.getJSONObject(i).getString("id"),answers[i])
    val reply=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO){LanClient.task(c,"/attempts/submit",JSONObject().put("attemptId",current.getString("attemptId")).put("answers",data))}
    status=reply.getString("status");prefs.edit().putString("attempt_status",status).commit()
    val results=reply.optJSONArray("results")
    feedback=if(results!=null && results.length()>0){
     val marks=(0 until results.length()).joinToString("  "){i->"${i+1}: ${if(results.getJSONObject(i).optBoolean("correct")) "✓" else "✗"}"}
     "${reply.optInt("score")}/${results.length()} doğru  ·  $marks"
    } else ""
    if(!preview&&status=="PENDING_PARENT")SessionGate.event(c,ChildStateMachine.Event.SUBMIT)
    message=""
   }catch(e:Exception){message="Gönderilemedi. Cevapların bu ekranda duruyor; tekrar deneyebilirsin."}finally{busy=false}
  }}){Text("Kontrol için gönder")}},dismissButton={TextButton(onClick={status=""}){Text("Geri")}})
 }
}
