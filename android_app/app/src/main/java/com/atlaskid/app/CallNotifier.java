package com.atlaskid.app;
import android.app.KeyguardManager;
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
 /** A call may be displayed in maintenance, but direct media still requires local acceptance. */
 public static void requireManualDuringMaintenance(Context context,JSONObject reply)throws org.json.JSONException{
  if(DeviceControl.maintenance(context)){JSONObject call=reply.optJSONObject("call");if(call!=null)call.put("direct",false);}
 }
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
   CallOverlay.dismiss();
   if(!old.isEmpty()){prefs.edit().remove("incoming_id").remove("media").apply();NotificationManager nm=(NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE);if(nm!=null)nm.cancel(ID);}return;
  }
  prefs.edit().putString("incoming_id",id).putString("media",call.optString("media","audio")).apply();
  if(id.equals(old))return;
  NotificationManager nm=(NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE);if(nm==null)return;
  if(Build.VERSION.SDK_INT>=26){NotificationChannel channel=new NotificationChannel(CHANNEL,"Aile görüşmeleri",NotificationManager.IMPORTANCE_HIGH);channel.setDescription("Ebeveyn tarafından başlatılan görüşme istekleri");nm.createNotificationChannel(channel);}
  Intent open=callIntent(context);
  PendingIntent pi=PendingIntent.getActivity(context,ID,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  String title="video".equals(call.optString("media"))?"Görüntülü görüşme isteği":"Sesli görüşme isteği";
  PowerManager power=(PowerManager)context.getSystemService(Context.POWER_SERVICE);
  KeyguardManager keyguard=(KeyguardManager)context.getSystemService(Context.KEYGUARD_SERVICE);
  boolean enabled=context.getSharedPreferences("setup",0).getBoolean("calls_in_front",true);
  boolean safeToShow=enabled && power!=null && power.isInteractive() && keyguard!=null && !keyguard.isKeyguardLocked();
  boolean direct=call.optBoolean("direct",false)&&!DeviceControl.maintenance(context);
  Notification.Builder builder=new Notification.Builder(context,CHANNEL).setSmallIcon(android.R.drawable.sym_action_chat).setCategory(Notification.CATEGORY_CALL).setContentTitle(title).setContentText(direct?"Doğrudan aile görüşmesi; açıp görüşmeyi bitirebilirsin.":"Açıp kabul edebilir veya reddedebilirsin.").setOngoing(true).setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(pi);
  if(safeToShow && Build.VERSION.SDK_INT>=33)builder.setFullScreenIntent(pi,true);
  try{nm.notify(ID,builder.build());}catch(SecurityException ignored){}
  if(safeToShow){
   if(android.provider.Settings.canDrawOverlays(context)) CallOverlay.show(context,id,title,open);
   else if(!FamilyCallActivity.foreground)try{context.startActivity(open);}catch(RuntimeException ignored){} // Notification remains as the fallback.
  }
 }
}
