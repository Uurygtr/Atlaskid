package com.atlaskid.app;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Visible prompt only: sharing still requires the explicit decision in FamilyLocationActivity. */
final class LocationOverlay {
 private static final Handler MAIN=new Handler(Looper.getMainLooper());
 private static View view;
 private static WindowManager manager;
 private static String shownId="";
 static void show(Context context,String id,Intent open){
  Context app=context.getApplicationContext();
  MAIN.post(()->{
   remove();
   if(!Settings.canDrawOverlays(app)||!id.equals(app.getSharedPreferences("family_location",0).getString("incoming_id","")))return;
   WindowManager wm=(WindowManager)app.getSystemService(Context.WINDOW_SERVICE);if(wm==null)return;
   LinearLayout card=new LinearLayout(app);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(32,24,32,24);card.setBackgroundColor(Color.rgb(29,26,58));
   TextView title=new TextView(app);title.setText("Konum paylaşma isteği");title.setTextColor(Color.WHITE);title.setTextSize(20);card.addView(title);
   TextView detail=new TextView(app);detail.setText("Ailen konumunu istiyor. Paylaşmayı seçebilir veya reddedebilirsin.");detail.setTextColor(Color.WHITE);detail.setPadding(0,12,0,12);card.addView(detail);
   Button action=new Button(app);action.setText("İsteği incele");action.setOnClickListener(v->{remove();try{app.startActivity(open);}catch(RuntimeException ignored){}});card.addView(action);
   Button close=new Button(app);close.setText("Bildirime dön");close.setOnClickListener(v->remove());card.addView(close);
   WindowManager.LayoutParams p=new WindowManager.LayoutParams(WindowManager.LayoutParams.MATCH_PARENT,WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);p.gravity=Gravity.TOP;
   try{wm.addView(card,p);manager=wm;view=card;shownId=id;MAIN.postDelayed(()->{if(id.equals(shownId))remove();},60000);}catch(RuntimeException ignored){remove();}
  });
 }
 static void dismiss(){MAIN.post(LocationOverlay::remove);}
 private static void remove(){View old=view;WindowManager wm=manager;view=null;manager=null;shownId="";if(old!=null&&wm!=null)try{wm.removeView(old);}catch(RuntimeException ignored){}}
 private LocationOverlay(){}
}
