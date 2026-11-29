package com.atlaskid.app;
import android.content.*;
import android.os.SystemClock;
import android.provider.Settings;
import java.util.UUID;
import org.json.*;

/** All approvals are scoped to one boot, one request and a five-minute challenge. */
public final class SessionGate {
 private static SharedPreferences prefs(Context c){return c.getSharedPreferences("child_session",0);}
 public static synchronized void ensureBoot(Context c){
  SharedPreferences setup=c.getSharedPreferences("setup",0);if(setup.getString("profile_id","").isEmpty())setup.edit().putString("profile_id",UUID.randomUUID().toString()).commit();
  SharedPreferences p=prefs(c); int boot=Settings.Global.getInt(c.getContentResolver(),Settings.Global.BOOT_COUNT,-1);
  if(!p.contains("boot_id")||p.getInt("boot_count",-2)!=boot){
   // Keep the durable command receipt: a committed time grant may not yet be acknowledged.
   // The new boot ID and sequence scope invalidate all old authorizations independently.
   int previousBoot=p.getInt("boot_count",-2);
   long maintenanceRemaining=MaintenanceClock.remaining(System.currentTimeMillis(),p.getLong("maintenance_wall_start",0),p.getLong("maintenance_wall_end",0));
   SharedPreferences.Editor bootEdit=p.edit().putInt("boot_count",boot).putString("boot_id",UUID.randomUUID().toString()).putBoolean("parent_approved",false)
    .putBoolean("unlock_requested",false).remove("approval_request").remove("lan_request")
    .remove("education_preview").remove("session_id").remove("session_remaining_ms").putLong("command_sequence",0).putLong("maintenance_until",SystemClock.elapsedRealtime()+maintenanceRemaining)
    .putString("state","WAITING_FOR_PARENT").putLong("last_sync_elapsed",0).putLong("tick_elapsed",SystemClock.elapsedRealtime());
   if(maintenanceRemaining==0)bootEdit.remove("maintenance_wall_start").remove("maintenance_wall_end");
   // A reboot interrupts the monotonic clock. Preserve today's known usage and
   // fail closed if the day changed or an active session may have been interrupted.
   if(previousBoot>=0 && boot!=previousBoot && p.contains("daily_day")){
    long wall=System.currentTimeMillis();String today=DailyScreenLimit.day(wall);
    long used=p.getLong("daily_used",86400000L);
    if(!today.equals(p.getString("daily_day","")) || wall<p.getLong("daily_wall",wall) || "CHILD_ACTIVE".equals(p.getString("state","")))used=86400000L;
    bootEdit.putString("daily_day",today).putLong("daily_used",used).putLong("daily_wall",wall).putLong("daily_elapsed",SystemClock.elapsedRealtime());
   }
   if(!bootEdit.commit())throw new IllegalStateException("Açılış durumu kaydedilemedi.");
   if(maintenanceRemaining>0&&boot>=0&&previousBoot>=0&&boot!=previousBoot)RecoveryEvidence.maintenanceReboot(c);
  }
 }
 public static synchronized void newBoot(Context c){prefs(c).edit().remove("boot_id").commit();ensureBoot(c);}
 public static synchronized JSONObject request(Context c)throws JSONException{
  ensureBoot(c); SharedPreferences p=prefs(c);
  long elapsed=SystemClock.elapsedRealtime();
  if(p.contains("approval_request")&&elapsed-p.getLong("request_elapsed",0)<300000)
   return new JSONObject(p.getString("approval_request","{}"));
  String profile=c.getSharedPreferences("setup",0).getString("profile_id","");
  if(profile.isEmpty()){profile=UUID.randomUUID().toString();c.getSharedPreferences("setup",0).edit().putString("profile_id",profile).commit();}
  long timestamp=System.currentTimeMillis();
  JSONObject r=new JSONObject().put("deviceId",c.getSharedPreferences("pair",0).getString("device",""))
   .put("profileId",profile).put("requestId",UUID.randomUUID().toString()).put("nonce",UUID.randomUUID().toString())
   .put("bootId",p.getString("boot_id","")).put("timestamp",timestamp).put("sessionType","CHILD_SESSION");
  r.put("sessionId",UUID.randomUUID().toString()).put("expiry",timestamp+300000);
  event(c,ChildStateMachine.Event.REQUEST);
  p.edit().putString("approval_request",r.toString()).putString("lan_request",r.getString("requestId"))
   .putLong("request_elapsed",elapsed).putBoolean("unlock_requested",true).commit();
  EventJournal.recordForSession(c,r.getString("requestId"),"SCREEN_TIME_REQUESTED",timestamp,r.getString("sessionId"),new JSONObject());return r;
 }
 public static synchronized void pause(Context c){event(c,ChildStateMachine.Event.PAUSE);}
 public static synchronized void protectionFailure(Context c){
  if("CHILD_ACTIVE".equals(state(c)))event(c,ChildStateMachine.Event.PROTECTION_FAILURE);
 }
 public static synchronized void event(Context c,ChildStateMachine.Event e){
  if(e==ChildStateMachine.Event.REWARD_APPROVE&&PolicyRuntime.PROTECTION_UNAVAILABLE.equals(PolicyRuntime.protectionStatus(c)))return;
  SharedPreferences p=prefs(c);ChildStateMachine.State s;
  try{s=ChildStateMachine.State.valueOf(p.getString("state","BOOTING"));}catch(Exception ignored){s=ChildStateMachine.State.ERROR;}
  long quota=account(c,s==ChildStateMachine.State.CHILD_ACTIVE);
  String requestSession="";
  if(e==ChildStateMachine.Event.DENY)try{requestSession=new JSONObject(p.getString("approval_request","{}")).optString("sessionId","");}catch(Exception ignored){}
  ChildStateMachine.State n=ChildStateMachine.next(s,e,p.getLong("remaining_ms",3600000)>0 && quota>0);
  if(n==ChildStateMachine.State.APPROVED)n=ChildStateMachine.next(n,ChildStateMachine.Event.ACTIVATE,true);
  SharedPreferences.Editor edit=p.edit().putString("state",n.name()).putBoolean("parent_approved",n==ChildStateMachine.State.CHILD_ACTIVE);
  if(s==ChildStateMachine.State.CHILD_ACTIVE&&n!=s)edit.remove("session_remaining_ms");
  if(e==ChildStateMachine.Event.PAUSE||e==ChildStateMachine.Event.LOCK||e==ChildStateMachine.Event.OFFLINE||e==ChildStateMachine.Event.DENY||e==ChildStateMachine.Event.APPROVE)
   edit.putBoolean("unlock_requested",false).remove("approval_request").remove("lan_request");
  long activeStart=p.getLong("active_started_elapsed",SystemClock.elapsedRealtime());
  if(n==ChildStateMachine.State.CHILD_ACTIVE&&s!=n)edit.putLong("active_started_elapsed",SystemClock.elapsedRealtime());
  edit.putLong("tick_elapsed",SystemClock.elapsedRealtime()).commit();
  if(s!=n){
   String event=n==ChildStateMachine.State.CHILD_ACTIVE?"SESSION_STARTED":s==ChildStateMachine.State.CHILD_ACTIVE?"SESSION_ENDED":n==ChildStateMachine.State.TIME_EXPIRED?"TIME_EXPIRED":n==ChildStateMachine.State.LOCKED_BY_PARENT?"DEVICE_LOCKED":"STATE_CHANGED";
   JSONObject detail=new JSONObject();try{if(event.equals("SESSION_ENDED"))detail.put("durationMs",Math.max(0,SystemClock.elapsedRealtime()-activeStart));if(e==ChildStateMachine.Event.PROTECTION_FAILURE)detail.put("reason",PolicyRuntime.PROTECTION_UNAVAILABLE);if(e==ChildStateMachine.Event.SCHEDULE_BLOCK)detail.put("reason","SCHEDULE_RESTRICTED");}catch(JSONException ignored){}
   EventJournal.record(c,event,detail);
   if(e==ChildStateMachine.Event.PROTECTION_FAILURE)EventJournal.record(c,PolicyRuntime.PROTECTION_UNAVAILABLE,new JSONObject());
  }
  if(e==ChildStateMachine.Event.APPROVE)EventJournal.record(c,"PARENT_APPROVED",new JSONObject());
  if(e==ChildStateMachine.Event.DENY)EventJournal.recordForSession(c,UUID.randomUUID().toString(),"PARENT_REJECTED",System.currentTimeMillis(),requestSession,new JSONObject());
  if(s==ChildStateMachine.State.CHILD_ACTIVE&&n==ChildStateMachine.State.TIME_EXPIRED)EventJournal.record(c,"SESSION_EXPIRED",new JSONObject());
 }
 public static synchronized boolean matches(Context c,JSONObject command)throws JSONException{
  SharedPreferences p=prefs(c);JSONObject r=new JSONObject(p.getString("approval_request","{}"));
  if(!p.getBoolean("unlock_requested",false)||SystemClock.elapsedRealtime()-p.getLong("request_elapsed",0)>=300000)return false;
  for(String key:new String[]{"bootId","requestId","nonce","deviceId","profileId","sessionType"})
   if(!r.has(key)||!r.getString(key).equals(command.optString(key)))return false;
  if(r.has("sessionId")&&!r.getString("sessionId").equals(command.optString("sessionId")))return false;
  return true;
 }
 public static synchronized void approveLocal(Context c){
  approve(c,UUID.randomUUID().toString());
 }
 public static synchronized void approve(Context c,String sessionId){
  approve(c,sessionId,0);
 }
 public static synchronized void approve(Context c,String sessionId,long sessionMs){
  ensureBoot(c);
  if(sessionMs<0||sessionMs>86400000L)throw new IllegalStateException("Geçersiz oturum süresi.");
  if("CHILD_ACTIVE".equals(state(c)))throw new IllegalStateException("Etkin oturum varken yeni onay verilemez.");
  if(!c.getSharedPreferences("pair",0).contains("pin")||SystemClock.elapsedRealtime()-prefs(c).getLong("last_sync_elapsed",0)>30000)throw new IllegalStateException("Yeni oturum için ebeveyn PC bağlantısı gerekli.");
  if(DeviceControl.managed(c)&&!PolicyRuntime.hoursAllowed(c))throw new IllegalStateException("Ebeveynin izin verdiği kullanım saatleri dışında.");
  if(PolicyRuntime.PROTECTION_UNAVAILABLE.equals(PolicyRuntime.protectionStatus(c)))throw new IllegalStateException(PolicyRuntime.PROTECTION_UNAVAILABLE+": Gerekli internet koruması kullanılamıyor.");
  if(account(c,false)<=0)throw new IllegalStateException("Günlük toplam ekran süresi sınırına ulaşıldı veya saat doğrulanamadı.");
  SharedPreferences.Editor edit=prefs(c).edit().putString("session_id",sessionId).putBoolean("expired",false);
  if(sessionMs>0)edit.putLong("session_remaining_ms",sessionMs);else edit.remove("session_remaining_ms");
  if(!edit.commit())throw new IllegalStateException("Oturum süresi kaydedilemedi.");event(c,ChildStateMachine.Event.APPROVE);
 }
 public static String state(Context c){return prefs(c).getString("state","BOOTING");}
 public static synchronized void connected(Context c){prefs(c).edit().putLong("last_sync_elapsed",SystemClock.elapsedRealtime()).remove("network_error").commit();eventIfOffline(c);}
 /** Apply a signed, parent-authorized policy correction only to the unknown-history sentinel. */
 public static synchronized void reconcileDailyHistory(Context c,JSONObject profile)throws JSONException{
  JSONObject correction=profile==null?null:profile.optJSONObject("dailyReconciliation");if(correction==null)return;
  SharedPreferences p=prefs(c);long wall=System.currentTimeMillis(),elapsed=SystemClock.elapsedRealtime();
  String day=p.getString("daily_day","");long used=p.getLong("daily_used",0);
  DailyScreenLimit.Record current=DailyScreenLimit.advance(day,used,p.getLong("daily_wall",wall),p.getLong("daily_elapsed",elapsed),wall,elapsed,0,86400000L,false,p.getLong("daily_drift",0));
  String id=correction.optString("id","");long recorded=correction.optLong("usedMs",-1);
  boolean clockProblem=current.clockProblem||wall<p.getLong("daily_wall",wall)||elapsed<p.getLong("daily_elapsed",elapsed);
  if(!DailyScreenLimit.mayReconcile(day,used,correction.optString("day",""),recorded,correction.optLong("expiresAt",0),wall,id,p.getString("daily_reconciliation_id",""),state(c).equals("CHILD_ACTIVE"),clockProblem))return;
  int minutes=profile.optInt("dailyMinutes",0);if(minutes<1||minutes>1440)return;
  JSONObject detail=new JSONObject().put("day",day).put("usedMs",recorded).put("reason","parent-authorized historical session reconciliation");
  if(!EventJournal.recordAt(c,"quota-reconcile-"+id,"DAILY_HISTORY_RECONCILED",wall,detail))throw new IllegalStateException("Süre düzeltmesi kaydedilemedi.");
  if(!p.edit().putLong("daily_used",recorded).putLong("daily_wall",wall).putLong("daily_elapsed",elapsed).putLong("daily_drift",current.drift).putLong("daily_budget_ms",Math.max(0,minutes*60000L-recorded)).putString("daily_reconciliation_id",id).commit())throw new IllegalStateException("Süre düzeltmesi uygulanamadı.");
 }
 public static synchronized void disconnected(Context c,Exception e){
  prefs(c).edit().putString("network_error",e.toString()).apply();
  String current=state(c);
  if(SystemClock.elapsedRealtime()-prefs(c).getLong("last_sync_elapsed",0)>30000 && !current.equals("OFFLINE_LOCKED") && !current.equals("CHILD_ACTIVE"))event(c,ChildStateMachine.Event.OFFLINE);
 }
 private static void eventIfOffline(Context c){if(state(c).equals("OFFLINE_LOCKED"))event(c,ChildStateMachine.Event.CONNECT);}
 /** Account and persist consumption together with the remaining grant. Caller holds the SessionGate lock. */
 private static long account(Context c,boolean active){
  SharedPreferences p=prefs(c);long now=SystemClock.elapsedRealtime(),wall=System.currentTimeMillis();
  long delta=active?Math.max(0,now-p.getLong("tick_elapsed",now)):0;
  if(active&&p.contains("session_remaining_ms"))delta=Math.min(delta,Math.max(0,p.getLong("session_remaining_ms",0)));
  JSONObject profile=PolicyRuntime.snapshot(c).optJSONObject("profile");
  int minutes=profile==null?0:profile.optInt("dailyMinutes",0);
  long limit=minutes>=1&&minutes<=1440?minutes*60000L:0;
  DailyScreenLimit.Record next=DailyScreenLimit.advance(p.getString("daily_day",""),p.getLong("daily_used",0),p.getLong("daily_wall",wall),p.getLong("daily_elapsed",now),wall,now,delta,limit,false,p.getLong("daily_drift",0));
  long remaining=p.getLong("remaining_ms",3600000);
  if(active)remaining=Math.max(0,remaining-next.charged);
  long sessionRemaining=p.getLong("session_remaining_ms",Long.MAX_VALUE);
  if(active&&sessionRemaining!=Long.MAX_VALUE)sessionRemaining=Math.max(0,sessionRemaining-next.charged);
  long available=active && delta>next.charged ? 0 : DailyScreenLimit.available(next,limit);
  SharedPreferences.Editor edit=p.edit().putString("daily_day",next.day).putLong("daily_used",next.used).putLong("daily_wall",next.wall).putLong("daily_elapsed",next.elapsed).putLong("daily_budget_ms",available).putLong("daily_drift",next.drift).putLong("tick_elapsed",now);
  if(active){edit.putLong("remaining_ms",remaining);if(p.contains("session_remaining_ms"))edit.putLong("session_remaining_ms",sessionRemaining);}
  if(!edit.commit())throw new IllegalStateException("Günlük süre kaydedilemedi.");
  return Math.min(sessionRemaining,Math.min(remaining,available));
 }
 public static synchronized long displayRemaining(Context c){
  SharedPreferences p=prefs(c);return Math.min(p.getLong("session_remaining_ms",Long.MAX_VALUE),Math.min(p.getLong("remaining_ms",3600000),p.getLong("daily_budget_ms",0)));
 }
 public static synchronized long tick(Context c){
  ensureBoot(c);boolean active=state(c).equals("CHILD_ACTIVE");long remaining=account(c,active);
  if(active&&remaining==0)event(c,ChildStateMachine.Event.EXPIRE);
  return remaining;
 }
}
