package com.atlaskid.app;

import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.Settings;

/** Changes test-only state on an isolated Android emulator; never run on real devices. */
public final class DailyLimitIntegrationTest extends Instrumentation {
 @Override public void onCreate(Bundle args){super.onCreate(args);start();}
 @Override public void onStart(){
  Bundle out=new Bundle();int result=0;
  try{
   if(!Build.FINGERPRINT.contains("generic") && !Build.PRODUCT.contains("sdk"))throw new SecurityException("Emulator required");
   Context c=getTargetContext();c.stopService(new Intent(c,ScreenTimeService.class));
   long now=SystemClock.elapsedRealtime(),wall=System.currentTimeMillis();
   c.getSharedPreferences("policy",0).edit().putString("snapshot","{\"profile\":{\"dailyMinutes\":30},\"policies\":[]}").commit();
   SharedPreferences p=c.getSharedPreferences("child_session",0);
   p.edit().putString("boot_id","quota-test").putInt("boot_count",Settings.Global.getInt(c.getContentResolver(),Settings.Global.BOOT_COUNT,-1))
    .putString("daily_day",DailyScreenLimit.day(wall)).putLong("daily_used",30*60000L).putLong("daily_wall",wall).putLong("daily_elapsed",now).putLong("daily_drift",0)
    .putLong("remaining_ms",10*60000L).putLong("tick_elapsed",now).putLong("last_sync_elapsed",now).putString("state","REWARD_PENDING").commit();
   SessionGate.event(c,ChildStateMachine.Event.REWARD_APPROVE);
   if(!"REWARD_PENDING".equals(SessionGate.state(c))||SessionGate.displayRemaining(c)!=0)throw new AssertionError("Reward bypassed daily cap");
   c.getSharedPreferences("pair",0).edit().putString("pin","isolated-test").commit();
   c.getSharedPreferences("control",0).edit().putBoolean("enabled",false).commit();
   try{SessionGate.approve(c,"isolated");throw new AssertionError("Approval bypassed daily cap");}catch(IllegalStateException expected){if(!expected.getMessage().contains("Günlük toplam"))throw expected;}
   now=SystemClock.elapsedRealtime();wall=System.currentTimeMillis();
   p.edit().putString("state","CHILD_ACTIVE").putBoolean("parent_approved",true).putLong("remaining_ms",10*60000L)
    .putString("daily_day",DailyScreenLimit.day(wall)).putLong("daily_used",29*60000L).putLong("daily_wall",wall-61000).putLong("daily_elapsed",now-61000).putLong("daily_drift",0).putLong("tick_elapsed",now-61000).commit();
   if(SessionGate.tick(c)!=0||!"TIME_EXPIRED".equals(SessionGate.state(c)))throw new AssertionError("Offline active session did not expire at daily cap");
   out.putString("stream","PASS: isolated Android reward, approval and offline active-session total daily limit.\n");result=-1;
  }catch(Throwable error){out.putString("stream","FAIL: "+error+"\n");}
  finish(result,out);
 }
}
