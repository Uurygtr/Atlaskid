package com.atlaskid.app;
import android.Manifest;
import android.app.KeyguardManager;
import android.content.pm.PackageManager;
import android.os.PowerManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import org.json.JSONObject;

/** A request is visible; no camera or microphone is opened by this notification. */
public final class CallNotifier {
 private static final int ID=4140;private static final String CHANNEL="atlaskid_family_calls";
 public static final String EXTRA_CALL_TASK="com.atlaskid.app.extra.CALL_TASK";
 /** A separate short-lived task returns to the previously visible app after a call. */
 public static Intent callIntent(Context context){
  Intent open=new Intent(context,FamilyCallActivity.class);
  if("CHILD_ACTIVE".equals(SessionGate.state(context)) && !DeviceControl.locked(context))
   open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NEW_DOCUMENT | Intent.FLAG_ACTIVITY_MULTIPLE_TASK).putExtra(EXTRA_CALL_TASK,true);
  else open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
  return open;
 }
 public static void update(Context context,JSONObject call){
  String id=call==null?"":call.optString("id","");String state=call==null?"":call.optString("state","");
  android.content.SharedPreferences prefs=context.getSharedPreferences("family_call",0);
  String old=prefs.getString("incoming_id","");
  if(!"ringing".equals(state)||id.isEmpty()){
   if(!old.isEmpty()){prefs.edit().remove("incoming_id").remove("media").apply();NotificationManager nm=(NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE);if(nm!=null)nm.cancel(ID);}return;
  }
  prefs.edit().putString("incoming_id",id).putString("media",call.optString("media","audio")).apply();
  if(id.equals(old))return;
  NotificationManager nm=(NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE);if(nm==null)return;
  if(Build.VERSION.SDK_INT>=26){NotificationChannel channel=new NotificationChannel(CHANNEL,"Aile görüşmeleri",NotificationManager.IMPORTANCE_HIGH);channel.setDescription("Ebeveyn tarafından başlatılan görüşme istekleri");nm.createNotificationChannel(channel);}
  Intent open=callIntent(context);
  PendingIntent pi=PendingIntent.getActivity(context,ID,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  String title="video".equals(call.optString("media"))?"Görüntülü görüşme isteği":"Sesli görüşme isteği";
  Notification notification=new Notification.Builder(context,CHANNEL).setSmallIcon(android.R.drawable.sym_action_chat).setContentTitle(title).setContentText(call.optBoolean("direct",false)?"Doğrudan aile görüşmesi; açıp görüşmeyi bitirebilirsin.":"Açıp kabul edebilir veya reddedebilirsin.").setAutoCancel(true).setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(pi).build();
  try{nm.notify(ID,notification);}catch(SecurityException ignored){}
  // Opt-in only, unlocked interactive tablet, existing runtime grants and a
  // visible call activity. Android may still block background activity starts.
  boolean direct=call.optBoolean("direct",false);
  PowerManager power=(PowerManager)context.getSystemService(Context.POWER_SERVICE);
  KeyguardManager keyguard=(KeyguardManager)context.getSystemService(Context.KEYGUARD_SERVICE);
  boolean video="video".equals(call.optString("media"));
  boolean permissions=context.checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED && (!video || context.checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED);
  if(direct && permissions && power!=null && power.isInteractive() && keyguard!=null && !keyguard.isKeyguardLocked() && !DeviceControl.maintenance(context)){
   try{context.startActivity(open);}catch(RuntimeException ignored){} // Notification remains available as the fallback.
  }
 }
}
