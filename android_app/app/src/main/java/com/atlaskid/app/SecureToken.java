package com.atlaskid.app;
import android.content.Context;
import android.security.keystore.*;
import javax.crypto.*;
import java.security.KeyStore;
import android.util.Base64;
public final class SecureToken {
 public static void save(Context context,String token)throws Exception{
  KeyStore store=KeyStore.getInstance("AndroidKeyStore");store.load(null);
  if(!store.containsAlias("atlaskid-pair")){KeyGenerator gen=KeyGenerator.getInstance("AES","AndroidKeyStore");gen.init(new KeyGenParameterSpec.Builder("atlaskid-pair",KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());gen.generateKey();}
  Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,(javax.crypto.SecretKey)store.getKey("atlaskid-pair",null));byte[] encrypted=cipher.doFinal(token.getBytes("UTF-8"));context.getSharedPreferences("pair",0).edit().putString("token",Base64.encodeToString(encrypted,2)).putString("iv",Base64.encodeToString(cipher.getIV(),2)).commit();
 }
}
