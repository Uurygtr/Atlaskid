package com.atlaskid.app;
import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONObject;

/** Evidence is valid only for the exact installed application update. */
public final class RecoveryEvidence {
 private static SharedPreferences prefs(Context c){return c.getSharedPreferences("recovery_evidence",0);}
 private static long install(Context c){try{return c.getPackageManager().getPackageInfo(c.getPackageName(),0).lastUpdateTime;}catch(Exception e){return -1;}}
 private static SharedPreferences.Editor fresh(Context c){
  SharedPreferences p=prefs(c);long version=install(c);SharedPreferences.Editor e=p.edit();
  if(version<=0)throw new IllegalStateException("Uygulama kurulumu doğrulanamadı.");
  if(p.getLong("install",-1)!=version)e.clear().putLong("install",version);
  return e;
 }
 public static void maintenanceStarted(Context c){if(!fresh(c).putBoolean("maintenance_started",true).commit())throw new IllegalStateException("Bakım kanıtı kaydedilemedi.");}
 public static void maintenanceReboot(Context c){
  SharedPreferences p=prefs(c);
  if(p.getLong("install",-1)==install(c)&&p.getBoolean("maintenance_started",false))
   if(!p.edit().putBoolean("maintenance_reboot",true).commit())throw new IllegalStateException("Yeniden başlatma kanıtı kaydedilemedi.");
 }
 public static void offlineFixtureRecovery(Context c){if(!fresh(c).putBoolean("offline_fixture_recovery",true).commit())throw new IllegalStateException("Kurtarma kanıtı kaydedilemedi.");}
 public static JSONObject report(Context c)throws org.json.JSONException{
  SharedPreferences p=prefs(c);boolean current=install(c)>0&&p.getLong("install",-1)==install(c);
  return new JSONObject().put("schema",1).put("offline_fixture_recovery",current&&p.getBoolean("offline_fixture_recovery",false)).put("maintenance_reboot",current&&p.getBoolean("maintenance_reboot",false));
 }
}
