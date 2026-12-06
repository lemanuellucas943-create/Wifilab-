package com.wifilab.app;

import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.util.concurrent.TimeUnit;
import rikka.shizuku.Shizuku;

public final class ShizukuHelper {

  public interface Callback { void onResult(boolean granted); }

  public static final int REQ = 4001;
  private static Callback pending;
  private static boolean installed;

  private static volatile int rootState = 0; // 0 desconhecido, 1 nao, 2 sim

  private static final Shizuku.OnRequestPermissionResultListener LISTENER =
    (requestCode, grantResult) -> {
      boolean ok = grantResult == PackageManager.PERMISSION_GRANTED;
      Callback cb = pending;
      pending = null;
      if (cb != null) new Handler(Looper.getMainLooper()).post(() -> cb.onResult(ok));
    };

  private ShizukuHelper(){}

  public static synchronized void install(){
    if (installed) return;
    try { Shizuku.addRequestPermissionResultListener(LISTENER); installed = true; }
    catch (Throwable ignored) {}
    new Thread(ShizukuHelper::hasRoot).start();
  }

  public static synchronized void uninstall(){
    if (!installed) return;
    try { Shizuku.removeRequestPermissionResultListener(LISTENER); }
    catch (Throwable ignored) {}
    installed = false;
  }

  public static boolean hasRoot(){
    int s = rootState;
    if (s != 0) return s == 2;
    boolean ok = false;
    try {
      Process p = Runtime.getRuntime().exec(new String[]{ "su", "-c", "id" });
      StringBuilder sb = new StringBuilder();
      Thread t = pump(p.getInputStream(), sb);
      t.join(8000);
      try { p.destroy(); } catch (Throwable ignored) {}
      ok = sb.toString().contains("uid=0");
    } catch (Throwable ignored) {}
    rootState = ok ? 2 : 1;
    return ok;
  }

  public static boolean running(){
    try { return Shizuku.pingBinder(); } catch (Throwable t) { return false; }
  }

  public static boolean granted(){
    if (hasRoot()) return true;
    try {
      return running() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
    } catch (Throwable t) { return false; }
  }

  public static void request(Callback cb){
    pending = cb;
    try { Shizuku.requestPermission(REQ); }
    catch (Throwable t) { pending = null; cb.onResult(false); }
  }

  public static final class R {
    public final int code; public final String out; public final String err;
    R(int c, String o, String e){ code = c; out = o; err = e; }
    public boolean ok(){ return code == 0; }
    public String text(){ return out.trim().isEmpty() ? err.trim() : out.trim(); }
  }

  private static Process spawn(String[] cmd) throws Exception {
    Method m = Shizuku.class.getDeclaredMethod(
      "newProcess", String[].class, String[].class, String.class);
    m.setAccessible(true);
    return (Process) m.invoke(null, new Object[]{ cmd, null, null });
  }

  private static Thread pump(InputStream in, StringBuilder sb){
    Thread t = new Thread(() -> {
      try (BufferedReader br = new BufferedReader(new InputStreamReader(in))) {
        String line;
        while ((line = br.readLine()) != null) sb.append(line).append('\n');
      } catch (Throwable ignored) {}
    });
    t.setDaemon(true);
    t.start();
    return t;
  }

  public static R exec(String cmd, long timeoutMs){
    boolean root = hasRoot();
    if (!root && !granted()) return new R(-1, "", "sem permissao");

    Process p;
    try {
      if (root){
        p = Runtime.getRuntime().exec(new String[]{ "su", "-c", cmd });
      } else {
        p = spawn(new String[]{ "sh", "-c", cmd });
      }
    } catch (Throwable t) { return new R(-1, "", "spawn: " + t.getMessage()); }

    StringBuilder out = new StringBuilder(), err = new StringBuilder();
    Thread t1 = pump(p.getInputStream(), out);
    Thread t2 = pump(p.getErrorStream(), err);

    final int[] code = { -1 };
    Thread waiter = new Thread(() -> {
      try { code[0] = p.waitFor(); } catch (Throwable ignored) {}
    });
    waiter.setDaemon(true);
    waiter.start();

    try {
      waiter.join(timeoutMs);
      if (waiter.isAlive()){
        try { p.destroy(); } catch (Throwable ignored) {}
        try { t1.join(400); t2.join(400); } catch (InterruptedException ignored) {}
        return new R(-2, out.toString(), "timeout");
      }
      try { t1.join(800); t2.join(800); } catch (InterruptedException ignored) {}
      return new R(code[0], out.toString(), err.toString());
    } catch (InterruptedException e) {
      return new R(-3, out.toString(), "interrompido");
    }
  }
}
