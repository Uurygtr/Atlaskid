package com.atlaskid.app;

/** Android-independent transition rules, also exercised on the JVM in tests. */
public final class ChildStateMachine {
 public enum State { BOOTING, WAITING_FOR_PARENT, APPROVAL_PENDING, APPROVED, CHILD_ACTIVE, TIME_EXPIRED, TASK_MODE, REWARD_PENDING, PAUSED_BY_PARENT, LOCKED_BY_PARENT, OFFLINE_LOCKED, PROTECTION_UNAVAILABLE, SCHEDULE_RESTRICTED, ERROR }
 public enum Event { BOOT, REQUEST, APPROVE, DENY, ACTIVATE, EXPIRE, TASK, SUBMIT, REWARD, REWARD_APPROVE, PAUSE, LOCK, OFFLINE, CONNECT, PROTECTION_FAILURE, SCHEDULE_BLOCK, FAILURE }
 public static State next(State s,Event e,boolean hasTime){
  switch(e){
   case BOOT:return State.WAITING_FOR_PARENT;
   case PAUSE:return State.PAUSED_BY_PARENT;
   // Protection failures do not erase an outstanding request. An active
   // session is restricted without attributing the decision to a parent.
   case PROTECTION_FAILURE:return s==State.CHILD_ACTIVE?State.PROTECTION_UNAVAILABLE:s;
   case SCHEDULE_BLOCK:return s==State.CHILD_ACTIVE?State.SCHEDULE_RESTRICTED:s;
   case LOCK:return State.LOCKED_BY_PARENT;
   // A previously approved session keeps its existing time budget offline.
   // A new session still requires a parent connection and authorization.
   case OFFLINE:return s==State.CHILD_ACTIVE?State.CHILD_ACTIVE:State.OFFLINE_LOCKED;
   case FAILURE:return State.ERROR;
   case EXPIRE:return State.TIME_EXPIRED;
   case REQUEST:return s==State.CHILD_ACTIVE?s:State.APPROVAL_PENDING;
   case APPROVE:return hasTime?State.APPROVED:State.TIME_EXPIRED;
   case ACTIVATE:return s==State.APPROVED&&hasTime?State.CHILD_ACTIVE:s;
   case DENY:return State.WAITING_FOR_PARENT;
   case TASK:return s==State.TIME_EXPIRED||s==State.WAITING_FOR_PARENT?State.TASK_MODE:s;
   case SUBMIT:return s==State.TASK_MODE?State.REWARD_PENDING:s;
   case REWARD:return s==State.LOCKED_BY_PARENT||s==State.PAUSED_BY_PARENT||s==State.OFFLINE_LOCKED?s:State.WAITING_FOR_PARENT; // Reward is never an implicit unlock.
   case REWARD_APPROVE:return hasTime&&(s==State.TIME_EXPIRED||s==State.TASK_MODE||s==State.REWARD_PENDING)?State.APPROVED:s;
   case CONNECT:return s==State.OFFLINE_LOCKED?State.WAITING_FOR_PARENT:s;
   default:return s;
  }
 }
}
