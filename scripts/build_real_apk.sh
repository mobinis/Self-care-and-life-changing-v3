#!/bin/bash
set -e

echo "=== BUILDING REAL NATIVE ANDROID APK ==="
BUILD_DIR="$(pwd)/build_apk_tmp"
rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR/src/com/bloomquest/sanctuary"
mkdir -p "$BUILD_DIR/classes"
mkdir -p "$BUILD_DIR/apk-root"
mkdir -p "$BUILD_DIR/res/drawable"
mkdir -p "$BUILD_DIR/res/values"
mkdir -p "$BUILD_DIR/assets"

# 1. Copy icon
if [ -f "public/favicon.png" ]; then
  cp public/favicon.png "$BUILD_DIR/res/drawable/ic_launcher.png"
elif [ -f "public/apple-touch-icon.png" ]; then
  cp public/apple-touch-icon.png "$BUILD_DIR/res/drawable/ic_launcher.png"
else
  cp dist/apple-touch-icon.png "$BUILD_DIR/res/drawable/ic_launcher.png"
fi

# 2. Create strings.xml
cat << 'EOF' > "$BUILD_DIR/res/values/strings.xml"
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">BloomQuest</string>
</resources>
EOF

# 3. Create AndroidManifest.xml
cat << 'EOF' > "$BUILD_DIR/AndroidManifest.xml"
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="com.bloomquest.sanctuary"
    android:versionCode="20500"
    android:versionName="2.5.0">

    <uses-sdk android:minSdkVersion="21" android:targetSdkVersion="34" />

    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
    <uses-permission android:name="android.permission.VIBRATE" />
    <uses-permission android:name="android.permission.WAKE_LOCK" />

    <application
        android:label="@string/app_name"
        android:icon="@drawable/ic_launcher"
        android:hardwareAccelerated="true"
        android:allowBackup="true"
        android:theme="@android:style/Theme.NoTitleBar.Fullscreen">
        <activity
            android:name="com.bloomquest.sanctuary.MainActivity"
            android:exported="true"
            android:configChanges="orientation|keyboardHidden|screenSize"
            android:label="@string/app_name">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
EOF

# 4. Create MainActivity.java
cat << 'EOF' > "$BUILD_DIR/src/com/bloomquest/sanctuary/MainActivity.java"
package com.bloomquest.sanctuary;

import android.app.Activity;
import android.content.res.AssetManager;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.ConsoleMessage;
import android.webkit.CookieManager;
import android.webkit.SslErrorHandler;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

