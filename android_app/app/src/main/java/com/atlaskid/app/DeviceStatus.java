package com.atlaskid.app;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.BatteryManager;
import org.json.JSONObject;

/** Minimal device status: no Wi-Fi identifiers, location, app content or sensors. */
public final class DeviceStatus {
 private DeviceStatus(){}
 public static JSONObject sample(Context c)throws Exception {
  JSONObject out=new JSONObject();
  Intent battery=c.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
  if(battery!=null){
   int level=battery.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),scale=battery.getIntExtra(BatteryManager.EXTRA_SCALE,-1);
   if(level>=0&&scale>0&&level<=scale)out.put("battery_percent",Math.round(100f*level/scale));
   int status=battery.getIntExtra(BatteryManager.EXTRA_STATUS,BatteryManager.BATTERY_STATUS_UNKNOWN);
   if(status!=BatteryManager.BATTERY_STATUS_UNKNOWN)out.put("charging",status==BatteryManager.BATTERY_STATUS_CHARGING||status==BatteryManager.BATTERY_STATUS_FULL);
  }
  ConnectivityManager manager=c.getSystemService(ConnectivityManager.class);
  if(manager!=null){
   Network active=manager.getActiveNetwork();
   if(active==null)out.put("network","none");
   else {
    NetworkCapabilities caps=manager.getNetworkCapabilities(active);
    if(caps!=null){
     String kind=caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)?"wifi":caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)?"cellular":caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)?"ethernet":"other";
     out.put("network",kind).put("network_validated",caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED));
    }
   }
  }
  return out;
 }
}
