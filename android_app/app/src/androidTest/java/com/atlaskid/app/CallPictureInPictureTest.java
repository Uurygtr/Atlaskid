package com.atlaskid.app;

import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import java.lang.reflect.Field;
import org.json.JSONObject;

/** Isolated emulator only; no call is placed and no media is captured. */
public final class CallPictureInPictureTest extends Instrumentation {
 @Override public void onCreate(Bundle args){super.onCreate(args);start();}
 @Override public void onStart(){Bundle out=new Bundle();int code=0;FamilyCallActivity activity=null;try{
  if(!Build.FINGERPRINT.contains("generic")&&!Build.PRODUCT.contains("sdk"))throw new SecurityException("Emulator required");
  Context c=getTargetContext();c.stopService(new Intent(c,ScreenTimeService.class));
  if(DeviceControl.locked(c))throw new SecurityException("Emulator must not be in Lock Task");
  c.getSharedPreferences("control",0).edit().putBoolean("enabled",false).commit();
  c.getSharedPreferences("child_session",0).edit().putLong("maintenance_until",SystemClock.elapsedRealtime()+60000).commit();
  JSONObject during=new JSONObject().put("call",new JSONObject().put("direct",true));
  CallNotifier.requireManualDuringMaintenance(c,during);
  if(during.getJSONObject("call").getBoolean("direct"))throw new AssertionError("Maintenance allowed direct capture");
  c.getSharedPreferences("child_session",0).edit().putString("state","CHILD_ACTIVE").putLong("maintenance_until",0).commit();
  JSONObject normal=new JSONObject().put("call",new JSONObject().put("direct",true));
  CallNotifier.requireManualDuringMaintenance(c,normal);
  if(!normal.getJSONObject("call").getBoolean("direct"))throw new AssertionError("Normal call preference changed");
  activity=(FamilyCallActivity)startActivitySync(new Intent(c,FamilyCallActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
  waitForIdleSync();
  FamilyCallActivity call=activity;
  runOnMainSync(call::onUserLeaveHint);waitForIdleSync();
  if(call.isInPictureInPictureMode())throw new AssertionError("Unaccepted call entered picture in picture");
  Field accepted=FamilyCallActivity.class.getDeclaredField("accepted");accepted.setAccessible(true);accepted.setBoolean(activity,true);
  runOnMainSync(call::onUserLeaveHint);
  SystemClock.sleep(1500);waitForIdleSync();
  if(!call.isInPictureInPictureMode())throw new AssertionError("Call did not enter picture in picture");
  out.putString("stream","PASS: accepted call enters visible picture-in-picture during an approved session; no media used.\n");code=-1;
 }catch(Throwable e){out.putString("stream","FAIL: "+e+"\n");}finally{if(activity!=null)activity.finish();}finish(code,out);}
}
