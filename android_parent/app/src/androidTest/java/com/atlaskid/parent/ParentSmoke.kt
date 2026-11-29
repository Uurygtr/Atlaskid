package com.atlaskid.parent
import android.app.Instrumentation
import android.os.Bundle
import org.json.JSONObject
import java.util.UUID

/** Explicitly invoked test-only runner; never included in production APK. */
class ParentSmoke:Instrumentation(){
 private lateinit var args:Bundle
 override fun onCreate(arguments:Bundle){super.onCreate(arguments);args=arguments;start()}
 override fun onStart(){val result=Bundle();try{
  val client=ParentClient(targetContext);client.pair(args.getString("address")!!,args.getString("pin")!!,args.getString("code")!!)
  val devices=client.request("/parent/devices").getJSONArray("devices");check(devices.length()>0);val id=devices.getJSONObject(0).getString("id")
  val task=JSONObject().put("id",UUID.randomUUID().toString()).put("title","Test okuma").put("category","okuma").put("minutes",8).put("maxRewardsPerDay",1).put("validation","parent")
  client.request("/parent/task/save",JSONObject().put("deviceId",id).put("task",task))
  val tasks=client.request("/parent/tasks",JSONObject().put("deviceId",id)).getJSONArray("tasks");check((0 until tasks.length()).any{tasks.getJSONObject(it).optString("id")==task.getString("id")})
  check(client.request("/parent/decision",JSONObject().put("deviceId",id).put("approve",true)).getString("status")=="queued")
  result.putString("stream","PASS pinned HTTPS pairing, encrypted token, actual backend status/task/save/approval queue. Test family only.\n");finish(-1,result)
 }catch(e:Throwable){result.putString("stream","FAIL "+e.javaClass.simpleName+": "+e.message+"\n");finish(0,result)}}
}
