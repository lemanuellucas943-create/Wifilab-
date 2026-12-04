package com.wifilab.app;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

@CapacitorPlugin(name = "Shizuku")
public class ShizukuPlugin extends Plugin {

  @Override
  public void load(){ ShizukuHelper.install(); }

  @Override
  protected void handleOnDestroy(){ ShizukuHelper.uninstall(); }

  @PluginMethod
  public void status(PluginCall call){
    JSObject o = new JSObject();
    o.put("running", ShizukuHelper.running());
    o.put("granted", ShizukuHelper.granted());
    call.resolve(o);
  }

  @PluginMethod
  public void request(PluginCall call){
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
  }

  @PluginMethod
  public void probe(PluginCall call){
    getBridge().executeOnMainThread(() -> new Thread(() -> {
      ShizukuHelper.R r = ShizukuHelper.exec(
        "id; echo ---; getprop ro.product.manufacturer; getprop ro.product.model; getprop ro.build.version.release; getprop ro.build.version.sdk",
        15000);
      JSObject o = new JSObject();
      o.put("code", r.code);
      o.put("out", r.out.trim());
      o.put("err", r.err.trim());
      call.resolve(o);
    }).start());
  }
}
