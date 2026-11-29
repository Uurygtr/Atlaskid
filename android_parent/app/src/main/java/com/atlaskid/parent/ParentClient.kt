package com.atlaskid.parent

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.net.URL
import java.security.KeyStore
import java.security.MessageDigest
import java.security.cert.X509Certificate
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.X509TrustManager

class ParentClient(private val context:Context){
 private val prefs=context.getSharedPreferences("parent_connection",0)
 private fun key():javax.crypto.SecretKey {
  val store=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
  (store.getKey("atlaskid-parent-token",null) as? javax.crypto.SecretKey)?.let{return it}
  val gen=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore")
  gen.init(KeyGenParameterSpec.Builder("atlaskid-parent-token",KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
  return gen.generateKey()
 }
 private fun saveToken(token:String){val c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key());prefs.edit().putString("token",Base64.encodeToString(c.doFinal(token.toByteArray(Charsets.UTF_8)),Base64.NO_WRAP)).putString("iv",Base64.encodeToString(c.iv,Base64.NO_WRAP)).commit()}
 private fun token():String { val c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,Base64.decode(prefs.getString("iv","")!!,Base64.NO_WRAP)));return String(c.doFinal(Base64.decode(prefs.getString("token","")!!,Base64.NO_WRAP)),Charsets.UTF_8) }
 fun paired()=prefs.contains("token") && prefs.getLong("expires",0)>System.currentTimeMillis()/1000
 fun revoke(){request("/parent/revoke");prefs.edit().clear().commit()}
 private fun hex(b:ByteArray)=b.joinToString(""){"%02x".format(it.toInt() and 255)}
 private fun post(address:String,pin:String,path:String,body:JSONObject,credential:String?=null):JSONObject{
  val base=java.net.URI(address.trimEnd('/'));require(base.scheme=="https" && base.host!=null && base.userInfo==null && base.rawQuery==null && base.rawFragment==null && base.path.isNullOrEmpty() && pin.matches(Regex("[0-9a-f]{64}"))) { "Güvenli adres ve sertifika izi gerekli." }
  val url=URL(base.toString()+path)
  val trust=object:X509TrustManager{
   override fun getAcceptedIssuers()=emptyArray<X509Certificate>()
   override fun checkClientTrusted(chain:Array<out X509Certificate>?,authType:String?){throw java.security.cert.CertificateException()}
   override fun checkServerTrusted(chain:Array<out X509Certificate>?,authType:String?){val cert=chain?.firstOrNull() ?: throw java.security.cert.CertificateException();cert.checkValidity();if(hex(MessageDigest.getInstance("SHA-256").digest(cert.encoded))!=pin)throw java.security.cert.CertificateException("Sertifika eşleşmiyor")}
  }
  val tls=SSLContext.getInstance("TLS").apply{init(null,arrayOf(trust),null)}
  val conn=(url.openConnection() as HttpsURLConnection).apply{sslSocketFactory=tls.socketFactory;hostnameVerifier=javax.net.ssl.HostnameVerifier{_,session->try{hex(MessageDigest.getInstance("SHA-256").digest(session.peerCertificates[0].encoded))==pin}catch(_:Exception){false}};instanceFollowRedirects=false;connectTimeout=5000;readTimeout=5000;requestMethod="POST";doOutput=true;setRequestProperty("Content-Type","application/json");if(credential!=null)setRequestProperty("Authorization","Bearer $credential")}
  try{conn.outputStream.use{it.write(body.toString().toByteArray(Charsets.UTF_8))};if(conn.responseCode!=200)throw IllegalStateException("İstek reddedildi (${conn.responseCode})");return JSONObject(conn.inputStream.bufferedReader().use{it.readText()})}finally{conn.disconnect()}
 }
 fun pair(address:String,fingerprint:String,code:String){val pin=fingerprint.lowercase().replace(":","").trim();val base=address.trim().trimEnd('/');val result=post(base,pin,"/parent/pair",JSONObject().put("code",code.trim().uppercase()));saveToken(result.getString("token"));prefs.edit().putString("address",base).putString("pin",pin).putLong("expires",result.getLong("expiresAt")).commit()}
 fun request(path:String,body:JSONObject=JSONObject()):JSONObject=post(prefs.getString("address","")!!,prefs.getString("pin","")!!,path,body,token())
}
