package com.atlaskid.app
import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** Rendered only inside the password-verified parent settings dialog. */
@Composable fun ControlSetup(){
 val c=LocalContext.current
 var message by remember{mutableStateOf("")}
 val capability=remember(message){DeviceControl.capabilities(c)}
 Text("Cihaz yetkileri")
 listOf("device_owner" to "Device Owner", "kiosk" to "Kiosk", "screen_lock" to "Ekran kilidi", "reboot" to "Yeniden başlat", "shutdown" to "Kapatma", "usage_access" to "Kullanım erişimi").forEach{(key,label)->Text("$label: ${capability.optString(key)}")}
 Text("Gerçek kiosk için yönetilen cihaz kurulumu gerekir. Normal APK kurulumu Device Owner yetkisi vermez.")
 Button(onClick={message=DeviceControl.enter(c as Activity).toString()}){Text("Yönetilen çocuk modunu etkinleştir")}
 TextButton(onClick={
  if(DeviceControl.managed(c)&&!DeviceControl.maintenance(c))message="Android izin ekranlarını açmak için önce ebeveyn bakım moduna geçin."
  else try{c.startActivity(Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN,ComponentName(c,AtlasAdminReceiver::class.java)))}catch(e:Exception){DeviceControl.error(c,e);message=e.toString()}
 }){Text("Ekran kilidi için yönetici izni")}
 Text("Uygulama ve site izinleri PC ebeveyn panelindeki yönetim alanından belirlenir.")
 if(message.isNotEmpty())Text(message)
}

@Composable fun AllowedApps(){
 val c=LocalContext.current
 var message by remember{mutableStateOf("")}
 if(DeviceControl.managed(c)){
  c.getSharedPreferences("control",0).getStringSet("allowed_apps",emptySet())!!.forEach{pkg->
   Button(onClick={message=DeviceControl.launch(c as Activity,pkg).optString("message")},modifier=Modifier.fillMaxWidth()){
    Text(try{c.packageManager.getApplicationLabel(c.packageManager.getApplicationInfo(pkg,0)).toString()}catch(_:Exception){pkg})
   }
  }
  if(message.isNotEmpty())Text(message)
 }
}
