package com.atlaskid.app;

import android.app.*;
import android.content.*;
import android.net.VpnService;
import android.os.ParcelFileDescriptor;
import java.io.FileInputStream;

/** Explicitly consented local packet sink. AtlasKid alone bypasses it for PC commands. */
public final class InternetControlService extends VpnService {
    public static volatile boolean active;
    private ParcelFileDescriptor tunnel;
    private Thread reader;
    private void state(String value) { getSharedPreferences("child_session",0).edit().putString("internet_state",value).apply(); }
    @Override public int onStartCommand(Intent intent,int flags,int id) {
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("internet_control","İnternet kontrolü",NotificationManager.IMPORTANCE_LOW));
        PendingIntent open=PendingIntent.getActivity(this,4201,new Intent(this,ComposeMainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        startForeground(4201,new Notification.Builder(this,"internet_control").setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle("AtlasKid internet molası").setContentText("Diğer uygulamaların interneti engelleniyor. Ebeveyn bağlantısı açık.").setContentIntent(open).setOngoing(true).build());
        if(!getSharedPreferences("child_session",0).getBoolean("internet_block_requested",false)) {stopSelf();return START_NOT_STICKY;}
        if(tunnel!=null) return START_STICKY;
        try {
            if(prepare(this)!=null) throw new IllegalStateException("VPN izni gerekli");
            tunnel=new Builder().setSession("AtlasKid internet molası").setMtu(1500)
                .addAddress("10.87.0.1",32).addAddress("fd87::1",128)
                .addRoute("0.0.0.0",0).addRoute("::",0).addDnsServer("10.87.0.2")
                .addDisallowedApplication(getPackageName()).setBlocking(true).establish();
            if(tunnel==null) throw new IllegalStateException("VPN kurulamadı");
            final ParcelFileDescriptor descriptor=tunnel;
            active=true; state("blocked");
            reader=new Thread(()->{
                try(FileInputStream in=new FileInputStream(descriptor.getFileDescriptor())) {
                    byte[] packet=new byte[32767];
                    while(!Thread.currentThread().isInterrupted() && in.read(packet)>=0) { /* Drop locally, never log packets. */ }
                } catch(Exception ignored) { }
                if(tunnel==descriptor) {state("error"); stopSelf();}
            },"AtlasKidInternetBlock"); reader.start();
        } catch(Exception e) {state("error");stopSelf();}
        return START_STICKY;
    }
    @Override public void onRevoke() { state("revoked"); stopSelf(); }
    @Override public void onDestroy() {
        active=false;
        PolicyRuntime.internetProtectionLost(this,"VPN_SERVICE_STOPPED");
        ParcelFileDescriptor old=tunnel; tunnel=null;
        if(reader!=null) reader.interrupt();
        try {if(old!=null)old.close();}catch(Exception ignored){}
        if("blocked".equals(getSharedPreferences("child_session",0).getString("internet_state","")))state("open");
        stopForeground(true);super.onDestroy();
    }
}
