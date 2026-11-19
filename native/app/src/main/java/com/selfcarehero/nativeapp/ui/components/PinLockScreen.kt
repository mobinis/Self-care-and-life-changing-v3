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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.domain.PinAttemptLimiter
import com.selfcarehero.nativeapp.domain.PinLockoutState
import com.selfcarehero.nativeapp.domain.PinSecurity
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.theme.performIfEnabled
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PinLockGateScreen(
    modifier: Modifier = Modifier,
    title: String = "Self-Care Hero",
    subtitle: String = "Enter your 4-digit PIN to access your sanctuary",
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
                onUnlocked()
            },
            onError = { msg ->
                biometricError = msg
            }
        )
    }

    fun handleDigit(digit: String) {
        if (pinInput.length >= 4 || isError || isVerifying || remainingCooldownSec > 0) return
        haptic.performIfEnabled(style.hapticsEnabled, HapticFeedbackType.TextHandleMove)
        val next = pinInput + digit
        pinInput = next
        if (next.length == 4) {
            isVerifying = true
            scope.launch {
                val verified = if (onAttemptPin != null) {
                    onAttemptPin(next)
                } else {
                    withContext(Dispatchers.Default) {
                        PinSecurity.verifyPin(next, storedHash)
                    }
                }
                isVerifying = false
                if (verified) {
                    haptic.performIfEnabled(style.hapticsEnabled, HapticFeedbackType.LongPress)
                    onUnlocked()
                } else {
                    isError = true
                }
            }
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                modifier = Modifier.size(72.dp),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Locked",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            val statusMessage = when {
                remainingCooldownSec > 0 -> "Too many incorrect attempts. Try again in ${remainingCooldownSec}s."
                isVerifying -> "Verifying PIN..."
                isError -> "Incorrect PIN. Try again."
                !biometricError.isNullOrBlank() -> biometricError!!
                else -> subtitle
            }
            Text(
                text = statusMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isError || remainingCooldownSec > 0 || !biometricError.isNullOrBlank()) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                repeat(4) { idx ->
                    val filled = pinInput.length > idx
                    val dotColor = when {
                        isError || remainingCooldownSec > 0 -> MaterialTheme.colorScheme.error
                        filled -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.background
                    }
                    val borderColor = when {
                        isError || remainingCooldownSec > 0 -> MaterialTheme.colorScheme.error
                        filled -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.outline
                    }
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                            .border(2.dp, borderColor, CircleShape)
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
            val padEnabled = remainingCooldownSec <= 0 && !isVerifying
            Column(
                modifier = Modifier.widthIn(max = 300.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        row.forEach { key ->
                            if (key.isEmpty()) {
                                Spacer(modifier = Modifier.weight(1f).height(56.dp))
                            } else if (key == "DEL") {
                                OutlinedButton(
                                    onClick = {
                                        if (pinInput.isNotEmpty()) {
                                            haptic.performIfEnabled(style.hapticsEnabled)
                                            pinInput = pinInput.dropLast(1)
                                        }
                                    },
                                    enabled = padEnabled,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(56.dp)
                                        .semantics { contentDescription = "Delete PIN digit" },
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Delete")
                                }
                            } else {
                                Button(
                                    onClick = { handleDigit(key) },
                                    enabled = padEnabled,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(56.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Text(
                                        text = key,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (biometricReady) {
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedButton(
                    onClick = { triggerBiometricPrompt() },
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Fingerprint, contentDescription = "Unlock with biometrics")
                    Spacer(Modifier.width(8.dp))
                    Text("Unlock with Biometrics")
                }
            }

            if (onDismiss != null) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Go Back")
                }
            }
        }
    }
}
