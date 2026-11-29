package com.atlaskid.app;

import android.app.Instrumentation;
import android.content.Intent;
import android.os.Bundle;
import android.webkit.WebView;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/** Runs only in an isolated emulator; does not access camera or microphone. */
public class CallWebViewSmokeTest extends Instrumentation {
 @Override public void onCreate(Bundle args){super.onCreate(args);start();}
 @Override public void onStart(){
  Bundle result=new Bundle();int status=0;
  try{
   Intent intent=new Intent(getTargetContext(),FamilyCallActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
   FamilyCallActivity activity=(FamilyCallActivity)startActivitySync(intent);
   CountDownLatch done=new CountDownLatch(1);AtomicReference<String> value=new AtomicReference<>("");
   runOnMainSync(()->((WebView)((android.view.ViewGroup)activity.findViewById(android.R.id.content)).getChildAt(0)).evaluateJavascript("JSON.stringify({secure:isSecureContext,media:!!(navigator.mediaDevices&&navigator.mediaDevices.getUserMedia)})",v->{value.set(v);done.countDown();}));
   if(!done.await(20,TimeUnit.SECONDS)||!value.get().contains("secure\\\":true")||!value.get().contains("media\\\":true"))throw new AssertionError("Secure media APIs unavailable: "+value.get());
   result.putString("stream","PASS: Child call WebView exposes secure media APIs; no capture started.\n");status=-1;
  }catch(Throwable error){result.putString("stream","FAIL: "+error+"\n");}
  finish(status,result);
 }
}
