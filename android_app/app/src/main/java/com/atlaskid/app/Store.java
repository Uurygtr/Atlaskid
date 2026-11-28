package com.atlaskid.app;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import org.json.*;
import java.util.*;
public class Store extends SQLiteOpenHelper {
 public Store(Context context){super(context,"atlaskid.db",null,1);}
 public void onCreate(SQLiteDatabase db){
  db.execSQL("CREATE TABLE tasks(id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT NOT NULL,reward INTEGER NOT NULL,questions TEXT NOT NULL,active INTEGER NOT NULL DEFAULT 1)");
  db.execSQL("CREATE TABLE requests(id INTEGER PRIMARY KEY AUTOINCREMENT,task_id INTEGER NOT NULL,day TEXT NOT NULL,status TEXT NOT NULL,UNIQUE(task_id,day))");
  db.execSQL("CREATE TABLE awards(request_id INTEGER PRIMARY KEY,seconds INTEGER NOT NULL)");
  db.execSQL("CREATE TABLE messages(id INTEGER PRIMARY KEY AUTOINCREMENT,body TEXT NOT NULL)");
 }
 public void onUpgrade(SQLiteDatabase db,int oldVersion,int newVersion){throw new IllegalStateException("Migration required");}
 public long add(String title,int reward,JSONArray questions){
  if(title.trim().isEmpty()||reward<1||reward>120)throw new IllegalArgumentException("Ad ve 1–120 dakika ödül gerekli.");
  android.content.ContentValues row=new android.content.ContentValues();row.put("title",title.trim());row.put("reward",reward);row.put("questions",questions.toString());
  return getWritableDatabase().insertOrThrow("tasks",null,row);
 }
 public List<JSONObject> tasks(){
  List<JSONObject> result=new ArrayList<>();
  try(Cursor c=getReadableDatabase().rawQuery("SELECT id,title,reward,questions FROM tasks WHERE active=1 ORDER BY id DESC",null)){
   while(c.moveToNext()){try{result.add(new JSONObject().put("id",c.getLong(0)).put("title",c.getString(1)).put("reward",c.getInt(2)).put("questions",new JSONArray(c.getString(3))));}catch(JSONException e){throw new IllegalStateException(e);}}
  }return result;
 }
 public void archive(long id){getWritableDatabase().execSQL("UPDATE tasks SET active=0 WHERE id=?",new Object[]{id});}
 public void submit(long task,boolean solved){
  String day=new java.text.SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date());
  SQLiteDatabase db=getWritableDatabase();db.beginTransaction();
  try{
   try(Cursor c=db.rawQuery("SELECT reward,questions FROM tasks WHERE id=? AND active=1",new String[]{""+task})){
    if(!c.moveToFirst())throw new IllegalArgumentException("Görev artık etkin değil.");
    if(!c.getString(1).equals("[]")&&!solved)throw new IllegalArgumentException("Test tamamlanmadı.");
   }
   db.execSQL("INSERT INTO requests(task_id,day,status) VALUES(?,?,?)",new Object[]{task,day,"pending"});
   db.setTransactionSuccessful();
  }finally{db.endTransaction();}
 }
 public Cursor requests(){return getReadableDatabase().rawQuery("SELECT r.id,t.title,t.reward FROM requests r JOIN tasks t ON t.id=r.task_id WHERE r.status='pending'",null);}
 public void decide(long request,boolean approved){
  SQLiteDatabase db=getWritableDatabase();db.beginTransaction();
  try(Cursor c=db.rawQuery("SELECT t.reward,t.title FROM requests r JOIN tasks t ON t.id=r.task_id WHERE r.id=? AND r.status='pending'",new String[]{""+request})){
   if(!c.moveToFirst())throw new IllegalArgumentException("Talep daha önce sonuçlandırıldı.");
   if(approved)db.execSQL("INSERT INTO awards(request_id,seconds) VALUES(?,?)",new Object[]{request,c.getInt(0)*60});
   db.execSQL("UPDATE requests SET status=? WHERE id=?",new Object[]{approved?"approved":"rejected",request});
   db.execSQL("INSERT INTO messages(body) VALUES(?)",new Object[]{c.getString(1)+(approved?" onaylandı. +"+c.getInt(0)+" dakika ödül kaydedildi.":" henüz onaylanmadı. Ebeveyninle konuşabilirsin.")});
   db.setTransactionSuccessful();
  }finally{db.endTransaction();}
 }
 public long awarded(){try(Cursor c=getReadableDatabase().rawQuery("SELECT COALESCE(SUM(seconds),0) FROM awards",null)){c.moveToFirst();return c.getLong(0);}}
 public List<String> messages(){List<String> result=new ArrayList<>();try(Cursor c=getReadableDatabase().rawQuery("SELECT body FROM messages ORDER BY id DESC LIMIT 30",null)){while(c.moveToNext())result.add(c.getString(0));}return result;}
}
