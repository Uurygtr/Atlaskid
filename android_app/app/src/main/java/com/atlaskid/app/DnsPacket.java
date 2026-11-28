package com.atlaskid.app;
import java.util.Arrays;
import java.nio.charset.StandardCharsets;
/** Bounded IPv4/UDP DNS framing. No HTTP/TLS interception. */
public final class DnsPacket {
 public final byte[] packet,query; public final String domain; private final int ip,questionEnd;
 private static int u(byte[] b,int n){return ((b[n]&255)<<8)|(b[n+1]&255);}
 private static void w(byte[] b,int n,int v){b[n]=(byte)(v>>>8);b[n+1]=(byte)v;}
 public DnsPacket(byte[] source,int length){
  if(length<40||(source[0]>>>4&15)!=4||source[9]!=17)throw new IllegalArgumentException("Not IPv4 UDP");
  ip=(source[0]&15)*4;
  if(ip<20||length<ip+20||u(source,2)>length||(u(source,6)&0x3fff)!=0||u(source,ip+2)!=53)throw new IllegalArgumentException("Invalid DNS packet");
  int udp=u(source,ip+4);if(udp<20||ip+udp>length)throw new IllegalArgumentException("Invalid UDP length");
  packet=Arrays.copyOf(source,ip+udp);query=Arrays.copyOfRange(source,ip+8,ip+udp);
  if((query[2]&0xf8)!=0||u(query,4)!=1)throw new IllegalArgumentException("Unsupported DNS question");
  StringBuilder name=new StringBuilder();int n=12;
  while(n<query.length&&query[n]!=0){int size=query[n++]&255;if(size>63||n+size>=query.length)throw new IllegalArgumentException("Invalid label");if(name.length()>0)name.append('.');name.append(new String(query,n,size,StandardCharsets.US_ASCII));n+=size;}
  if(n+5>query.length||name.length()==0||name.length()>253)throw new IllegalArgumentException("Invalid question");
  questionEnd=n+5;
  domain=name.toString().toLowerCase(java.util.Locale.ROOT);
 }
 public byte[] error(int code){byte[] r=Arrays.copyOf(query,questionEnd);r[2]=(byte)0x81;r[3]=(byte)(0x80|code);for(int i=6;i<12;i++)r[i]=0;return r;}
 public byte[] response(byte[] dns){
  if(dns.length<12||dns.length>1400)dns=error(2);
  byte[] r=new byte[20+8+dns.length];r[0]=0x45;r[8]=64;r[9]=17;w(r,2,r.length);
  System.arraycopy(packet,16,r,12,4);System.arraycopy(packet,12,r,16,4);
  w(r,20,53);w(r,22,u(packet,ip));w(r,24,8+dns.length);
  System.arraycopy(dns,0,r,28,dns.length);r[28]=query[0];r[29]=query[1];
  int sum=0;for(int i=0;i<20;i+=2)sum+=u(r,i);while((sum>>>16)!=0)sum=(sum&65535)+(sum>>>16);w(r,10,~sum);
  return r;
 }
}
