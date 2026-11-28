package com.atlaskid.app;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.Locale;
public final class Answers {
 private Answers() {}
 public static boolean matches(String type,String expected,String actual) {
  if(expected==null || actual==null || actual.trim().isEmpty()) return false;
  if(type.equals("math")) {
   try { return new BigDecimal(expected.trim().replace(',', '.')).compareTo(new BigDecimal(actual.trim().replace(',', '.')))==0; }
   catch(NumberFormatException error) { return false; }
  }
  return normalize(expected).equals(normalize(actual));
 }
 private static String normalize(String value) {return Normalizer.normalize(value.trim(),Normalizer.Form.NFC).toLowerCase(new Locale("tr","TR")).replaceAll("\\s+"," ");}
}