public class MainActivity extends Activity {
    private static final String TAG = "BloomQuest";
    private WebView mWebView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                                WindowManager.LayoutParams.FLAG_FULLSCREEN);

        mWebView = new WebView(this);
        setContentView(mWebView);

        // Hardware touch responsiveness & focus
        mWebView.setClickable(true);
        mWebView.setFocusable(true);
        mWebView.setFocusableInTouchMode(true);
        mWebView.requestFocus(View.FOCUS_DOWN);
        mWebView.setScrollBarStyle(View.SCROLLBARS_INSIDE_OVERLAY);
        mWebView.setOverScrollMode(View.OVER_SCROLL_NEVER);

        WebSettings webSettings = mWebView.getSettings();
        webSettings.setJavaScriptEnabled(true);
        webSettings.setDomStorageEnabled(true);
        webSettings.setDatabaseEnabled(true);
        webSettings.setAllowFileAccess(true);
        webSettings.setAllowContentAccess(true);
        webSettings.setAllowFileAccessFromFileURLs(true);
        webSettings.setAllowUniversalAccessFromFileURLs(true);
        webSettings.setLoadsImagesAutomatically(true);
        webSettings.setUseWideViewPort(true);
        webSettings.setLoadWithOverviewMode(true);
        webSettings.setCacheMode(WebSettings.LOAD_DEFAULT);
        webSettings.setJavaScriptCanOpenWindowsAutomatically(true);
        webSettings.setMediaPlaybackRequiresUserGesture(false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            webSettings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
            CookieManager.getInstance().setAcceptThirdPartyCookies(mWebView, true);
        }
        CookieManager.getInstance().setAcceptCookie(true);

        mWebView.setWebViewClient(new LocalAssetWebViewClient(getAssets()));
        mWebView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onConsoleMessage(ConsoleMessage consoleMessage) {
                Log.d(TAG, "[WebConsole] " + consoleMessage.message() + " (" + consoleMessage.sourceId() + ":" + consoleMessage.lineNumber() + ")");
                return true;
            }
        });

        // Load root
        mWebView.loadUrl("https://localhost/index.html");
    }

    private static class LocalAssetWebViewClient extends WebViewClient {
        private final AssetManager mAssetManager;

        public LocalAssetWebViewClient(AssetManager assetManager) {
            mAssetManager = assetManager;
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            return false;
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, String url) {
            return false;
        }

        @Override
        public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
            handler.proceed(); // Proceed for local origin
        }

        private WebResourceResponse handleIntercept(String urlString) {
            if (urlString == null) return null;
            Uri uri = Uri.parse(urlString);
            String host = uri.getHost();
            String scheme = uri.getScheme();

            // Intercept localhost or appassets or file:///android_asset/
            boolean isLocal = "localhost".equalsIgnoreCase(host)
                    || "127.0.0.1".equals(host)
                    || "appassets.androidplatform.net".equalsIgnoreCase(host)
                    || ("file".equalsIgnoreCase(scheme) && urlString.contains("/android_asset/"));

            if (isLocal) {
                String path = uri.getPath();
                if (path == null || path.isEmpty() || "/".equals(path)) {
                    path = "index.html";
                }
                while (path.startsWith("/")) {
                    path = path.substring(1);
                }
                if (path.startsWith("android_asset/")) {
                    path = path.substring("android_asset/".length());
                }
                if (path.isEmpty()) {
                    path = "index.html";
                }

                try {
                    InputStream is = mAssetManager.open(path);
                    String mimeType = getMime(path);
                    String encoding = isTextMime(mimeType) ? "UTF-8" : null;
                    Map<String, String> headers = new HashMap<>();
                    headers.put("Access-Control-Allow-Origin", "*");
                    headers.put("Access-Control-Allow-Methods", "GET, POST, OPTIONS, HEAD");
                    headers.put("Access-Control-Allow-Headers", "*");
                    headers.put("Cache-Control", "no-cache");
                    return new WebResourceResponse(mimeType, encoding, 200, "OK", headers, is);
                } catch (Exception e) {
                    // Only fallback to index.html if it's a SPA route (no file extension), NOT for missing assets!
                    if (!path.contains(".")) {
                        try {
                            InputStream is = mAssetManager.open("index.html");
                            Map<String, String> headers = new HashMap<>();
                            headers.put("Access-Control-Allow-Origin", "*");
                            return new WebResourceResponse("text/html", "UTF-8", 200, "OK", headers, is);
                        } catch (Exception ex) {
                            Log.e(TAG, "Failed fallback to index.html", ex);
                        }
                    }
                    Log.w(TAG, "Asset not found: " + path);
                    return null;
                }
            }
            return null;
        }

        @Override
        public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
            if (request != null && request.getUrl() != null) {
                WebResourceResponse resp = handleIntercept(request.getUrl().toString());
                if (resp != null) return resp;
            }
            return super.shouldInterceptRequest(view, request);
        }

        @Override
        public WebResourceResponse shouldInterceptRequest(WebView view, String url) {
            WebResourceResponse resp = handleIntercept(url);
            if (resp != null) return resp;
            return super.shouldInterceptRequest(view, url);
        }

        @Override
        public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
            super.onReceivedError(view, errorCode, description, failingUrl);
            Log.e(TAG, "WebView Error (" + errorCode + "): " + description + " at " + failingUrl);
        }

        private boolean isTextMime(String mime) {
            return mime.startsWith("text/")
                    || mime.contains("javascript")
                    || mime.contains("json")
                    || mime.contains("xml");
        }

        private String getMime(String path) {
            if (path == null) return "application/octet-stream";
            String p = path.toLowerCase();
            if (p.endsWith(".html") || p.endsWith(".htm")) return "text/html";
            if (p.endsWith(".js") || p.endsWith(".mjs")) return "application/javascript";
            if (p.endsWith(".css")) return "text/css";
            if (p.endsWith(".json") || p.endsWith(".webmanifest") || p.endsWith(".map")) return "application/json";
            if (p.endsWith(".png")) return "image/png";
            if (p.endsWith(".jpg") || p.endsWith(".jpeg")) return "image/jpeg";
            if (p.endsWith(".svg")) return "image/svg+xml";
            if (p.endsWith(".ico")) return "image/x-icon";
            if (p.endsWith(".webp")) return "image/webp";
            if (p.endsWith(".woff2")) return "font/woff2";
            if (p.endsWith(".woff")) return "font/woff";
            if (p.endsWith(".ttf")) return "font/ttf";
            if (p.endsWith(".otf")) return "font/otf";
            if (p.endsWith(".mp3")) return "audio/mpeg";
            if (p.endsWith(".wav")) return "audio/wav";
            if (p.endsWith(".ogg")) return "audio/ogg";
            return "application/octet-stream";
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if ((keyCode == KeyEvent.KEYCODE_BACK) && mWebView != null && mWebView.canGoBack()) {
            mWebView.goBack();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }
}
EOF

