package com.atlaskid.app;
import android.app.admin.DeviceAdminReceiver;
import android.content.Context;
import android.content.Intent;
import org.json.JSONObject;
/** Android OS callbacks record observed lock-task transitions without logging app contents. */
public final class AtlasAdminReceiver extends DeviceAdminReceiver {
 @Override public void onLockTaskModeEntering(Context c,Intent intent,String pkg){
  if(c.getPackageName().equals(pkg))EventJournal.record(c,"KIOSK_RESTORED",new JSONObject());
 }
 @Override public void onLockTaskModeExiting(Context c,Intent intent){EventJournal.record(c,"KIOSK_EXITED",new JSONObject());}
}
