package com.atlaskid.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.UUID;

/** Private, durable, paged outbox. Rows are deleted only after server acknowledgement. */
public final class EventJournal {
 private static final int BATCH_SIZE=100;
 private static final class Database extends SQLiteOpenHelper {
  Database(Context c){super(c.getApplicationContext(),"event_outbox.db",null,1);}
  @Override public void onCreate(SQLiteDatabase db){db.execSQL("CREATE TABLE outbox (id TEXT PRIMARY KEY, body TEXT NOT NULL)");}
  @Override public void onUpgrade(SQLiteDatabase db,int oldVersion,int newVersion){throw new IllegalStateException("Unexpected outbox schema");}
 }
 private static void migrate(Context c,SQLiteDatabase db)throws Exception{
  android.content.SharedPreferences old=c.getSharedPreferences("events",0);
  if(!old.contains("outbox"))return;
  JSONArray rows=new JSONArray(old.getString("outbox","[]"));
  db.beginTransaction();
  try{
   for(int i=0;i<rows.length();i++){
    JSONObject row=rows.getJSONObject(i);String id=row.getString("id");
    ContentValues values=new ContentValues();values.put("id",id);values.put("body",row.toString());
    db.insertWithOnConflict("outbox",null,values,SQLiteDatabase.CONFLICT_IGNORE);
   }
   db.setTransactionSuccessful();
  }finally{db.endTransaction();}
  // If this fails, retrying is safe because the event ID is unique.
  if(!old.edit().remove("outbox").commit())throw new IllegalStateException("Legacy outbox migration could not be finalized");
 }
 public static synchronized JSONArray pending(Context c){
  JSONArray result=new JSONArray();
  try(Database helper=new Database(c)){
   SQLiteDatabase db=helper.getWritableDatabase();migrate(c,db);
   try(Cursor rows=db.rawQuery("SELECT body FROM outbox ORDER BY rowid LIMIT "+BATCH_SIZE,null)){
    while(rows.moveToNext())result.put(new JSONObject(rows.getString(0)));
   }
  }catch(Exception e){DeviceControl.error(c,e);}
  return result;
 }
 public static synchronized boolean record(Context c,String type,JSONObject payload){return recordAt(c,UUID.randomUUID().toString(),type,System.currentTimeMillis(),payload);}
 public static synchronized boolean recordAt(Context c,String id,String type,long timestamp,JSONObject payload){
  return recordForSession(c,id,type,timestamp,c.getSharedPreferences("child_session",0).getString("session_id",""),payload);
 }
 public static synchronized boolean recordForSession(Context c,String id,String type,long timestamp,String sessionId,JSONObject payload){
  try(Database helper=new Database(c)){
   SQLiteDatabase db=helper.getWritableDatabase();migrate(c,db);
   String version=c.getPackageManager().getPackageInfo(c.getPackageName(),0).versionName;
   JSONObject row=new JSONObject().put("id",id).put("type",type).put("timestamp",timestamp)
    .put("sessionId",sessionId)
    .put("deviceId",c.getSharedPreferences("pair",0).getString("device",""))
    .put("appVersion",version==null?"":version).put("protocolVersion",3)
    .put("verification","DEVICE_REPORTED").put("payload",payload);
   ContentValues values=new ContentValues();values.put("id",id);values.put("body",row.toString());
   return db.insertWithOnConflict("outbox",null,values,SQLiteDatabase.CONFLICT_IGNORE)!=-1 || exists(db,id);
  }catch(Exception e){DeviceControl.error(c,e);return false;}
 }
 private static boolean exists(SQLiteDatabase db,String id){try(Cursor row=db.rawQuery("SELECT 1 FROM outbox WHERE id=?",new String[]{id})){return row.moveToFirst();}}
 public static synchronized void ack(Context c,JSONArray ids){
  if(ids==null)return;
  try(Database helper=new Database(c)){
   SQLiteDatabase db=helper.getWritableDatabase();migrate(c,db);db.beginTransaction();
   try{for(int i=0;i<ids.length();i++){String id=ids.optString(i,"");if(!id.isEmpty())db.delete("outbox","id=?",new String[]{id});}db.setTransactionSuccessful();}finally{db.endTransaction();}
  }catch(Exception e){DeviceControl.error(c,e);}
 }
}
