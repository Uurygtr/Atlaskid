package com.atlaskid.app;

import android.app.*;
import android.app.admin.DevicePolicyManager;
import android.content.*;
import android.os.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import org.json.JSONObject;

/** Runs only in the isolated emulator against the dedicated expiry fixture. */
public final class IsolatedRecoveryTest extends Instrumentation {
 @Override public void onCreate(Bundle args){super.onCreate(args);start();}
 @Override public void onStart(){
  Bundle result=new Bundle(); AtomicReference<Activity> current=new AtomicReference<>();
  try{
   if(!Build.FINGERPRINT.contains("emu64"))throw new SecurityException("Emulator required");
   Context c=getTargetContext();String fixture="com.atlaskid.expiryfixture";
   c.getPackageManager().getPackageInfo(fixture,0);
   if(!DeviceControl.owner(c)||DeviceControl.locked(c))throw new SecurityException("Isolated owner and unlocked state required");
   CountDownLatch resumed=new CountDownLatch(1);
   ((Application)c.getApplicationContext()).registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks(){
    public void onActivityCreated(Activity a,Bundle b){} public void onActivityStarted(Activity a){}
    public void onActivityResumed(Activity a){if(a instanceof ComposeMainActivity){current.set(a);resumed.countDown();}}
    public void onActivityPaused(Activity a){} public void onActivityStopped(Activity a){}
    public void onActivitySaveInstanceState(Activity a,Bundle b){} public void onActivityDestroyed(Activity a){}
   });
   c.startActivity(new Intent(c,ComposeMainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
   if(!resumed.await(20,TimeUnit.SECONDS))throw new AssertionError("Activity did not resume");
   Activity a=current.get();DevicePolicyManager d=c.getSystemService(DevicePolicyManager.class);ComponentName admin=new ComponentName(c,AtlasAdminReceiver.class);
   FutureTask<String> action=new FutureTask<>(()->{
    try{
     JSONObject enter=DeviceControl.enter(a);if(!"SUCCESS".equals(enter.optString("status"))||!DeviceControl.locked(a))throw new AssertionError("Entry: "+enter);
     c.getSharedPreferences("policy",0).edit().putStringSet("suspended_by_atlaskid",new HashSet<>(Collections.singleton(fixture))).commit();
     if(d.setPackagesSuspended(admin,new String[]{fixture},true).length!=0||!d.isPackageSuspended(admin,fixture))throw new AssertionError("Fixture suspension failed");
     JSONObject recovery=DeviceControl.beginMaintenance(a,15);
     if(!"SUCCESS".equals(recovery.optString("status")))throw new AssertionError("Recovery: "+recovery);
     if(DeviceControl.locked(c)||!DeviceControl.owner(c)||!DeviceControl.maintenance(c)||d.isPackageSuspended(admin,fixture))throw new AssertionError("Recovery state mismatch");
     for(String key:new String[]{UserManager.DISALLOW_ADD_USER,UserManager.DISALLOW_APPS_CONTROL,UserManager.DISALLOW_CREATE_WINDOWS,UserManager.DISALLOW_INSTALL_APPS,UserManager.DISALLOW_CONFIG_VPN})
      if(d.getUserRestrictions(admin).getBoolean(key,false))throw new AssertionError("Restriction remained: "+key);
     return "PASS: lock task exit, tracked fixture rollback, restrictions cleared, maintenance and owner retained";
    }finally{if(DeviceControl.locked(c))DeviceControl.beginMaintenance(a,15);}
   });
   new Handler(Looper.getMainLooper()).post(action);result.putString("stream",action.get(40,TimeUnit.SECONDS)+"\n");finish(-1,result);
  }catch(Throwable e){result.putString("stream","FAIL: "+e+"\n");finish(0,result);}
 }
}
