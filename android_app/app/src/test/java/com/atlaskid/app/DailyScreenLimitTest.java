package com.atlaskid.app;
import org.junit.Test;
import static org.junit.Assert.*;
import java.time.Instant;

public class DailyScreenLimitTest {
 private static long t(String s){return Instant.parse(s).toEpochMilli();}
 private static final long MIN=60000L;
 @Test public void unknownHistoryDoesNotGrantTime(){long now=t("2026-11-29T12:00:00Z");var r=DailyScreenLimit.advance("",0,now,1000,now,1000,0,60*MIN,false);assertEquals(0,DailyScreenLimit.available(r,60*MIN));}
 @Test public void tracksSeveralSessionsAndDoesNotCreateTime(){long now=t("2026-11-29T12:00:00Z");var r=DailyScreenLimit.advance("2026-11-29",20*MIN,now,1000,now+10*MIN,1000+10*MIN,10*MIN,60*MIN,false);assertEquals(30*MIN,r.used);assertEquals(30*MIN,DailyScreenLimit.available(r,60*MIN));}
 @Test public void capsUseWhenLimitIsReached(){long now=t("2026-11-29T12:00:00Z");var r=DailyScreenLimit.advance("2026-11-29",59*MIN,now,1000,now+2*MIN,1000+2*MIN,2*MIN,60*MIN,false);assertEquals(MIN,r.charged);assertEquals(0,DailyScreenLimit.available(r,60*MIN));}
 @Test public void limitReductionDoesNotResetUsage(){long now=t("2026-11-29T12:00:00Z");var r=DailyScreenLimit.advance("2026-11-29",40*MIN,now,1000,now,1000,0,30*MIN,false);assertEquals(0,DailyScreenLimit.available(r,30*MIN));}
 @Test public void newIstanbulDayStartsAt2100Utc(){long before=t("2026-11-29T20:59:59Z");var r=DailyScreenLimit.advance("2026-11-29",20*MIN,before,1000,before+2000,3000,2000,60*MIN,false);assertEquals("2026-11-30",r.day);assertEquals(1000,r.used);assertEquals(2000,r.charged);}
 @Test public void exhaustedPreviousDayCannotBridgeMidnight(){long before=t("2026-11-29T20:59:59Z");var r=DailyScreenLimit.advance("2026-11-29",60*MIN,before,1000,before+2000,3000,2000,60*MIN,false);assertEquals(0,r.charged);}
 @Test public void suspiciousClockChangesFailClosed(){long now=t("2026-11-29T12:00:00Z");var r=DailyScreenLimit.advance("2026-11-29",0,now,1000,now+3600000,2000,1000,60*MIN,false);assertTrue(r.clockProblem);assertEquals(0,DailyScreenLimit.available(r,60*MIN));}
 @Test public void offlineRebootSameDayPreservesUsage(){long now=t("2026-11-29T12:00:00Z");var r=DailyScreenLimit.advance("2026-11-29",20*MIN,now,50000,now+5000,1000,0,60*MIN,false);assertEquals(20*MIN,r.used);}
 @Test public void rebootWithUnknownDayFailsClosed(){long now=t("2026-11-29T20:59:59Z");var r=DailyScreenLimit.advance("2026-11-29",0,now,50000,now+5000,1000,0,60*MIN,false);assertEquals(0,DailyScreenLimit.available(r,60*MIN));}
 @Test public void interruptedActiveSessionFailsClosed(){long now=t("2026-11-29T12:00:00Z");var r=DailyScreenLimit.advance("2026-11-29",0,now,50000,now+5000,1000,0,60*MIN,true);assertEquals(0,DailyScreenLimit.available(r,60*MIN));}
 @Test public void repeatedSmallClockJumpsCannotAccumulate(){long now=t("2026-11-29T12:00:00Z");var first=DailyScreenLimit.advance("2026-11-29",0,now,1000,now+61000,2000,0,60*MIN,false,0);assertFalse(first.clockProblem);var second=DailyScreenLimit.advance(first.day,first.used,first.wall,first.elapsed,now+122000,3000,0,60*MIN,false,first.drift);assertFalse(second.clockProblem);var third=DailyScreenLimit.advance(second.day,second.used,second.wall,second.elapsed,now+183000,4000,0,60*MIN,false,second.drift);assertTrue(third.clockProblem);}
}
