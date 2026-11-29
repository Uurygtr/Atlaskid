package com.atlaskid.app;
import android.content.*;
import android.util.Base64;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.cert.X509Certificate;
import javax.net.ssl.*;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import org.json.*;

public final class LanClient {
 private static String hex(byte[] bytes){StringBuilder s=new StringBuilder();for(byte b:bytes)s.append(String.format(java.util.Locale.ROOT,"%02x",b&255));return s.toString();}
 private static JSONObject post(String address,String pin,String route,String token,JSONObject body)throws Exception{
  URL url=new URL(address+route);
  if(!"https".equals(url.getProtocol())||!pin.matches("[a-f0-9]{64}"))throw new Exception("HTTPS adresi ve sertifika izi gerekli.");
  SSLContext tls=SSLContext.getInstance("TLS");
  tls.init(null,new TrustManager[]{new X509TrustManager(){
   public X509Certificate[] getAcceptedIssuers(){return new X509Certificate[0];}
   public void checkClientTrusted(X509Certificate[] c,String a)throws java.security.cert.CertificateException{throw new java.security.cert.CertificateException();}
   public void checkServerTrusted(X509Certificate[] c,String a)throws java.security.cert.CertificateException{
    try{c[0].checkValidity();if(!hex(MessageDigest.getInstance("SHA-256").digest(c[0].getEncoded())).equals(pin))throw new Exception();}
    catch(Exception e){throw new java.security.cert.CertificateException("PC sertifikası eşleşmiyor.");}
   }
  }},null);
  HttpsURLConnection c=(HttpsURLConnection)url.openConnection();c.setSSLSocketFactory(tls.getSocketFactory());
  c.setHostnameVerifier((host,session)->{try{return hex(MessageDigest.getInstance("SHA-256").digest(session.getPeerCertificates()[0].getEncoded())).equals(pin);}catch(Exception e){return false;}});
  c.setInstanceFollowRedirects(false);c.setConnectTimeout(5000);c.setReadTimeout(route.equals("/events")?25000:5000);c.setRequestMethod("POST");c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");
  if(token!=null)c.setRequestProperty("Authorization","Bearer "+token);
  try{
   try(java.io.OutputStream out=c.getOutputStream()){out.write(body.toString().getBytes(StandardCharsets.UTF_8));}
   int status=c.getResponseCode();if(status!=200)throw new Exception("PC isteği reddetti ("+status+"). Eşleştirme kodunu kontrol edin.");
   java.io.ByteArrayOutputStream data=new java.io.ByteArrayOutputStream();
   try(java.io.InputStream in=c.getInputStream()){byte[] b=new byte[1024];int n;while((n=in.read(b))!=-1){data.write(b,0,n);if(data.size()>524288)throw new Exception("Yanıt çok büyük.");}}
   return new JSONObject(data.toString("UTF-8"));
  }finally{c.disconnect();}
 }
 public static void pair(Context c,String address,String fingerprint,String code)throws Exception{
  address=address.trim().replaceAll("/+$","");String pin=fingerprint.trim().toLowerCase(java.util.Locale.ROOT).replace(":","");
  JSONObject reply=post(address,pin,"/pair",null,new JSONObject().put("code",code.trim().toUpperCase(java.util.Locale.ROOT)));
  SecureToken.save(c,reply.getString("token"));c.getSharedPreferences("pair",0).edit().putString("server",address).putString("pin",pin).putString("device",reply.getString("device_id")).commit();
 }
 private static String token(Context c)throws Exception{
  SharedPreferences p=c.getSharedPreferences("pair",0);KeyStore store=KeyStore.getInstance("AndroidKeyStore");store.load(null);
  Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.DECRYPT_MODE,store.getKey("atlaskid-pair",null),new GCMParameterSpec(128,Base64.decode(p.getString("iv",""),2)));
  return new String(cipher.doFinal(Base64.decode(p.getString("token",""),2)),StandardCharsets.UTF_8);
 }
 public static JSONObject call(Context c,String route,JSONObject body)throws Exception{
  if(!java.util.Arrays.asList("/child/call/incoming","/child/call/decide","/child/call/status","/child/call/signal","/child/call/end").contains(route))throw new SecurityException("Invalid call route");
  SharedPreferences pair=c.getSharedPreferences("pair",0),session=c.getSharedPreferences("child_session",0);
  body.put("bootId",session.getString("boot_id",""));
  return post(pair.getString("server",""),pair.getString("pin",""),route,token(c),body);
 }
 public static JSONObject location(Context c,String route,JSONObject body)throws Exception{
  if(!java.util.Arrays.asList("/child/location/incoming","/child/location/decide","/child/location/submit","/child/location/fail").contains(route))throw new SecurityException("Invalid location route");
  SharedPreferences pair=c.getSharedPreferences("pair",0),session=c.getSharedPreferences("child_session",0);
  body.put("bootId",session.getString("boot_id",""));
  return post(pair.getString("server",""),pair.getString("pin",""),route,token(c),body);
 }
 public static JSONObject requestParentRecovery(Context c)throws Exception{
  SharedPreferences p=c.getSharedPreferences("pair",0);
  if(!p.contains("pin"))throw new IllegalStateException("Önce PC ile tablet eşleştirilmeli.");
  return post(p.getString("server",""),p.getString("pin",""),"/tablet/parent-recovery",token(c),new JSONObject().put("request",true));
 }
 public static synchronized void sync(Context c)throws Exception{
  SessionGate.ensureBoot(c);
  SharedPreferences pair=c.getSharedPreferences("pair",0),p=c.getSharedPreferences("child_session",0);if(!pair.contains("pin"))return;
  if("blocked".equals(p.getString("internet_state","")) && !InternetControlService.active)p.edit().putString("internet_state","open").commit();
  JSONObject body=new JSONObject().put("remaining_ms",p.getLong("remaining_ms",3600000)).put("approved",p.getBoolean("parent_approved",false)).put("ack",p.getString("lan_ack",""))
   .put("telemetry",TabletTelemetry.sample(c)).put("protocol",3).put("boot_id",p.getString("boot_id","")).put("state",SessionGate.state(c)).put("capabilities",DeviceControl.capabilities(c)).put("internet_state",p.getString("internet_state","open")).put("vpn_ready",android.net.VpnService.prepare(c)==null).put("vpn_active",DomainControlService.operational()||InternetControlService.active);
  body.put("daily_budget_ms",p.getLong("daily_budget_ms",0));
  if("CHILD_ACTIVE".equals(SessionGate.state(c)))body.put("session_remaining_ms",SessionGate.displayRemaining(c));
  body.put("device_status",DeviceStatus.sample(c));
  if(p.contains("command_result"))body.put("command_result",new JSONObject(p.getString("command_result","{}")));
  body.put("policy_client",true).put("inventory",PolicyRuntime.inventory(c)).put("events",EventJournal.pending(c));
  body.put("app_version",c.getPackageManager().getPackageInfo(c.getPackageName(),0).versionName);
  SharedPreferences setup=c.getSharedPreferences("setup",0);
  body.put("profile_id",setup.getString("profile_id",""));
  if(setup.contains("child_age"))body.put("child_info",new JSONObject().put("name",setup.getString("child_name","")).put("age",setup.getInt("child_age",0)));
  body.put("policy_result",new JSONObject(c.getSharedPreferences("policy",0).getString("result","{}")));
  if(p.getBoolean("unlock_requested",false))body.put("approval_request",SessionGate.request(c));
  String pin=pair.getString("pin","");JSONObject reply;
  try{reply=post(pair.getString("server",""),pin,"/sync",token(c),body);}
  catch(Exception first){String address=discoverServer(pin);if(address==null)throw first;reply=post(address,pin,"/sync",token(c),body);pair.edit().putString("server",address).commit();}
  SessionGate.connected(c);
  CallNotifier.update(c,reply.optJSONObject("incoming_call"));
  LocationNotifier.update(c,reply.optJSONObject("incoming_location"));
  if(reply.has("policy_payload")){
   String policy=reply.getString("policy_payload");
   if(!CommandVerifier.authentic(policy,reply.optString("policy_mac"),token(c)))throw new SecurityException("Policy signature invalid");
   PolicyRuntime.accept(c,new JSONObject(policy));
  }
  EventJournal.ack(c,reply.optJSONArray("event_ack"));
  if(reply.isNull("command_payload")||!reply.has("command_payload"))return;
  String payload=reply.getString("command_payload");
  if(!CommandVerifier.authentic(payload,reply.optString("command_mac"),token(c)))throw new SecurityException("Komut imzası geçersiz.");
  JSONObject command=new JSONObject(payload);
  synchronized(SessionGate.class){
   if(command.getString("id").equals(p.getString("lan_ack","")))return;
   if(!CommandVerifier.scoped(command.optString("deviceId"),command.optString("bootId"),command.optLong("sequence"),p.getLong("command_sequence",0),command.optLong("issuedAt"),command.optLong("expiresAt"),System.currentTimeMillis(),pair.getString("device",""),p.getString("boot_id","")))throw new SecurityException("Komut süresi, sıra numarası veya oturumu geçersiz.");
   String action=command.getString("action");
   JSONObject result=DeviceControl.result("SUCCESS","Komut uygulandı.");
   SharedPreferences.Editor edit=p.edit();
   boolean resumeReward=false;
   switch(action){
    case "parent_request":edit.putBoolean("parent_prompt",true);break;
    case "approve":case "open_device":
     if(!SessionGate.matches(c,command))result=DeviceControl.result("ERROR","Onay eski veya farklı isteğe ait.");
     else try{long limit=command.has("sessionLimitMs")?command.getLong("sessionLimitMs"):0;if(command.has("sessionLimitMs")&&(limit<1||limit>86400000L))throw new IllegalStateException("Geçersiz oturum süresi.");SessionGate.approve(c,command.optString("sessionId",command.getString("requestId")),limit);}catch(IllegalStateException e){result=DeviceControl.result("PERMISSION_REQUIRED",e.getMessage());}break;
    case "reject":
     if(!SessionGate.matches(c,command))result=DeviceControl.result("ERROR","Ret eski veya farklı isteğe ait.");
     else SessionGate.event(c,ChildStateMachine.Event.DENY);break;
    case "unlock_session":
     if(!setup.getString("profile_id","").equals(command.optString("profileId"))||command.optString("sessionId").isEmpty()||command.optString("nonce").isEmpty())result=DeviceControl.result("ERROR","Açma komutu bu çocuk profiline ait değil.");
     else try{SessionGate.approve(c,command.getString("sessionId"));}catch(IllegalStateException e){result=DeviceControl.result("PERMISSION_REQUIRED",e.getMessage());}break;
    case "pause_lock":case "limit_apps":case "screen_lock":case "reboot":case "shutdown":
     result=DeviceControl.execute(c,action);break;
    case "close_tablet":result=DeviceControl.result("UNSUPPORTED","Gerçek shutdown desteklenmiyor. Ekran kilidini kullanın.");break;
    case "gift_minutes":
     long delta=command.getLong("minutes");if(delta<0||delta>1440)throw new SecurityException("Geçersiz süre.");
     edit.putLong("remaining_ms",Math.min(86400000L,p.getLong("remaining_ms",0)+delta*60000L));break;
    case "set_time":
     long minutes=command.getLong("minutes");if(minutes<0||minutes>1440)throw new SecurityException("Geçersiz süre.");
     SessionGate.pause(c);edit.putLong("remaining_ms",minutes*60000L);break;
    case "reward_grant":
     String grant=command.getString("grantId");long reward=command.getLong("minutes");
     if(reward<0||reward>120)throw new SecurityException("Geçersiz ödül.");
     java.util.Set<String> grants=new java.util.HashSet<>(p.getStringSet("applied_grants",java.util.Collections.emptySet()));
     if(!grants.contains(grant)){
      grants.add(grant);edit.putStringSet("applied_grants",grants).putLong("remaining_ms",Math.min(86400000L,p.getLong("remaining_ms",0)+reward*60000L)).putString("education_result","Ödül onaylandı.").remove("active_attempt");
      resumeReward=command.optBoolean("resumeSession",false);
      if(!resumeReward)SessionGate.event(c,ChildStateMachine.Event.REWARD);
      EventJournal.record(c,"REWARD_GRANTED",new JSONObject().put("grantId",grant).put("minutes",reward));
     }break;
    case "cut_internet":
     if(android.net.VpnService.prepare(c)!=null)result=DeviceControl.result("PERMISSION_REQUIRED","VPN izni gerekli.");
     else try{if(!p.edit().putBoolean("internet_block_requested",true).commit())throw new IllegalStateException("İnternet kontrolü kaydedilemedi.");edit.putBoolean("internet_block_requested",true);c.stopService(new Intent(c,DomainControlService.class));c.startForegroundService(new Intent(c,InternetControlService.class));result=DeviceControl.result("SUCCESS","VPN başlatma isteği kabul edildi; uygulanmış durum ayrıca raporlanır.");}catch(Exception e){result=DeviceControl.result("ERROR",e.toString());}break;
    case "restore_internet":c.stopService(new Intent(c,InternetControlService.class));edit.putBoolean("internet_block_requested",false).putString("internet_state","open");break;
    case "education_mode":edit.putBoolean("education_preview",true);break;
    case "open_child_app":
     try{c.startActivity(new Intent(c,ComposeMainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}catch(Exception e){result=DeviceControl.result("ERROR",e.toString());}break;
    default:result=DeviceControl.result("UNSUPPORTED","Bilinmeyen veya eski komut.");
   }
   result.put("id",command.getString("id"));
   edit.putString("command_result",result.toString()).putLong("command_sequence",command.getLong("sequence")).putString("lan_ack",command.getString("id")).commit();
   if("gift_minutes".equals(action)&&command.optLong("minutes",0)>0)EventJournal.recordAt(c,"extension-"+command.getString("id"),"CHILD_ACTIVE".equals(SessionGate.state(c))?"SESSION_EXTENDED":"TIME_GRANTED",System.currentTimeMillis(),new JSONObject().put("minutes",command.getLong("minutes")));
   if(resumeReward)SessionGate.event(c,ChildStateMachine.Event.REWARD_APPROVE);
  }
 }
 public static synchronized JSONObject task(Context c,String route,JSONObject body)throws Exception{
  sync(c);SharedPreferences pair=c.getSharedPreferences("pair",0),p=c.getSharedPreferences("child_session",0);
  body.put("bootId",p.getString("boot_id","")).put("profileId",c.getSharedPreferences("setup",0).getString("profile_id","default"));
  return post(pair.getString("server",""),pair.getString("pin",""),route,token(c),body);
 }
 public static void awaitEvent(Context c)throws Exception{
  SharedPreferences pair=c.getSharedPreferences("pair",0);if(!pair.contains("pin")){Thread.sleep(5000);return;}
  post(pair.getString("server",""),pair.getString("pin",""),"/events",token(c),new JSONObject().put("version",PolicyRuntime.version(c)));
  sync(c);
 }
 private static String discoverServer(String pin){
  try(DatagramSocket socket=new DatagramSocket()){
   socket.setBroadcast(true);socket.setSoTimeout(900);byte[] req="ATLASKID_DISCOVER".getBytes(StandardCharsets.UTF_8);
   socket.send(new DatagramPacket(req,req.length,InetAddress.getByName("255.255.255.255"),8766));
   long until=System.currentTimeMillis()+900;
   while(System.currentTimeMillis()<until){byte[] b=new byte[512];DatagramPacket in=new DatagramPacket(b,b.length);socket.receive(in);JSONObject found=new JSONObject(new String(b,0,in.getLength(),StandardCharsets.UTF_8));if(pin.equals(found.optString("pin")))return "https://"+in.getAddress().getHostAddress()+":8765";}
  }catch(Exception ignored){}return null;
 }
}
