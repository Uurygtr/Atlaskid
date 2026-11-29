package com.atlaskid.app;

/** Bound an asynchronous OS confirmation without treating an intermediate NONE as failure. */
public final class KioskEntryConfirmation {
 public enum State { WAITING, CONFIRMED, TIMED_OUT }
 private static final long TIMEOUT_MS=5000;
 private KioskEntryConfirmation(){}
 public static State evaluate(boolean locked,long elapsedMs){
  if(locked)return State.CONFIRMED;
  return elapsedMs>=0&&elapsedMs<TIMEOUT_MS?State.WAITING:State.TIMED_OUT;
 }
}
