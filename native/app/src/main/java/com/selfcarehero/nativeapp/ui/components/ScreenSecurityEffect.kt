package com.selfcarehero.nativeapp.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.fragment.app.FragmentActivity

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}

/**
 * Applies `WindowManager.LayoutParams.FLAG_SECURE` while this screen or dialog is active
 * so screenshots and Recents previews cannot capture sensitive credentials or unlocked private vaults.
 */
@Composable
fun ScreenSecurityEffect(secure: Boolean = true) {
    val context = LocalContext.current
    val view = LocalView.current
    DisposableEffect(view, context, secure) {
        val dialogWindow = (view.parent as? DialogWindowProvider)?.window
        val window = dialogWindow ?: context.findActivity()?.window
        val hadSecureBefore = window != null &&
            (window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0
        if (window != null && secure) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {
            val hostActivity = context.findActivity()
            val canClear = hostActivity == null || (!hostActivity.isDestroyed && !hostActivity.isFinishing)
            if (window != null && secure && !hadSecureBefore && canClear) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }
}

/**
 * Syncs Android 13+ `Activity.setRecentsScreenshotEnabled(!hideInRecents)` with the user's app lock state.
 */
@Composable
fun RecentsPrivacyEffect(hideInRecents: Boolean) {
    val context = LocalContext.current
    DisposableEffect(context, hideInRecents) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.findActivity()?.setRecentsScreenshotEnabled(!hideInRecents)
        }
        onDispose { }
    }
}
