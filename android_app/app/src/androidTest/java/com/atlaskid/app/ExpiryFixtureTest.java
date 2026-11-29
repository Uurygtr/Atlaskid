package com.atlaskid.app;

import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.SystemClock;

/** Isolated fixture only: never provision a device owner or use real family data. */
public final class ExpiryFixtureTest extends Instrumentation {
 @Override public void onCreate(Bundle args){super.onCreate(args);start();}
 @Override public void onStart(){
  Bundle report=new Bundle();
  Context c=getTargetContext();
  try{
   if(!c.getPackageName().equals("com.atlaskid.expiryfixture") || DeviceControl.owner(c))throw new AssertionError("Wrong or managed target");
   SessionGate.ensureBoot(c);
   SharedPreferences p=c.getSharedPreferences("child_session",0);
   p.edit().putString("state","CHILD_ACTIVE").putBoolean("parent_approved",true)
     .putLong("remaining_ms",2000).putLong("tick_elapsed",SystemClock.elapsedRealtime()).commit();
   c.startForegroundService(new Intent(c,ScreenTimeService.class));
   long deadline=SystemClock.elapsedRealtime()+15000;
   while(SystemClock.elapsedRealtime()<deadline && !"TIME_EXPIRED".equals(SessionGate.state(c)))Thread.sleep(250);
   long remaining=p.getLong("remaining_ms",-1);
   if(!"TIME_EXPIRED".equals(SessionGate.state(c)) || remaining!=0)throw new AssertionError("Timer did not expire in background");
   report.putString("stream","PASS: isolated foreground service expired the local session with no parent paired. Navigation and reboot are not tested.\n");
   finish(-1,report);
  }catch(Throwable e){report.putString("stream","FAIL: "+e.getClass().getSimpleName()+": "+e.getMessage()+"\n");finish(0,report);}
  finally{c.stopService(new Intent(c,ScreenTimeService.class));}
 }
}
