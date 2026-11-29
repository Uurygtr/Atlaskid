package com.atlaskid.app;
import android.app.*;
import android.content.*;
import android.os.Build;
import org.json.JSONObject;
public final class LocationNotifier {
 private static final int ID=4141;private static final String CHANNEL="atlaskid_location_requests";
 public static void update(Context c,JSONObject request){
  String id=request==null?"":request.optString("id","");boolean pending=request!=null&&"pending".equals(request.optString("state"))&&!id.isEmpty();
  android.content.SharedPreferences p=c.getSharedPreferences("family_location",0);String old=p.getString("incoming_id","");NotificationManager nm=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
  if(!pending){LocationOverlay.dismiss();if(!old.isEmpty()){p.edit().remove("incoming_id").apply();if(nm!=null)nm.cancel(ID);}return;}
  p.edit().putString("incoming_id",id).apply();if(id.equals(old)||nm==null)return;
  if(Build.VERSION.SDK_INT>=26){NotificationChannel ch=new NotificationChannel(CHANNEL,"Konum paylaşım istekleri",NotificationManager.IMPORTANCE_HIGH);ch.setDescription("Tek seferlik, açık onaylı konum paylaşımı");nm.createNotificationChannel(ch);}
  Intent open=new Intent(c,FamilyLocationActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
  PendingIntent pi=PendingIntent.getActivity(c,ID,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  Notification n=new Notification.Builder(c,CHANNEL).setSmallIcon(android.R.drawable.ic_menu_mylocation).setContentTitle("Konum paylaşma isteği").setContentText("Açıp paylaşmayı seçebilir veya reddedebilirsin.").setAutoCancel(true).setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(pi).build();
  try{nm.notify(ID,n);}catch(SecurityException ignored){}
  LocationOverlay.show(c,id,open);
 }
}
