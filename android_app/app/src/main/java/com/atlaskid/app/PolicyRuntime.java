package com.atlaskid.app;
import android.content.*;
import android.content.pm.*;
import android.app.admin.DevicePolicyManager;
import android.app.usage.UsageStatsManager;
import java.time.*;
import java.util.*;
import org.json.*;

/** Parent-authenticated snapshot cache; package suspension is independent from Activity visibility. */
public final class PolicyRuntime {
 public static volatile long inventoryAt;
 private static JSONArray inventory;
 private static long enforcedAt;
 public static JSONObject snapshot(Context c){try{return new JSONObject(c.getSharedPreferences("policy",0).getString("snapshot","{}"));}catch(Exception e){return new JSONObject();}}
 public static long version(Context c){return snapshot(c).optLong("version",-1);}
 public static void accept(Context c,JSONObject s)throws Exception{
  String device=c.getSharedPreferences("pair",0).getString("device","");
  if(!device.equals(s.optString("deviceId"))||!c.getSharedPreferences("child_session",0).getString("boot_id","").equals(s.optString("bootId")))throw new SecurityException("Policy scope mismatch");
  JSONObject previous=snapshot(c);
  if(device.equals(previous.optString("deviceId"))&&s.getLong("version")<previous.optLong("version",-1))throw new SecurityException("Policy rollback rejected");
  if(!device.equals(previous.optString("deviceId"))||s.getLong("version")!=previous.optLong("version",-1)){
   c.getSharedPreferences("policy",0).edit().putString("snapshot",s.toString()).commit();enforcedAt=0;
  }
  SessionGate.reconcileDailyHistory(c,s.optJSONObject("profile"));
 }
 public static synchronized JSONArray inventory(Context c)throws Exception{
  long now=System.currentTimeMillis();if(inventory!=null&&now-inventoryAt<60000)return inventory;
  PackageManager pm=c.getPackageManager();JSONArray rows=new JSONArray();
  Map<String,android.app.usage.UsageStats> usage=Collections.emptyMap();
  if(TabletTelemetry.allowed(c)&&c.getSharedPreferences("setup",0).getBoolean("share_usage",false))usage=c.getSystemService(UsageStatsManager.class).queryAndAggregateUsageStats(LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),now);
  for(ApplicationInfo a:pm.getInstalledApplications(0)){
   PackageInfo p;try{p=pm.getPackageInfo(a.packageName,0);}catch(PackageManager.NameNotFoundException e){continue;}
   rows.put(new JSONObject().put("package",a.packageName).put("label",pm.getApplicationLabel(a).toString()).put("version",p.versionName==null?"":p.versionName)
    .put("system",(a.flags&(ApplicationInfo.FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))!=0).put("category",a.category).put("firstInstallTime",p.firstInstallTime).put("lastUpdateTime",p.lastUpdateTime)
    .put("suspended",android.os.Build.VERSION.SDK_INT>=29?pm.isPackageSuspended(a.packageName):JSONObject.NULL)
    .put("usageToday",usage.containsKey(a.packageName)?usage.get(a.packageName).getTotalTimeInForeground():JSONObject.NULL)
    .put("lastUsed",usage.containsKey(a.packageName)?usage.get(a.packageName).getLastTimeUsed():JSONObject.NULL));
   if(rows.length()>=1000)break;
  }
  inventory=rows;inventoryAt=now;return rows;
 }
 private static boolean window(JSONObject p){
  LocalDateTime now=LocalDateTime.now();JSONArray days=p.optJSONArray("weekDays");Set<Integer> enabled=new HashSet<>();
  if(days!=null){for(int i=0;i<days.length();i++)enabled.add(days.optInt(i));}else for(int i=1;i<=7;i++)enabled.add(i);
  LocalTime from=LocalTime.parse(p.optString("allowedFrom","00:00")),until=LocalTime.parse(p.optString("allowedUntil","00:00"));
  return PolicyDecisions.window(from.toSecondOfDay()/60,until.toSecondOfDay()/60,now.toLocalTime().toSecondOfDay()/60,now.getDayOfWeek().getValue(),enabled);
 }
 public static boolean blocked(Context c,String target,boolean web,long used){
  JSONObject s=snapshot(c),profile=s.optJSONObject("profile");
  boolean result=false;int rank=-1; // Suspend only for explicit parent-defined rules.
  JSONArray list=s.optJSONArray("policies");if(list==null)return result;
  long now=System.currentTimeMillis();
  for(int i=0;i<list.length();i++){
   JSONObject p=list.optJSONObject(i);if(p==null||!p.optBoolean("enabled",true)||(p.optLong("expiresAt",0)>0&&p.optLong("expiresAt")<now))continue;
   String type=p.optString("type"),t=p.optString("target");boolean matches=web?PolicyDecisions.domainMatches(target,t):target.equals(t);
   if(!matches||!(web?type.startsWith("WEB_"):type.startsWith("APP_")))continue;
   if(web&&p.has("allowedFrom")&&!window(p))continue;
   boolean deny=PolicyDecisions.denies(type,used,p.optLong("dailyLimit")*60000,TabletTelemetry.hasUsageAccess(c),window(p));
   int score=PolicyDecisions.rank(p.optInt("priority",100),deny);if(score>rank){rank=score;result=deny;}
  }return result;
 }
 public static boolean hoursAllowed(Context c){
  JSONObject s=snapshot(c),p=s.optJSONObject("profile");if(p==null||!window(p))return false;
  JSONArray policies=s.optJSONArray("policies");if(policies!=null)for(int i=0;i<policies.length();i++){
   JSONObject rule=policies.optJSONObject(i);if(rule==null||!rule.optBoolean("enabled",true)||(rule.optLong("expiresAt")>0&&rule.optLong("expiresAt")<System.currentTimeMillis()))continue;
   String type=rule.optString("type");if(type.equals("DEVICE_LOCK")||((type.equals("BEDTIME")||type.equals("SCHOOL_MODE"))&&window(rule)))return false;
  }return true;
 }
 private static long networkAt;
 public static final String PROTECTION_UNAVAILABLE="REQUIRED_INTERNET_PROTECTION_UNAVAILABLE";
 /** An enabled parent rule remains mandatory even if its VPN cannot start. */
 public static String protectionStatus(Context c){
  boolean allBlocked=c.getSharedPreferences("child_session",0).getBoolean("internet_block_requested",false);
  // A DNS-only tunnel does not enforce required filtering against all traffic.
  return VpnSafety.protectionStatus(allBlocked,webConfigured(c),InternetControlService.active);
 }
 private static void protectionFailure(Context c,String reason){
  c.getSharedPreferences("policy",0).edit().putString("protection_reason",PROTECTION_UNAVAILABLE).putString("protection_detail",reason).apply();
  SessionGate.protectionFailure(c);
 }
 public static void internetProtectionLost(Context c,String reason){
  if(DeviceControl.managed(c)&&!DeviceControl.maintenance(c)&&!"NOT_REQUIRED".equals(protectionStatus(c)))protectionFailure(c,reason);
 }
 public static void network(Context c){
  long now=android.os.SystemClock.elapsedRealtime();if(now-networkAt<10000)return;networkAt=now;
  boolean allBlocked=c.getSharedPreferences("child_session",0).getBoolean("internet_block_requested",false);
  boolean authorized=vpnAuthorized(c,allBlocked);
  AlwaysOnVpn.reconcile(c,authorized);
  if(!authorized){
   if(DomainControlService.active)c.stopService(new Intent(c,DomainControlService.class));
   if(InternetControlService.active)c.stopService(new Intent(c,InternetControlService.class));
   if((allBlocked||webConfigured(c))&&DeviceControl.managed(c)&&!DeviceControl.maintenance(c))protectionFailure(c,"VPN_AUTHORIZATION_REVOKED");
   return;
  }
  if(allBlocked){
   if(DomainControlService.active)c.stopService(new Intent(c,DomainControlService.class));
   if(!InternetControlService.active){
    if(android.net.VpnService.prepare(c)!=null){protectionFailure(c,"VPN_PERMISSION_REQUIRED");c.getSharedPreferences("child_session",0).edit().putString("internet_state","permission_required").apply();}
    else try{c.startForegroundService(new Intent(c,InternetControlService.class));}catch(Exception e){DeviceControl.error(c,e);protectionFailure(c,"VPN_SERVICE_START_FAILED");}
   }return;
  }
  boolean requested=webConfigured(c);
  if(requested&&DeviceControl.managed(c)&&!DeviceControl.maintenance(c))protectionFailure(c,"DNS_ONLY_NOT_FAIL_CLOSED");
  String wanted=requested?"filter":"idle";
  if(DomainControlService.active&&!wanted.equals(DomainControlService.mode)){try{c.startForegroundService(new Intent(c,DomainControlService.class));}catch(Exception e){DeviceControl.error(c,e);protectionFailure(c,"VPN_MODE_CHANGE_FAILED");}return;}
  if(!requested){if(!DomainControlService.operational())try{c.startForegroundService(new Intent(c,DomainControlService.class));}catch(Exception e){DeviceControl.error(c,e);}return;}
  if(android.os.Build.VERSION.SDK_INT<29){c.getSharedPreferences("policy",0).edit().putString("web_status","UNSUPPORTED").apply();protectionFailure(c,"VPN_UNSUPPORTED");return;}
  if(android.net.VpnService.prepare(c)!=null){c.getSharedPreferences("policy",0).edit().putString("web_status","PERMISSION_REQUIRED").apply();protectionFailure(c,"VPN_PERMISSION_REQUIRED");return;}
  if(!DomainControlService.operational())try{c.startForegroundService(new Intent(c,DomainControlService.class));}catch(Exception e){DeviceControl.error(c,e);protectionFailure(c,"VPN_SERVICE_START_FAILED");}
 }
 public static boolean vpnAuthorized(Context c,boolean internetBlocked){
  JSONObject profile=snapshot(c).optJSONObject("profile");
  return VpnSafety.vpnAuthorized(profile!=null&&profile.has("vpnAuthorizationEnabled"),profile==null?null:profile.opt("vpnAuthorizationEnabled"),internetBlocked,webConfigured(c));
 }
 public static boolean webConfigured(Context c){JSONObject s=snapshot(c),profile=s.optJSONObject("profile");
  // Missing or malformed values stay enabled; only an explicit parent choice disables filtering.
  if(profile!=null&&!PolicyDecisions.webFilteringEnabled(profile.opt("webFilteringEnabled")))return false;
  JSONArray a=s.optJSONArray("policies");if(a!=null)for(int i=0;i<a.length();i++){JSONObject p=a.optJSONObject(i);if(p!=null&&p.optString("type").startsWith("WEB_")&&p.optBoolean("enabled",true))return true;}return false;}
 public static synchronized void enforce(Context c){
  if(!DeviceControl.managed(c)||DeviceControl.maintenance(c)){
   JSONObject result=DeviceControl.result(!DeviceControl.owner(c)?"DEVICE_OWNER_REQUIRED":"PERMISSION_REQUIRED",DeviceControl.maintenance(c)?"Ebeveyn bakım modu açık.":"Yönetilen çocuk modu gerekli.");
   try{result.put("version",version(c)).put("updatedAt",System.currentTimeMillis());}catch(JSONException ignored){}
   c.getSharedPreferences("policy",0).edit().putString("result",result.toString()).apply();return;
  }
  long now=System.currentTimeMillis();if(now-enforcedAt<2000)return;enforcedAt=now;
  DevicePolicyManager d=c.getSystemService(DevicePolicyManager.class);ComponentName admin=new ComponentName(c,AtlasAdminReceiver.class);
  try{
   if("CHILD_ACTIVE".equals(SessionGate.state(c))&&!hoursAllowed(c))SessionGate.event(c,ChildStateMachine.Event.SCHEDULE_BLOCK);
   Map<String,android.app.usage.UsageStats> usage=Collections.emptyMap();
   if(TabletTelemetry.hasUsageAccess(c)){long start=LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();usage=c.getSystemService(UsageStatsManager.class).queryAndAggregateUsageStats(start,now);}
   Set<String> exempt=new HashSet<>();exempt.add(c.getPackageName());
   ComponentName home=DeviceControl.launcher(c);if(home!=null)exempt.add(home.getPackageName());
   android.view.accessibility.AccessibilityManager accessibility=(android.view.accessibility.AccessibilityManager)c.getSystemService(Context.ACCESSIBILITY_SERVICE);
   if(accessibility!=null)for(android.accessibilityservice.AccessibilityServiceInfo service:accessibility.getEnabledAccessibilityServiceList(android.accessibilityservice.AccessibilityServiceInfo.FEEDBACK_ALL_MASK))
    if(service.getResolveInfo()!=null&&service.getResolveInfo().serviceInfo!=null)exempt.add(service.getResolveInfo().serviceInfo.packageName);
   List<String> failed=new ArrayList<>();JSONArray apps=inventory(c);
   Set<String> controlled=new HashSet<>(c.getSharedPreferences("policy",0).getStringSet("suspended_by_atlaskid",Collections.emptySet()));
   for(int i=0;i<apps.length();i++){JSONObject app=apps.getJSONObject(i);String pkg=app.getString("package");
    // Essential and unknown system components remain exempt. A launchable YouTube app
    // can be controlled only through an explicit matching parent rule below.
    if(!PolicyDecisions.maySuspend(app.optBoolean("system",true),exempt.contains(pkg),c.getPackageManager().getLaunchIntentForPackage(pkg)!=null,pkg))continue;
    long used=usage.containsKey(pkg)?usage.get(pkg).getTotalTimeInForeground():0;
    boolean deny=blocked(c,pkg,false,used);
    // Release only suspensions recorded as AtlasKid's own.
    if(PolicyDecisions.changeSuspension(deny,controlled.contains(pkg),d.isPackageSuspended(admin,pkg))){
     // Record intended suspensions before touching device policy, so recovery
     // can retry even if the process dies immediately after Android applies it.
     if(deny){controlled.add(pkg);c.getSharedPreferences("policy",0).edit().putStringSet("suspended_by_atlaskid",new HashSet<>(controlled)).commit();}
     String[] rejected=d.setPackagesSuspended(admin,new String[]{pkg},deny);failed.addAll(Arrays.asList(rejected));
     if(rejected.length==0){
      if(deny)controlled.add(pkg);else controlled.remove(pkg);
      c.getSharedPreferences("policy",0).edit().putStringSet("suspended_by_atlaskid",new HashSet<>(controlled)).commit();
     }
    }
   }
   JSONObject result=DeviceControl.result(failed.isEmpty()?"SUCCESS":"ERROR",failed.isEmpty()?"Uygulama politikası uygulandı.":"Askıya alınamayan paketler: "+failed);
   result.put("version",version(c)).put("updatedAt",now);c.getSharedPreferences("policy",0).edit().putString("result",result.toString()).putStringSet("suspended_by_atlaskid",controlled).apply();
  }catch(Exception e){DeviceControl.error(c,e);c.getSharedPreferences("policy",0).edit().putString("result",DeviceControl.result("ERROR",e.toString()).toString()).apply();}
 }
}
