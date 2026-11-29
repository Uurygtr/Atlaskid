package com.atlaskid.app;

import android.app.Activity;
import android.app.Application;
import android.app.Instrumentation;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.json.JSONArray;
import org.json.JSONObject;

/** Isolated owner emulator only. Always leaves managed mode off. */
public final class KioskEntrySmokeTest extends Instrumentation {
 @Override public void onCreate(Bundle args){super.onCreate(args);start();}
 private <T> T onMain(java.util.concurrent.Callable<T> action)throws Exception{
  FutureTask<T> task=new FutureTask<>(action);new Handler(Looper.getMainLooper()).post(task);return task.get(20,TimeUnit.SECONDS);
 }
 @Override public void onStart(){
  Bundle result=new Bundle();Activity activity=null;Throwable failure=null;
  try{
   if(!(Build.FINGERPRINT.contains("generic")||Build.HARDWARE.contains("ranchu")))throw new SecurityException("Emulator required");
   if(!DeviceControl.owner(getTargetContext())||DeviceControl.managed(getTargetContext())||DeviceControl.locked(getTargetContext()))throw new IllegalStateException("Unmanaged owner emulator required");
   JSONArray policies=PolicyRuntime.snapshot(getTargetContext()).optJSONArray("policies");
   if(policies!=null)for(int i=0;i<policies.length();i++){
    JSONObject policy=policies.optJSONObject(i);
    if(policy!=null&&policy.optBoolean("enabled",true)&&policy.optString("type").startsWith("APP_"))throw new IllegalStateException("App policy present");
   }
   if(!getTargetContext().getSharedPreferences("policy",0).getStringSet("suspended_by_atlaskid",java.util.Collections.emptySet()).isEmpty())throw new IllegalStateException("Tracked suspension present");
   if("CHILD_ACTIVE".equals(SessionGate.state(getTargetContext())))throw new IllegalStateException("Session active");
   CountDownLatch resumed=new CountDownLatch(1);AtomicReference<Activity> current=new AtomicReference<>();
   ((Application)getTargetContext().getApplicationContext()).registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks(){
    public void onActivityCreated(Activity a,Bundle b){} public void onActivityStarted(Activity a){}
    public void onActivityResumed(Activity a){if(a instanceof ComposeMainActivity){current.set(a);resumed.countDown();}}
    public void onActivityPaused(Activity a){} public void onActivityStopped(Activity a){}
    public void onActivitySaveInstanceState(Activity a,Bundle b){} public void onActivityDestroyed(Activity a){}
   });
   getTargetContext().startActivity(new Intent(getTargetContext(),ComposeMainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
   if(!resumed.await(15,TimeUnit.SECONDS))throw new AssertionError("Activity did not resume");
   activity=current.get();final Activity a=activity;
   JSONObject entered=onMain(()->DeviceControl.enter(a));
   if(!"SUCCESS".equals(entered.optString("status"))&&!"PENDING".equals(entered.optString("status")))throw new AssertionError(entered.optString("message"));
   long end=android.os.SystemClock.elapsedRealtime()+7000;
   while(android.os.SystemClock.elapsedRealtime()<end&&(!DeviceControl.locked(a)||!DeviceControl.managed(a)))Thread.sleep(100);
   if(!DeviceControl.locked(a)||!DeviceControl.managed(a))throw new AssertionError("Kiosk not confirmed");
   if(a.getSharedPreferences("control",0).getBoolean("entry_in_progress",false))throw new AssertionError("Entry marker remains");
   JSONObject again=onMain(()->DeviceControl.enter(a));
   if(!"SUCCESS".equals(again.optString("status"))||!DeviceControl.locked(a))throw new AssertionError("Repeated entry lost lock");
  }catch(Throwable t){failure=t;}
  if(activity!=null){
   try{final Activity a=activity;JSONObject cleanup=onMain(()->DeviceControl.disableManaged(a));
    if(!"SUCCESS".equals(cleanup.optString("status"))||DeviceControl.locked(a)||!DeviceControl.owner(a))throw new AssertionError("Cleanup failed");
   }catch(Throwable t){failure=t;}
  }
  result.putString("stream",failure==null?"PASS: lock confirmation and idempotent entry; cleanup and Device Owner verified.\n":"FAIL: "+failure.getClass().getSimpleName()+": "+failure.getMessage()+"\n");
  finish(failure==null?-1:0,result);
 }
}
