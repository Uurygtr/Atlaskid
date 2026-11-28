package com.atlaskid.app;

import android.app.AppOpsManager;
import android.app.usage.UsageStatsManager;
import android.app.usage.UsageStats;
import android.content.Context;
import android.os.Process;
import org.json.*;
import java.time.*;
import java.util.*;

/** Local-day snapshots, replaced rather than added when re-sent. No URLs or content. */
public final class TabletTelemetry {
    private static long lastSample;
    private static JSONObject cached;
    public static boolean allowed(Context c) {
        return c.getSharedPreferences("setup",0).getBoolean("share_usage",false)&&hasUsageAccess(c);
    }
    public static boolean hasUsageAccess(Context c) {
        AppOpsManager ops=(AppOpsManager)c.getSystemService(Context.APP_OPS_SERVICE);
        return ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,Process.myUid(),c.getPackageName())==AppOpsManager.MODE_ALLOWED;
    }
    public static synchronized JSONObject sample(Context c) throws Exception {
        boolean permission=allowed(c);
        long now=System.currentTimeMillis();
        if(permission && cached!=null && now-lastSample<60000) return cached;
        JSONObject result=new JSONObject().put("permission",permission).put("sampled_at",now)
            .put("timezone",ZoneId.systemDefault().getId());
        JSONArray days=new JSONArray();
        if(permission) {
            UsageStatsManager manager=(UsageStatsManager)c.getSystemService(Context.USAGE_STATS_SERVICE);
            LocalDate today=LocalDate.now(); ZoneId zone=ZoneId.systemDefault();
            // Android's usage aggregates are approximate; limit payload and local history.
            for(int offset=0;offset<7;offset++) {
                LocalDate date=today.minusDays(offset);
                long start=date.atStartOfDay(zone).toInstant().toEpochMilli();
                long end=Math.min(now,date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli());
                List<UsageStats> stats=new ArrayList<>(manager.queryAndAggregateUsageStats(start,end).values());
                stats.sort((a,b)->Long.compare(b.getTotalTimeInForeground(),a.getTotalTimeInForeground()));
                JSONArray apps=new JSONArray();
                for(UsageStats row:stats) if(row.getTotalTimeInForeground()>0 && apps.length()<80)
                    apps.put(new JSONObject().put("package",row.getPackageName()).put("foreground_ms",Math.min(86400000L,row.getTotalTimeInForeground())));
                days.put(new JSONObject().put("date",date.toString()).put("apps",apps));
            }
        }
        result.put("days",days); cached=permission?result:null; lastSample=now; return result;
    }
}
