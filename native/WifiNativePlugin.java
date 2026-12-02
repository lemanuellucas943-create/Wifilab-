package com.wifilab.app;

import android.Manifest;
import android.content.*;
import android.net.wifi.*;
import android.os.Build;
import com.getcapacitor.*;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;
import org.json.*;
import java.util.*;

@CapacitorPlugin(
  name = "WifiNative",
  permissions = {
    @Permission(alias = "wifi", strings = { Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION }),
    @Permission(alias = "nearby", strings = { "android.permission.NEARBY_WIFI_DEVICES" })
  }
)
public class WifiNativePlugin extends Plugin {

  @PluginMethod
  public void requestPermissions(PluginCall call){
    List<String> need = new ArrayList<>(Arrays.asList(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION));
    if (Build.VERSION.SDK_INT >= 33) need.add("android.permission.NEARBY_WIFI_DEVICES");
    requestPermissionForAliases(need.toArray(new String[0]), call, "permCallback");
  }

  @PermissionCallback
  private void permCallback(PluginCall call){ call.resolve(); }

  @PluginMethod
  public void hasPermissions(PluginCall call){
    boolean ok = getPermissionState("wifi").equals(PermissionState.GRANTED);
    JSObject r = new JSObject();
    r.put("granted", ok);
    call.resolve(r);
  }

  @PluginMethod
  public void scan(PluginCall call){
    WifiManager wm = (WifiManager) getContext().getApplicationContext().getSystemService(Context.WIFI_SERVICE);
    if (wm == null || !wm.isWifiEnabled()){ call.reject("WiFi desligado"); return; }
    wm.startScan();
    JSArray arr = new JSArray();
    for (ScanResult s : wm.getScanResults()){
      JSObject o = new JSObject();
      o.put("ssid", s.SSID);
      o.put("bssid", s.BSSID);
      o.put("rssi", s.level);
      o.put("frequency", s.frequency);
      o.put("capabilities", s.capabilities);
      arr.put(o);
    }
    JSObject res = new JSObject();
    res.put("networks", arr);
    call.resolve(res);
  }

  @PluginMethod
  public void currentWifi(PluginCall call){
    WifiManager wm = (WifiManager) getContext().getApplicationContext().getSystemService(Context.WIFI_SERVICE);
    WifiInfo info = wm.getConnectionInfo();
    JSObject o = new JSObject();
    o.put("ssid", info.getSSID().replace("\"",""));
    o.put("bssid", info.getBSSID());
    call.resolve(o);
  }

  @PluginMethod
  public void testPassword(PluginCall call){
    String ssid = call.getString("ssid");
    String pass = call.getString("password");
    if (ssid == null || pass == null){ call.reject("ssid e password obrigatórios"); return; }
    final String net = "\"" + ssid + "\"";
    WifiManager wm = (WifiManager) getContext().getApplicationContext().getSystemService(Context.WIFI_SERVICE);
    WifiConfiguration cfg = new WifiConfiguration();
    cfg.SSID = net;
    cfg.preSharedKey = "\"" + pass + "\"";
    int id = wm.addNetwork(cfg);
    if (id == -1){ call.reject("addNetwork falhou"); return; }
    wm.disconnect();
    wm.enableNetwork(id, true);
    wm.reconnect();

    JSObject res = new JSObject();
    res.put("connected", false);
    res.put("networkId", id);
    call.resolve(res);
  }
        }
