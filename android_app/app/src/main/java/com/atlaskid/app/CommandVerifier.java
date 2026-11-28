package com.atlaskid.app;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** Android-free crypto/scope checks so replay cases run as JVM tests. */
public final class CommandVerifier {
 public static boolean authentic(String payload,String signature,String token)throws Exception{
  if(payload==null||signature==null||!signature.matches("[0-9a-f]{64}"))return false;
  Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(token.getBytes(StandardCharsets.UTF_8),"HmacSHA256"));
  byte[] expected=mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)),actual=new byte[32];
  for(int i=0;i<32;i++)actual[i]=(byte)Integer.parseInt(signature.substring(i*2,i*2+2),16);
  return MessageDigest.isEqual(expected,actual);
 }
 public static boolean scoped(String device,String boot,long sequence,long lastSequence,long issued,long expires,long now,String expectedDevice,String expectedBoot){
  return device.equals(expectedDevice)&&boot.equals(expectedBoot)&&sequence>lastSequence&&issued<=now+30000&&expires>=now&&expires>issued&&expires-issued<=60000;
 }
}
