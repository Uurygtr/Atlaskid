package com.atlaskid.app;

import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.os.Build;
import android.os.UserManager;

/** Only the authenticated cached parent policy may configure our always-on package. */
final class AlwaysOnVpn {
 static void reconcile(Context c,boolean required){
  if(Build.VERSION.SDK_INT<24 || !DeviceControl.owner(c))return;
  DevicePolicyManager d=c.getSystemService(DevicePolicyManager.class);
  ComponentName admin=new ComponentName(c,AtlasAdminReceiver.class);
  String own=c.getPackageName();
  try{
   String current=d.getAlwaysOnVpnPackage(admin);
   if(required && current!=null && !own.equals(current))throw new IllegalStateException("Başka bir always-on VPN yapılandırılmış.");
   boolean change=required?!own.equals(current):own.equals(current);
   if(!change)return;
   // Restore the exact pre-existing restriction even if Android rejects configuration.
   boolean restricted=d.getUserRestrictions(admin).getBoolean(UserManager.DISALLOW_CONFIG_VPN,false);
   try{
    if(restricted)d.clearUserRestriction(admin,UserManager.DISALLOW_CONFIG_VPN);
    d.setAlwaysOnVpnPackage(admin,required?own:null,false);
   }finally{if(restricted)d.addUserRestriction(admin,UserManager.DISALLOW_CONFIG_VPN);}
  }catch(Exception e){
   DeviceControl.error(c,e);
   c.getSharedPreferences("policy",0).edit().putString("always_on_error",e.getClass().getSimpleName()).apply();
  }
 }
 private AlwaysOnVpn(){}
}
