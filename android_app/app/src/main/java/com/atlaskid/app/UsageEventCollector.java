package com.atlaskid.app;
import android.content.*;
import android.app.usage.*;
import org.json.*;
import java.util.*;
/** Optional usage journal. Stable event IDs make retries safe; no screen contents are collected. */
public final class UsageEventCollector {
 public static void collect(Context c){
  if(!TabletTelemetry.allowed(c)||!c.getSharedPreferences("setup",0).getBoolean("share_usage",false))return;
  SharedPreferences prefs=c.getSharedPreferences("usage_events",0);long now=System.currentTimeMillis();
  if(!prefs.contains("checkpoint")){prefs.edit().putLong("checkpoint",now).commit();return;}
  long since=prefs.getLong("checkpoint",now);if(now-since<10000)return;
  try{
   JSONObject opened=new JSONObject(prefs.getString("opened","{}"));
   UsageEvents events=c.getSystemService(UsageStatsManager.class).queryEvents(Math.max(since,now-86400000),now);
   UsageEvents.Event event=new UsageEvents.Event();long checkpoint=since;boolean complete=true;
   while(events.hasNextEvent()){
    events.getNextEvent(event);String pkg=event.getPackageName();long stamp=event.getTimeStamp();
    if(pkg==null||stamp<since)continue;
    String key=UUID.nameUUIDFromBytes((pkg+":"+stamp+":"+event.getEventType()).getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();
    if(event.getEventType()==UsageEvents.Event.MOVE_TO_FOREGROUND){
     if(!EventJournal.recordAt(c,key,"APP_OPENED",stamp,new JSONObject().put("package",pkg))){complete=false;break;}
     opened.put(pkg,stamp);
    }else if(event.getEventType()==UsageEvents.Event.MOVE_TO_BACKGROUND&&opened.has(pkg)){
     long duration=Math.max(0,Math.min(86400000,stamp-opened.optLong(pkg)));
     if(!EventJournal.recordAt(c,key,"APP_USAGE_RECORDED",stamp,new JSONObject().put("package",pkg).put("durationMs",duration))){complete=false;break;}
     opened.remove(pkg);
    }
    checkpoint=stamp;
   }
   if(complete)checkpoint=now;
   prefs.edit().putLong("checkpoint",checkpoint).putString("opened",opened.toString()).commit();
  }catch(Exception e){DeviceControl.error(c,e);}
 }
}
