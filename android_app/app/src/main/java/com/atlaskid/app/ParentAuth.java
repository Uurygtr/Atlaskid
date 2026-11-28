package com.atlaskid.app;
import android.content.*;
import java.security.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import android.util.Base64;
public class ParentAuth {
 private final android.content.SharedPreferences prefs;
 public ParentAuth(Context c){prefs=c.getSharedPreferences("auth",0);}
 public boolean configured(){return prefs.contains("hash");}
 private byte[] hash(String password,byte[] salt)throws Exception{return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(new PBEKeySpec(password.toCharArray(),salt,210000,256)).getEncoded();}
 public void setup(String password)throws Exception{if(password.length()<8)throw new IllegalArgumentException("En az 8 karakter gerekli.");byte[] salt=new byte[16];new SecureRandom().nextBytes(salt);prefs.edit().putString("salt",Base64.encodeToString(salt,2)).putString("hash",Base64.encodeToString(hash(password,salt),2)).commit();}
 public synchronized boolean verify(String password)throws Exception{
 long now=System.currentTimeMillis();if(now<prefs.getLong("retry_after",0))throw new IllegalArgumentException("Çok fazla deneme. Bir dakika bekleyin.");
 boolean ok=MessageDigest.isEqual(Base64.decode(prefs.getString("hash",""),2),hash(password,Base64.decode(prefs.getString("salt",""),2)));
 int failures=ok?0:prefs.getInt("failures",0)+1;prefs.edit().putInt("failures",failures).putLong("retry_after",failures>=5?now+60000:0).commit();return ok;
}
}
