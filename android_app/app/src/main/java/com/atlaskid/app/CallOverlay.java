package com.atlaskid.app;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Visible incoming-call surface, only while the parent-granted overlay permission is active. */
public final class CallOverlay {
 private static final Handler MAIN=new Handler(Looper.getMainLooper());
 private static View view;
 private static WindowManager manager;
 private static String activeId="";

 public static void show(Context context,String id,String title,Intent open){
  Context app=context.getApplicationContext();
  MAIN.post(()->{
   remove();
   if(FamilyCallActivity.foreground||!id.equals(app.getSharedPreferences("family_call",0).getString("incoming_id","")))return;
   WindowManager wm=(WindowManager)app.getSystemService(Context.WINDOW_SERVICE);if(wm==null)return;
   LinearLayout layout=new LinearLayout(app);layout.setOrientation(LinearLayout.VERTICAL);layout.setGravity(Gravity.CENTER);
   layout.setPadding(32,32,32,32);layout.setBackgroundColor(Color.rgb(29,26,58));
   TextView label=new TextView(app);label.setText(title);label.setTextColor(Color.WHITE);label.setTextSize(27);label.setGravity(Gravity.CENTER);layout.addView(label);
   TextView detail=new TextView(app);detail.setText("AtlasKid aile görüşmesi\nKamera ve mikrofon yalnızca görüşme ekranında kullanılır.");detail.setTextColor(Color.WHITE);detail.setTextSize(16);detail.setGravity(Gravity.CENTER);detail.setPadding(8,24,8,24);layout.addView(detail);
   Button accept=new Button(app);accept.setText("Görüşme ekranını aç");accept.setOnClickListener(v->launch(app,open));layout.addView(accept);
   Button later=new Button(app);later.setText("Bildirime dön");later.setOnClickListener(v->remove());layout.addView(later);
   WindowManager.LayoutParams params=new WindowManager.LayoutParams(WindowManager.LayoutParams.MATCH_PARENT,WindowManager.LayoutParams.MATCH_PARENT,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
   try{wm.addView(layout,params);manager=wm;view=layout;activeId=id;
    MAIN.postDelayed(()->{if(!FamilyCallActivity.foreground&&id.equals(activeId)&&view!=null&&id.equals(app.getSharedPreferences("family_call",0).getString("incoming_id","")))launch(app,open);},350);
    MAIN.postDelayed(()->{if(id.equals(activeId))remove();},60000);
   }catch(RuntimeException e){remove();launch(app,open);}
  });
 }
 private static void launch(Context app,Intent open){
  android.os.PowerManager power=(android.os.PowerManager)app.getSystemService(Context.POWER_SERVICE);
  android.app.KeyguardManager keyguard=(android.app.KeyguardManager)app.getSystemService(Context.KEYGUARD_SERVICE);
  if(power==null||!power.isInteractive()||keyguard==null||keyguard.isKeyguardLocked()||DeviceControl.maintenance(app))return;
  try{app.startActivity(open);}catch(RuntimeException ignored){}
 }
 public static void dismiss(){MAIN.post(CallOverlay::remove);}
 private static void remove(){
  View old=view;WindowManager wm=manager;view=null;manager=null;activeId="";
  if(old!=null&&wm!=null)try{wm.removeView(old);}catch(RuntimeException ignored){}
 }
 private CallOverlay(){}
}
