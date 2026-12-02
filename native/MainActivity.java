package com.wifilab.app;

import android.os.Bundle;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
  @Override
  public void onCreate(Bundle savedInstanceState){
    registerPlugin(WifiNativePlugin.class);
    registerPlugin(ShizukuPlugin.class);
    registerPlugin(WpsPlugin.class);
    super.onCreate(savedInstanceState);
  }
}
