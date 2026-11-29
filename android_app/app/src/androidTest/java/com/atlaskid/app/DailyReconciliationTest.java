package com.atlaskid.app;

import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import org.json.JSONObject;

/** Test-only accounting changes: never run on a real device. */
public final class DailyReconciliationTest extends Instrumentation {
 @Override public void onCreate(Bundle args){super.onCreate(args);start();}
 @Override public void onStart(){
  Bundle out=new Bundle();int result=0;
  try{
   if(!Build.FINGERPRINT.contains("generic")&&!Build.PRODUCT.contains("sdk"))throw new SecurityException("Emulator required");
   Context c=getTargetContext();c.stopService(new Intent(c,ScreenTimeService.class));
   long now=System.currentTimeMillis(),elapsed=SystemClock.elapsedRealtime();String day=DailyScreenLimit.day(now),id="0123456789abcdef0123456789abcdef";
   c.getSharedPreferences("pair",0).edit().putString("device","isolated-reconcile").commit();
   SharedPreferences p=c.getSharedPreferences("child_session",0);
   p.edit().putString("boot_id","test-boot").putString("state","WAITING_FOR_PARENT").putString("daily_day",day).putLong("daily_used",86400000L).putLong("daily_wall",now).putLong("daily_elapsed",elapsed).putLong("daily_drift",0).putLong("daily_budget_ms",0).remove("daily_reconciliation_id").commit();
   JSONObject fix=new JSONObject().put("id",id).put("day",day).put("usedMs",90*60000L).put("expiresAt",now+60000);
   JSONObject profile=new JSONObject().put("dailyMinutes",120).put("dailyReconciliation",fix);
   JSONObject policy=new JSONObject().put("deviceId","isolated-reconcile").put("bootId","test-boot").put("version",100000).put("profile",profile);
   PolicyRuntime.accept(c,policy);
   if(p.getLong("daily_used",-1)!=90*60000L||p.getLong("daily_budget_ms",-1)!=30*60000L)throw new AssertionError("Recorded usage or cap was not applied");
   p.edit().putLong("daily_used",86400000L).putLong("daily_budget_ms",0).commit();PolicyRuntime.accept(c,policy);
   if(p.getLong("daily_used",-1)!=86400000L)throw new AssertionError("Reconciliation was replayed");
   out.putString("stream","PASS: isolated recorded usage reconciliation and replay prevention.\n");result=-1;
  }catch(Throwable e){out.putString("stream","FAIL: "+e+"\n");}
  finish(result,out);
 }
}
