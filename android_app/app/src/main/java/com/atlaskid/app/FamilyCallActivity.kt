package com.atlaskid.app

import android.Manifest
import android.app.Activity
import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Bundle
import android.util.Rational
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONObject

/** A foreground-only call. Media is never requested before a visible acceptance. */
class FamilyCallActivity : Activity() {
    companion object { @JvmField @Volatile var foreground = false }
    private lateinit var browser: WebView
    @Volatile private var accepted = false
    private var pending: PermissionRequest? = null
    private var permissionDialog = false
    @Volatile private var currentCallId = ""
    @Volatile private var acceptedMedia = ""
    private val allowed = setOf("/child/call/incoming", "/child/call/decide", "/child/call/status", "/child/call/signal", "/child/call/end")
    override fun onResume(){ super.onResume(); foreground = true; CallOverlay.dismiss() }
    override fun onPause(){ foreground = false; super.onPause() }
    @Deprecated("Android invokes this when the user leaves the activity")
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        // Keep an accepted call visible in maintenance or an approved, unlocked session.
        // If PiP is unavailable, onStop still ends capture instead of hiding it.
        if (accepted && !permissionDialog && !DeviceControl.locked(this) &&
            (SessionGate.state(this)=="CHILD_ACTIVE" || DeviceControl.maintenance(this)) &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) {
            try { enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational(16,9)).build()) }
            catch (_: RuntimeException) { }
        }
    }
    override fun onPictureInPictureModeChanged(inPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(inPictureInPictureMode, newConfig)
        if (::browser.isInitialized) browser.evaluateJavascript("document.body.classList.toggle('pip', $inPictureInPictureMode)", null)
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        browser = WebView(this)
        browser.settings.javaScriptEnabled = true
        browser.settings.mediaPlaybackRequiresUserGesture = false
        browser.settings.allowFileAccess = false
        browser.settings.allowContentAccess = false
        browser.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?) = true
        }
        browser.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest) {
                runOnUiThread {
                    val uri=request.origin
                    val legal=uri.scheme=="https" && uri.host=="appassets.androidplatform.net" && accepted
                    val resources=request.resources.toSet()
                    val allowedResources=setOf(PermissionRequest.RESOURCE_AUDIO_CAPTURE,PermissionRequest.RESOURCE_VIDEO_CAPTURE)
                    if(!legal || resources.isEmpty() || !allowedResources.containsAll(resources) || (PermissionRequest.RESOURCE_VIDEO_CAPTURE in resources && acceptedMedia!="video")) { request.deny();return@runOnUiThread }
                    val permissions=resources.map { if(it==PermissionRequest.RESOURCE_AUDIO_CAPTURE) Manifest.permission.RECORD_AUDIO else Manifest.permission.CAMERA }
                    if(permissions.all{checkSelfPermission(it)==PackageManager.PERMISSION_GRANTED}) request.grant(request.resources)
                    else {pending=request;permissionDialog=true;requestPermissions(permissions.toTypedArray(),7401)}
                }
            }
            override fun onPermissionRequestCanceled(request: PermissionRequest) { if(pending===request){pending=null;permissionDialog=false} }
        }
        browser.addJavascriptInterface(Bridge(),"AtlasCall")
        setContentView(browser)
        val html=assets.open("family_call.html").bufferedReader(Charsets.UTF_8).use{it.readText()}
        browser.loadDataWithBaseURL("https://appassets.androidplatform.net/",html,"text/html","UTF-8",null)
    }
    @Deprecated("Android permission callback")
    override fun onRequestPermissionsResult(requestCode:Int, permissions:Array<out String>, grantResults:IntArray){
        super.onRequestPermissionsResult(requestCode,permissions,grantResults)
        if(requestCode!=7401)return
        permissionDialog=false
        val request=pending;pending=null
        if(request!=null){if(accepted && grantResults.isNotEmpty() && grantResults.all{it==PackageManager.PERMISSION_GRANTED})request.grant(request.resources) else request.deny()}
    }
    override fun onStop(){
        super.onStop()
        if(!permissionDialog && ::browser.isInitialized){
            accepted=false
            val ended=currentCallId;currentCallId=""
            if(ended.isNotEmpty())Thread{try{LanClient.call(this,"/child/call/end",JSONObject().put("callId",ended))}catch(_:Exception){}}.start()
            browser.evaluateJavascript("window.atlasEnd(false)",null)
            browser.onPause()
            if(intent.getBooleanExtra(CallNotifier.EXTRA_CALL_TASK,false)) finishAndRemoveTask() else finish()
        }
    }
    override fun onDestroy(){
        accepted=false;pending?.deny();pending=null
        if(::browser.isInitialized){browser.stopLoading();browser.removeJavascriptInterface("AtlasCall");browser.destroy()}
        super.onDestroy()
    }
    inner class Bridge {
        @JavascriptInterface fun closeScreen() {
            runOnUiThread {
                if(isFinishing || isDestroyed) return@runOnUiThread
                val temporary=intent.getBooleanExtra(CallNotifier.EXTRA_CALL_TASK,false)
                // If the approved session ended during the call, restore the
                // controlled Child screen instead of returning to another app.
                if(temporary && (SessionGate.state(this@FamilyCallActivity)!="CHILD_ACTIVE" || DeviceControl.locked(this@FamilyCallActivity))) {
                    startActivity(android.content.Intent(this@FamilyCallActivity,ComposeMainActivity::class.java)
                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP))
                }
                if(temporary) finishAndRemoveTask() else finish()
            }
        }
        @JavascriptInterface fun post(route:String, json:String):String {
            return try {
                require(route in allowed && json.length<=65536)
                val body=JSONObject(json)
                val reply=LanClient.call(this@FamilyCallActivity,route,body)
                // Maintenance may show the incoming screen, but never starts media
                // automatically: the person at the tablet must accept the call.
                if(route=="/child/call/incoming") CallNotifier.requireManualDuringMaintenance(this@FamilyCallActivity,reply)
                if(route=="/child/call/decide" && body.optBoolean("accept",false) && reply.optJSONObject("call")?.optString("state")=="accepted"){
                    acceptedMedia=reply.getJSONObject("call").optString("media");accepted=true;currentCallId=body.optString("callId")
                }
                if(route=="/child/call/end"){accepted=false;currentCallId=""}
                reply.toString()
            } catch(e:Exception){JSONObject().put("error","İstek tamamlanamadı.").toString()}
        }
    }
}
