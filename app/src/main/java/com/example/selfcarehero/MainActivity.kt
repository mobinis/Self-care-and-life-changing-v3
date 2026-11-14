package com.example.selfcarehero

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.webkit.WebViewAssetLoader
import androidx.webkit.WebViewClientCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.example.selfcarehero.ui.theme.SelfCareHeroTheme
import com.example.selfcarehero.utils.ReminderScheduler
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    private var webViewInstance: WebView? = null
    private var pendingAlarmOpenJson: String? = null
    private var fileUploadCallback: ValueCallback<Array<Uri>>? = null

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Permission state will be re-read by JS via getPermissionStatus()
    }

    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val callback = fileUploadCallback
        fileUploadCallback = null
        if (callback == null) return@registerForActivityResult
        val uris = WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
        if (uris != null && uris.isNotEmpty()) {
            callback.onReceiveValue(uris)
        } else {
            val dataUri = result.data?.data
            if (result.resultCode == RESULT_OK && dataUri != null) {
                callback.onReceiveValue(arrayOf(dataUri))
            } else {
                callback.onReceiveValue(null)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderScheduler.setupNotificationChannels(applicationContext)
        captureAlarmIntent(intent)

        setContent {
            SelfCareHeroTheme(isDarkMode = true) {
                BloomQuestWebViewScreen(
                    onWebViewCreated = { wv ->
                        webViewInstance = wv
                    },
                    onPageLoaded = {
                        dispatchPendingAlarmIntent()
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureAlarmIntent(intent)
        dispatchPendingAlarmIntent()
    }

    private fun captureAlarmIntent(intent: Intent?) {
        val alertId = intent?.getStringExtra("open_alert_id") ?: return
        if (alertId.isBlank()) return
        val action = intent.getStringExtra("open_alert_action") ?: "open"
        val json = JSONObject().apply {
            put("action", action)
            put("alertId", alertId)
            put("timestamp", System.currentTimeMillis())
        }.toString()
        pendingAlarmOpenJson = json
    }

    private fun dispatchPendingAlarmIntent() {
        val json = pendingAlarmOpenJson ?: return
        val wv = webViewInstance ?: return
        pendingAlarmOpenJson = null
        val script = "window.dispatchEvent(new CustomEvent('bloomquest-native-alarm-action', { detail: $json }));"
        wv.post {
            wv.evaluateJavascript(script, null)
        }
    }

    internal inner class BloomQuestJsInterface {
        @JavascriptInterface
        fun getPermissionStatus(): String {
            val ctx = applicationContext
            val alarmManager = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val notificationManager = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val powerManager = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager

            val exactAllowed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }

            val notifAllowed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            } else {
                notificationManager.areNotificationsEnabled()
            }

            val fullScreenAllowed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                notificationManager.canUseFullScreenIntent()
            } else {
                true
            }

            val ignoringBattery = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                powerManager.isIgnoringBatteryOptimizations(ctx.packageName)
            } else {
                true
            }

            val overlayAllowed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Settings.canDrawOverlays(ctx)
            } else {
                true
            }

            return JSONObject().apply {
                put("isNative", true)
                put("sdkVersion", Build.VERSION.SDK_INT)
                put("exactAlarmAllowed", exactAllowed)
                put("notificationsAllowed", notifAllowed)
                put("fullScreenIntentAllowed", fullScreenAllowed)
                put("ignoringBatteryOptimizations", ignoringBattery)
                put("overlayAllowed", overlayAllowed)
                put("packageName", ctx.packageName)
            }.toString()
        }

        @JavascriptInterface
        fun postMessage(jsonStr: String): String {
            return handleBridgeMessage(jsonStr)
        }
    }

    internal fun handleBridgeMessage(jsonStr: String): String {
        return try {
            val payload = JSONObject(jsonStr)
            when (val action = payload.optString("action", "")) {
                "scheduleReminder" -> {
                    val rem = payload.optJSONObject("reminder")
                    if (rem != null && ReminderScheduler.scheduleWebReminder(applicationContext, rem)) {
                        JSONObject().put("status", "scheduled").toString()
                    } else {
                        JSONObject().put("status", "error").toString()
                    }
                }
                "cancelReminder" -> {
                    val id = payload.optString("id", "")
                    if (id.isNotBlank()) {
                        ReminderScheduler.cancelAlert(applicationContext, id)
                        ReminderScheduler.removeWebReminder(applicationContext, id)
                        JSONObject().put("status", "cancelled").toString()
                    } else {
                        JSONObject().put("status", "error").toString()
                    }
                }
                "syncAllReminders" -> {
                    val reminders = payload.optJSONArray("reminders")
                    ReminderScheduler.syncWebReminders(applicationContext, reminders)
                    JSONObject().put("status", "synced").toString()
                }
                "snoozeReminder" -> {
                    val id = payload.optString("id", "")
                    val title = payload.optString("title", "BloomQuest Reminder")
                    val minutes = payload.optInt("minutes", 10).coerceIn(1, 180)
                    val deliveryMode = payload.optString("deliveryMode", "normal")
                    val customSoundUri = payload.optString("customSoundUri", "").ifBlank { null }
                    if (id.isNotBlank()) {
                        ReminderScheduler.snoozeAlert(
                            context = applicationContext,
                            alertId = id,
                            alertName = title,
                            alertType = if (deliveryMode == "hard") "hard" else "custom",
                            snoozeMinutes = minutes,
                            deliveryMode = deliveryMode,
                            customSoundUri = customSoundUri
                        )
                        JSONObject().put("status", "snoozed").toString()
                    } else {
                        JSONObject().put("status", "error").toString()
                    }
                }
                "testReminder" -> {
                    val mode = payload.optString("deliveryMode", "hard")
                    val title = payload.optString("title", "BloomQuest Alarm Test")
                    ReminderScheduler.testReminder(applicationContext, mode, title)
                    JSONObject().put("status", "scheduled").toString()
                }
                "consumePendingActions" -> {
                    ReminderScheduler.consumePendingActionsJson(applicationContext)
                }
                "requestExactAlarmPermission", "openAlarmSettings" -> {
                    runOnUiThread {
                        openExactAlarmSettingsScreen()
                    }
                    JSONObject().put("status", "opened").toString()
                }
                "requestNotificationPermission" -> {
                    runOnUiThread {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            openAppNotificationSettingsScreen()
                        }
                    }
                    JSONObject().put("status", "requested").toString()
                }
                "requestFullScreenIntentPermission" -> {
                    runOnUiThread {
                        openFullScreenIntentSettingsScreen()
                    }
                    JSONObject().put("status", "opened").toString()
                }
                "openBatterySettings" -> {
                    runOnUiThread {
                        openBatteryOptimizationScreen()
                    }
                    JSONObject().put("status", "opened").toString()
                }
                "requestOverlayPermission", "openOverlaySettings" -> {
                    runOnUiThread {
                        openOverlayPermissionSettingsScreen()
                    }
                    JSONObject().put("status", "opened").toString()
                }
                else -> {
                    JSONObject().put("status", "unknown_action").put("action", action).toString()
                }
            }
        } catch (e: Exception) {
            JSONObject().put("status", "error").put("message", e.message ?: "unknown").toString()
        }
    }

    private fun openExactAlarmSettingsScreen() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
                return
            }
        } catch (_: Exception) {}
        openAppDetailsScreen()
    }

    private fun openFullScreenIntentSettingsScreen() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val intent = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
                return
            }
        } catch (_: Exception) {}
        openAppDetailsScreen()
    }

    private fun openAppNotificationSettingsScreen() {
        try {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            }
            startActivity(intent)
        } catch (_: Exception) {
            openAppDetailsScreen()
        }
    }

    private fun openBatteryOptimizationScreen() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                startActivity(intent)
                return
            }
        } catch (_: Exception) {}
        openAppDetailsScreen()
    }

    private fun openOverlayPermissionSettingsScreen() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
                return
            }
        } catch (_: Exception) {}
        openAppDetailsScreen()
    }

    private fun openAppDetailsScreen() {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        } catch (_: Exception) {}
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Composable
    fun BloomQuestWebViewScreen(
        onWebViewCreated: (WebView) -> Unit,
        onPageLoaded: () -> Unit
    ) {
        var webViewRef by remember { mutableStateOf<WebView?>(null) }

        BackHandler(enabled = webViewRef?.canGoBack() == true) {
            webViewRef?.goBack()
        }

        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .background(ComposeColor(0xFF121413))
                .systemBarsPadding()
                .imePadding(),
            factory = { context ->
                val assetLoader = WebViewAssetLoader.Builder()
                    .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
                    .build()

                WebView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(Color.parseColor("#121413"))

                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        databaseEnabled = true
                        allowFileAccess = false
                        allowContentAccess = true
                        mediaPlaybackRequiresUserGesture = false
                        cacheMode = WebSettings.LOAD_DEFAULT
                        useWideViewPort = true
                        loadWithOverviewMode = true
                    }

                    val jsBridge = BloomQuestJsInterface()
                    addJavascriptInterface(jsBridge, "BloomQuestNative")

                    if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
                        WebViewCompat.addWebMessageListener(
                            this,
                            "BloomQuestWebMessage",
                            setOf("https://appassets.androidplatform.net")
                        ) { _, message, _, _, replyProxy ->
                            val raw = message.data ?: return@addWebMessageListener
                            val resp = handleBridgeMessage(raw)
                            replyProxy.postMessage(resp)
                        }
                    }

                    webChromeClient = object : WebChromeClient() {
                        override fun onShowFileChooser(
                            webView: WebView?,
                            filePathCallback: ValueCallback<Array<Uri>>?,
                            fileChooserParams: FileChooserParams?
                        ): Boolean {
                            fileUploadCallback?.onReceiveValue(null)
                            fileUploadCallback = filePathCallback
                            return try {
                                val intent = fileChooserParams?.createIntent() ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                                    addCategory(Intent.CATEGORY_OPENABLE)
                                    type = "*/*"
                                }
                                fileChooserLauncher.launch(intent)
                                true
                            } catch (_: Exception) {
                                fileUploadCallback = null
                                false
                            }
                        }
                    }

                    webViewClient = object : WebViewClientCompat() {
                        override fun shouldInterceptRequest(
                            view: WebView,
                            request: WebResourceRequest
                        ): WebResourceResponse? {
                            return assetLoader.shouldInterceptRequest(request.url)
                        }

                        override fun shouldOverrideUrlLoading(
                            view: WebView,
                            request: WebResourceRequest
                        ): Boolean {
                            val url = request.url.toString()
                            if (url.startsWith("https://appassets.androidplatform.net")) {
                                return false
                            }
                            return try {
                                val externalIntent = Intent(Intent.ACTION_VIEW, request.url)
                                context.startActivity(externalIntent)
                                true
                            } catch (_: Exception) {
                                true
                            }
                        }

                        override fun onPageFinished(view: WebView, url: String) {
                            super.onPageFinished(view, url)
                            onPageLoaded()
                        }
                    }

                    loadUrl("https://appassets.androidplatform.net/assets/web/index.html")
                    webViewRef = this
                    onWebViewCreated(this)
                }
            },
            update = { webView ->
                webViewRef = webView
                onWebViewCreated(webView)
            }
        )
    }
}
