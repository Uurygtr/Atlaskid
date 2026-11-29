package com.atlaskid.app;
import android.app.Instrumentation;
import android.os.Build;
import android.os.Bundle;

/** Seeds disposable credentials on an isolated emulator only. */
public final class QuickMaintenanceSetup extends Instrumentation {
 @Override public void onCreate(Bundle args){super.onCreate(args);start();}
 @Override public void onStart(){Bundle out=new Bundle();int result=0;try{
  if(!Build.FINGERPRINT.contains("generic")&&!Build.PRODUCT.contains("sdk"))throw new SecurityException("Emulator required");
  new ParentAuth(getTargetContext()).setup("emulatorOnly42");
  getTargetContext().getSharedPreferences("control",0).edit().putBoolean("quick_maintenance",false).putBoolean("enabled",false).commit();
  out.putString("stream","PASS: isolated UI fixture prepared.\n");result=-1;
 }catch(Throwable e){out.putString("stream","FAIL: "+e+"\n");}finish(result,out);}
}
