#!/bin/bash
set -e

echo "=== BUILDING REAL NATIVE ANDROID APK ==="
BUILD_DIR="/tmp/android-apk-build"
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
            android:configChanges="orientation|screenSize|keyboardHidden|screenLayout|density"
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
import android.os.Bundle;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebChromeClient;
import android.view.KeyEvent;
import android.view.Window;
import android.view.WindowManager;

public class MainActivity extends Activity {
    private WebView mWebView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                                WindowManager.LayoutParams.FLAG_FULLSCREEN);

        mWebView = new WebView(this);
        setContentView(mWebView);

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

        mWebView.setWebViewClient(new WebViewClient());
        mWebView.setWebChromeClient(new WebChromeClient());

        mWebView.loadUrl("file:///android_asset/index.html");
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

# 5. Copy built web assets into assets/
echo "Copying web dist into Android assets..."
cp -r dist/* "$BUILD_DIR/assets/"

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
