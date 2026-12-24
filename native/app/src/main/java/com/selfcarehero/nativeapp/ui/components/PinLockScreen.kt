package com.selfcarehero.nativeapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.domain.PinAttemptLimiter
import com.selfcarehero.nativeapp.domain.PinLockoutState
import com.selfcarehero.nativeapp.domain.PinSecurity
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.theme.performIfEnabled
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PinLockGateScreen(
    modifier: Modifier = Modifier,
    title: String = "Cairn",
    subtitle: String = "Enter your 4-digit PIN to unlock",
    storedHash: String,
    lockoutState: PinLockoutState = PinLockoutState(),
    biometricEnabled: Boolean = false,
    onAttemptPin: (suspend (String) -> Boolean)? = null,
    onUnlocked: () -> Unit,
    onDismiss: (() -> Unit)? = null
) {
    // OWASP MASVS: Prevent screenshots and Recents thumbnails while PIN/Lock gate is visible
    ScreenSecurityEffect(secure = true)

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val style = LocalSanctuaryStyle.current
    val scope = rememberCoroutineScope()
    val currentOnAttemptPin by rememberUpdatedState(onAttemptPin)
    val currentOnUnlocked by rememberUpdatedState(onUnlocked)

    var pinInput by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    var isVerifying by remember { mutableStateOf(false) }
    var biometricError by remember { mutableStateOf<String?>(null) }
    var remainingCooldownSec by remember(lockoutState.lockedUntilEpochMs) {
        mutableIntStateOf(PinAttemptLimiter.remainingCooldownSeconds(lockoutState))
    }

    val biometricReady = remember(context, biometricEnabled) {
        biometricEnabled && BiometricAuthHelper.canAuthenticate(context)
    }

    LaunchedEffect(lockoutState.lockedUntilEpochMs) {
        while (true) {
            val rem = PinAttemptLimiter.remainingCooldownSeconds(lockoutState)
            remainingCooldownSec = rem
            if (rem <= 0) break
            delay(500L)
        }
    }

    LaunchedEffect(isError) {
        if (isError) {
            delay(750)
            pinInput = ""
            isError = false
        }
    }

    fun triggerBiometricPrompt() {
        BiometricAuthHelper.showPrompt(
            context = context,
            title = title,
            subtitle = "Verify your identity to unlock",
            onSuccess = {
                biometricError = null
                haptic.performIfEnabled(style.hapticsEnabled, HapticFeedbackType.LongPress)
                currentOnUnlocked()
            },
            onError = { msg ->
                biometricError = msg
            }
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            pinInput = ""
        }
    }

    fun handleDigit(digit: String) {
        if (pinInput.length >= 4 || isError || isVerifying || remainingCooldownSec > 0) return
        haptic.performIfEnabled(style.hapticsEnabled, HapticFeedbackType.TextHandleMove)
        val next = pinInput + digit
        pinInput = next
        if (next.length == 4) {
            isVerifying = true
            scope.launch {
                val attemptCallback = currentOnAttemptPin
                val verified = try {
                    if (attemptCallback != null) {
                        attemptCallback(next)
                    } else {
                        withContext(Dispatchers.Default) {
                            PinSecurity.verifyPin(next, storedHash)
                        }
                    }
                } catch (err: Throwable) {
                    isVerifying = false
                    throw err
                }
                if (verified) {
                    haptic.performIfEnabled(style.hapticsEnabled, HapticFeedbackType.LongPress)
                    currentOnUnlocked()
                } else {
                    isVerifying = false
                    isError = true
                }
            }
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = style.bg
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                modifier = Modifier.size(64.dp),
                shape = RoundedCornerShape(style.cardCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = CairnIcons.Lock,
                        contentDescription = "Locked",
                        tint = style.emberText,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                color = style.text,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(modifier = Modifier.height(6.dp))
            val statusMessage = when {
                remainingCooldownSec > 0 -> "Too many incorrect attempts. Wait ${remainingCooldownSec}s, then re-enter your 4-digit PIN."
                isVerifying -> "Verifying PIN..."
                isError -> "Incorrect PIN. Re-enter your 4-digit PIN."
                !biometricError.isNullOrBlank() -> {
                    val errText = biometricError.orEmpty()
                    if (errText.contains("PIN", ignoreCase = true)) errText else "$errText — enter your 4-digit PIN below instead."
                }
                else -> subtitle
            }
            Text(
                text = statusMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isError || remainingCooldownSec > 0 || !biometricError.isNullOrBlank()) {
                    style.danger
                } else {
                    style.text2
                },
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics {
                    liveRegion = LiveRegionMode.Assertive
                }
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.semantics(mergeDescendants = true) {
                    contentDescription = "PIN entry ${pinInput.length} of 4 digits"
                }
            ) {
                repeat(4) { idx ->
                    val filled = pinInput.length > idx
                    val dotColor = when {
                        isError || remainingCooldownSec > 0 -> style.danger
                        filled -> style.ember
                        else -> style.surfaceSunken
                    }
                    val borderColor = when {
                        isError || remainingCooldownSec > 0 -> style.danger
                        filled -> style.ember
                        else -> style.lineStrong
                    }
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                            .border(1.5.dp, borderColor, CircleShape)
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("", "0", "DEL")
            )
            val padEnabled = remainingCooldownSec <= 0 && !isVerifying && !isError
            Column(
                modifier = Modifier.widthIn(max = 300.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        row.forEach { key ->
                            if (key.isEmpty()) {
                                Spacer(modifier = Modifier.weight(1f).heightIn(min = 56.dp))
                            } else if (key == "DEL") {
                                CairnSecondaryButton(
                                    onClick = {
                                        if (pinInput.isNotEmpty()) {
                                            haptic.performIfEnabled(style.hapticsEnabled)
                                            pinInput = pinInput.dropLast(1)
                                        }
                                    },
                                    enabled = padEnabled,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 56.dp)
                                        .semantics { contentDescription = "Delete PIN digit" }
                                ) {
                                    Icon(CairnIcons.Delete, contentDescription = null, tint = style.text2, modifier = Modifier.size(20.dp))
                                }
                            } else {
                                Button(
                                    onClick = { handleDigit(key) },
                                    enabled = padEnabled,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 56.dp),
                                    shape = RoundedCornerShape(style.controlCorner),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = style.surface,
                                        contentColor = style.text,
                                        disabledContainerColor = style.surfaceSunken,
                                        disabledContentColor = style.text3
                                    ),
                                    border = BorderStroke(1.dp, style.line),
                                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp)
                                ) {
                                    Text(
                                        text = key,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontFamily = CairnMonoFamily,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (biometricReady) {
                Spacer(modifier = Modifier.height(16.dp))
                CairnSecondaryButton(
                    onClick = { triggerBiometricPrompt() },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(CairnIcons.Fingerprint, contentDescription = null, tint = style.emberText, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Unlock with Biometrics")
                }
            }

            if (onDismiss != null) {
                Spacer(modifier = Modifier.height(12.dp))
                CairnSecondaryButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Go Back")
                }
            }
        }
    }
}
