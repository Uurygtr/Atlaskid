package com.atlaskid.app;

import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.Settings;

/** Only an unpaired emulator Child package may be modified by this test. */
public final class SessionDurationIntegrationTest extends Instrumentation {
 @Override public void onCreate(Bundle args){super.onCreate(args);start();}
 @Override public void onStart(){
  Bundle out=new Bundle();int result=0;
  try{
   Context c=getTargetContext();
   if((!Build.FINGERPRINT.contains("generic")&&!Build.PRODUCT.contains("sdk"))||DeviceControl.owner(c)||c.getSharedPreferences("pair",0).contains("pin"))throw new SecurityException("Unpaired unmanaged emulator required");
   long now=SystemClock.elapsedRealtime(),wall=System.currentTimeMillis();
   c.getSharedPreferences("policy",0).edit().putString("snapshot","{\"profile\":{\"dailyMinutes\":120},\"policies\":[]}").commit();
   c.getSharedPreferences("pair",0).edit().putString("pin","isolated-test").commit();
   SharedPreferences p=c.getSharedPreferences("child_session",0);
   p.edit().putString("boot_id","session-test").putInt("boot_count",Settings.Global.getInt(c.getContentResolver(),Settings.Global.BOOT_COUNT,-1))
    .putString("daily_day",DailyScreenLimit.day(wall)).putLong("daily_used",0).putLong("daily_wall",wall).putLong("daily_elapsed",now).putLong("daily_drift",0)
    .putLong("daily_budget_ms",7200000).putLong("remaining_ms",7200000).putLong("tick_elapsed",now).putLong("last_sync_elapsed",now).putString("state","APPROVAL_PENDING").commit();
   SessionGate.approve(c,"test-early",120000);
   if(!"CHILD_ACTIVE".equals(SessionGate.state(c))||SessionGate.displayRemaining(c)>120000)throw new AssertionError("Two-minute cap not applied");
   now=SystemClock.elapsedRealtime();wall=System.currentTimeMillis();
   p.edit().putLong("tick_elapsed",now-30000).putLong("daily_elapsed",now-30000).putLong("daily_wall",wall-30000).commit();
   SessionGate.pause(c);
   long used=p.getLong("daily_used",-1),bank=p.getLong("remaining_ms",-1);
   if(used<30000||used>35000||bank<7165000||bank>7170000||p.contains("session_remaining_ms"))throw new AssertionError("Early pause did not charge actual usage: "+used+" / "+bank);
   now=SystemClock.elapsedRealtime();wall=System.currentTimeMillis();
   p.edit().putString("state","APPROVAL_PENDING").putLong("last_sync_elapsed",now).putLong("daily_wall",wall).putLong("daily_elapsed",now).putLong("tick_elapsed",now).commit();
   SessionGate.approve(c,"test-expiry",120000);
   now=SystemClock.elapsedRealtime();wall=System.currentTimeMillis();
   p.edit().putLong("tick_elapsed",now-130000).putLong("daily_elapsed",now-130000).putLong("daily_wall",wall-130000).commit();
   if(SessionGate.tick(c)!=0||!"TIME_EXPIRED".equals(SessionGate.state(c)))throw new AssertionError("Offline session cap failed to expire");
   long charged=p.getLong("daily_used",-1)-used;
   if(charged!=120000||p.getLong("remaining_ms",0)<=0)throw new AssertionError("Expiry exceeded cap or lost balance: "+charged);
   now=SystemClock.elapsedRealtime();wall=System.currentTimeMillis();
   p.edit().putString("state","APPROVAL_PENDING").putLong("last_sync_elapsed",now).putLong("daily_wall",wall).putLong("daily_elapsed",now).putLong("tick_elapsed",now).commit();
   SessionGate.approve(c,"test-service",1000);long before=p.getLong("remaining_ms",0);
   c.startForegroundService(new Intent(c,ScreenTimeService.class));
   long deadline=SystemClock.elapsedRealtime()+10000;
   while(SystemClock.elapsedRealtime()<deadline&&!"TIME_EXPIRED".equals(SessionGate.state(c)))Thread.sleep(100);
   Thread.sleep(1200);c.stopService(new Intent(c,ScreenTimeService.class));
   if(!"TIME_EXPIRED".equals(SessionGate.state(c))||p.getLong("remaining_ms",0)<before-2000)throw new AssertionError("Service expiry lost earned balance");
   out.putString("stream","PASS: timed approval, actual early charge, offline expiry and service balance preservation.\n");result=-1;
  }catch(Throwable e){out.putString("stream","FAIL: "+e+"\n");}
  finish(result,out);
 }
}
