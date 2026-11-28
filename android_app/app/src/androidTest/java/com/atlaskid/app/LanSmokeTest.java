package com.atlaskid.app;

import android.app.Instrumentation;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import java.util.Map;

/** Device-side integration test, installed separately from the production APK. */
public class LanSmokeTest extends Instrumentation {
    private Bundle args;
    @Override public void onCreate(Bundle arguments) { args = arguments; start(); }
    private static void restore(SharedPreferences prefs, Map<String, ?> values) {
        SharedPreferences.Editor e = prefs.edit().clear();
        for (Map.Entry<String, ?> v : values.entrySet()) {
            Object x = v.getValue();
            if (x instanceof String) e.putString(v.getKey(), (String)x);
            else if (x instanceof Long) e.putLong(v.getKey(), (Long)x);
            else if (x instanceof Integer) e.putInt(v.getKey(), (Integer)x);
            else if (x instanceof Boolean) e.putBoolean(v.getKey(), (Boolean)x);
            else if (x instanceof Float) e.putFloat(v.getKey(), (Float)x);
        }
        e.commit();
    }
    private static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
    @Override public void onStart() {
        Context c = getTargetContext();
        if ("true".equals(args.getString("pairOnly"))) {
            Bundle result = new Bundle();
            try {
                LanClient.pair(c,args.getString("address"),args.getString("pin"),args.getString("code"));
                LanClient.sync(c);
                result.putString("stream","PAIRED\n"); finish(-1,result);
            } catch(Exception e) { result.putString("stream",e.toString()); finish(0,result); }
            return;
        }
        SharedPreferences pair = c.getSharedPreferences("pair", 0), session = c.getSharedPreferences("child_session", 0);
        Map<String, ?> oldPair = pair.getAll(), oldSession = session.getAll();
        Bundle result = new Bundle();
        int status = 0;
        try {
            session.edit().clear().putLong("remaining_ms",120000L).commit();
            boolean blocked = false;
            try { LanClient.pair(c,args.getString("address"), "0".repeat(64), args.getString("code")); }
            catch(Exception expected) { blocked = true; }
            check(blocked, "Wrong certificate accepted");
            LanClient.pair(c,args.getString("address"),args.getString("pin"),args.getString("code"));
            blocked = false;
            try { LanClient.pair(c,args.getString("address"),args.getString("pin"),args.getString("code")); }
            catch(Exception expected) { blocked = true; }
            check(blocked, "Pairing code reused");
            LanClient.sync(c);
            check(!session.getBoolean("parent_approved",false),"Started without approval");
            for (int i=0;i<2;i++) {
                session.edit().putBoolean("unlock_requested",true).commit();
                LanClient.sync(c);
                check(!session.getBoolean("unlock_requested",true),"Request not resolved");
                check(session.getBoolean("parent_approved",false)==(i==1),"Wrong decision");
                check(session.getLong("remaining_ms",0)==120000L,"Approval reset time");
                LanClient.sync(c);
            }
            result.putString("stream","PASS: pin, pairing, single-use code, request, rejection, approval, acknowledgement, time preservation\n");
            status = -1;
        } catch(Throwable e) { result.putString("stream","FAIL: "+e.toString()+"\n"); }
        finally { restore(pair,oldPair); restore(session,oldSession); }
        finish(status,result);
    }
}
