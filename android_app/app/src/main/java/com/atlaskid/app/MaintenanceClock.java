package com.atlaskid.app;
/** Reconstruct a bounded, parent-authorized maintenance deadline after reboot. */
public final class MaintenanceClock {
 public static long remaining(long now,long start,long end){
  long duration=end-start;
  if(start<=0 || duration<=0 || duration>30*60000L)return 0;
  // A backwards clock cannot silently terminate authorized maintenance.
  if(now<start)return duration;
  return Math.max(0,end-now);
 }
}
