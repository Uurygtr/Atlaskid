package com.atlaskid.app;
import java.util.Set;
/** Deterministic rules; no Android APIs, network, or mutable clock dependencies. */
public final class PolicyDecisions {
 public static boolean webFilteringEnabled(Object value){return !Boolean.FALSE.equals(value);}
 public static boolean maySuspend(boolean system,boolean exempt,boolean launchable){return maySuspend(system,exempt,launchable,"");}
 // YouTube is preinstalled on many tablets but is not an essential system component.
 public static boolean maySuspend(boolean system,boolean exempt,boolean launchable,String pkg){return !exempt&&launchable&&(!system||"com.google.android.youtube".equals(pkg));}
 public static boolean changeSuspension(boolean deny,boolean owned,boolean suspended){return (deny||owned)&&suspended!=deny;}
 public static boolean domainMatches(String host,String rule){return host.equals(rule)||host.endsWith("."+rule);}
 public static int rank(int priority,boolean blocked){return priority*2+(blocked?1:0);}
 public static boolean denies(String type,long used,long limit,boolean usageAccess,boolean inWindow){
  return type.endsWith("BLOCK")||("APP_DAILY_LIMIT".equals(type)&&(!usageAccess||used>=limit))||("APP_TIME_WINDOW".equals(type)&&!inWindow);
 }
 public static boolean window(int from,int until,int current,int day,Set<Integer> days){
  if(from==until)return days.contains(day);
  if(from<until)return days.contains(day)&&current>=from&&current<until;
  return current>=from?days.contains(day):current<until&&days.contains(day==1?7:day-1);
 }
}
