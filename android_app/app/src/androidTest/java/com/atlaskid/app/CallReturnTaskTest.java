package com.atlaskid.app;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;

/** Isolated emulator only. Never captures camera or microphone. */
public final class CallReturnTaskTest extends Instrumentation {
 @Override public void onCreate(Bundle args){super.onCreate(args);start();}
 @Override public void onStart(){Bundle out=new Bundle();int code=0;try{
  if(!Build.FINGERPRINT.contains("generic") && !Build.PRODUCT.contains("sdk"))throw new SecurityException("Emulator required");
  Context c=getTargetContext();c.stopService(new Intent(c,ScreenTimeService.class));
  c.getSharedPreferences("child_session",0).edit().putString("state","CHILD_ACTIVE").putBoolean("parent_approved",true).commit();
  Intent prior=new Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);c.startActivity(prior);waitForIdleSync();Thread.sleep(1000);
  Intent call=CallNotifier.callIntent(c);
  if(!call.getBooleanExtra(CallNotifier.EXTRA_CALL_TASK,false) || (call.getFlags() & Intent.FLAG_ACTIVITY_MULTIPLE_TASK)==0)throw new AssertionError("Call task is not isolated");
  FamilyCallActivity a=(FamilyCallActivity)startActivitySync(call);waitForIdleSync();
  runOnMainSync(()->a.new Bridge().closeScreen());waitForIdleSync();Thread.sleep(500);
  if(!a.isFinishing() && !a.isDestroyed())throw new AssertionError("Call screen remained open");
  out.putString("stream","PASS: approved-session call screen uses and closes its own temporary task; inspect resumed app separately.\n");code=-1;
 }catch(Throwable e){out.putString("stream","FAIL: "+e+"\n");}finish(code,out);}
}
