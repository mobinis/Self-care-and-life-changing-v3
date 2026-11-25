package com.bloomquest.app;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.webkit.WebView;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.getcapacitor.BridgeActivity;

import org.json.JSONObject;

public class MainActivity extends BridgeActivity {
    private boolean jsEventReceiverRegistered = false;

    private final BroadcastReceiver jsEventReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null || !AlarmStorage.ACTION_DISPATCH_JS_EVENT.equals(intent.getAction())) {
                return;
            }
            String json = intent.getStringExtra("eventJson");
            if (json != null && !json.isEmpty()) {
                dispatchNativeActionToWebView(json);
            }
        }
    };

    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(AlarmSchedulerPlugin.class);
        super.onCreate(savedInstanceState);

        AlarmRingingService.ensureChannels(getApplicationContext());
        attachNativeJavascriptBridge();
        requestNotificationPermissionIfNeeded();
    }

    @Override
    public void onStart() {
        super.onStart();
        if (!jsEventReceiverRegistered) {
            ContextCompat.registerReceiver(
                this,
                jsEventReceiver,
                new IntentFilter(AlarmStorage.ACTION_DISPATCH_JS_EVENT),
                ContextCompat.RECEIVER_NOT_EXPORTED
            );
            jsEventReceiverRegistered = true;
        }
    }

    @Override
    public void onStop() {
        if (jsEventReceiverRegistered) {
            try {
                unregisterReceiver(jsEventReceiver);
            } catch (Exception ignored) {}
            jsEventReceiverRegistered = false;
        }
        super.onStop();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
    }

    private void attachNativeJavascriptBridge() {
        if (getBridge() == null) return;
        WebView webView = getBridge().getWebView();
        if (webView != null) {
            webView.addJavascriptInterface(new BloomQuestNativeBridge(this), "BloomQuestNative");
        }
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    BloomQuestNativeBridge.REQ_CODE_POST_NOTIFICATIONS
                );
            }
        }
    }

    private void dispatchNativeActionToWebView(String eventJson) {
        if (getBridge() == null) return;
        WebView webView = getBridge().getWebView();
        if (webView == null) return;

        // Validate JSON object before evaluating into JS
        try {
            JSONObject obj = new JSONObject(eventJson);
            final String safeJson = obj.toString();
            final String js = "(function(){try{window.dispatchEvent(new CustomEvent('bloomquest-native-alarm-action',{detail:"
                + safeJson
                + "}));}catch(e){}})();";
            runOnUiThread(() -> webView.evaluateJavascript(js, null));
        } catch (Exception ignored) {}
    }
}