# 5. Copy built web assets into assets/ (excluding recursive downloads, screenshot archives, and zip packages)
echo "Copying web dist into Android assets..."
cp -r dist/* "$BUILD_DIR/assets/"
rm -rf "$BUILD_DIR/assets/downloads"
rm -rf "$BUILD_DIR/assets/assets/aistudio"
rm -f "$BUILD_DIR/assets/bloomquest-release.zip"

# 6. Generate R.java with aapt
echo "Generating R.java..."
aapt package -f -m \
  -J "$BUILD_DIR/src" \
  -M "$BUILD_DIR/AndroidManifest.xml" \
  -S "$BUILD_DIR/res" \
  -I /usr/lib/android-sdk/platforms/android-23/android.jar

# 7. Compile Java source to class files
echo "Compiling Java sources..."
javac -cp /usr/lib/android-sdk/platforms/android-23/android.jar \
  -d "$BUILD_DIR/classes" \
  -source 1.8 -target 1.8 \
  "$BUILD_DIR/src/com/bloomquest/sanctuary/R.java" \
  "$BUILD_DIR/src/com/bloomquest/sanctuary/MainActivity.java"

# 8. Convert class files to Dalvik bytecode (classes.dex)
echo "Generating classes.dex..."
/usr/lib/android-sdk/build-tools/debian/dx --dex --output="$BUILD_DIR/apk-root/classes.dex" "$BUILD_DIR/classes"

# 9. Package unaligned APK with aapt
echo "Packaging resources and assets into unaligned APK..."
aapt package -f \
  -M "$BUILD_DIR/AndroidManifest.xml" \
  -S "$BUILD_DIR/res" \
  -A "$BUILD_DIR/assets" \
  -I /usr/lib/android-sdk/platforms/android-23/android.jar \
  -F "$BUILD_DIR/unaligned.apk"

# 10. Add classes.dex into unaligned.apk
echo "Injecting classes.dex into APK..."
cd "$BUILD_DIR/apk-root"
zip -u "$BUILD_DIR/unaligned.apk" classes.dex
cd -

# 11. Zipalign the APK
echo "Aligning APK with zipalign..."
zipalign -f -p 4 "$BUILD_DIR/unaligned.apk" "$BUILD_DIR/aligned.apk"

# 12. Create release signing key if needed
echo "Signing APK with apksigner..."
KEYSTORE="$BUILD_DIR/release.keystore"
keytool -genkey -v -keystore "$KEYSTORE" -alias bloomquest \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -storepass bloomquest123 -keypass bloomquest123 \
  -dname "CN=BloomQuest, OU=Sanctuary, O=BloomQuest, L=SanFrancisco, S=CA, C=US"

# 13. Sign the APK using apksigner with v1 and v2 signatures
apksigner sign --ks "$KEYSTORE" \
  --ks-pass pass:bloomquest123 \
  --ks-key-alias bloomquest \
  --key-pass pass:bloomquest123 \
  --out "$BUILD_DIR/BloomQuest-v2.5.0-signed.apk" \
  "$BUILD_DIR/aligned.apk"

# 14. Verify signature
apksigner verify --verbose "$BUILD_DIR/BloomQuest-v2.5.0-signed.apk"

# 15. Copy to public/downloads/
mkdir -p public/downloads
cp "$BUILD_DIR/BloomQuest-v2.5.0-signed.apk" public/downloads/BloomQuest-v2.5.0.apk
cp "$BUILD_DIR/BloomQuest-v2.5.0-signed.apk" public/downloads/BloomQuest-Restored-Checkpoint.apk

# 16. Compute SHA-256
sha256sum public/downloads/BloomQuest-v2.5.0.apk > public/downloads/BloomQuest-v2.5.0.apk.sha256
cp public/downloads/BloomQuest-v2.5.0.apk.sha256 public/downloads/BloomQuest-Restored-Checkpoint.apk.sha256

echo "=== REAL ANDROID APK SUCCESSFULLY BUILT AND VERIFIED ==="
ls -lh public/downloads/BloomQuest-v2.5.0.apk
