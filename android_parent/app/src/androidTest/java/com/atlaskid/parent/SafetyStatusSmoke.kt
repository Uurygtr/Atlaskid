package com.atlaskid.parent
import android.app.Instrumentation
import android.os.Bundle
import org.json.JSONObject

/** Explicit test runner using the already paired parent account. */
class SafetyStatusSmoke:Instrumentation(){
 private lateinit var args:Bundle
 override fun onCreate(arguments:Bundle){super.onCreate(arguments);args=arguments;start()}
 override fun onStart(){val out=Bundle();try{
  val suffix=args.getString("suffix").orEmpty();require(suffix.matches(Regex("[a-f0-9]{6}")))
  val client=ParentClient(targetContext);check(client.paired())
  val devices=client.request("/parent/devices").getJSONArray("devices")
  val ids=(0 until devices.length()).map{devices.getJSONObject(it).getString("id")}.filter{it.endsWith(suffix)};check(ids.size==1)
  val body=JSONObject().put("deviceId",ids.single())
  if(args.getString("request")=="yes")client.request("/parent/location/request",body)
  val state=client.request("/parent/location/status",body)
  val fix=state.optJSONObject("location")
  val details=if(fix==null)"no-fix" else "accuracy="+fix.has("accuracy")+" timestamp="+fix.has("timestamp")+" source="+fix.optString("source")+" permission="+fix.optString("permission")
  out.putString("stream","PASS request="+state.optString("request")+" status="+state.optString("status")+" outcome="+state.optString("outcome")+" "+details+"\n");finish(-1,out)
 }catch(e:Throwable){out.putString("stream","FAIL "+e.javaClass.simpleName+": "+e.message+"\n");finish(0,out)}}
}
