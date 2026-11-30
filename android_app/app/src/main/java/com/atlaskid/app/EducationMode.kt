package com.atlaskid.app

import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.net.Uri
import android.os.Build
import android.app.NotificationManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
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
    var callsInFront by remember { mutableStateOf(prefs.getBoolean("calls_in_front",true)) }
    var overlayGranted by remember { mutableStateOf(Settings.canDrawOverlays(c)) }
    var fullScreenGranted by remember { mutableStateOf(Build.VERSION.SDK_INT < 34 || c.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()) }
    var message by remember { mutableStateOf("") }
    val vpn=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        message=if(VpnService.prepare(c)==null) "İnternet kontrolü hazır." else "VPN izni verilmedi."
    }
    val callPermissions=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        overlayGranted=Settings.canDrawOverlays(c)
        fullScreenGranted=Build.VERSION.SDK_INT < 34 || c.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()
    }
    Text("Gelen aile görüşmesi", fontWeight=FontWeight.Bold)
    Row { Switch(checked=callsInFront,onCheckedChange={callsInFront=it;prefs.edit().putBoolean("calls_in_front",it).apply()}); Text("Görüşmeyi diğer uygulamaların önünde göster",Modifier.padding(8.dp)) }
    Text("Aile aradığında ekranda görünür bir çağrı gösterilir. İzin verilmezse Android bildirim gösterebilir. Kamera ve mikrofon yalnızca görüşmede kullanılır.",fontSize=13.sp)
    Text("Diğer uygulamaların üzerinde gösterme: ${if(overlayGranted) "açık" else "kapalı"}",fontSize=13.sp)
    TextButton(onClick={
        if(DeviceControl.managed(c)&&!DeviceControl.maintenance(c))message="Android izinlerini açmak için önce bakım moduna geçin."
        else try{callPermissions.launch(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:${c.packageName}")))}catch(e:Exception){message="Android izin ekranı açılamadı."}
    }) { Text("Diğer uygulamaların üzerinde gösterme izni") }
    if(Build.VERSION.SDK_INT>=34){
        Text("Tam ekran görüşme izni: ${if(fullScreenGranted) "açık" else "kapalı"}",fontSize=13.sp)
        TextButton(onClick={
            if(DeviceControl.managed(c)&&!DeviceControl.maintenance(c))message="Android izinlerini açmak için önce bakım moduna geçin."
            else try{callPermissions.launch(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,Uri.parse("package:${c.packageName}")))}catch(e:Exception){message="Android tam ekran izin ekranı açılamadı."}
        }) { Text("Tam ekran arama izni") }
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
fun EducationMode(preview: Boolean, fromWaiting: Boolean = false, onExitPreview: () -> Unit) {
 val c=LocalContext.current
 val prefs=remember{c.getSharedPreferences("child_session",0)}
 val scope=rememberCoroutineScope()
 var catalog by remember{mutableStateOf(org.json.JSONArray())}
 var progress by remember{mutableStateOf(JSONObject())}
 var feedback by rememberSaveable{mutableStateOf("")}
 var explanations by rememberSaveable{mutableStateOf("")}
 var attempt by remember{mutableStateOf(prefs.getString("active_attempt",null)?.let{JSONObject(it)})}
 var message by remember{mutableStateOf("")}
 var busy by remember{mutableStateOf(false)}
 var offlinePractice by remember{mutableStateOf(false)}
 var offlineReading by remember{mutableStateOf(false)}
 var status by remember{mutableStateOf(prefs.getString("attempt_status","") ?: "")}
 var showAttempt by remember{mutableStateOf(status=="STARTED" && attempt!=null)}
 LaunchedEffect(Unit){
  if(!preview && !fromWaiting)SessionGate.event(c,ChildStateMachine.Event.TASK)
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
  if(preview || fromWaiting)TextButton(onClick=onExitPreview){Icon(Icons.Outlined.ArrowBack,contentDescription=null);Spacer(Modifier.width(6.dp));Text(if(preview)"Test görünümünü kapat" else "Geri dön")}
  Column(Modifier.fillMaxWidth().padding(horizontal=4.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
   Text("ATLAS / AKADEMİ",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.primary,letterSpacing=1.6.sp,fontWeight=FontWeight.Bold)
   Text("Merakın seni nereye götürecek?",style=MaterialTheme.typography.headlineLarge,fontWeight=FontWeight.Bold)
   Text(if(preview)"Test görünümü · süren değişmez." else if(fromWaiting)"Bir etkinlik seç, kendi hızında öğren." else "Bir mola ver ve yeni şeyler keşfet.",style=MaterialTheme.typography.bodyLarge,color=MaterialTheme.colorScheme.onSurfaceVariant)
  }
  Image(painter=painterResource(R.drawable.academy_landscape),contentDescription="Akademi manzarası",contentScale=ContentScale.Fit,modifier=Modifier.fillMaxWidth().heightIn(max=190.dp))
  Surface(color=MaterialTheme.colorScheme.primaryContainer,contentColor=MaterialTheme.colorScheme.onPrimaryContainer,shape=RoundedCornerShape(24.dp)) {
   Column(Modifier.fillMaxWidth().padding(22.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
    Text("ÖĞRENME YOLCULUĞUN",style=MaterialTheme.typography.labelMedium,letterSpacing=1.sp,fontWeight=FontWeight.Bold)
    Text(if(progress.has("completed"))"${progress.optInt("completed")} etkinlik tamamlandı" else "Küçük adımlar, büyük keşifler",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.SemiBold)
    Text(if(progress.has("minutes_earned"))"${progress.optInt("minutes_earned")} dakika kazanıldı" else "Öğrenerek yeni süre kazanabilirsin.",style=MaterialTheme.typography.bodyMedium)
   }
  }
  Text("BUGÜNKÜ ETKİNLİKLER",style=MaterialTheme.typography.labelMedium,letterSpacing=1.sp,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(start=4.dp,top=6.dp))
  if(feedback.isNotEmpty())Text(feedback,fontSize=17.sp,fontWeight=FontWeight.SemiBold)
  if(explanations.isNotEmpty())Text(explanations,fontSize=15.sp,lineHeight=22.sp)
  for(group in listOf("AVAILABLE","STARTED","PENDING_PARENT")){
   val tasks=(0 until catalog.length()).map{catalog.getJSONObject(it)}.filter{val taskStatus=it.optString("attemptStatus","ASSIGNED");when(group){"STARTED"->taskStatus=="STARTED";"PENDING_PARENT"->taskStatus=="PENDING_PARENT";else->taskStatus!="STARTED"&&taskStatus!="PENDING_PARENT"}}
   if(tasks.isNotEmpty())Text(when(group){"STARTED"->"Devam eden görevler";"PENDING_PARENT"->"Ebeveyn incelemesi bekleyenler";else->"Yapılabilecek görevler"},style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
   for(task in tasks){
    FilledTonalButton(enabled=!busy&&group!="PENDING_PARENT",onClick={scope.launch{
     busy=true
     try{val reply=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO){LanClient.task(c,"/attempts",JSONObject().put("taskId",task.getString("id")))}
      attempt=reply;status="STARTED";showAttempt=true;feedback="";explanations="";prefs.edit().putString("active_attempt",reply.toString()).putString("attempt_status",status).commit();
      EventJournal.recordAt(c,"learning-start-"+reply.getString("attemptId"),"LEARNING_TASK_STARTED",System.currentTimeMillis(),JSONObject().put("attemptId",reply.getString("attemptId")));message=""
     }catch(e:Exception){message="Başlatılamadı: ${e.message}"}finally{busy=false}
    }},modifier=Modifier.fillMaxWidth().heightIn(min=85.dp),shape=RoundedCornerShape(24.dp)){
     Row(Modifier.fillMaxWidth().padding(vertical=8.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
      Icon(when(task.optString("category")){"okuma"->Icons.Outlined.MenuBook;"İngilizce"->Icons.Outlined.Translate;else->Icons.Outlined.Calculate},contentDescription=null,modifier=Modifier.size(28.dp))
      Spacer(Modifier.width(18.dp))
      Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){Text(task.getString("title"),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold);Text("${if(group=="PENDING_PARENT") "İnceleme bekliyor" else if(group=="STARTED") "Devam ediyor" else if(task.optString("validation")=="automatic") "Doğrulanınca" else "Ebeveyn onayıyla"} · ${task.getInt("minutes")} dk",style=MaterialTheme.typography.bodyMedium)}
      Icon(Icons.Outlined.ArrowForward,contentDescription=null)
     }
    }
   }
  }
  if(message.isNotEmpty())Text(message)
  TextButton(onClick={offlinePractice=true}){Text("Bağlantısız matematik alıştırması")}
  TextButton(onClick={offlineReading=true}){Text("Bağlantısız okuma ve anlama")}
  TextButton(onClick={SessionGate.request(c);message="Açma isteğin kaydedildi. Bağlantı varsa ebeveyne gönderilecek."}){Text("Ebeveynden kullanım onayı iste")}
 }
 if(offlinePractice)OfflineMathPractice(onClose={offlinePractice=false})
 if(offlineReading)OfflineReadingPractice(onClose={offlineReading=false})
 if(attempt!=null){
  val current=attempt!!
  val questions=current.getJSONArray("questions")
  val answers=remember(current.optString("attemptId")){mutableStateListOf<String>().apply{repeat(questions.length()){add("")}}}
  var declared by remember(current.optString("attemptId")){mutableStateOf(false)}
  var showHints by rememberSaveable(current.optString("attemptId")){mutableStateOf(false)}
  var questionIndex by rememberSaveable(current.optString("attemptId")){mutableIntStateOf(0)}
  val flagged=remember(current.optString("attemptId")){mutableStateListOf<Int>()}
  if(status=="STARTED" && showAttempt) AlertDialog(onDismissRequest={showAttempt=false},title={Text(current.getString("title"))},text={
   Column(Modifier.heightIn(max=400.dp).verticalScroll(rememberScrollState())){
    if(!current.isNull("passage")){
     Text("Okuma zamanı",fontWeight=FontWeight.Bold,fontSize=18.sp)
     Text(current.getString("passage"),modifier=Modifier.padding(vertical=12.dp),fontSize=16.sp,lineHeight=24.sp)
    }
    if(questions.length()>0){
     Text("${answers.count{it.isNotBlank()}} / ${questions.length()} yanıtlandı",style=MaterialTheme.typography.labelLarge)
     LinearProgressIndicator(progress={answers.count{it.isNotBlank()}.toFloat()/questions.length()},modifier=Modifier.fillMaxWidth().padding(vertical=8.dp))
     Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
      for(n in 0 until questions.length())FilterChip(selected=n==questionIndex,onClick={questionIndex=n},label={Text("${n+1}${if(n in flagged) " ⚑" else if(answers[n].isBlank()) " ·" else " ✓"}")})
     }
     val i=questionIndex
     val question=questions.getJSONObject(i)
     Text("Soru ${i+1} / ${questions.length()}",style=MaterialTheme.typography.titleMedium)
     Row{TextButton(onClick={showHints=!showHints}){Text(if(showHints)"İpucunu gizle" else "İpucu")};TextButton(onClick={if(i in flagged)flagged.remove(i) else flagged.add(i)}){Text(if(i in flagged)"İşareti kaldır" else "Tekrar bak")}}
     val illustration=question.optString("illustration", "")
     if(illustration.isNotBlank()) Surface(shape=RoundedCornerShape(24.dp),color=MaterialTheme.colorScheme.tertiaryContainer,modifier=Modifier.fillMaxWidth().padding(vertical=10.dp)) {
      Text(illustration,modifier=Modifier.padding(18.dp).semantics { contentDescription="Soru görseli" },fontSize=56.sp,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
     }
     val choices=question.optJSONArray("choices")
     if(showHints&&!question.isNull("hint"))Text("İpucu: ${question.getString("hint")}",fontSize=14.sp,modifier=Modifier.padding(top=8.dp))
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
     Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){TextButton(enabled=i>0,onClick={questionIndex--}){Text("Önceki")};TextButton(enabled=i<questions.length()-1,onClick={questionIndex++}){Text("Sonraki")}}
    }
    if(questions.length()==0)Row{Checkbox(declared,{declared=it});Text("Görevimi tamamladım.")}
    if(message.isNotEmpty())Text(message)
   }
  },confirmButton={Button(enabled=!busy&&(if(questions.length()==0)declared else true),onClick={scope.launch{
   busy=true
   try{val data=JSONObject();if(questions.length()==0)data.put("declaration","Tamamladım") else for(i in answers.indices)data.put(questions.getJSONObject(i).getString("id"),answers[i])
    val reply=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO){LanClient.task(c,"/attempts/submit",JSONObject().put("attemptId",current.getString("attemptId")).put("answers",data))}
    status=reply.getString("status");prefs.edit().putString("attempt_status",status).commit()
    EventJournal.recordAt(c,"learning-complete-"+current.getString("attemptId"),"LEARNING_TASK_COMPLETED",System.currentTimeMillis(),JSONObject().put("attemptId",current.getString("attemptId")))
    EventJournal.recordAt(c,"learning-result-"+current.getString("attemptId"),"LEARNING_RESULT_EVALUATED",System.currentTimeMillis(),JSONObject().put("attemptId",current.getString("attemptId")).put("status",status))
    val results=reply.optJSONArray("results")
    feedback=if(results!=null && results.length()>0){
     val marks=(0 until results.length()).joinToString("  "){i->"${i+1}: ${if(results.getJSONObject(i).optBoolean("correct")) "✓" else "✗"}"}
     "${reply.optInt("score")}/${results.length()} doğru  ·  $marks"
    } else ""
    explanations=if(results!=null)(0 until results.length()).mapNotNull{i->
     val result=results.getJSONObject(i);val explanation=result.optString("explanation")
     val options=result.optJSONArray("choices");fun display(id:String):String{if(options!=null)for(j in 0 until options.length()){val option=options.getJSONObject(j);if(option.optString("id")==id)return option.optString("text")};return id.ifBlank{"Yanıtlanmadı"}}
     "${i+1}. ${result.optString("prompt")}\nYanıtın: ${display(result.optString("answer"))} · Doğru: ${display(result.optString("expected"))}${if(explanation.isBlank()) "" else "\n$explanation"}"
    }.joinToString("\n") else ""
    if(!preview&&status=="PENDING_PARENT")SessionGate.event(c,ChildStateMachine.Event.SUBMIT)
    message=""
   }catch(e:Exception){message="Gönderilemedi. Cevapların bu ekranda duruyor; tekrar deneyebilirsin."}finally{busy=false}
  }}){Text("Kontrol için gönder")}},dismissButton={TextButton(onClick={showAttempt=false}){Text("Geri")}})
 }
}


/** Local practice never creates rewards, approval, usage time or server records. */
@Composable
private fun OfflineMathPractice(onClose: () -> Unit){
 var left by remember{mutableIntStateOf(kotlin.random.Random.nextInt(1,10))}
 var right by remember{mutableIntStateOf(kotlin.random.Random.nextInt(1,10))}
 var answer by rememberSaveable{mutableStateOf("")}
 var result by rememberSaveable{mutableStateOf("")}
 AlertDialog(onDismissRequest=onClose,title={Text("Matematik alıştırması")},text={
  Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
   Text("Bağlantısız çalışabilirsin. Bu alıştırma süre ödülü kazandırmaz.")
   Text("$left + $right = ?",fontSize=24.sp,fontWeight=FontWeight.Bold)
   OutlinedTextField(value=answer,onValueChange={answer=it.filter(Char::isDigit).take(3);result=""},label={Text("Yanıtın")},singleLine=true)
   if(result.isNotEmpty())Text(result)
  }
 },confirmButton={
  if(result.startsWith("Harika"))TextButton(onClick={left=kotlin.random.Random.nextInt(1,10);right=kotlin.random.Random.nextInt(1,10);answer="";result=""}){Text("Yeni soru")}
  else TextButton(enabled=answer.isNotEmpty(),onClick={result=if(answer.toIntOrNull()==left+right)"Harika, doğru buldun!" else "Bir kez daha deneyebilirsin."}){Text("Kontrol et")}
 },dismissButton={TextButton(onClick=onClose){Text("Kapat")}})
}


/** Original offline passages; practice results never create a screen-time grant. */
private data class ReadingCard(val title:String,val passage:String,val question:String,val choices:List<String>,val answer:Int)
private val offlineReadingCards=listOf(
 ReadingCard("Küçük tohum","Deniz, pencerenin yanındaki saksıya bir tohum ekti. Her sabah toprağını kontrol etti. Birkaç gün sonra küçük, yeşil bir filiz gördü.","Deniz birkaç gün sonra ne gördü?",listOf("Yeşil bir filiz","Uçan bir kuş","Mavi bir taş"),0),
 ReadingCard("Kütüphane yolu","Ece ile dedesi yağmurdan sonra kütüphaneye yürüdü. Ece, gökyüzünü anlatan bir kitap seçti. Eve dönünce resimlerine birlikte baktılar.","Ece hangi konuyla ilgili kitap seçti?",listOf("Deniz canlıları","Gökyüzü","Müzik aletleri"),1),
 ReadingCard("Paylaşılan kalemler","Arda resim yaparken arkadaşının kalemlerini evde unuttuğunu fark etti. Kendi boya kalemlerini onunla paylaştı. İkisi birlikte renkli bir bahçe çizdi.","Arda arkadaşına nasıl yardım etti?",listOf("Ona bir kitap verdi","Kalemlerini paylaştı","Bahçeyi tek başına çizdi"),1)
)
@Composable
private fun OfflineReadingPractice(onClose:()->Unit){
 var cardIndex by rememberSaveable { mutableIntStateOf(0) }
 var chosen by rememberSaveable(cardIndex) { mutableIntStateOf(-1) }
 var checked by rememberSaveable(cardIndex) { mutableStateOf(false) }
 val card=offlineReadingCards[cardIndex]
 AlertDialog(onDismissRequest=onClose,title={Text(card.title)},text={
  Column(Modifier.heightIn(max=420.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
   Text("Bağlantısız alıştırma · Bu çalışma süre ödülü kazandırmaz.",style=MaterialTheme.typography.bodySmall)
   Text(card.passage,style=MaterialTheme.typography.bodyLarge,lineHeight=24.sp)
   Text(card.question,fontWeight=FontWeight.Bold)
   card.choices.forEachIndexed { index,choice ->
    Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){
     RadioButton(selected=chosen==index,onClick={chosen=index;checked=false})
     Text(choice,modifier=Modifier.weight(1f))
    }
   }
   if(checked)Text(if(chosen==card.answer)"Harika, doğru buldun!" else "Metne bir daha bakıp tekrar deneyebilirsin.")
  }
 },confirmButton={
  if(checked&&chosen==card.answer)TextButton(onClick={cardIndex=(cardIndex+1)%offlineReadingCards.size}){Text("Yeni hikâye")}
  else TextButton(enabled=chosen>=0,onClick={checked=true}){Text("Kontrol et")}
 },dismissButton={TextButton(onClick=onClose){Text("Kapat")}})
}
