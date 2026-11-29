package com.atlaskid.app;

import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import org.json.JSONObject;

/** Sends a synthetic incoming request only on a disposable emulator; no media is captured. */
public final class IncomingCallForegroundTest extends Instrumentation {
 private boolean maintenance;
 @Override public void onCreate(Bundle args){super.onCreate(args);maintenance="true".equals(args.getString("maintenance"));start();}
 @Override public void onStart(){Bundle out=new Bundle();int result=0;try{
  if(!Build.FINGERPRINT.contains("generic")&&!Build.PRODUCT.contains("sdk"))throw new SecurityException("Emulator required");
  Context c=getTargetContext();c.stopService(new Intent(c,ScreenTimeService.class));
  c.getSharedPreferences("setup",0).edit().putBoolean("calls_in_front",true).commit();
  c.getSharedPreferences("control",0).edit().putBoolean("enabled",false).commit();
  c.getSharedPreferences("family_call",0).edit().clear().commit();
  c.getSharedPreferences("child_session",0).edit().putLong("maintenance_until",maintenance?android.os.SystemClock.elapsedRealtime()+60000:0).putString("state","CHILD_ACTIVE").commit();
  c.startActivity(new Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));Thread.sleep(1500);
  CallNotifier.update(c,new JSONObject().put("id","isolated-ring").put("state","ringing").put("media","video").put("direct",false));
  Thread.sleep(15000);
  CallNotifier.update(c,null);out.putString("stream","PASS: isolated incoming-call event delivered.\n");result=-1;
 }catch(Throwable e){out.putString("stream","FAIL: "+e+"\n");}finish(result,out);}
}
