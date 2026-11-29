package com.atlaskid.app;
import android.app.Instrumentation;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.database.DatabaseErrorHandler;
import android.database.sqlite.SQLiteDatabase;
import android.os.Build;
import android.os.Bundle;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.UUID;

/** Test only on an unpaired, unmanaged emulator; never writes to a real family. */
public final class EventOutboxSmokeTest extends Instrumentation {
 private static final class FixtureContext extends ContextWrapper {
  final String prefix="outbox-test-"+UUID.randomUUID()+"-";
  FixtureContext(Context base){super(base);}
  @Override public Context getApplicationContext(){return this;}
  @Override public SharedPreferences getSharedPreferences(String name,int mode){return super.getSharedPreferences(prefix+name,mode);}
  @Override public java.io.File getDatabasePath(String name){return super.getDatabasePath(prefix+name);}
  @Override public SQLiteDatabase openOrCreateDatabase(String name,int mode,SQLiteDatabase.CursorFactory factory){return super.openOrCreateDatabase(prefix+name,mode,factory);}
  @Override public SQLiteDatabase openOrCreateDatabase(String name,int mode,SQLiteDatabase.CursorFactory factory,DatabaseErrorHandler handler){return super.openOrCreateDatabase(prefix+name,mode,factory,handler);}
  void cleanup(){getBaseContext().deleteDatabase(prefix+"event_outbox.db");for(String name:new String[]{"events","child_session","pair","control"})getBaseContext().deleteSharedPreferences(prefix+name);}
 }
 @Override public void onCreate(Bundle args){super.onCreate(args);start();}
 @Override public void onStart(){
  Bundle result=new Bundle();FixtureContext c=new FixtureContext(getTargetContext());JSONArray cleanup=new JSONArray();Throwable failure=null;
  try{
   if(!(Build.FINGERPRINT.contains("generic")||Build.HARDWARE.contains("ranchu")))throw new SecurityException("Emulator required");
   if(c.getSharedPreferences("pair",0).contains("pin"))throw new IllegalStateException("Fixture unexpectedly paired");
   if(DeviceControl.managed(c))throw new IllegalStateException("Fixture unexpectedly managed");
   int initial=EventJournal.pending(c).length();if(initial!=0)throw new IllegalStateException("Fixture outbox not empty: "+initial);
   String prefix="fixture-"+UUID.randomUUID();long now=System.currentTimeMillis();
   String old=prefix+"-legacy";cleanup.put(old);
   JSONArray legacy=new JSONArray().put(new JSONObject().put("id",old).put("type","STATE_CHANGED").put("timestamp",now).put("sessionId","").put("payload",new JSONObject()));
   if(!c.getSharedPreferences("events",0).edit().putString("outbox",legacy.toString()).commit())throw new AssertionError("Legacy setup failed");
   for(int i=0;i<105;i++){
    String id=prefix+"-"+i;cleanup.put(id);
    if(!EventJournal.recordAt(c,id,"SESSION_STARTED",now,new JSONObject()))throw new AssertionError("Record failed "+i);
   }
   if(!EventJournal.recordAt(c,prefix+"-0","SESSION_STARTED",now,new JSONObject()))throw new AssertionError("Idempotent retry failed");
   JSONArray first=EventJournal.pending(c);if(first.length()!=100||!old.equals(first.getJSONObject(0).getString("id")))throw new AssertionError("First page or migration incorrect");
   JSONObject firstNew=first.getJSONObject(1);if(!"DEVICE_REPORTED".equals(firstNew.getString("verification"))||firstNew.getInt("protocolVersion")!=3||firstNew.getString("appVersion").isEmpty())throw new AssertionError("Metadata missing");
   JSONArray ack=new JSONArray();for(int i=0;i<first.length();i++)ack.put(first.getJSONObject(i).getString("id"));EventJournal.ack(c,ack);
   JSONArray next=EventJournal.pending(c);if(next.length()!=6)throw new AssertionError("Second page incorrect: "+next.length());
   EventJournal.ack(c,ack);if(EventJournal.pending(c).length()!=6)throw new AssertionError("Stale ack removed unsent rows");
   EventJournal.ack(c,cleanup);if(EventJournal.pending(c).length()!=0)throw new AssertionError("Cleanup incomplete");
   c.getSharedPreferences("child_session",0).edit().putString("state","APPROVAL_PENDING").putString("session_id",prefix+"-session").putLong("remaining_ms",60000).commit();
   SessionGate.event(c,ChildStateMachine.Event.APPROVE);SessionGate.event(c,ChildStateMachine.Event.EXPIRE);SessionGate.event(c,ChildStateMachine.Event.EXPIRE);
   JSONArray lifecycle=EventJournal.pending(c);int starts=0,ends=0,expires=0;
   for(int i=0;i<lifecycle.length();i++){JSONObject row=lifecycle.getJSONObject(i);cleanup.put(row.getString("id"));
    if(!row.getString("sessionId").equals(prefix+"-session"))throw new AssertionError("Session attribution incorrect");
    switch(row.getString("type")){case "SESSION_STARTED":starts++;break;case "SESSION_ENDED":ends++;break;case "SESSION_EXPIRED":expires++;break;}
   }
   if(starts!=1||ends!=1||expires!=1)throw new AssertionError("Lifecycle events missing or duplicated");
   EventJournal.ack(c,cleanup);
   c.getSharedPreferences("child_session",0).edit().putString("maintenance_event_id",prefix+"-maintenance").putLong("maintenance_until",0).commit();
   DeviceControl.enforce(c);DeviceControl.enforce(c);
   JSONArray maintenance=EventJournal.pending(c);
   if(maintenance.length()!=1||!"MAINTENANCE_ENDED".equals(maintenance.getJSONObject(0).getString("type")))throw new AssertionError("Maintenance expiry event missing or duplicated");
   cleanup.put(maintenance.getJSONObject(0).getString("id"));EventJournal.ack(c,cleanup);
  }catch(Throwable t){failure=t;try{EventJournal.ack(c,cleanup);}catch(Exception ignored){}}
  c.cleanup();
  result.putString("stream",failure==null?"PASS: legacy migration, durable pagination, metadata, idempotence, scoped acknowledgement and session lifecycle.\n":"FAIL: "+failure+"\n");
  finish(failure==null?-1:0,result);
 }
}
