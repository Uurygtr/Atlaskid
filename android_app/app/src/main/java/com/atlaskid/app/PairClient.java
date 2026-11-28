package com.atlaskid.app;
import android.content.Context;
import javax.net.ssl.HttpsURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;
public final class PairClient {
 public static String pair(Context context,String address,String code)throws Exception{
  URL url=new URL(address.replaceAll("/+$","")+"/pair");if(!url.getProtocol().equals("https"))throw new Exception("HTTPS zorunlu");
  HttpsURLConnection connection=(HttpsURLConnection)url.openConnection();connection.setInstanceFollowRedirects(false);connection.setConnectTimeout(10000);connection.setReadTimeout(10000);connection.setRequestMethod("POST");connection.setDoOutput(true);connection.setRequestProperty("Content-Type","application/json");
  try{byte[] payload=new JSONObject().put("code",code).toString().getBytes(StandardCharsets.UTF_8);try(java.io.OutputStream out=connection.getOutputStream()){out.write(payload);}if(connection.getResponseCode()!=200)throw new Exception("Kod geçersiz, kullanılmış veya süresi dolmuş");java.io.ByteArrayOutputStream data=new java.io.ByteArrayOutputStream();try(java.io.InputStream in=connection.getInputStream()){byte[] buffer=new byte[1024];int count;while((count=in.read(buffer))!=-1){data.write(buffer,0,count);if(data.size()>16384)throw new Exception("Geçersiz yanıt");}}JSONObject reply=new JSONObject(data.toString("UTF-8"));SecureToken.save(context,reply.getString("token"));context.getSharedPreferences("pair",0).edit().putString("server",address).putString("device",reply.getString("device_id")).commit();return "Cihaz HTTPS hizmetiyle eşleştirildi. Uzaktan komut aktarımı bu pilotta henüz etkin değil.";}finally{connection.disconnect();}
 }
}
