package com.atlaskid.app;
import android.content.*;
import org.json.*;
import java.util.*;
/** Bounded durable outbox; server deduplicates device/event ID before aggregation. */
public final class EventJournal {
 public static synchronized JSONArray pending(Context c){try{return new JSONArray(c.getSharedPreferences("events",0).getString("outbox","[]"));}catch(Exception e){return new JSONArray();}}
 public static synchronized boolean record(Context c,String type,JSONObject payload){return recordAt(c,UUID.randomUUID().toString(),type,System.currentTimeMillis(),payload);}
 public static synchronized boolean recordAt(Context c,String id,String type,long timestamp,JSONObject payload){
  try{JSONArray a=pending(c);for(int i=0;i<a.length();i++)if(id.equals(a.getJSONObject(i).optString("id")))return true;
   if(a.length()>=100){DeviceControl.error(c,new IllegalStateException("Event outbox full; event not recorded"));return false;}
   a.put(new JSONObject().put("id",id).put("type",type).put("timestamp",timestamp)
    .put("sessionId",c.getSharedPreferences("child_session",0).getString("session_id",c.getSharedPreferences("child_session",0).getString("boot_id",""))).put("payload",payload));
   return c.getSharedPreferences("events",0).edit().putString("outbox",a.toString()).commit();
  }catch(Exception e){DeviceControl.error(c,e);return false;}
 }
 public static synchronized void ack(Context c,JSONArray ids){
  if(ids==null)return;Set<String> done=new HashSet<>();for(int i=0;i<ids.length();i++)done.add(ids.optString(i));
  JSONArray next=new JSONArray(),current=pending(c);for(int i=0;i<current.length();i++)if(!done.contains(current.optJSONObject(i).optString("id")))next.put(current.optJSONObject(i));
  c.getSharedPreferences("events",0).edit().putString("outbox",next.toString()).commit();
 }
}
