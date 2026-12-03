package com.wifilab.app;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

public final class WpsPin {

  private WpsPin(){}

  public static char checksum(String p7){
    int sum = 0;
    for (int i = 0; i < p7.length(); i++){
      int d = p7.charAt(i) - '0';
      sum += (i % 2 == 0) ? d * 3 : d;
    }
    return (char) ('0' + (10 - sum % 10) % 10);
  }

  public static String complete(String p7){
    return p7 + checksum(p7);
  }

  private static String pad7(long v){
    String s = Long.toString(v);
    while (s.length() < 7) s = "0" + s;
    return s.substring(s.length() - 7);
  }

  public static List<String> candidates(String bssid, String ssid){
    LinkedHashSet<String> out = new LinkedHashSet<>();
    String up = bssid == null ? "" : bssid.toUpperCase(Locale.US);
    String s = ssid == null ? "" : ssid;
    String sl = s.toLowerCase(Locale.US);

    if (up.startsWith("00:1E:58") || sl.startsWith("d-link")){
      String[] parts = up.split(":");
      if (parts.length == 6){
        try {
          long n = ((Long.parseLong(parts[3], 16) << 16)
                  | (Long.parseLong(parts[4], 16) << 8)
                  | Long.parseLong(parts[5], 16)) % 10_000_000L;
          out.add(complete(pad7(n)));
        } catch (NumberFormatException ignored) {}
      }
    }

    if (sl.startsWith("belkin")){
      String alpha = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ";
      long v = 0;
      for (char c : s.toUpperCase(Locale.US).toCharArray()){
        int i = alpha.indexOf(c);
        if (i >= 0) v = (v + i) * 10;
      }
      out.add(complete(pad7((v / 10) % 10_000_000L)));
    }

    if (s.toUpperCase(Locale.US).matches("^(ARV|HUAWEI|HG|E5573|B315).*")){
      StringBuilder dg = new StringBuilder();
      for (char c : s.toCharArray()) if (Character.isDigit(c)) dg.append(c);
      if (dg.length() >= 7) out.add(complete(dg.substring(dg.length() - 7)));
    }

    out.add("12345670");
    out.add("00000000");
    out.add("11111111");
    out.add("12345678");
    out.add("87654321");
    return new ArrayList<>(out);
  }
}
