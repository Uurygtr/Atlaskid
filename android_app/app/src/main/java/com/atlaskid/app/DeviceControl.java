package com.atlaskid.app;
import android.app.*;
import android.app.admin.DevicePolicyManager;
import android.content.*;
import android.os.*;
import org.json.*;
import java.util.*;

/** Public Android APIs only. Never substitutes screen pinning for managed lock task. */
public final class DeviceControl {
 private static String appliedPolicy="";
 private static long lastLaunch;
 private static String presentedState="";
 // Android can report NONE briefly after startLockTask returns. While waiting,
 // the durable marker still makes a process restart recover rather than assume success.
 private static boolean entryPending;
 private static long entryGeneration;
 public static final String AVAILABLE="available", MISSING="permission missing", OWNER="requires Device Owner", UNSUPPORTED="unsupported by Android/OEM";
 private static DevicePolicyManager dpm(Context c){return c.getSystemService(DevicePolicyManager.class);}
 private static ComponentName admin(Context c){return new ComponentName(c,AtlasAdminReceiver.class);}
 public static boolean owner(Context c){return dpm(c).isDeviceOwnerApp(c.getPackageName());}
 public static boolean managed(Context c){return owner(c)&&c.getSharedPreferences("control",0).getBoolean("enabled",false);}
 public static boolean maintenance(Context c){return SystemClock.elapsedRealtime()<c.getSharedPreferences("child_session",0).getLong("maintenance_until",0);}
 public static boolean locked(Context c){return c.getSystemService(ActivityManager.class).getLockTaskModeState()==ActivityManager.LOCK_TASK_MODE_LOCKED;}
 public static JSONObject result(String status,String message){JSONObject r=new JSONObject();try{r.put("status",status).put("message",message);}catch(JSONException ignored){}return r;}
 public static void error(Context c,Exception e){c.getSharedPreferences("control",0).edit().putString("error",e.getClass().getSimpleName()+": "+String.valueOf(e.getMessage())).apply();}
 public static JSONObject capabilities(Context c)throws JSONException{
  return new JSONObject().put("device_owner",owner(c)?AVAILABLE:OWNER).put("kiosk",owner(c)?AVAILABLE:OWNER)
   .put("screen_lock",dpm(c).isAdminActive(admin(c))?AVAILABLE:MISSING).put("reboot",owner(c)?AVAILABLE:OWNER)
   .put("shutdown",UNSUPPORTED).put("force_stop_all",UNSUPPORTED).put("usage_access",TabletTelemetry.hasUsageAccess(c)?AVAILABLE:MISSING)
   .put("vpn",android.net.VpnService.prepare(c)==null?AVAILABLE:MISSING)
   .put("notifications",c.getSystemService(NotificationManager.class).areNotificationsEnabled()?AVAILABLE:MISSING)
   .put("managed_enabled",managed(c)).put("lock_task_active",locked(c)).put("maintenance",maintenance(c)).put("session_limit_v1",true)
   .put("runtime_error",c.getSharedPreferences("control",0).getString("error","")).put("recovery_evidence",RecoveryEvidence.report(c))
   .put("engine",new JSONObject().put("deviceOwner",owner(c)?"DEVICE_OWNER_ACTIVE":"DEVICE_OWNER_REQUIRED")
    .put("deviceAdmin",dpm(c).isAdminActive(admin(c))?"DEVICE_ADMIN_ACTIVE":"PERMISSION_REQUIRED")
    .put("usage",TabletTelemetry.hasUsageAccess(c)?"USAGE_ACCESS_ACTIVE":"PERMISSION_REQUIRED")
    .put("inventory","APP_INVENTORY_AVAILABLE").put("appBlocking",owner(c)?"APP_BLOCKING_AVAILABLE":"DEVICE_OWNER_REQUIRED")
    .put("kiosk",owner(c)?"KIOSK_AVAILABLE":"DEVICE_OWNER_REQUIRED").put("webBlocking",Build.VERSION.SDK_INT<29?"UNSUPPORTED":android.net.VpnService.prepare(c)!=null?"PERMISSION_REQUIRED":DomainControlService.operational()&&"filter".equals(DomainControlService.mode)?"DNS_ONLY_ACTIVE":DomainControlService.operational()?"VPN_AUTHORIZED_IDLE":"DNS_ONLY_UNAVAILABLE")
    .put("background",ScreenTimeService.running?"BACKGROUND_MONITORING_AVAILABLE":"ERROR")
    .put("internetProtection",PolicyRuntime.protectionStatus(c)));
 }
 private static String[] packages(Context c){
  Set<String> list=new HashSet<>();list.add(c.getPackageName());
  if("CHILD_ACTIVE".equals(SessionGate.state(c)))list.addAll(c.getSharedPreferences("control",0).getStringSet("allowed_apps",Collections.emptySet()));
  return list.toArray(new String[0]);
 }
 public static void policies(Context c){
  DevicePolicyManager d=dpm(c);ComponentName a=admin(c);
  d.setLockTaskPackages(a,packages(c));if(Build.VERSION.SDK_INT>=28)d.setLockTaskFeatures(a,DevicePolicyManager.LOCK_TASK_FEATURE_KEYGUARD | (Build.VERSION.SDK_INT>=30?DevicePolicyManager.LOCK_TASK_FEATURE_BLOCK_ACTIVITY_START_IN_TASK:0));
  d.setUninstallBlocked(a,c.getPackageName(),true);
  // Keep platform recovery and account access available; releasePolicies still
  // clears these restrictions if an earlier version applied them.
  d.addUserRestriction(a,UserManager.DISALLOW_ADD_USER);d.addUserRestriction(a,UserManager.DISALLOW_APPS_CONTROL);d.addUserRestriction(a,UserManager.DISALLOW_CREATE_WINDOWS);
  d.setStatusBarDisabled(a,true);d.addUserRestriction(a,UserManager.DISALLOW_CONFIG_VPN);
  IntentFilter home=new IntentFilter(Intent.ACTION_MAIN);home.addCategory(Intent.CATEGORY_HOME);home.addCategory(Intent.CATEGORY_DEFAULT);
  if("CHILD_ACTIVE".equals(SessionGate.state(c))){
   d.setLockTaskPackages(a,new String[0]);
   ComponentName launcher=launcher(c);
   if(launcher==null)throw new IllegalStateException("Normal launcher bulunamadı; yönetilen oturum açılamaz.");
  }
  // AtlasKid remains the boot/HOME gate. Active sessions immediately delegate to the real
  // launcher; persisting the real launcher here would expose it before BOOT_COMPLETED.
  d.addPersistentPreferredActivity(a,home,new ComponentName(c,ComposeMainActivity.class));
  d.addUserRestriction(a,UserManager.DISALLOW_INSTALL_APPS);
 }
 public static ComponentName launcher(Context c){
  for(android.content.pm.ResolveInfo r:c.getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),0))
   if(!r.activityInfo.packageName.equals(c.getPackageName())&&(r.activityInfo.applicationInfo.flags&(android.content.pm.ApplicationInfo.FLAG_SYSTEM|android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))!=0)return new ComponentName(r.activityInfo.packageName,r.activityInfo.name);
  return null;
 }
 public static synchronized void present(Activity a){
  if(entryPending)return;
  String state=SessionGate.state(a);if(!managed(a)||maintenance(a)||state.equals(presentedState))return;
  try{
   if("CHILD_ACTIVE".equals(state)){
    PolicyRuntime.enforce(a);if(!"CHILD_ACTIVE".equals(SessionGate.state(a)))return;
    if(locked(a))a.stopLockTask();policies(a);
    ComponentName home=launcher(a);if(home==null)throw new IllegalStateException("Launcher missing");
    a.startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setComponent(home).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    a.moveTaskToBack(true);
   }else if(!"SUCCESS".equals(enter(a).optString("status")))return;
   presentedState=state;
  }catch(Exception e){error(a,e);SessionGate.event(a,ChildStateMachine.Event.FAILURE);}
 }
 public static synchronized JSONObject enter(Activity a){
  if(!owner(a))return result("DEVICE_OWNER_REQUIRED","Cihaz Device Owner olarak kurulmalı; ekran sabitleme kiosk yerine kullanılmaz.");
  SharedPreferences control=a.getSharedPreferences("control",0);
  if(entryPending)return result("PENDING","Android çocuk modunu doğruluyor.");
  if(control.getBoolean("entry_in_progress",false))return result("ERROR","Önce bekleyen kurtarma tamamlanmalı.");
  if("CHILD_ACTIVE".equals(SessionGate.state(a)))return result("PERMISSION_REQUIRED","Yönetilen modu etkinleştirmeden önce oturumu durdurun.");
  if(a.getSystemService(KeyguardManager.class).isKeyguardLocked())return result("PERMISSION_REQUIRED","Önce Android ekran kilidini açın.");
  if(managed(a)&&locked(a)&&!maintenance(a))return result("SUCCESS","AtlasKid dışında kullanım kısıtlandı.");
  if(!control.edit().putBoolean("entry_in_progress",true).commit())return result("ERROR","Kurtarma kaydı yazılamadı; yönetilen mod başlatılmadı.");
  final long generation=++entryGeneration;entryPending=true;
  try{policies(a);if(!locked(a))a.startLockTask();
   if(locked(a)){completeEntry(a);return result("SUCCESS","AtlasKid dışına çıkış kısıtlandı.");}
   waitForEntry(a,generation,SystemClock.elapsedRealtime());
   return result("PENDING","Android çocuk modunu doğruluyor.");
  }catch(Exception e){return failEntry(a,e);}
 }
 private static void completeEntry(Activity a){
  if("CHILD_ACTIVE".equals(SessionGate.state(a)))throw new IllegalStateException("Oturum durumu kiosk doğrulanırken değişti.");
  SharedPreferences control=a.getSharedPreferences("control",0);
  if(!a.getSharedPreferences("child_session",0).edit().putLong("maintenance_until",0).remove("maintenance_wall_start").remove("maintenance_wall_end").commit())throw new IllegalStateException("Bakım modu sonlandırılamadı.");
  endMaintenanceEvent(a);
  if(!control.edit().putBoolean("enabled",true).remove("entry_in_progress").remove("error").commit())throw new IllegalStateException("Yönetilen mod durumu kaydedilemedi.");
  entryPending=false;
 }
 private static void waitForEntry(Activity a,long generation,long started){
  new Handler(Looper.getMainLooper()).postDelayed(()->{
   synchronized(DeviceControl.class){
    if(!entryPending||entryGeneration!=generation)return;
    try{
     KioskEntryConfirmation.State state=KioskEntryConfirmation.evaluate(locked(a),SystemClock.elapsedRealtime()-started);
     if(state==KioskEntryConfirmation.State.CONFIRMED)completeEntry(a);
     else if(state==KioskEntryConfirmation.State.WAITING)waitForEntry(a,generation,started);
     else failEntry(a,new IllegalStateException("Android kilitli görev durumunu doğrulamadı."));
    }catch(Exception e){failEntry(a,e);}
   }
  },100);
 }
 private static JSONObject failEntry(Activity a,Exception e){
   entryPending=false;entryGeneration++;
   SharedPreferences control=a.getSharedPreferences("control",0);
   // A failed entry may already have applied some restrictions. Stop automatic
   // reapplication and make a best-effort rollback before returning the error.
   control.edit().putBoolean("enabled",false).commit();
   try{synchronized(PolicyRuntime.class){releasePolicies(a);}if(!control.edit().remove("entry_in_progress").commit())throw new IllegalStateException("Recovery marker could not be cleared");}
   catch(Exception cleanup){e.addSuppressed(cleanup);error(a,cleanup);return result("ERROR","Yönetilen mod başlatılamadı; kurtarma tamamlanamadı: "+cleanup.getClass().getSimpleName());}
   error(a,e);return result("ERROR",e.toString());
 }
 public static synchronized void reconcile(Activity a){
  SharedPreferences control=a.getSharedPreferences("control",0);
  if(entryPending)return;
  if(control.getBoolean("entry_in_progress",false)){
   control.edit().putBoolean("enabled",false).commit();
   try{synchronized(PolicyRuntime.class){releasePolicies(a);}if(!control.edit().remove("entry_in_progress").commit())throw new IllegalStateException("Recovery marker could not be cleared");}
   catch(Exception e){error(a,e);return;}
  }
  presentedState="";if(managed(a)&&!maintenance(a))present(a);
 }
 private static void endMaintenanceEvent(Context c){
  SharedPreferences p=c.getSharedPreferences("child_session",0);String id=p.getString("maintenance_event_id","");
  if(!id.isEmpty()&&EventJournal.recordAt(c,id+"-end","MAINTENANCE_ENDED",System.currentTimeMillis(),new JSONObject()))p.edit().remove("maintenance_event_id").commit();
 }
 public static synchronized void enforce(Context c){
  if(!maintenance(c))endMaintenanceEvent(c);
  if(entryPending||c.getSharedPreferences("control",0).getBoolean("entry_in_progress",false))return;
  if(!managed(c)||maintenance(c))return;
  String state=SessionGate.state(c);
  try{
   PolicyRuntime.enforce(c);state=SessionGate.state(c);
   if(!state.equals(appliedPolicy)||(!"CHILD_ACTIVE".equals(state)&&!locked(c)&&SystemClock.elapsedRealtime()-lastLaunch>5000)){
    SessionPresentation.apply(state,new SessionPresentation.Driver(){
     public void applyPolicy(boolean restricted){policies(c);}
     public void showHome(){ComponentName home=launcher(c);if(home==null)throw new IllegalStateException("Launcher missing");c.startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setComponent(home).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}
     public void showKiosk(){
      if(locked(c))return;lastLaunch=SystemClock.elapsedRealtime();
      Intent i=new Intent(c,ComposeMainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
      if(Build.VERSION.SDK_INT>=28){ActivityOptions o=ActivityOptions.makeBasic();o.setLockTaskEnabled(true);c.startActivity(i,o.toBundle());}else c.startActivity(i);
     }
    });appliedPolicy=state;
   }
  }catch(Exception e){error(c,e);SessionGate.event(c,ChildStateMachine.Event.FAILURE);}
 }
 public static synchronized JSONObject restrict(Context c){
  SessionGate.pause(c);
  c.getSharedPreferences("child_session",0).edit().putLong("maintenance_until",0).remove("maintenance_wall_start").remove("maintenance_wall_end").commit();
  if(!owner(c))return result("DEVICE_OWNER_REQUIRED","Sayaç durdu; Android gezinmesini engellemek için Device Owner gerekli.");
  if(!managed(c))return result("PERMISSION_REQUIRED","Ebeveyn ayarlarından yönetilen modu etkinleştirin.");
  try{policies(c);Intent intent=new Intent(c,ComposeMainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
   if(Build.VERSION.SDK_INT>=28){ActivityOptions o=ActivityOptions.makeBasic();o.setLockTaskEnabled(true);c.startActivity(intent,o.toBundle());}else c.startActivity(intent);
   return locked(c)?result("SUCCESS","AtlasKid dışında uygulama kullanımı engellendi."):result("ERROR","Kiosk açılması istendi; kilitli görev henüz doğrulanmadı.");
  }catch(Exception e){error(c,e);return result("ERROR",e.toString());}
 }
 public static JSONObject execute(Context c,String action){
  if(action.equals("shutdown"))return result("UNSUPPORTED","Standart Android Device Owner API gerçek shutdown sağlamıyor.");
  if(action.equals("limit_apps")||action.equals("pause_lock"))return restrict(c);
  if(action.equals("reboot")&&!owner(c))return result("DEVICE_OWNER_REQUIRED","Yeniden başlatma Device Owner gerektirir.");
  if(action.equals("screen_lock")&&!dpm(c).isAdminActive(admin(c)))return result("PERMISSION_REQUIRED","Ekran kilidi için cihaz yöneticisi izni gerekli.");
  try{SessionGate.pause(c);if(action.equals("reboot")){dpm(c).reboot(admin(c));return result("SUCCESS","Yeniden başlatma Android tarafından kabul edildi.");}
   c.getSharedPreferences("child_session",0).edit().putLong("maintenance_until",0).remove("maintenance_wall_start").remove("maintenance_wall_end").commit();
   if(action.equals("screen_lock")){SessionGate.event(c,ChildStateMachine.Event.LOCK);dpm(c).lockNow();return result("SUCCESS","Android ekran kilidi uygulandı.");}
   return result("UNSUPPORTED","Desteklenmeyen cihaz işlemi.");
  }catch(SecurityException e){return result("PERMISSION_REQUIRED",e.toString());}catch(Exception e){error(c,e);return result("ERROR",e.toString());}
 }
 /** Remove AtlasKid's own restrictions without removing device ownership. */
 private static void releasePolicies(Activity a){
  DevicePolicyManager d=dpm(a);ComponentName admin=admin(a);RecoverySteps steps=new RecoverySteps();
  java.util.function.BiConsumer<String,Runnable> attempt=steps::attempt;
  if(locked(a))attempt.accept("stopLockTask",()->a.stopLockTask());
  if(owner(a)){
   attempt.accept("statusBar",()->{if(!d.setStatusBarDisabled(admin,false))throw new IllegalStateException("Status bar restoration rejected");});
   for(String restriction:new String[]{UserManager.DISALLOW_SAFE_BOOT,UserManager.DISALLOW_FACTORY_RESET,UserManager.DISALLOW_ADD_USER,UserManager.DISALLOW_APPS_CONTROL,UserManager.DISALLOW_CREATE_WINDOWS,UserManager.DISALLOW_CONFIG_DATE_TIME,UserManager.DISALLOW_CONFIG_VPN,UserManager.DISALLOW_MODIFY_ACCOUNTS,UserManager.DISALLOW_INSTALL_APPS})
    attempt.accept(restriction,()->d.clearUserRestriction(admin,restriction));
   attempt.accept("uninstall",()->d.setUninstallBlocked(admin,a.getPackageName(),false));
   attempt.accept("home",()->d.clearPackagePersistentPreferredActivities(admin,a.getPackageName()));
   attempt.accept("lockTaskPackages",()->d.setLockTaskPackages(admin,new String[0]));
   if(Build.VERSION.SDK_INT>=28)attempt.accept("lockTaskFeatures",()->d.setLockTaskFeatures(admin,DevicePolicyManager.LOCK_TASK_FEATURE_NONE));
   Set<String> suspended=a.getSharedPreferences("policy",0).getStringSet("suspended_by_atlaskid",Collections.emptySet());
   if(!suspended.isEmpty())attempt.accept("suspendedPackages",()->{
    String[] rejected=d.setPackagesSuspended(admin,suspended.toArray(new String[0]),false);
    a.getSharedPreferences("policy",0).edit().putStringSet("suspended_by_atlaskid",new HashSet<>(Arrays.asList(rejected))).commit();
    if(rejected.length>0)throw new IllegalStateException("Some packages remain suspended");
   });
  }
  steps.requireSuccess();
 }
 private static boolean recoveryCleared(Context c){
  if(!owner(c)||locked(c)||launcher(c)==null)return false;
  DevicePolicyManager d=dpm(c);ComponentName a=admin(c);
  if(d.getLockTaskPackages(a).length!=0||d.isUninstallBlocked(a,c.getPackageName()))return false;
  Bundle restrictions=d.getUserRestrictions(a);
  for(String restriction:new String[]{UserManager.DISALLOW_SAFE_BOOT,UserManager.DISALLOW_FACTORY_RESET,UserManager.DISALLOW_ADD_USER,UserManager.DISALLOW_APPS_CONTROL,UserManager.DISALLOW_CREATE_WINDOWS,UserManager.DISALLOW_CONFIG_DATE_TIME,UserManager.DISALLOW_CONFIG_VPN,UserManager.DISALLOW_MODIFY_ACCOUNTS,UserManager.DISALLOW_INSTALL_APPS})
   if(restrictions.getBoolean(restriction,false))return false;
  return c.getSharedPreferences("policy",0).getStringSet("suspended_by_atlaskid",Collections.emptySet()).isEmpty();
 }
 /** Called from parent settings after authentication, or via the explicitly enabled quick-maintenance control. */
 public static JSONObject beginMaintenance(Activity a){return beginMaintenance(a,5);}
 public static synchronized JSONObject beginMaintenance(Activity a,int minutes){
  if(minutes!=5&&minutes!=15&&minutes!=30) return result("ERROR","Geçersiz bakım süresi.");
  entryPending=false;entryGeneration++;
  SharedPreferences control=a.getSharedPreferences("control",0);
  final String fixture="com.atlaskid.suspensionfixture";
  boolean lockedBefore=locked(a), noNetwork=false, fixtureWasSuspended=false;
  try{
   android.net.ConnectivityManager cm=(android.net.ConnectivityManager)a.getSystemService(Context.CONNECTIVITY_SERVICE);
   noNetwork=cm!=null&&cm.getActiveNetwork()==null;
   Set<String> tracked=a.getSharedPreferences("policy",0).getStringSet("suspended_by_atlaskid",Collections.emptySet());
   fixtureWasSuspended=tracked.contains(fixture)&&dpm(a).isPackageSuspended(admin(a),fixture);
  }catch(Exception ignored){}
  String recoveryId=java.util.UUID.randomUUID().toString();
  EventJournal.recordAt(a,recoveryId+"-start","PARENT_RECOVERY_STARTED",System.currentTimeMillis(),new JSONObject());
  try{boolean recorded=control.edit().putBoolean("entry_in_progress",true).commit();
   appliedPolicy="";SessionGate.pause(a);long start=System.currentTimeMillis();
   if(!a.getSharedPreferences("child_session",0).edit().putLong("maintenance_until",SystemClock.elapsedRealtime()+minutes*60000L).putLong("maintenance_wall_start",start).putLong("maintenance_wall_end",start+minutes*60000L).putString("maintenance_event_id",recoveryId).commit())throw new IllegalStateException("Bakım süresi kaydedilemedi.");
   RecoveryEvidence.maintenanceStarted(a);
   synchronized(PolicyRuntime.class){releasePolicies(a);}
   if(!recorded || !control.edit().remove("entry_in_progress").remove("error").commit())throw new IllegalStateException("Kurtarma durumu kaydedilemedi.");
   EventJournal.recordAt(a,recoveryId+"-complete","PARENT_RECOVERY_COMPLETED",System.currentTimeMillis(),new JSONObject());
   EventJournal.recordAt(a,recoveryId+"-maintenance","MAINTENANCE_STARTED",System.currentTimeMillis(),new JSONObject());
   boolean verifiedRecovery=lockedBefore&&noNetwork&&fixtureWasSuspended&&recoveryCleared(a)&&!dpm(a).isPackageSuspended(admin(a),fixture);
   ComponentName home=launcher(a);
   if(home!=null){
    a.startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setComponent(home).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    if(verifiedRecovery)RecoveryEvidence.offlineFixtureRecovery(a);
   }
   return result("SUCCESS","Ebeveyn bakım modu "+minutes+" dakika açık; yeniden başlatmada korunur.");
  }catch(Exception e){error(a,e);return result("ERROR",e.toString());}
 }
 /** Called only from the password-verified parent settings screen. */
 public static synchronized JSONObject disableManaged(Activity a){
  entryPending=false;entryGeneration++;
  try{
   SharedPreferences control=a.getSharedPreferences("control",0);
   boolean recorded=control.edit().putBoolean("entry_in_progress",true).putBoolean("enabled",false).commit();
   if(!a.getSharedPreferences("child_session",0).edit().putLong("maintenance_until",0).remove("maintenance_wall_start").remove("maintenance_wall_end").commit())throw new IllegalStateException("Bakım modu sonlandırılamadı.");
   endMaintenanceEvent(a);SessionGate.pause(a);appliedPolicy="";synchronized(PolicyRuntime.class){releasePolicies(a);}
   if(!recorded || !control.edit().remove("entry_in_progress").commit())throw new IllegalStateException("Kurtarma durumu kaydedilemedi.");
   return result("SUCCESS","Yönetilen mod kapatıldı; Device Owner korunuyor.");
  }catch(Exception e){error(a,e);return result("ERROR",e.toString());}
 }
 public static JSONObject launch(Activity a,String pkg){
  if(!managed(a)||!"CHILD_ACTIVE".equals(SessionGate.state(a))||!Arrays.asList(packages(a)).contains(pkg))return result("PERMISSION_REQUIRED","Uygulama veya oturum izni yok.");
  try{Intent i=a.getPackageManager().getLaunchIntentForPackage(pkg);if(i==null)return result("UNSUPPORTED","Uygulama başlatılamıyor.");policies(a);
   if(Build.VERSION.SDK_INT>=28){ActivityOptions o=ActivityOptions.makeBasic();o.setLockTaskEnabled(true);a.startActivity(i,o.toBundle());}else return result("UNSUPPORTED","Çoklu uygulama başlatma Android 9 gerektirir.");return result("SUCCESS","İzin verilen uygulama açıldı.");
  }catch(Exception e){error(a,e);return result("ERROR",e.toString());}
 }
}
