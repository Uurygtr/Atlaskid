package com.atlaskid.app;
import android.app.*;
import android.content.*;
import android.net.*;
import android.os.*;
import java.io.*;
import java.util.concurrent.*;
import org.json.JSONObject;

/** DNS-only policy preview. Uses the tablet's existing network resolver, never a new DNS provider.
 * Cannot filter browser DoH, direct IPs or cached connections; not a full web firewall. */
public final class DomainControlService extends VpnService {
 public static volatile boolean active;
 public static volatile String mode="";
 private ParcelFileDescriptor tunnel;private Thread reader;
 private final ExecutorService callbacks=Executors.newSingleThreadExecutor();
 private void status(String value){getSharedPreferences("policy",0).edit().putString("web_status",value).apply();}
 @Override public int onStartCommand(Intent intent,int flags,int id){
  NotificationManager nm=getSystemService(NotificationManager.class);
  nm.createNotificationChannel(new NotificationChannel("domain_control","Alan adı denetimi",NotificationManager.IMPORTANCE_LOW));
  startForeground(4202,new Notification.Builder(this,"domain_control").setSmallIcon(android.R.drawable.ic_lock_lock).setContentTitle("AtlasKid VPN").setContentText(PolicyRuntime.webConfigured(this)?"Sistem DNS sorgularına ebeveyn kuralları uygulanıyor.":"Yetki açık; internet filtrelenmiyor.").setOngoing(true).build());
  // Android always starts this single entry point after a restart. Honor the durable parent policy.
  if(getSharedPreferences("child_session",0).getBoolean("internet_block_requested",false)){
   if(!PolicyRuntime.vpnAuthorized(this,true)){stopSelf();return START_NOT_STICKY;}
   try{startForegroundService(new Intent(this,InternetControlService.class));}catch(Exception e){DeviceControl.error(this,e);PolicyRuntime.internetProtectionLost(this,"VPN_SERVICE_START_FAILED");}
   stopSelf();return START_NOT_STICKY;
  }
  boolean filtering=PolicyRuntime.webConfigured(this);
  if(!PolicyRuntime.vpnAuthorized(this,false)){stopSelf();return START_NOT_STICKY;}
  String wanted=filtering?"filter":"idle";
  if(tunnel!=null&&wanted.equals(mode))return START_STICKY;
  if(tunnel!=null){
   ParcelFileDescriptor previous=tunnel;tunnel=null;active=false;instanceReaderAlive=false;mode="";
   if(reader!=null)reader.interrupt();reader=null;
   try{previous.close();}catch(IOException ignored){}
  }
  try{
   if(Build.VERSION.SDK_INT<29)throw new UnsupportedOperationException("DNS denetimi Android 10 gerektirir");
   if(prepare(this)!=null)throw new SecurityException("VPN izni gerekli");
   Builder builder=new Builder().setSession(filtering?"AtlasKid DNS denetimi":"AtlasKid VPN yetkisi").setMtu(1500).addAddress("10.88.0.1",32).addDisallowedApplication(getPackageName()).setBlocking(true);
   if(filtering)builder.addRoute("10.88.0.2",32).addDnsServer("10.88.0.2");
   else {builder.allowFamily(android.system.OsConstants.AF_INET);builder.allowFamily(android.system.OsConstants.AF_INET6);}
   tunnel=builder.establish();
   if(tunnel==null)throw new IOException("VPN kurulamadı");
   ParcelFileDescriptor fd=tunnel;active=true;mode=filtering?"filter":"idle";status(filtering?"DNS_ONLY_ACTIVE":"VPN_AUTHORIZED_IDLE");
   if(!filtering){instanceReaderAlive=true;return START_STICKY;}
   reader=new Thread(()->{if(tunnel!=fd)return;instanceReaderAlive=true;try{read(fd);}finally{if(tunnel==fd){instanceReaderAlive=false;active=false;PolicyRuntime.internetProtectionLost(this,"VPN_READER_STOPPED");}}},"AtlasKidDns");reader.start();
  }catch(Exception e){status("ERROR: "+e.getMessage());DeviceControl.error(this,e);stopSelf();}
  return START_STICKY;
 }
 public static boolean operational(){return active&&instanceReaderAlive;}
 private static volatile boolean instanceReaderAlive;
 private Network network(){
  ConnectivityManager cm=getSystemService(ConnectivityManager.class);
  for(Network n:cm.getAllNetworks()){NetworkCapabilities c=cm.getNetworkCapabilities(n);if(c!=null&&c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)&&c.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)&&c.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))return n;}
  return null;
 }
 @androidx.annotation.RequiresApi(29)
 private static final class ResolverReply implements DnsResolver.Callback<byte[]> {
  private final CompletableFuture<byte[]> answer;
  ResolverReply(CompletableFuture<byte[]> answer){this.answer=answer;}
  public void onAnswer(byte[] value,int rcode){answer.complete(value);}
  public void onError(DnsResolver.DnsException e){answer.completeExceptionally(e);}
 }
 private void read(ParcelFileDescriptor fd){
  if(Build.VERSION.SDK_INT<29)return;
  try(FileInputStream in=new FileInputStream(fd.getFileDescriptor());FileOutputStream out=new FileOutputStream(fd.getFileDescriptor())){
   byte[] buffer=new byte[32767];int size;
   while(!Thread.currentThread().isInterrupted()&&(size=in.read(buffer))>=0){
    DnsPacket p;try{p=new DnsPacket(buffer,size);}catch(IllegalArgumentException ignored){continue;}
    byte[] reply;
    if(PolicyRuntime.blocked(this,p.domain,true,0)){
     reply=p.error(3);EventJournal.record(this,"DOMAIN_BLOCK_ATTEMPT",new JSONObject().put("domain",p.domain));
    }else{
     Network underlying=network();if(underlying==null){out.write(p.response(p.error(2)));continue;}
     CompletableFuture<byte[]> answer=new CompletableFuture<>();CancellationSignal cancel=new CancellationSignal();
     // Explicit non-VPN network avoids recursively resolving through this tunnel.
     DnsResolver.getInstance().rawQuery(underlying,p.query,DnsResolver.FLAG_NO_RETRY,callbacks,cancel,new ResolverReply(answer));
     try{reply=answer.get(3,TimeUnit.SECONDS);}catch(Exception e){reply=p.error(2);}finally{cancel.cancel();}
    }
    out.write(p.response(reply));
   }
  }catch(Exception e){if(tunnel==fd){status("ERROR: "+e.getMessage());stopSelf();}}
 }
 @Override public void onRevoke(){status("PERMISSION_REQUIRED");stopSelf();}
 @Override public void onDestroy(){active=false;instanceReaderAlive=false;mode="";PolicyRuntime.internetProtectionLost(this,"VPN_SERVICE_STOPPED");ParcelFileDescriptor old=tunnel;tunnel=null;if(reader!=null)reader.interrupt();try{if(old!=null)old.close();}catch(IOException ignored){}callbacks.shutdownNow();stopForeground(true);super.onDestroy();}
}
