package com.atlaskid.app;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/** Conservative local accounting for the parent's total daily recreational limit. */
public final class DailyScreenLimit {
 private static final ZoneId ZONE=ZoneId.of("Europe/Istanbul");
 private static final long DAY=86400000L, MAX_DRIFT=120000L;
 public static final class Record {
  public final String day; public final long used,wall,elapsed,charged,drift; public final boolean clockProblem;
  Record(String d,long u,long w,long e,long c,boolean problem,long drift){day=d;used=u;wall=w;elapsed=e;charged=c;clockProblem=problem;this.drift=drift;}
 }
 public static String day(long wall){return Instant.ofEpochMilli(wall).atZone(ZONE).toLocalDate().toString();}
 /** Missing historical usage is unknown: exhaust the first day, not the user's data. */
 public static Record advance(String previousDay,long used,long lastWall,long lastElapsed,long wall,long elapsed,long activeDelta,long limit,boolean rebootedWhileActive){
  return advance(previousDay,used,lastWall,lastElapsed,wall,elapsed,activeDelta,limit,rebootedWhileActive,0);
 }
 public static Record advance(String previousDay,long used,long lastWall,long lastElapsed,long wall,long elapsed,long activeDelta,long limit,boolean rebootedWhileActive,long previousDrift){
  limit=Math.max(0,Math.min(DAY,limit)); activeDelta=Math.max(0,activeDelta);
  String today=day(wall);
  if(previousDay==null||previousDay.isEmpty())return new Record(today,DAY,wall,elapsed,0,false,previousDrift);
  try{LocalDate.parse(previousDay);}catch(Exception ex){return new Record(today,DAY,wall,elapsed,0,true,previousDrift);}
  used=Math.max(0,Math.min(DAY,used));
  boolean reboot=elapsed<lastElapsed;
  if(reboot){
   // With no monotonic continuity, do not invent an unobserved new day's budget.
   if(wall<lastWall || !today.equals(previousDay) || rebootedWhileActive)return new Record(today,DAY,wall,elapsed,0,false,previousDrift);
   return new Record(today,used,wall,elapsed,0,false,previousDrift);
  }
  long dw=wall-lastWall,de=elapsed-lastElapsed;
  long drift=previousDrift+(dw-de);
  if(dw<0 || drift>MAX_DRIFT || drift< -MAX_DRIFT || today.compareTo(previousDay)<0)
   return new Record(previousDay,used,lastWall,lastElapsed,0,true,previousDrift);
  if(today.equals(previousDay)){
   long charged=Math.min(activeDelta,Math.max(0,limit-used));
   return new Record(today,Math.min(DAY,used+charged),wall,elapsed,charged,false,drift);
  }
  // Divide an active interval at midnight in Istanbul, never crediting excess from yesterday.
  long boundary=Instant.ofEpochMilli(wall).atZone(ZONE).toLocalDate().atStartOfDay(ZONE).toInstant().toEpochMilli();
  long oldPart=Math.min(activeDelta,Math.max(0,boundary-(wall-activeDelta)));
  long oldCharged=Math.min(oldPart,Math.max(0,limit-used));
  if(oldCharged<oldPart)return new Record(today,0,wall,elapsed,oldCharged,false,drift);
  long newCharged=Math.min(activeDelta-oldPart,limit);
  return new Record(today,newCharged,wall,elapsed,oldCharged+newCharged,false,drift);
 }
 public static long available(Record record,long limit){return record.clockProblem?0:Math.max(0,Math.min(DAY,limit)-record.used);}
 /** A parent may reconcile an unknown-history sentinel once, using recorded session time. */
 public static boolean mayReconcile(String storedDay,long storedUsed,String requestDay,long recordedUsed,long expires,long now,String id,String previousId,boolean active,boolean clockProblem){
  return !active && !clockProblem && storedUsed==DAY && storedDay.equals(day(now)) && storedDay.equals(requestDay)
   && recordedUsed>=0 && recordedUsed<=DAY && expires>=now && expires-now<=600000L
   && id.matches("[0-9a-f]{32}") && !id.equals(previousId);
 }
 private DailyScreenLimit(){}
}
