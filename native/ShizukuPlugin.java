package com.wifilab.app;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.io.PrintWriter;
import java.io.StringWriter;

@CapacitorPlugin(name = "Shizuku")
public class ShizukuPlugin extends Plugin {

  @Override
  public void load(){
    try { ShizukuHelper.install(); } catch (Throwable ignored) {}
  }

  @Override
  protected void handleOnDestroy(){
    try { ShizukuHelper.uninstall(); } catch (Throwable ignored) {}
  }

  private static String stack(Throwable t){
    StringWriter sw = new StringWriter();
    t.printStackTrace(new PrintWriter(sw));
    return sw.toString();
  }

  @PluginMethod
  public void status(PluginCall call){
    JSObject o = new JSObject();
    try {
      o.put("running", ShizukuHelper.running());
      o.put("granted", ShizukuHelper.granted());
    } catch (Throwable t) {
      o.put("running", false);
      o.put("granted", false);
      o.put("err", stack(t));
    }
    call.resolve(o);
  }

  @PluginMethod
  public void request(PluginCall call){
    try {
      if (!ShizukuHelper.running()){
        call.reject("Servico do Shizuku nao esta rodando. Abra o app Shizuku e inicie o servico.");
        return;
      }
      if (ShizukuHelper.granted()){ call.resolve(); return; }
      ShizukuHelper.install();
      getActivity().runOnUiThread(() -> ShizukuHelper.request(granted -> {
        if (granted) call.resolve();
        else call.reject("Permissao negada");
      }));
    } catch (Throwable t) {
      call.reject("EXC: " + stack(t));
    }
  }

  @PluginMethod
  public void probe(PluginCall call){
    getBridge().executeOnMainThread(() -> new Thread(() -> {
      JSObject o = new JSObject();
      try {
        ShizukuHelper.R r = ShizukuHelper.exec(
          "id; echo ---; getprop ro.product.manufacturer; getprop ro.product.model; getprop ro.build.version.release; getprop ro.build.version.sdk",
          15000);
        o.put("code", r.code);
        o.put("out", r.out.trim());
        o.put("err", r.err.trim());
      } catch (Throwable t) {
        o.put("code", -9);
        o.put("out", "");
        o.put("err", "EXC: " + stack(t));
      }
      call.resolve(o);
    }).start());
  }
}
