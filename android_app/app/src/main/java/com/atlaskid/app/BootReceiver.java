package com.atlaskid.app;
import android.content.*;
public final class BootReceiver extends BroadcastReceiver {
 @Override public void onReceive(Context c,Intent i){
  if(!Intent.ACTION_BOOT_COMPLETED.equals(i.getAction()))return;
  SessionGate.newBoot(c);
  SessionGate.event(c,ChildStateMachine.Event.BOOT);
  try{c.startForegroundService(new Intent(c,ScreenTimeService.class));}catch(Exception e){DeviceControl.error(c,e);}
  if(DeviceControl.managed(c))try{c.startActivity(new Intent(c,ComposeMainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP));}catch(Exception e){DeviceControl.error(c,e);}
 }
}
