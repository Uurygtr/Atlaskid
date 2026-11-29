package com.atlaskid.app;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;
import static com.atlaskid.app.ChildStateMachine.State.*;
import static com.atlaskid.app.ChildStateMachine.Event.*;
public class ManagedControlTest {
 @Test public void vpnAuthorizationIsIndependentOfFilteringAndRevocable(){
  assertTrue(VpnSafety.vpnAuthorized(true,Boolean.TRUE,false,false));
  assertTrue(VpnSafety.vpnAuthorized(true,Boolean.TRUE,false,true));
  assertFalse(VpnSafety.vpnAuthorized(true,Boolean.FALSE,false,true));
  assertTrue(VpnSafety.vpnAuthorized(false,null,false,true));
  assertFalse(VpnSafety.vpnAuthorized(false,null,false,false));
 }
 @Test public void dnsOnlyNeverClaimsMandatoryProtectionAndPacketSinkMustBeActive(){
  assertEquals("NOT_REQUIRED",VpnSafety.protectionStatus(false,false,false));
  assertEquals("REQUIRED_INTERNET_PROTECTION_UNAVAILABLE",VpnSafety.protectionStatus(false,true,false));
  assertEquals("REQUIRED_INTERNET_PROTECTION_UNAVAILABLE",VpnSafety.protectionStatus(true,true,false));
  assertEquals("READY",VpnSafety.protectionStatus(true,true,true));
 }
 @Test public void internetFilteringRequiresExplicitBooleanFalseToDisable(){
  assertTrue(PolicyDecisions.webFilteringEnabled(null));
  assertTrue(PolicyDecisions.webFilteringEnabled("false"));
  assertTrue(PolicyDecisions.webFilteringEnabled(Boolean.TRUE));
  assertFalse(PolicyDecisions.webFilteringEnabled(Boolean.FALSE));
 }
 @Test public void protectionFailureDoesNotMasqueradeAsParentPauseOrCancelPendingRequest(){
  assertEquals(APPROVAL_PENDING,ChildStateMachine.next(APPROVAL_PENDING,PROTECTION_FAILURE,true));
  assertEquals(WAITING_FOR_PARENT,ChildStateMachine.next(WAITING_FOR_PARENT,PROTECTION_FAILURE,true));
  assertEquals(PROTECTION_UNAVAILABLE,ChildStateMachine.next(CHILD_ACTIVE,PROTECTION_FAILURE,true));
  assertEquals(SCHEDULE_RESTRICTED,ChildStateMachine.next(CHILD_ACTIVE,SCHEDULE_BLOCK,true));
  assertEquals(APPROVAL_PENDING,ChildStateMachine.next(PROTECTION_UNAVAILABLE,REQUEST,true));
 }
 @Test public void kioskConfirmationWaitsForAndroidAndFailsClosedAtDeadline(){
  assertEquals(KioskEntryConfirmation.State.WAITING,KioskEntryConfirmation.evaluate(false,0));
  assertEquals(KioskEntryConfirmation.State.WAITING,KioskEntryConfirmation.evaluate(false,4999));
  assertEquals(KioskEntryConfirmation.State.CONFIRMED,KioskEntryConfirmation.evaluate(true,200));
  assertEquals(KioskEntryConfirmation.State.TIMED_OUT,KioskEntryConfirmation.evaluate(false,5000));
  assertEquals(KioskEntryConfirmation.State.TIMED_OUT,KioskEntryConfirmation.evaluate(false,-1));
 }
 @Test public void approvedSessionRemainsActiveWhenConnectionDrops(){
  assertEquals(CHILD_ACTIVE,ChildStateMachine.next(CHILD_ACTIVE,OFFLINE,true));
  assertEquals(OFFLINE_LOCKED,ChildStateMachine.next(WAITING_FOR_PARENT,OFFLINE,true));
  assertEquals(TIME_EXPIRED,ChildStateMachine.next(CHILD_ACTIVE,EXPIRE,false));
  assertEquals(WAITING_FOR_PARENT,ChildStateMachine.next(CHILD_ACTIVE,BOOT,true));
 }
 @Test public void recoveryAttemptsRemainingActionsAndReportsAllFailures(){
  RecoverySteps steps=new RecoverySteps();List<String> calls=new ArrayList<>();
  steps.attempt("first",()->{calls.add("first");throw new SecurityException();});
  steps.attempt("second",()->calls.add("second"));
  steps.attempt("third",()->{calls.add("third");throw new IllegalStateException();});
  assertEquals(Arrays.asList("first","second","third"),calls);
  try{steps.requireSuccess();fail();}catch(IllegalStateException expected){
   assertTrue(expected.getMessage().contains("first: SecurityException"));
   assertTrue(expected.getMessage().contains("third: IllegalStateException"));
  }
 }
 @Test public void recoveryReportsSuccessOnlyWhenEveryActionSucceeds(){
  RecoverySteps steps=new RecoverySteps();steps.attempt("first",()->{});steps.requireSuccess();
 }
 @Test public void systemAndRecoveryAppsAreNeverSuspensionTargets(){
  assertFalse(PolicyDecisions.maySuspend(true,false,true));
  assertFalse(PolicyDecisions.maySuspend(false,true,true));
  assertFalse(PolicyDecisions.maySuspend(false,false,false));
  assertTrue(PolicyDecisions.maySuspend(false,false,true));
 }
 @Test public void explicitlyManagedYouTubeDoesNotExemptSafetyApps(){
  assertTrue(PolicyDecisions.maySuspend(true,false,true,"com.google.android.youtube"));
  assertFalse(PolicyDecisions.maySuspend(true,true,true,"com.google.android.youtube"));
  assertFalse(PolicyDecisions.maySuspend(true,false,false,"com.google.android.youtube"));
  assertFalse(PolicyDecisions.maySuspend(true,false,true,"com.android.settings"));
  assertFalse(PolicyDecisions.maySuspend(true,false,true,"com.android.phone"));
  assertFalse(PolicyDecisions.changeSuspension(false,false,false));
  assertTrue(PolicyDecisions.changeSuspension(true,false,false));
  assertTrue(PolicyDecisions.changeSuspension(false,true,true));
 }
 @Test public void suspensionChangesOnlyForExplicitRuleOrOwnedRollback(){
  assertFalse(PolicyDecisions.changeSuspension(false,false,false));
  assertFalse(PolicyDecisions.changeSuspension(false,false,true));
  assertTrue(PolicyDecisions.changeSuspension(true,false,false));
  assertFalse(PolicyDecisions.changeSuspension(true,false,true));
  assertTrue(PolicyDecisions.changeSuspension(false,true,true));
 }
 @Test public void maintenanceDeadlineSurvivesRestartAndClockRollback(){
  long start=1000000L,end=start+15*60000L;
  assertEquals(10*60000L,MaintenanceClock.remaining(start+5*60000L,start,end));
  assertEquals(0,MaintenanceClock.remaining(end,start,end));
  assertEquals(15*60000L,MaintenanceClock.remaining(start-1000,start,end));
  assertEquals(0,MaintenanceClock.remaining(start,0,end));
  assertEquals(0,MaintenanceClock.remaining(start,start,start+31*60000L));
 }
 @Test public void appAllowBlockAndDailyLimit(){
  assertFalse(PolicyDecisions.denies("APP_ALLOW",0,0,false,true));
  assertTrue(PolicyDecisions.denies("APP_BLOCK",0,0,true,true));
  assertTrue(PolicyDecisions.denies("APP_DAILY_LIMIT",0,60000,false,true));
  assertFalse(PolicyDecisions.denies("APP_DAILY_LIMIT",59999,60000,true,true));
  assertTrue(PolicyDecisions.denies("APP_DAILY_LIMIT",60000,60000,true,true));
 }
 @Test public void priorityAndDomainBoundary(){
  assertTrue(PolicyDecisions.rank(100,true)>PolicyDecisions.rank(100,false));
  assertTrue(PolicyDecisions.rank(101,false)>PolicyDecisions.rank(100,true));
  assertTrue(PolicyDecisions.domainMatches("m.example.com","example.com"));
  assertFalse(PolicyDecisions.domainMatches("evil-example.com","example.com"));
  assertFalse(PolicyDecisions.domainMatches("example.com.evil.test","example.com"));
 }
 @Test public void overnightScheduleUsesStartingWeekday(){
  Set<Integer> monday=new HashSet<>(Arrays.asList(1));
  assertTrue(PolicyDecisions.window(21*60,7*60,23*60,1,monday));
  assertTrue(PolicyDecisions.window(21*60,7*60,2*60,2,monday));
  assertFalse(PolicyDecisions.window(21*60,7*60,7*60,2,monday));
  assertFalse(PolicyDecisions.window(21*60,7*60,2*60,1,monday));
  assertTrue(PolicyDecisions.window(0,0,1439,1,monday));
 }
 private static class FakePolicyDriver implements SessionPresentation.Driver {
  final List<String> calls=new ArrayList<>();
  public void applyPolicy(boolean locked){calls.add(locked?"suspend-and-kiosk":"allow-and-release-kiosk");}
  public void showHome(){calls.add("home");}
  public void showKiosk(){calls.add("atlaskid");}
 }
 @Test public void approveReleasesUiWithoutStoppingEngine(){
  FakePolicyDriver d=new FakePolicyDriver();
  ChildStateMachine.State approved=ChildStateMachine.next(APPROVAL_PENDING,APPROVE,true);
  ChildStateMachine.State active=ChildStateMachine.next(approved,ACTIVATE,true);
  SessionPresentation.apply(active.name(),d);
  assertEquals(Arrays.asList("allow-and-release-kiosk","home"),d.calls);
 }
 @Test public void allLockedStatesReturnToAtlasKid(){
  for(ChildStateMachine.State s:ChildStateMachine.State.values())if(s!=CHILD_ACTIVE){
   FakePolicyDriver d=new FakePolicyDriver();SessionPresentation.apply(s.name(),d);
   assertEquals(Arrays.asList("suspend-and-kiosk","atlaskid"),d.calls);
  }
 }
 @Test public void failingPolicyNeverLaunchesHome(){
  FakePolicyDriver d=new FakePolicyDriver(){public void applyPolicy(boolean locked){throw new SecurityException("Missing DO");}};
  try{SessionPresentation.apply("CHILD_ACTIVE",d);fail();}catch(SecurityException expected){}
  assertTrue(d.calls.isEmpty());
 }
 @Test public void rewardCannotUnlockParentLockOrNewBoot(){
  assertEquals(APPROVED,ChildStateMachine.next(REWARD_PENDING,REWARD_APPROVE,true));
  for(ChildStateMachine.State s:new ChildStateMachine.State[]{WAITING_FOR_PARENT,LOCKED_BY_PARENT,PAUSED_BY_PARENT,OFFLINE_LOCKED})assertEquals(s,ChildStateMachine.next(s,REWARD_APPROVE,true));
  assertEquals(WAITING_FOR_PARENT,ChildStateMachine.next(CHILD_ACTIVE,BOOT,true));
  assertEquals(APPROVAL_PENDING,ChildStateMachine.next(WAITING_FOR_PARENT,REQUEST,true));
 }
 @Test public void dnsRejectsMalformedPacket(){
  for(int size=0;size<40;size++)try{new DnsPacket(new byte[100],size);fail();}catch(IllegalArgumentException expected){}
 }
 private byte[] query(){
  byte[] q={0x45,0,0,57,0,0,0,0,64,17,0,0,10,88,0,1,10,88,0,2,0x12,0x34,0,53,0,37,0,0,1,2,1,0,0,1,0,0,0,0,0,0,7,'e','x','a','m','p','l','e',3,'c','o','m',0,0,1,0,1};return q;
 }
 @Test public void dnsBlockReplyPreservesQuestionAndTransaction(){
  byte[] q=query();DnsPacket p=new DnsPacket(q,q.length);assertEquals("example.com",p.domain);
  byte[] reply=p.response(p.error(3));assertEquals(1,reply[28]);assertEquals(2,reply[29]);assertEquals(3,reply[31]&15);
  assertEquals(53,reply[21]&255);assertEquals(0x12,reply[22]&255);assertEquals(0x34,reply[23]&255);
  assertEquals(2,reply[15]);assertEquals(1,reply[19]);
 }
 @Test public void dnsFragmentsAndCompressionRejected(){
  byte[] q=query();q[6]=0x20;
  try{new DnsPacket(q,q.length);fail();}catch(IllegalArgumentException expected){}
  q=query();q[40]=(byte)0xc0;
  try{new DnsPacket(q,q.length);fail();}catch(IllegalArgumentException expected){}
 }
}
