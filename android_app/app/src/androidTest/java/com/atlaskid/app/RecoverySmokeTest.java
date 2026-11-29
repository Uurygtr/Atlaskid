package com.atlaskid.app;

import android.app.Activity;
import android.app.Application;
import android.app.Instrumentation;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.json.JSONObject;

/** Non-restrictive smoke test; never enables kiosk or removes device ownership. */
public final class RecoverySmokeTest extends Instrumentation {
 @Override public void onCreate(Bundle args){super.onCreate(args);start();}
 @Override public void onStart(){
  Bundle result=new Bundle();
  try{
   CountDownLatch resumed=new CountDownLatch(1);
   AtomicReference<Activity> current=new AtomicReference<>();
   Application application=(Application)getTargetContext().getApplicationContext();
   application.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks(){
    public void onActivityCreated(Activity a,Bundle b){}
    public void onActivityStarted(Activity a){}
    public void onActivityResumed(Activity a){if(a instanceof ComposeMainActivity){current.set(a);resumed.countDown();}}
    public void onActivityPaused(Activity a){}
    public void onActivityStopped(Activity a){}
    public void onActivitySaveInstanceState(Activity a,Bundle b){}
    public void onActivityDestroyed(Activity a){}
   });
   getTargetContext().startActivity(new Intent(getTargetContext(),ComposeMainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
   if(!resumed.await(15,TimeUnit.SECONDS))throw new AssertionError("Activity did not resume within 15 seconds");
   Activity activity=current.get();
   FutureTask<JSONObject> action=new FutureTask<>(()->DeviceControl.disableManaged(activity));
   new Handler(Looper.getMainLooper()).post(action);
   JSONObject output=action.get(20,TimeUnit.SECONDS);
   if(!"SUCCESS".equals(output.optString("status")))throw new AssertionError(output.optString("message"));
   if(!DeviceControl.owner(activity)||DeviceControl.managed(activity)||DeviceControl.locked(activity))throw new AssertionError("Recovery state mismatch");
   FutureTask<Boolean> restartRecovery=new FutureTask<>(()->{
    activity.getSharedPreferences("control",0).edit().putBoolean("entry_in_progress",true).commit();
    if(!"ERROR".equals(DeviceControl.enter(activity).optString("status")))throw new AssertionError("Entry was not blocked while recovery was pending");
    DeviceControl.reconcile(activity);
    return !activity.getSharedPreferences("control",0).getBoolean("entry_in_progress",false);
   });
   new Handler(Looper.getMainLooper()).post(restartRecovery);
   if(!restartRecovery.get(20,TimeUnit.SECONDS))throw new AssertionError("Interrupted entry marker was not recovered");
   result.putString("stream","PASS: unrestricted recovery and interrupted-entry marker; owner retained. Active-kiosk and offline recovery were not tested.\n");
   finish(-1,result);
  }catch(Throwable t){result.putString("stream","FAIL: "+t.getClass().getSimpleName()+": "+t.getMessage()+"\n");finish(0,result);}
 }
}
