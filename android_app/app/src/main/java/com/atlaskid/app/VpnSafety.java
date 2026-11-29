package com.atlaskid.app;

/** The DNS-only implementation is not a complete mandatory internet firewall. */
public final class VpnSafety {
 public static boolean vpnAuthorized(boolean hasPreference,Object value,boolean internetBlocked,boolean webRequired){
  return hasPreference?Boolean.TRUE.equals(value):(internetBlocked||webRequired);
 }
 public static String protectionStatus(boolean internetBlocked,boolean webRequired,boolean packetSinkActive){
  if(internetBlocked)return packetSinkActive?"READY":"REQUIRED_INTERNET_PROTECTION_UNAVAILABLE";
  if(webRequired)return "REQUIRED_INTERNET_PROTECTION_UNAVAILABLE";
  return "NOT_REQUIRED";
 }
 private VpnSafety(){}
}
