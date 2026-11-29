package com.atlaskid.parent

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.UUID

private val Violet=Color(0xFF6952B6)
private val Cream=Color(0xFFF8F6FC)
class ParentActivity:ComponentActivity(){override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);val client=ParentClient(this);setContent{ParentApp(client)}}}

@Composable private fun ParentApp(client:ParentClient){
 val dark=isSystemInDarkTheme();val colors=if(dark)darkColorScheme(primary=Color(0xFFC6B8FF),surface=Color(0xFF242036),background=Color(0xFF171425)) else lightColorScheme(primary=Violet,surface=Color.White,background=Cream)
 MaterialTheme(colorScheme=colors){ Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background){ParentScreen(client)} }
}
@Composable private fun ParentScreen(client:ParentClient){
 val scope=rememberCoroutineScope();var paired by remember{mutableStateOf(client.paired())};var address by remember{mutableStateOf("")};var pin by remember{mutableStateOf("")};var code by remember{mutableStateOf("")};var error by remember{mutableStateOf("")};var busy by remember{mutableStateOf(false)}
 var devices by remember{mutableStateOf(org.json.JSONArray())};var device by remember{mutableStateOf("")};var minutes by remember{mutableStateOf("30")};var title by remember{mutableStateOf("")};var reward by remember{mutableStateOf("10")};var daily by remember{mutableStateOf("1")};var tasks by remember{mutableStateOf(org.json.JSONArray())}
 fun launch(action:suspend ()->Unit){scope.launch{busy=true;error="";try{action()}catch(e:Exception){error=e.message?:"Bağlantı kurulamadı"}finally{busy=false}}}
 suspend fun refresh(){val result=withContext(Dispatchers.IO){client.request("/parent/devices")};devices=result.getJSONArray("devices");if(device.isEmpty()&&devices.length()>0)device=devices.getJSONObject(0).getString("id")}
 LaunchedEffect(paired){if(paired)try{refresh()}catch(e:Exception){error=e.message?:"Bağlantı kurulamadı"}}
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal=22.dp,vertical=28.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
  Text("ATLASKID",style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.Bold,letterSpacing=2.sp)
  Text(if(paired)"Ailenin alanı" else "Birlikte başlayalım",style=MaterialTheme.typography.headlineLarge,fontWeight=FontWeight.Bold)
  Text(if(paired)"Bağlı cihazları ve öğrenme zamanını yönet." else "Windows ebeveyn panelinde oluşturduğun güvenli eşleştirme bilgilerini gir.",color=MaterialTheme.colorScheme.onSurfaceVariant)
  if(error.isNotEmpty())Text(error,color=MaterialTheme.colorScheme.error)
  if(!paired){
   Card(shape=RoundedCornerShape(26.dp)){Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
    Text("Güvenli eşleştirme",fontWeight=FontWeight.Bold,fontSize=20.sp)
    OutlinedTextField(address,{address=it},label={Text("HTTPS adresi")},singleLine=true,modifier=Modifier.fillMaxWidth())
    OutlinedTextField(pin,{pin=it},label={Text("Sertifika SHA-256")},modifier=Modifier.fillMaxWidth())
    OutlinedTextField(code,{code=it},label={Text("Tek kullanımlık ebeveyn kodu")},singleLine=true,modifier=Modifier.fillMaxWidth())
    Button(enabled=!busy&&address.isNotBlank()&&pin.isNotBlank()&&code.isNotBlank(),onClick={launch{withContext(Dispatchers.IO){client.pair(address,pin,code)};paired=true}},modifier=Modifier.fillMaxWidth()){Text("Eşleştir")}
   }}
  }else{
   Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedButton(enabled=!busy,onClick={launch{refresh()}},modifier=Modifier.weight(1f)){Text("Yenile")};OutlinedButton(enabled=!busy,onClick={launch{withContext(Dispatchers.IO){client.revoke()};paired=false;devices=org.json.JSONArray();device=""}},modifier=Modifier.weight(1f)){Text("Eşleşmeyi kaldır")}}
   if(devices.length()==0)Text("Henüz eşleştirilmiş tablet yok.")
   for(i in 0 until devices.length()){
    val d=devices.getJSONObject(i);val id=d.getString("id");val seen=d.optDouble("last_seen",0.0);val online=seen>0&&System.currentTimeMillis()/1000.0-seen in 0.0..20.0
    Card(onClick={device=id},shape=RoundedCornerShape(24.dp),colors=CardDefaults.cardColors(containerColor=if(device==id)MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)){
     Column(Modifier.fillMaxWidth().padding(20.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
      Text(if(online)"●  Çevrimiçi" else "○  Çevrimdışı · son rapor",fontWeight=FontWeight.Bold)
      Text("Tablet · "+id.takeLast(6));Text("Durum: "+d.optString("state","Bilinmiyor"));Text("Kalan: "+if(d.has("remaining_ms")&&!d.isNull("remaining_ms"))"${d.optLong("remaining_ms")/60000} dk" else "Bilinmiyor")
      Text(if(d.optBoolean("pending"))"Ebeveyn onayı bekleniyor" else "Bekleyen istek yok")
     }
    }
   }
   if(device.isNotEmpty()){
    Card(shape=RoundedCornerShape(24.dp)){Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
     Text("Oturum",fontWeight=FontWeight.Bold,fontSize=20.sp)
     Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Button(enabled=!busy,onClick={launch{withContext(Dispatchers.IO){client.request("/parent/decision",JSONObject().put("deviceId",device).put("approve",true))};refresh()}},modifier=Modifier.weight(1f)){Text("Onayla")};OutlinedButton(enabled=!busy,onClick={launch{withContext(Dispatchers.IO){client.request("/parent/decision",JSONObject().put("deviceId",device).put("approve",false))};refresh()}},modifier=Modifier.weight(1f)){Text("Reddet")}}
     OutlinedTextField(minutes,{minutes=it.filter(Char::isDigit).take(4)},label={Text("Süre (dakika)")},singleLine=true,modifier=Modifier.fillMaxWidth())
     Button(enabled=!busy&&minutes.toIntOrNull() in 0..1440,onClick={launch{withContext(Dispatchers.IO){client.request("/parent/time",JSONObject().put("deviceId",device).put("minutes",minutes.toInt()))};error="Komut tablete iletilmek üzere sıraya alındı."}},modifier=Modifier.fillMaxWidth()){Text("Süreyi belirle")}
     OutlinedButton(enabled=!busy,onClick={launch{withContext(Dispatchers.IO){client.request("/parent/pause",JSONObject().put("deviceId",device))}}},modifier=Modifier.fillMaxWidth()){Text("Oturumu durdur")}
     Text("Komut sonucu tablette ayrıca doğrulanmalıdır.",style=MaterialTheme.typography.bodySmall)
    }}
    Card(shape=RoundedCornerShape(24.dp)){Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
     Text("Öğrenme ve ödül",fontWeight=FontWeight.Bold,fontSize=20.sp)
     OutlinedButton(enabled=!busy,onClick={launch{val result=withContext(Dispatchers.IO){client.request("/parent/tasks",JSONObject().put("deviceId",device))};tasks=result.getJSONArray("tasks")}},modifier=Modifier.fillMaxWidth()){Text("Görevleri yükle")}
     for(i in 0 until tasks.length()){val t=tasks.getJSONObject(i);Text("${t.optString("title")} · ${t.optInt("minutes")} dk")}
     OutlinedTextField(title,{title=it},label={Text("Yeni okuma görevi")},modifier=Modifier.fillMaxWidth())
     Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedTextField(reward,{reward=it.filter(Char::isDigit).take(3)},label={Text("Ödül dk")},modifier=Modifier.weight(1f));OutlinedTextField(daily,{daily=it.filter(Char::isDigit).take(2)},label={Text("Günlük sınır")},modifier=Modifier.weight(1f))}
     Button(enabled=!busy&&title.isNotBlank()&&reward.toIntOrNull() in 1..120&&daily.toIntOrNull() in 1..20,onClick={launch{val task=JSONObject().put("id",UUID.randomUUID().toString()).put("title",title).put("category","okuma").put("minutes",reward.toInt()).put("maxRewardsPerDay",daily.toInt()).put("validation","parent");withContext(Dispatchers.IO){client.request("/parent/task/save",JSONObject().put("deviceId",device).put("task",task))};title=""}},modifier=Modifier.fillMaxWidth()){Text("Görevi kaydet")}
    }}
   }
  }
 }
}
