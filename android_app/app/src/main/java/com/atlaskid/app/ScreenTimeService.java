package com.atlaskid.app;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

public final class ScreenTimeService extends Service {
    public static volatile boolean running;
    public static final String ACTION_TIME_EXPIRED = "com.atlaskid.app.TIME_EXPIRED";
    private static final String CHANNEL_ID = "atlaskid_screen_time";
    private static final int NOTIFICATION_ID = 4101;
    private static final long SECOND = 1000L;
    private final java.util.concurrent.ScheduledExecutorService network = java.util.concurrent.Executors.newSingleThreadScheduledExecutor();
    private final java.util.concurrent.ExecutorService realtime=java.util.concurrent.Executors.newSingleThreadExecutor();
    private final java.util.concurrent.ScheduledExecutorService control=java.util.concurrent.Executors.newSingleThreadScheduledExecutor();
    @Override public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        network.shutdownNow();
        realtime.shutdownNow();
        control.shutdownNow();running=false;
        super.onDestroy();
    }
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            SharedPreferences prefs = prefs();
            long before=prefs.getLong("remaining_ms",3600000);
            boolean wasActive="CHILD_ACTIVE".equals(SessionGate.state(ScreenTimeService.this));
            long next=SessionGate.tick(ScreenTimeService.this);
            if(wasActive && next==0)expire(prefs);
            if(prefs.getBoolean("parent_approved",false)){
                for(int minute:new int[]{15,5,1})if(before>minute*60000L && next<=minute*60000L){
                    warn("Son "+minute+" dakika","Ek süre için eğitim veya görev seçebilirsin.");
                }
            }
            handler.postDelayed(this, SECOND);
        }
    };

    private SharedPreferences prefs() { return getSharedPreferences("child_session", MODE_PRIVATE); }

    @Override public void onCreate() {
        super.onCreate();
        SessionGate.ensureBoot(this);
        createChannel();
        startForeground(NOTIFICATION_ID, ongoingNotification());
        running=true;
        control.scheduleWithFixedDelay(()->{try{PolicyRuntime.network(this);PolicyRuntime.enforce(this);DeviceControl.enforce(this);}catch(Exception e){DeviceControl.error(this,e);SessionGate.event(this,ChildStateMachine.Event.FAILURE);}},0,1,java.util.concurrent.TimeUnit.SECONDS);
        realtime.execute(()->{while(!Thread.currentThread().isInterrupted())try{LanClient.awaitEvent(this);}catch(InterruptedException e){Thread.currentThread().interrupt();}catch(Exception e){SessionGate.disconnected(this,e);try{Thread.sleep(3000);}catch(InterruptedException stop){Thread.currentThread().interrupt();}}});
        network.scheduleWithFixedDelay(() -> {
            try { UsageEventCollector.collect(this);LanClient.sync(this); } catch (Exception error) { SessionGate.disconnected(this,error); }
        }, 0, 5, java.util.concurrent.TimeUnit.SECONDS);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        handler.removeCallbacks(ticker);
        handler.post(ticker);
        return START_STICKY;
    }

    @Override public void onTaskRemoved(Intent rootIntent) {
        if (prefs().getBoolean("parent_approved", false)) {
            try {
                Intent restart = new Intent(this, ScreenTimeService.class);
                PendingIntent pending = PendingIntent.getService(this, 4102, restart, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                AlarmManager alarm = (AlarmManager) getSystemService(ALARM_SERVICE);
                if (alarm != null) alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + 2000L, pending);
            } catch (Exception error) { DeviceControl.error(this,error); }
        }
        super.onTaskRemoved(rootIntent);
    }

    private void expire(SharedPreferences prefs) {
        prefs.edit().putLong("remaining_ms", 0L).putBoolean("expired", true).commit();
        SessionGate.event(this,ChildStateMachine.Event.EXPIRE);
        DeviceControl.enforce(this);
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager != null) manager.notify(4103, warningNotification("Süren tamamlandı", "Yeni süre için görevlerini tamamlayabilirsin."));
        sendBroadcast(new Intent(ACTION_TIME_EXPIRED).setPackage(getPackageName()));
        try {
            Intent open = new Intent(this, ComposeMainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(open);
        } catch (Exception error) { DeviceControl.error(this,error); }
        handler.postDelayed(ticker, SECOND);
    }

    private void warn(String title, String message) {
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager != null) manager.notify(NOTIFICATION_ID, warningNotification(title, message));
    }

    private Notification ongoingNotification() {
        Intent open = new Intent(this, ComposeMainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pending = PendingIntent.getActivity(this, 4104, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, CHANNEL_ID).setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle("AtlasKid ekran süresi").setContentText("Ebeveyn bağlantısı ve ekran süresi hizmeti açık.").setOngoing(true).setContentIntent(pending).build();
    }

    private Notification warningNotification(String title, String message) {
        Intent open = new Intent(this, ComposeMainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pending = PendingIntent.getActivity(this, 4105, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, CHANNEL_ID).setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle(title).setContentText(message).setAutoCancel(true).setContentIntent(pending).build();
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "Ekran süresi uyarıları", NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription("AtlasKid süre ve ebeveyn onayı bildirimleri");
            NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (manager != null) manager.createNotificationChannel(channel);
        }
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
