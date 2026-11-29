package com.atlaskid.parent

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONObject

/** Visible parent call screen; the WebView is never granted media before tablet acceptance. */
class FamilyParentCallActivity:Activity(){
 private lateinit var browser:WebView
 private lateinit var client:ParentClient
 private var device=""
 @Volatile private var accepted=false
 @Volatile private var callId=""
 @Volatile private var callMedia=""
 private var pending:PermissionRequest?=null
 private var permissionDialog=false
 private val routes=setOf("/parent/call/start","/parent/call/status","/parent/call/signal","/parent/call/end")
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState);device=intent.getStringExtra("deviceId").orEmpty()
  if(!device.matches(Regex("[a-f0-9]{24}"))){finish();return}
  client=ParentClient(this);if(!client.paired()){finish();return}
  browser=WebView(this);browser.settings.javaScriptEnabled=true;browser.settings.mediaPlaybackRequiresUserGesture=false;browser.settings.allowFileAccess=false;browser.settings.allowContentAccess=false
  browser.webViewClient=object:WebViewClient(){override fun shouldOverrideUrlLoading(view:WebView?,request:WebResourceRequest?)=true}
  browser.webChromeClient=object:WebChromeClient(){
   override fun onPermissionRequest(request:PermissionRequest){runOnUiThread{
    val legal=request.origin.scheme=="https"&&request.origin.host=="appassets.androidplatform.net"&&accepted
    val values=request.resources.toSet();val supported=setOf(PermissionRequest.RESOURCE_AUDIO_CAPTURE,PermissionRequest.RESOURCE_VIDEO_CAPTURE)
    if(!legal||values.isEmpty()||!supported.containsAll(values)||(PermissionRequest.RESOURCE_VIDEO_CAPTURE in values&&callMedia!="video")){request.deny();return@runOnUiThread}
    val permissions=values.map{if(it==PermissionRequest.RESOURCE_AUDIO_CAPTURE)Manifest.permission.RECORD_AUDIO else Manifest.permission.CAMERA}
    if(permissions.all{checkSelfPermission(it)==PackageManager.PERMISSION_GRANTED})request.grant(request.resources)
    else{pending=request;permissionDialog=true;requestPermissions(permissions.toTypedArray(),7402)}
   }}
   override fun onPermissionRequestCanceled(request:PermissionRequest){if(pending===request){pending=null;permissionDialog=false}}
  }
  browser.addJavascriptInterface(Bridge(),"AtlasParent");setContentView(browser)
  val html=assets.open("parent_family_call.html").bufferedReader(Charsets.UTF_8).use{it.readText()};browser.loadDataWithBaseURL("https://appassets.androidplatform.net/",html,"text/html","UTF-8",null)
 }
 @Deprecated("Android permission callback") override fun onRequestPermissionsResult(requestCode:Int,permissions:Array<out String>,grantResults:IntArray){
  super.onRequestPermissionsResult(requestCode,permissions,grantResults);if(requestCode!=7402)return;permissionDialog=false;val r=pending;pending=null
  if(r!=null){if(accepted&&grantResults.isNotEmpty()&&grantResults.all{it==PackageManager.PERMISSION_GRANTED})r.grant(r.resources)else r.deny()}
 }
 override fun onStop(){super.onStop();if(!permissionDialog&&::browser.isInitialized){accepted=false;val ended=callId;callId="";if(ended.isNotEmpty())Thread{try{client.request("/parent/call/end",JSONObject().put("deviceId",device).put("callId",ended))}catch(_:Exception){}}.start();browser.evaluateJavascript("window.atlasEnd(false)",null);browser.onPause();finish()}}
 override fun onDestroy(){accepted=false;pending?.deny();pending=null;if(::browser.isInitialized){browser.stopLoading();browser.removeJavascriptInterface("AtlasParent");browser.destroy()};super.onDestroy()}
 inner class Bridge{
  @JavascriptInterface fun post(route:String,json:String):String=try{
   require(route in routes&&json.length<=65536);val body=JSONObject(json);require(!body.has("deviceId"));body.put("deviceId",device)
   val reply=client.request(route,body);val c=reply.optJSONObject("call")
   if(route=="/parent/call/start"){callId=c?.optString("id").orEmpty();callMedia=c?.optString("media").orEmpty()}
   if(route=="/parent/call/status")accepted=c?.optString("id")==callId&&c?.optString("state")=="accepted"
   if(route=="/parent/call/end"){accepted=false;callId=""};reply.toString()
  }catch(e:Exception){JSONObject().put("error","İstek tamamlanamadı.").toString()}
 }
}
