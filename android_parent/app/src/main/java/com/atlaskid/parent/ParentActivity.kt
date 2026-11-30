package com.atlaskid.parent

import android.os.Bundle
import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.barcode.common.Barcode

private object Atlas {
 val light=lightColorScheme(primary=Color(0xFF635BFF),onPrimary=Color.White,primaryContainer=Color(0xFFE8E4FF),onPrimaryContainer=Color(0xFF271D68),background=Color(0xFFF3F5FB),onBackground=Color(0xFF10142C),surface=Color.White,onSurface=Color(0xFF10142C),surfaceVariant=Color(0xFFEFEDF5),onSurfaceVariant=Color(0xFF514E60),outline=Color(0xFF797586))
 val dark=darkColorScheme(primary=Color(0xFFC9C0FF),onPrimary=Color(0xFF2F256E),primaryContainer=Color(0xFF413780),onPrimaryContainer=Color(0xFFE8E4FF),background=Color(0xFF10142C),onBackground=Color(0xFFE8E6F0),surface=Color(0xFF1B2442),onSurface=Color(0xFFE8E6F0),surfaceVariant=Color(0xFF302E3B),onSurfaceVariant=Color(0xFFCAC5D7),outline=Color(0xFF9892A6))
 val radius=20.dp
}
class ParentActivity:ComponentActivity(){override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);val client=ParentClient(this);setContent{
 val dark=isSystemInDarkTheme();val palette=if(dark)Atlas.dark else Atlas.light
 SideEffect { window.statusBarColor=palette.background.toArgb();window.navigationBarColor=palette.background.toArgb();WindowCompat.getInsetsController(window,window.decorView).apply { isAppearanceLightStatusBars=!dark;isAppearanceLightNavigationBars=!dark } }
 MaterialTheme(colorScheme=palette){Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background){ParentScreen(client)}}
}}}
private enum class Page { HOME, TIME, LEARN, ANALYTICS, SETTINGS }
@Composable private fun ParentScreen(client:ParentClient){
 val english=LocalConfiguration.current.locales[0].language!="tr"
 val context=LocalContext.current
 fun tr(t:String,e:String)=if(english)e else t
 val scope=rememberCoroutineScope();var paired by remember{mutableStateOf(client.paired())};var address by remember{mutableStateOf("")};var pin by remember{mutableStateOf("")};var code by remember{mutableStateOf("")};var pairPayload by remember{mutableStateOf("")};var message by remember{mutableStateOf("")};var busy by remember{mutableStateOf(false)}
 var page by remember{mutableStateOf(Page.HOME)};var devices by remember{mutableStateOf(JSONArray())};var device by remember{mutableStateOf("")};var minutes by remember{mutableStateOf("30")};var sessionMinutes by remember{mutableStateOf("2")};var title by remember{mutableStateOf("")};var reward by remember{mutableStateOf("10")};var daily by remember{mutableStateOf("1")};var tasks by remember(device){mutableStateOf(JSONArray())}
 var pending by remember(device){mutableStateOf(JSONArray())};var learningHistory by remember(device){mutableStateOf(JSONArray())};var rewardZone by remember(device){mutableStateOf("Europe/Istanbul")}
 var editing by remember(device){mutableStateOf<JSONObject?>(null)};var selectedCategory by remember(device){mutableStateOf("okuma")};var automatic by remember(device){mutableStateOf(false)};var readingKind by remember(device){mutableStateOf("physical_book")}
 var mathSkills by remember(device){mutableStateOf(setOf("addition"))}
 var difficulty by remember(device){mutableStateOf("1")};var questionCount by remember(device){mutableStateOf("5")};var minimumCorrect by remember(device){mutableStateOf("4")}
 var analysis by remember(device){mutableStateOf<JSONObject?>(null)}
 var location by remember(device){mutableStateOf<JSONObject?>(null)};var mapConfirm by remember{mutableStateOf(false)}
 var connectionError by remember{mutableStateOf("")}
 var manualPairing by remember{mutableStateOf(false)}
 var timeline by remember(device){mutableStateOf<JSONArray?>(null)}
 fun launch(action:suspend ()->Unit){scope.launch{busy=true;message="";try{action()}catch(e:Exception){message=e.message?:tr("Bağlantı kurulamadı","Could not connect")}finally{busy=false}}}
 fun acceptPairing(raw:String){
  try{
   require(raw.length in 1..4096)
   val value=JSONObject(raw);require(value.getInt("v")==1&&value.getString("kind")=="atlaskid-parent")
   val url=value.getString("url");val uri=java.net.URI(url)
   require(uri.scheme=="https"&&uri.host!=null&&uri.userInfo==null&&uri.rawQuery==null&&uri.rawFragment==null&&uri.path.isNullOrEmpty())
   val fingerprint=value.getString("pin");val token=value.getString("code")
   require(fingerprint.matches(Regex("[0-9a-f]{64}"))&&token.matches(Regex("[A-F0-9]{8}")))
   address=url;pin=fingerprint;code=token;pairPayload="";message=tr("Bilgiler okundu; bağlantıyı doğrulayın.","Details read; confirm the connection.")
  }catch(_:Exception){message=tr("Eşleştirme bilgisi geçersiz.","Invalid pairing information.")}
 }
 suspend fun refresh(){
  val result=withContext(Dispatchers.IO){client.request("/parent/devices")}
  val received=result.getJSONArray("devices")
  val sorted=(0 until received.length()).map{received.getJSONObject(it)}.sortedByDescending{it.optDouble("last_seen",0.0)}
  devices=JSONArray().apply{sorted.forEach{put(it)}}
  if(device.isEmpty()||sorted.none{it.optString("id")==device})device=sorted.firstOrNull()?.optString("id").orEmpty()
 }
 LaunchedEffect(paired){while(paired){try{refresh();connectionError=""}catch(e:Exception){connectionError=e.message?:tr("Bağlantı kurulamadı","Could not connect")};delay(10000)}}
 LaunchedEffect(paired,device,page){while(paired&&device.isNotEmpty()&&page==Page.HOME){try{location=withContext(Dispatchers.IO){client.request("/parent/location/status",JSONObject().put("deviceId",device))}}catch(_:Exception){location=null};delay(5000)}}
 val selected=(0 until devices.length()).map{devices.getJSONObject(it)}.firstOrNull{it.optString("id")==device}
 val selectedSeen=selected?.optDouble("last_seen",0.0)?:0.0
 val selectedOnline=selectedSeen>0&&System.currentTimeMillis()/1000.0-selectedSeen in 0.0..20.0
 val tabs=listOf(Triple(Page.HOME,tr("Aile","Family"),Icons.Outlined.Home),Triple(Page.TIME,tr("Süre","Time"),Icons.Outlined.Schedule),Triple(Page.LEARN,tr("Akademi","Academy"),Icons.Outlined.School),Triple(Page.ANALYTICS,tr("Analiz","Insights"),Icons.Outlined.BarChart),Triple(Page.SETTINGS,tr("Ayarlar","Settings"),Icons.Outlined.Settings))
 Scaffold(containerColor=MaterialTheme.colorScheme.background,bottomBar={if(paired)NavigationBar(containerColor=MaterialTheme.colorScheme.surface){tabs.forEach{(p,label,icon)->NavigationBarItem(selected=page==p,onClick={page=p},icon={Icon(icon,contentDescription=null)},label={Text(label,maxLines=1)},alwaysShowLabel=true)}}}){inner->
 Column(Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(horizontal=24.dp,vertical=24.dp),verticalArrangement=Arrangement.spacedBy(20.dp)){
 Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
  Column { Text("ATLASKID / FAMILY",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.primary,letterSpacing=1.6.sp,fontWeight=FontWeight.Bold)
   Spacer(Modifier.height(8.dp));Text(if(!paired)tr("Birlikte başlayalım","Let's get started") else when(page){Page.HOME->tr("Ailenin alanı","Your family");Page.TIME->tr("Ekran zamanı","Screen time");Page.LEARN->tr("Akademi","Academy");Page.ANALYTICS->tr("Gelişim ve kullanım","Learning and usage");Page.SETTINGS->tr("Ayarlar","Settings")},style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold) }
  if(busy)CircularProgressIndicator(Modifier.size(24.dp),strokeWidth=2.dp)
 }
 if(message.isNotEmpty())Surface(color=MaterialTheme.colorScheme.surfaceVariant,shape=RoundedCornerShape(14.dp)){Text(message,Modifier.fillMaxWidth().padding(14.dp),style=MaterialTheme.typography.bodyMedium)}
 if(connectionError.isNotEmpty())Surface(color=MaterialTheme.colorScheme.surfaceVariant,shape=RoundedCornerShape(14.dp)){Text(connectionError,Modifier.fillMaxWidth().padding(14.dp),style=MaterialTheme.typography.bodyMedium)}
 if(!paired){
  Text(tr("Ailenin alanını güvenli bir şekilde bağla.","Securely connect your family space."),style=MaterialTheme.typography.bodyLarge,color=MaterialTheme.colorScheme.onSurfaceVariant)
  Panel { Section(tr("Güvenli eşleştirme","Secure pairing"),tr("Windows panelinde oluşturulan bilgileri kullan.","Use the details from the Windows panel."))
   OutlinedButton(enabled=!busy,onClick={
    val options=GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).enableAutoZoom().build()
    GmsBarcodeScanning.getClient(context,options).startScan().addOnSuccessListener{result->acceptPairing(result.rawValue.orEmpty())}
     .addOnFailureListener{message=tr("QR okunamadı; bilgiyi yapıştırabilirsiniz.","Could not scan; you can paste the pairing details.")}
   },modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(tr("QR kodu okut","Scan QR code"))}
   OutlinedTextField(pairPayload,{pairPayload=it.take(4096)},label={Text(tr("Eşleştirme bilgisini yapıştır","Paste pairing details"))},modifier=Modifier.fillMaxWidth())
   OutlinedButton(enabled=pairPayload.isNotBlank(),onClick={acceptPairing(pairPayload)},modifier=Modifier.fillMaxWidth()){Text(tr("Bilgiyi kullan","Use details"))}
   TextButton(onClick={manualPairing=!manualPairing}){Text(if(manualPairing)tr("Elle girişi gizle","Hide manual entry") else tr("Gelişmiş elle giriş","Advanced manual entry"))}
   if(manualPairing){
    OutlinedTextField(address,{address=it},label={Text(tr("HTTPS adresi","HTTPS address"))},singleLine=true,modifier=Modifier.fillMaxWidth())
    OutlinedTextField(pin,{pin=it},label={Text(tr("Sertifika SHA-256","Certificate SHA-256"))},modifier=Modifier.fillMaxWidth())
    OutlinedTextField(code,{code=it},label={Text(tr("Tek kullanımlık ebeveyn kodu","One-time parent code"))},singleLine=true,modifier=Modifier.fillMaxWidth())
   }
   Button(enabled=!busy&&address.isNotBlank()&&pin.isNotBlank()&&code.isNotBlank(),onClick={launch{withContext(Dispatchers.IO){client.pair(address,pin,code)};paired=true}},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(tr("Güvenle bağlan","Connect securely"))}
  }
 } else when(page){
  Page.HOME->{
   Image(painter=painterResource(R.drawable.academy_landscape),contentDescription=null,contentScale=ContentScale.Fit,modifier=Modifier.fillMaxWidth().heightIn(max=150.dp))
   Text(tr("Önemli olan her şey, bir bakışta.","Everything that matters, at a glance."),style=MaterialTheme.typography.bodyLarge,color=MaterialTheme.colorScheme.onSurfaceVariant)
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Text(tr("CİHAZLAR","DEVICES"),style=MaterialTheme.typography.labelMedium,letterSpacing=1.sp);TextButton(enabled=!busy,onClick={launch{refresh()}}){Text(tr("Yenile","Refresh"))}}
   if(devices.length()==0)Panel {Text(tr("Henüz tablet yok","No tablet yet"),style=MaterialTheme.typography.titleMedium);Text(tr("Eşleşmiş tablet göründüğünde durumu burada yer alır.","A paired tablet will appear here."),color=MaterialTheme.colorScheme.onSurfaceVariant)}
   for(i in 0 until devices.length()){
    val d=devices.getJSONObject(i);val id=d.getString("id");val seen=d.optDouble("last_seen",0.0);val online=seen>0&&System.currentTimeMillis()/1000.0-seen in 0.0..20.0
    Surface(onClick={device=id},shape=RoundedCornerShape(Atlas.radius),color=if(device==id)MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,modifier=Modifier.fillMaxWidth()){
     Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
      Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(tr("Tablet","Tablet")+" · "+id.takeLast(6),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold);Text(if(online)tr("Çevrimiçi","Online") else tr("Çevrimdışı","Offline"),style=MaterialTheme.typography.labelMedium)}
      Text(if(d.has("remaining_ms")&&!d.isNull("remaining_ms"))"${d.optLong("remaining_ms")/60000} "+tr("dk kaldı","min remaining") else tr("Süre bilgisi yok","Time unavailable"),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.SemiBold)
      Text(if(d.optBoolean("pending"))tr("Ebeveyn onayı bekleniyor","Parent approval requested") else tr("Bekleyen istek yok","No pending requests"),style=MaterialTheme.typography.bodyMedium)
      Text(tr("Durum: ","Status: ")+(if(d.isNull("state"))tr("Bilinmiyor","Unknown") else d.optString("state")),style=MaterialTheme.typography.bodySmall)
     }
    }
   }
   if(selected!=null)Panel {
    Section(tr("Güvenlik durumu","Safety status"),tr("Tabletten gelen son ölçüm; çevrimdışıyken güncel olmayabilir.","Latest tablet report; it may be stale when offline."))
    Text(tr("Seçili tablet · ","Selected tablet · ")+device.takeLast(6),style=MaterialTheme.typography.labelMedium,fontWeight=FontWeight.SemiBold)
    val status=selected.optJSONObject("device_status")
    val battery=if(status!=null&&status.has("battery_percent")&&!status.isNull("battery_percent"))"%"+status.optInt("battery_percent") else tr("Kullanılamıyor","Unavailable")
    val charging=if(status?.optBoolean("charging")==true)tr(" · Şarj oluyor"," · Charging") else ""
    val network=when(status?.optString("network")){"wifi"->"Wi-Fi";"cellular"->tr("Mobil ağ","Cellular");"ethernet"->"Ethernet";"none"->tr("Bağlı değil","Disconnected");"other"->tr("Diğer ağ","Other network");else->tr("Kullanılamıyor","Unavailable")}
    Text(tr("Pil: ","Battery: ")+battery+charging,style=MaterialTheme.typography.bodyMedium)
    Text(tr("Ağ: ","Network: ")+network,style=MaterialTheme.typography.bodyMedium)
    val received=selected.optDouble("device_status_received_at",0.0)
    Text(if(received>0)tr("Ölçüm: ","Reported: ")+java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.SHORT).format(java.util.Date((received*1000).toLong())) else tr("Ölçüm zamanı yok","Report time unavailable"),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
   }
   if(device.isNotEmpty())Panel {
    Section(tr("Konum paylaşımı","Location sharing"),tr("Her ölçüm tablette ayrıca kabul edilir; sürekli takip yapılmaz. Konum yalnızca bellekte tutulur ve sunucu kapanınca silinir.","Each measurement requires acceptance on the tablet; there is no continuous tracking. Location is held only in memory and deleted when the server stops."))
    Text(tr("En fazla saklama: ","Maximum retention: ")+((location?.optInt("retentionSeconds",3600)?:3600)/60)+tr(" dk"," min"),style=MaterialTheme.typography.bodySmall)
    val fix=location?.optJSONObject("location")
    Text(if(location?.optString("request") in listOf("pending","accepted"))tr("Tablet yanıtı bekleniyor.","Waiting for the tablet.") else if(fix==null)tr("Paylaşılmış konum yok.","No shared location.") else if(location?.optString("status")=="current")tr("Güncel ölçüm","Current measurement") else tr("Son bilinen; güncel olmayabilir.","Last known; may be outdated."))
    if(fix!=null){
     Text("${fix.optDouble("latitude")}, ${fix.optDouble("longitude")} · ±${fix.optDouble("accuracy").toInt()} m")
     Text(java.text.DateFormat.getDateTimeInstance().format(java.util.Date(fix.optLong("timestamp")))+" · "+if(fix.optString("permission")=="fine")tr("Hassas izin","Precise permission") else tr("Yaklaşık izin","Approximate permission"),style=MaterialTheme.typography.bodySmall)
     OutlinedButton(onClick={mapConfirm=true},modifier=Modifier.fillMaxWidth()){Text(tr("Haritada aç","Open map"))}
    }
    Button(enabled=!busy&&selectedOnline&&location?.optString("request") !in listOf("pending","accepted"),onClick={launch{withContext(Dispatchers.IO){client.request("/parent/location/request",JSONObject().put("deviceId",device))};location=withContext(Dispatchers.IO){client.request("/parent/location/status",JSONObject().put("deviceId",device))}}},modifier=Modifier.fillMaxWidth()){Text(tr("Konum iste","Request location"))}
    OutlinedButton(enabled=!busy&&(fix!=null||location?.optString("request") in listOf("pending","accepted")),onClick={launch{location=withContext(Dispatchers.IO){client.request("/parent/location/delete",JSONObject().put("deviceId",device))}}},modifier=Modifier.fillMaxWidth()){Text(tr("Konumu sil / isteği iptal et","Delete location / cancel request"))}
    location?.optString("outcome")?.takeIf{it.isNotEmpty()&&it!="null"&&it!="received"}?.let{Text(tr("Son sonuç: ","Last result: ")+it)}
    if(mapConfirm&&fix!=null)AlertDialog(onDismissRequest={mapConfirm=false},title={Text(tr("Haritada aç","Open map"))},text={Text(tr("Konum, açacağınız harita uygulamasıyla paylaşılır.","The location will be shared with the map application you open."))},confirmButton={TextButton(onClick={mapConfirm=false;try{context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("geo:${fix.optDouble("latitude")},${fix.optDouble("longitude")}?q=${fix.optDouble("latitude")},${fix.optDouble("longitude")}")))}catch(_:Exception){message=tr("Harita uygulaması bulunamadı.","No map application found.")}}){Text(tr("Devam","Continue"))}},dismissButton={TextButton(onClick={mapConfirm=false}){Text(tr("Vazgeç","Cancel"))}})
   }
   if(device.isNotEmpty())OutlinedButton(enabled=selectedOnline,onClick={context.startActivity(Intent(context,FamilyParentCallActivity::class.java).putExtra("deviceId",device))},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(tr("Aile görüşmesi","Family call"))}
   if(device.isNotEmpty())FilledTonalButton(onClick={page=Page.TIME},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(tr("Oturumu yönet","Manage session"))}
  }
  Page.TIME->{
   if(device.isEmpty())Text(tr("Önce Aile sekmesinden bir tablet seç.","Select a tablet on the Family tab first.")) else Panel {
    Section(tr("İstekler ve oturum","Requests and session"),tr("İşlemler seçili tablete gönderilir.","Actions apply to the selected tablet."))
    Text(tr("Oturum süresi", "Session duration"),fontWeight=FontWeight.SemiBold)
    Row(modifier=Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(4.dp)){listOf("2","5","10","15","30","60").forEach { value -> FilterChip(selected=sessionMinutes==value,onClick={sessionMinutes=value},label={Text("$value dk")}) }}
    OutlinedTextField(sessionMinutes,{sessionMinutes=it.filter(Char::isDigit).take(4)},label={Text(tr("Özel süre (dakika)","Custom duration (minutes)"))},singleLine=true,modifier=Modifier.fillMaxWidth())
    Text(tr("Yalnızca kullanılan süre günlük haktan düşülür.","Only actual usage is charged against the daily limit."),style=MaterialTheme.typography.bodySmall)
    Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){Button(enabled=!busy&&selectedOnline&&selected?.optBoolean("pending")==true&&sessionMinutes.toIntOrNull() in 1..1440,onClick={launch{withContext(Dispatchers.IO){client.request("/parent/decision",JSONObject().put("deviceId",device).put("approve",true).put("sessionMinutes",sessionMinutes.toInt()))};refresh()}},modifier=Modifier.weight(1f).heightIn(min=48.dp)){Text(tr("Onayla","Approve"))};OutlinedButton(enabled=!busy&&selectedOnline&&selected?.optBoolean("pending")==true,onClick={launch{withContext(Dispatchers.IO){client.request("/parent/decision",JSONObject().put("deviceId",device).put("approve",false))};refresh()}},modifier=Modifier.weight(1f).heightIn(min=48.dp)){Text(tr("Reddet","Reject"))}}
    HorizontalDivider();OutlinedTextField(minutes,{minutes=it.filter(Char::isDigit).take(4)},label={Text(tr("Süre (dakika)","Duration (minutes)"))},singleLine=true,modifier=Modifier.fillMaxWidth())
    Button(enabled=!busy&&selectedOnline&&minutes.toIntOrNull() in 0..1440,onClick={launch{withContext(Dispatchers.IO){client.request("/parent/time",JSONObject().put("deviceId",device).put("minutes",minutes.toInt()))};message=tr("Komut sıraya alındı. Sonucu tablette doğrula.","Command queued. Verify the result on the tablet.")}},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(tr("Süreyi belirle","Set duration"))}
    OutlinedButton(enabled=!busy&&selectedOnline,onClick={launch{withContext(Dispatchers.IO){client.request("/parent/pause",JSONObject().put("deviceId",device))};message=tr("Komut sıraya alındı.","Command queued.")}},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(tr("Oturumu durdur","End session"))}
    HorizontalDivider()
    Section(tr("Oturum kayıtları","Session history"),tr("Yalnızca tabletten alınan olaylar gösterilir.","Only events received from the tablet are shown."))
    OutlinedButton(enabled=!busy,onClick={launch{timeline=withContext(Dispatchers.IO){client.request("/parent/analytics",JSONObject().put("deviceId",device)).getJSONArray("timeline")}}},modifier=Modifier.fillMaxWidth()){Text(tr("Kayıtları yükle","Load history"))}
    timeline?.let { rows ->
     if(rows.length()==0)Text(tr("Kayıtlı olay yok.","No recorded events."))
     for(i in 0 until minOf(rows.length(),20)){
      val event=rows.getJSONObject(i);val stamp=java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.SHORT).format(java.util.Date(event.optLong("timestamp")))
      Column {Text(event.optString("type").replace('_',' '),style=MaterialTheme.typography.bodyMedium,fontWeight=FontWeight.SemiBold);Text(stamp+" · "+if(event.optString("verification")=="DEVICE_REPORTED")tr("Cihaz bildirimi","Device reported") else tr("Doğrulama yok","Unverified"),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
     }
    }
   }
  }
  Page.LEARN->{
   if(device.isEmpty())Text(tr("Önce Aile sekmesinden bir tablet seç.","Select a tablet on the Family tab first.")) else {
    Panel {
     Section(tr("Görevler ve ödüller","Activities and rewards"),tr("Değişiklikler yalnızca seçili tablete uygulanır.","Changes apply only to the selected tablet."))
     OutlinedButton(enabled=!busy,onClick={launch{val result=withContext(Dispatchers.IO){client.request("/parent/tasks",JSONObject().put("deviceId",device))};tasks=result.getJSONArray("tasks");pending=result.optJSONArray("pending")?:JSONArray();learningHistory=result.optJSONArray("history")?:JSONArray();rewardZone=result.optString("timezone","Europe/Istanbul")}},modifier=Modifier.fillMaxWidth()){Text(tr("Görevleri ve sonuçları yükle","Load activities and results"))}
     for(i in 0 until tasks.length()){
      val t=tasks.getJSONObject(i)
      Surface(shape=RoundedCornerShape(14.dp),color=MaterialTheme.colorScheme.surfaceVariant,modifier=Modifier.fillMaxWidth()){
       Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
        Column(Modifier.weight(1f)){Text(t.optString("title"),fontWeight=FontWeight.SemiBold);Text("${t.optInt("minutes")} ${tr("dk","min")} · ${if(t.optBoolean("enabled",true))tr("Etkin","Active") else tr("Kapalı","Disabled")}",style=MaterialTheme.typography.bodySmall)}
        TextButton(onClick={editing=JSONObject(t.toString());title=t.optString("title");reward=t.optInt("minutes",10).toString();daily=t.optInt("maxRewardsPerDay",1).toString();selectedCategory=t.optString("category","okuma");automatic=t.optString("validation")=="automatic";readingKind=t.optString("contentKind",if(automatic)"reading_comprehension" else "physical_book");difficulty=t.optInt("difficulty",1).toString();questionCount=t.optInt("questionCount",5).toString();minimumCorrect=t.optInt("minimumCorrect",4).toString();val sk=t.optJSONArray("mathSkills");mathSkills=if(sk==null)setOf("addition") else (0 until sk.length()).map{sk.getString(it)}.toSet()}){Text(tr("Düzenle","Edit"))}
       }
      }
     }
     HorizontalDivider()
     Text(if(editing==null)tr("Yeni görev","New activity") else tr("Görevi düzenle","Edit activity"),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold)
     OutlinedTextField(title,{title=it.take(150)},label={Text(tr("Görev adı","Activity title"))},modifier=Modifier.fillMaxWidth())
     val editingPack=editing?.optString("contentKind")=="academy_pack"
     if(editingPack) Text(tr("2. sınıf Akademi testi · ebeveyn incelemesi","Grade 2 Academy test · parent review"),style=MaterialTheme.typography.bodySmall)
     Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
      listOf("matematik" to tr("Matematik","Math"),"okuma" to tr("Okuma","Reading"),"İngilizce" to tr("İngilizce","English")).forEach{(value,label)->FilterChip(selected=selectedCategory==value,enabled=!editingPack,onClick={selectedCategory=value;if(value=="okuma"&&readingKind=="physical_book")automatic=false},label={Text(label)})}
     }
     if(selectedCategory=="okuma"&&!editingPack){
      Text(tr("Okuma türü","Reading type"),style=MaterialTheme.typography.labelLarge)
      Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){FilterChip(selected=readingKind=="reading_comprehension",onClick={readingKind="reading_comprehension"},label={Text(tr("Hikâye ve sorular","Story and questions"))});FilterChip(selected=readingKind=="physical_book",onClick={readingKind="physical_book";automatic=false},label={Text(tr("Fiziksel kitap","Physical book"))})}
     }
     if(selectedCategory=="matematik"){
      Text(tr("Soru türleri","Question types"),style=MaterialTheme.typography.labelLarge)
      listOf(listOf("addition" to tr("Toplama","Addition"),"subtraction" to tr("Çıkarma","Subtraction")),listOf("multiplication" to tr("Çarpma","Multiply"),"division" to tr("Bölme","Divide")),listOf("comparison" to tr("Karşılaştırma","Compare"),"patterns" to tr("Örüntü","Patterns"))).forEach{row->Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){row.forEach{(id,label)->FilterChip(selected=id in mathSkills,onClick={mathSkills=if(id in mathSkills)mathSkills-id else mathSkills+id},label={Text(label)})}}}
     }
     Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedTextField(reward,{reward=it.filter(Char::isDigit).take(3)},label={Text(tr("Ödül dk","Reward min"))},modifier=Modifier.weight(1f));OutlinedTextField(daily,{daily=it.filter(Char::isDigit).take(2)},label={Text(tr("Günlük sayı","Daily count"))},modifier=Modifier.weight(1f))}
     Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedTextField(difficulty,{difficulty=it.filter(Char::isDigit).take(2)},label={Text(tr("Zorluk","Level"))},modifier=Modifier.weight(1f));OutlinedTextField(minimumCorrect,{minimumCorrect=it.filter(Char::isDigit).take(2)},label={Text(tr("Gerekli doğru","Correct needed"))},modifier=Modifier.weight(1f))}
     if(selectedCategory=="matematik"||selectedCategory=="İngilizce")OutlinedTextField(questionCount,{questionCount=it.filter(Char::isDigit).take(2)},label={Text(tr("Soru sayısı","Question count"))},modifier=Modifier.fillMaxWidth())
     Row(verticalAlignment=Alignment.CenterVertically){Switch(checked=automatic,onCheckedChange={automatic=it},enabled=!editingPack&&(selectedCategory=="matematik"||(selectedCategory=="okuma"&&readingKind=="reading_comprehension")||selectedCategory=="İngilizce"));Spacer(Modifier.width(10.dp));Text(if(automatic)tr("Otomatik değerlendirme","Automatic grading") else tr("Ebeveyn incelemesi","Parent review"))}
     editing?.let { task -> Row(verticalAlignment=Alignment.CenterVertically){Switch(checked=task.optBoolean("enabled",true),onCheckedChange={editing=JSONObject(task.toString()).put("enabled",it)});Spacer(Modifier.width(10.dp));Text(tr("Görev etkin","Activity enabled"))} }
     val q=if(editingPack)10 else if(selectedCategory=="matematik"||selectedCategory=="İngilizce")questionCount.toIntOrNull() else 5
     Button(enabled=!busy&&title.isNotBlank()&&(selectedCategory!="matematik"||mathSkills.isNotEmpty())&&reward.toIntOrNull() in 1..120&&daily.toIntOrNull() in 1..20&&difficulty.toIntOrNull() in 1..10&&q in 1..30&&minimumCorrect.toIntOrNull() in 1..(q?:0),onClick={launch{
      val task=editing?.let{JSONObject(it.toString())}?:JSONObject().put("id",UUID.randomUUID().toString())
      task.put("title",title.trim()).put("category",selectedCategory).put("minutes",reward.toInt()).put("maxRewardsPerDay",daily.toInt()).put("difficulty",difficulty.toInt()).put("validation",if(automatic)"automatic" else "parent").put("minimumCorrect",minimumCorrect.toInt())
      if(editingPack){task.put("validation","parent");task.put("minimumCorrect",7);task.put("questionCount",10)}else if(selectedCategory=="matematik"){task.remove("contentKind");task.put("questionCount",questionCount.toInt());task.put("mathSkills",JSONArray(mathSkills.sorted()))}else if(selectedCategory=="İngilizce"){task.remove("mathSkills");task.put("questionCount",questionCount.toInt());task.put("contentKind","english_vocabulary")}else{task.remove("mathSkills");task.remove("questionCount");if(selectedCategory=="okuma")task.put("contentKind",readingKind) else task.remove("contentKind")}
      withContext(Dispatchers.IO){client.request("/parent/task/save",JSONObject().put("deviceId",device).put("task",task))}
      val result=withContext(Dispatchers.IO){client.request("/parent/tasks",JSONObject().put("deviceId",device))};tasks=result.getJSONArray("tasks");pending=result.optJSONArray("pending")?:JSONArray();learningHistory=result.optJSONArray("history")?:JSONArray();editing=null;title="";message=tr("Görev kaydedildi.","Activity saved.")
     }},modifier=Modifier.fillMaxWidth()){Text(tr("Görevi kaydet","Save activity"))}
     if(editing!=null)TextButton(onClick={editing=null;title=""}){Text(tr("Yeni görev oluştur","Create new activity"))}
     OutlinedTextField(rewardZone,{rewardZone=it.take(100)},label={Text(tr("Ödül saat dilimi (IANA)","Reward time zone (IANA)"))},modifier=Modifier.fillMaxWidth())
     OutlinedButton(enabled=!busy&&rewardZone.isNotBlank(),onClick={launch{withContext(Dispatchers.IO){client.request("/parent/reward/timezone",JSONObject().put("deviceId",device).put("timezone",rewardZone))};message=tr("Saat dilimi kaydedildi.","Time zone saved.")}},modifier=Modifier.fillMaxWidth()){Text(tr("Saat dilimini kaydet","Save time zone"))}
    }
    Panel {
     Section(tr("Öğrenme geçmişi","Learning history"),tr("Kaydedilen sorular ve yanıtlar.","Recorded questions and answers."))
     if(learningHistory.length()==0)Text(tr("Henüz sonuç yok.","No results yet."))
     for(i in 0 until learningHistory.length()){
      val result=learningHistory.getJSONObject(i);val questions=result.optJSONArray("questions")?:JSONArray()
      var expanded by remember(result.optString("id")){mutableStateOf(false)}
      TextButton(onClick={expanded=!expanded}){Text(result.optString("title")+" · "+result.optString("status")+" · "+result.optString("score")+"/"+questions.length())}
      if(expanded){Text("Görev: "+result.optString("taskId")+" · Çalışma: "+result.optString("id"),style=MaterialTheme.typography.bodySmall)
       if(questions.length()==0)Text(result.optString("declaration"))
       for(j in 0 until questions.length()){val q=questions.getJSONObject(j);val choices=q.optJSONArray("choices")?:JSONArray();fun answerText(id:String):String{for(k in 0 until choices.length()){val choice=choices.getJSONObject(k);if(choice.optString("id")==id)return choice.optString("text")};return id.ifBlank{"Yanıtlanmadı"}}
        Text("${j+1}. ${q.optString("prompt")}\nYanıt: ${answerText(q.optString("answer"))} · Doğru yanıt: ${answerText(q.optString("expected"))} · ${if(q.optBoolean("correct")) "Doğru" else "Yanlış veya boş"}",style=MaterialTheme.typography.bodySmall)
       }
      }
     }
    }
    Panel {
     Section(tr("İnceleme bekleyen çalışmalar","Work awaiting review"),tr("Yanıtları inceleyip karar verin.","Review the answers before deciding."))
     if(pending.length()==0)Text(tr("Bekleyen sonuç yok.","No pending results."))
     for(i in 0 until pending.length()){
      val attempt=pending.getJSONObject(i);val questions=attempt.optJSONArray("questions")?:JSONArray();val answers=attempt.optJSONObject("answers")?:JSONObject()
      Text(attempt.optString("title"),fontWeight=FontWeight.Bold)
      if(questions.length()==0)Text(answers.optString("declaration",tr("Beyan yok","No declaration")))
      for(j in 0 until questions.length()){val question=questions.getJSONObject(j);Text(question.optString("prompt")+"\n"+tr("Yanıt: ","Answer: ")+answers.optString(question.optString("id"))+" · "+tr("Doğru: ","Expected: ")+question.optString("expected"),style=MaterialTheme.typography.bodySmall)}
      Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
       listOf(true to tr("Onayla","Approve"),false to tr("Reddet","Reject")).forEach{(approved,label)->OutlinedButton(enabled=!busy,onClick={launch{withContext(Dispatchers.IO){client.request("/parent/task/review",JSONObject().put("deviceId",device).put("attemptId",attempt.getString("id")).put("approve",approved))};val result=withContext(Dispatchers.IO){client.request("/parent/tasks",JSONObject().put("deviceId",device))};pending=result.optJSONArray("pending")?:JSONArray();learningHistory=result.optJSONArray("history")?:JSONArray();message=tr("İnceleme kaydedildi.","Review saved.")}}){Text(label)}}
      }
     }
    }
   }
  }
  Page.ANALYTICS->{
   if(device.isEmpty())Text(tr("Önce Aile sekmesinden bir tablet seç.","Select a tablet on the Family tab first.")) else Panel {
    Section(tr("Kayıtlı gelişim ve kullanım","Recorded learning and usage"),tr("Yalnızca gerçek cihaz kayıtları; boş kayıt sıfır kullanım anlamına gelmez.","Only recorded device data; no records do not imply zero usage."))
    OutlinedButton(enabled=!busy,onClick={launch{analysis=withContext(Dispatchers.IO){client.request("/parent/analytics",JSONObject().put("deviceId",device))}}},modifier=Modifier.fillMaxWidth()){Text(tr("Kayıtları yükle","Load records"))}
    analysis?.let { report ->
     val learning=report.optJSONObject("learning")?:JSONObject();val skills=learning.optJSONArray("skills")?:JSONArray();val rewards=learning.optJSONArray("rewards")?:JSONArray();val usage=report.optJSONArray("daily")?:JSONArray();val apps=report.optJSONArray("apps")?:JSONArray()
     Text(tr("Öğrenme sonuçları · kaydedildi","Learning results · recorded"),fontWeight=FontWeight.Bold)
     if(skills.length()==0)Text(tr("Kayıt bulunmuyor.","No records available."))
     for(i in 0 until skills.length()){val row=skills.getJSONObject(i);val total=row.optInt("questions");Text(row.optString("category")+" · "+row.optInt("completed")+" "+tr("tamamlanan","completed")+(if(total>0)" · ${row.optInt("correct")}/$total "+tr("doğru","correct") else ""))}
     Text(tr("Kazanılan süre · kaydedildi","Earned time · recorded"),fontWeight=FontWeight.Bold)
     if(rewards.length()==0)Text(tr("Kayıt bulunmuyor.","No records available."))
     for(i in 0 until minOf(rewards.length(),7)){val row=rewards.getJSONObject(i);Text(row.optString("day")+" · "+row.optInt("minutes")+" "+tr("dk","min"))}
     Text(tr("Uygulama kullanımı · cihaz ölçümü","App usage · device measurement"),fontWeight=FontWeight.Bold)
     if(usage.length()==0)Text(tr("Kullanım verisi yok veya izin verilmemiş.","Usage unavailable or permission not granted."))
     for(i in 0 until minOf(usage.length(),7)){val row=usage.getJSONObject(i);Text(row.optString("day")+" · "+(row.optLong("milliseconds")/60000)+" "+tr("dk","min"))}
     if(apps.length()>0)Text(tr("Son kayıt günü: ","Latest recorded day: ")+report.optString("usageDay"),style=MaterialTheme.typography.bodySmall)
     for(i in 0 until minOf(apps.length(),10)){val row=apps.getJSONObject(i);Text(row.optString("package")+" · "+(row.optLong("milliseconds")/60000)+" "+tr("dk","min"),style=MaterialTheme.typography.bodySmall)}
     Text(tr("Günler UTC; uygulama kullanımı Android ölçümüdür ve yaklaşık olabilir.","Learning dates use UTC; Android usage is approximate."),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
   }
  }
  Page.SETTINGS->{Panel {Section(tr("Bağlantı","Connection"),tr("Ebeveyn cihazının güvenli eşleşmesi.","This parent's secure connection."));Text(tr("Sürüm: ","Version: ")+(context.packageManager.getPackageInfo(context.packageName,0).versionName?:"—"),style=MaterialTheme.typography.bodyMedium);OutlinedButton(enabled=!busy,onClick={launch{withContext(Dispatchers.IO){client.revoke()};paired=false;devices=JSONArray();device="";page=Page.HOME}},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(tr("Eşleşmeyi kaldır","Remove pairing"))}}}
 }
 }
 }
}
@Composable private fun Panel(content:@Composable ColumnScope.()->Unit){Surface(shape=RoundedCornerShape(Atlas.radius),color=MaterialTheme.colorScheme.surface,modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(14.dp),content=content)}}
@Composable private fun Section(title:String,description:String){Column(verticalArrangement=Arrangement.spacedBy(4.dp)){Text(title,style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.SemiBold);Text(description,style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)}}
