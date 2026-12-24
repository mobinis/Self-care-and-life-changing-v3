package com.selfcarehero.nativeapp.plugins

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import kotlinx.serialization.Serializable
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Phase 7 — Declarative Appearance, Audio Packs, Guarded Ringtone API & Watch/Dial Catalog Engine.
 *
 * - Real WCAG AA luminance & contrast calculator with automatic rollback to Ink & Ember defaults.
 * - Strictly allowlisted local font pairings & accessibility scaling (0.9x..2.0x), zero remote URLs.
 * - Bounded motion presets (<= 350ms) that collapse to 0ms under reduced motion.
 * - Non-alarm procedural AudioTrack tone synthesis (USAGE_MEDIA) + guarded Ringtone catalog API isolated from AlarmManager.
 * - Offline preview-only Watch / Dial layout catalog.
 */

@Serializable
data class ThemeVariantPalette(
    val bg: String,
    val surface: String,
    val surfaceSunken: String,
    val text: String,
    val text2: String,
    val primary: String,
    val onPrimary: String,
    val ember: String,
    val emberText: String,
    val line: String
)

@Serializable
data class PluginThemePack(
    val packId: String,
    val name: String,
    val description: String = "",
    val light: ThemeVariantPalette,
    val dark: ThemeVariantPalette
)

@Serializable
data class PluginFontPack(
    val packId: String,
    val name: String,
    val displayFont: String = "inter",
    val bodyFont: String = "system-sans",
    val monoFont: String = "mono-tabular",
    val scaleFactor: Double = 1.0
)

@Serializable
data class PluginMotionPack(
    val packId: String,
    val name: String,
    val durationMs: Int = 120,
    val easing: String = "ease-out",
    val obeysReducedMotion: Boolean = true
)

@Serializable
data class PluginAudioToneSpec(
    val toneId: String,
    val label: String,
    val category: String = "mindfulness_bell",
    val waveform: String = "sine",
    val frequenciesHz: List<Double> = listOf(432.0),
    val durationMs: Int = 750,
    val gainCap: Double = 0.30,
    val channelIsolation: String = "NON_ALARM_MEDIA_ONLY"
)

@Serializable
data class PluginAudioPack(
    val packId: String,
    val name: String,
    val description: String = "",
    val alarmChannelTouched: Boolean = false,
    val tones: List<PluginAudioToneSpec> = emptyList()
)

@Serializable
data class WatchDialPreset(
    val dialId: String,
    val name: String,
    val layout: String = "minimal_ring",
    val accentToken: String = "primary",
    val showsNextBlockWindow: Boolean = false,
    val showsHabitRatio: Boolean = true,
    val syncStatus: String = "PREVIEW_ONLY_NO_WEARABLE_SDK"
)

@Serializable
data class PluginAppearancePackBundle(
    val themePack: PluginThemePack? = null,
    val fontPack: PluginFontPack? = null,
    val motionPack: PluginMotionPack? = null,
    val audioPack: PluginAudioPack? = null,
    val watchCatalog: List<WatchDialPreset>? = null
)

@Serializable
data class HostAppearanceSelection(
    val themePackId: String = "ink_ember_classic",
    val fontPackId: String = "cairn_default_sans",
    val fontScaleOverride: Double = 1.0,
    val motionPackId: String = "ink_crisp",
    val reducedMotionEnabled: Boolean = false,
    val mindfulnessCueToneId: String = "tone_tibetan_bowl",
    val selectedWatchDialId: String = "dial_minimal_ring"
)

data class ContrastPairCheck(
    val mode: String, // "light" | "dark"
    val pairLabel: String,
    val fgHex: String,
    val bgHex: String,
    val ratio: Double,
    val minRequired: Double,
    val passed: Boolean
)

data class ThemePackAuditReport(
    val valid: Boolean,
    val passedWcagAa: Boolean = valid,
    val rolledBackToDefault: Boolean,
    val effectivePack: PluginThemePack,
    val checks: List<ContrastPairCheck>,
    val failingReasons: List<String>
)

data class FontPackValidationResult(
    val valid: Boolean,
    val issues: List<String>,
    val normalizedPack: PluginFontPack
)

data class ResolvedMotionRuntime(
    val effectiveDurationMs: Int,
    val easing: String,
    val motionMode: String, // "reduced_static" | "bounded_compositor"
    val validationIssues: List<String>,
    val packName: String = ""
)

data class AudioPackValidationResult(
    val valid: Boolean,
    val issues: List<String>
)

data class RingtoneCatalogAssignmentResult(
    val ok: Boolean,
    val status: String, // "assigned_preview_cue" | "rejected" | "cancelled"
    val message: String,
    val assignedToneId: String? = null
)

data class DiscoveredThemePackEntry(
    val pack: PluginThemePack,
    val sourcePluginId: String,
    val sourceDisplayName: String,
    val passedWcagAa: Boolean = true
)

data class DiscoveredFontPackEntry(
    val pack: PluginFontPack,
    val sourcePluginId: String,
    val sourceDisplayName: String
)

data class DiscoveredMotionPackEntry(
    val pack: PluginMotionPack,
    val sourcePluginId: String,
    val sourceDisplayName: String
)

data class DiscoveredAudioPackEntry(
    val pack: PluginAudioPack,
    val sourcePluginId: String,
    val sourceDisplayName: String
)

data class DiscoveredWatchDialEntry(
    val dial: WatchDialPreset,
    val sourcePluginId: String,
    val sourceDisplayName: String
)

data class DiscoveredAppearanceCatalog(
    val themePacks: List<DiscoveredThemePackEntry>,
    val fontPacks: List<DiscoveredFontPackEntry>,
    val motionPacks: List<DiscoveredMotionPackEntry>,
    val audioPacks: List<DiscoveredAudioPackEntry>,
    val watchDials: List<DiscoveredWatchDialEntry>
)

data class WatchDialProjectionSummary(
    val dialId: String,
    val dialName: String,
    val primaryMetric: String,
    val progressPercent: Int,
    val nextWindowText: String,
    val energyModeLabel: String,
    val showsHabitRatio: Boolean,
    val showsNextBlockWindow: Boolean,
    val syncStatus: String
)

object PluginAppearanceAndMediaEngine {

    private val activePreviewTrack = AtomicReference<AudioTrack?>(null)
    private val previewGeneration = AtomicLong(0L)
    private val previewReleaseExecutor: ScheduledExecutorService =
        Executors.newSingleThreadScheduledExecutor { runnable ->
            Thread(runnable, "CairnAudioPreviewRelease").apply { isDaemon = true }
        }

    fun stopAudioPreviewSafe() {
        previewGeneration.incrementAndGet()
        val prev = activePreviewTrack.getAndSet(null) ?: return
        runCatching {
            if (prev.playState == AudioTrack.PLAYSTATE_PLAYING) {
                prev.stop()
            }
        }
        runCatching { prev.release() }
    }

    val INK_EMBER_LIGHT_PALETTE = ThemeVariantPalette(
        bg = "#F6F5F2",
        surface = "#FFFFFF",
        surfaceSunken = "#EFEDE8",
        text = "#111111",
        text2 = "#605E59",
        primary = "#151515",
        onPrimary = "#FFFFFF",
        ember = "#E4572E",
        emberText = "#B33F1C",
        line = "#E2E0DA"
    )

    val INK_EMBER_DARK_PALETTE = ThemeVariantPalette(
        bg = "#0C0C0C",
        surface = "#161616",
        surfaceSunken = "#111111",
        text = "#F1F0EC",
        text2 = "#9A9893",
        primary = "#F1F0EC",
        onPrimary = "#111111",
        ember = "#FF7A45",
        emberText = "#FF9468",
        line = "#262626"
    )

    val BUILTIN_THEME_PACKS: List<PluginThemePack> = listOf(
        PluginThemePack(
            packId = "ink_ember_classic",
            name = "Ink & Ember Classic",
            description = "High-contrast archival warm paper & charcoal soot with verified AA contrast.",
            light = INK_EMBER_LIGHT_PALETTE,
            dark = INK_EMBER_DARK_PALETTE
        ),
        PluginThemePack(
            packId = "cedar_stone_paper",
            name = "Cedar & Stone Paper",
            description = "Calm botanical slate primary ink paired with warm sandstone paper.",
            light = ThemeVariantPalette(
                bg = "#F4F3EE",
                surface = "#FCFBF8",
                surfaceSunken = "#EAE7DF",
                text = "#141715",
                text2 = "#505651",
                primary = "#1F3A2E",
                onPrimary = "#FFFFFF",
                ember = "#C2542D",
                emberText = "#9C3E1C",
                line = "#DDD8CE"
            ),
            dark = ThemeVariantPalette(
                bg = "#0F1210",
                surface = "#171C19",
                surfaceSunken = "#121614",
                text = "#EDF0EC",
                text2 = "#9CA69E",
                primary = "#D9E4DC",
                onPrimary = "#101914",
                ember = "#F2865E",
                emberText = "#FFA685",
                line = "#28302B"
            )
        ),
        PluginThemePack(
            packId = "archival_high_contrast",
            name = "Archival Mono Contrast",
            description = "Maximum legibility AAA-leaning ink pairs designed for low-vision clarity.",
            light = ThemeVariantPalette(
                bg = "#F8F8F6",
                surface = "#FFFFFF",
                surfaceSunken = "#ECECE8",
                text = "#080808",
                text2 = "#3B3B38",
                primary = "#080808",
                onPrimary = "#FFFFFF",
                ember = "#B8360F",
                emberText = "#8E280A",
                line = "#C8C8C2"
            ),
            dark = ThemeVariantPalette(
                bg = "#050505",
                surface = "#121212",
                surfaceSunken = "#0B0B0B",
                text = "#FAFAF7",
                text2 = "#C7C7C0",
                primary = "#FAFAF7",
                onPrimary = "#080808",
                ember = "#FF8A5C",
                emberText = "#FFA985",
                line = "#333330"
            )
        )
    )

    val ALLOWLISTED_FONT_STACK_LABELS: Map<String, String> = mapOf(
        "system-sans" to "System Clean Sans",
        "inter" to "Inter Geometric",
        "serif-editorial" to "Editorial Serif",
        "mono-tabular" to "Tabular Monospace",
        "rounded-humanist" to "Calm Humanist Sans",
        "system-mono" to "System Monospace"
    )

    val BUILTIN_FONT_PACKS: List<PluginFontPack> = listOf(
        PluginFontPack(
            packId = "cairn_default_sans",
            name = "Cairn System Sans (1.0x)",
            displayFont = "inter",
            bodyFont = "system-sans",
            monoFont = "mono-tabular",
            scaleFactor = 1.0
        ),
        PluginFontPack(
            packId = "editorial_journal_serif",
            name = "Journal Editorial Serif",
            displayFont = "serif-editorial",
            bodyFont = "system-sans",
            monoFont = "mono-tabular",
            scaleFactor = 1.05
        ),
        PluginFontPack(
            packId = "large_clarity_print",
            name = "Large Clarity (1.2x)",
            displayFont = "rounded-humanist",
            bodyFont = "rounded-humanist",
            monoFont = "mono-tabular",
            scaleFactor = 1.2
        )
    )

    val BUILTIN_MOTION_PACKS: List<PluginMotionPack> = listOf(
        PluginMotionPack(
            packId = "calm_instant",
            name = "Zero Motion (Instant)",
            durationMs = 0,
            easing = "linear",
            obeysReducedMotion = true
        ),
        PluginMotionPack(
            packId = "ink_crisp",
            name = "Ink Crisp (120ms)",
            durationMs = 120,
            easing = "ease-out",
            obeysReducedMotion = true
        ),
        PluginMotionPack(
            packId = "gentle_ease",
            name = "Gentle Paper Ease (220ms)",
            durationMs = 220,
            easing = "cubic-bezier(0.2, 0.8, 0.2, 1)",
            obeysReducedMotion = true
        )
    )

    val BUILTIN_AUDIO_PACK = PluginAudioPack(
        packId = "cairn_mindfulness_chimes",
        name = "Mindfulness Bells & Focus Chimes",
        description = "Bounded procedural non-alarm audio tones for meditation, breathing, and timer end cues.",
        alarmChannelTouched = false,
        tones = listOf(
            PluginAudioToneSpec(
                toneId = "tone_tibetan_bowl",
                label = "Warm Singing Bowl",
                category = "mindfulness_bell",
                waveform = "sine",
                frequenciesHz = listOf(432.0, 648.0),
                durationMs = 1200,
                gainCap = 0.35,
                channelIsolation = "NON_ALARM_MEDIA_ONLY"
            ),
            PluginAudioToneSpec(
                toneId = "tone_ember_chime",
                label = "Clear Focus Chime",
                category = "focus_chime",
                waveform = "triangle",
                frequenciesHz = listOf(528.0, 792.0),
                durationMs = 750,
                gainCap = 0.30,
                channelIsolation = "NON_ALARM_MEDIA_ONLY"
            ),
            PluginAudioToneSpec(
                toneId = "tone_breath_bell",
                label = "Soft Breath Pacer Cue",
                category = "breath_cue",
                waveform = "sine",
                frequenciesHz = listOf(396.0),
                durationMs = 600,
                gainCap = 0.28,
                channelIsolation = "NON_ALARM_MEDIA_ONLY"
            )
        )
    )

    val BUILTIN_WATCH_DIAL_CATALOG: List<WatchDialPreset> = listOf(
        WatchDialPreset(
            dialId = "dial_minimal_ring",
            name = "Ink Minimal Habit Ring",
            layout = "minimal_ring",
            accentToken = "primary",
            showsNextBlockWindow = false,
            showsHabitRatio = true,
            syncStatus = "PREVIEW_ONLY_NO_WEARABLE_SDK"
        ),
        WatchDialPreset(
            dialId = "dial_ember_focus_arc",
            name = "Ember Focus Window Arc",
            layout = "focus_arc",
            accentToken = "secondary",
            showsNextBlockWindow = true,
            showsHabitRatio = true,
            syncStatus = "PREVIEW_ONLY_NO_WEARABLE_SDK"
        ),
        WatchDialPreset(
            dialId = "dial_circadian_quadrant",
            name = "Circadian 4-Quadrant Day",
            layout = "circadian_quadrant",
            accentToken = "primary",
            showsNextBlockWindow = true,
            showsHabitRatio = false,
            syncStatus = "PREVIEW_ONLY_NO_WEARABLE_SDK"
        ),
        WatchDialPreset(
            dialId = "dial_breath_cadence",
            name = "Breath Pacer Radial",
            layout = "breath_cadence",
            accentToken = "surfaceVariant",
            showsNextBlockWindow = false,
            showsHabitRatio = false,
            syncStatus = "PREVIEW_ONLY_NO_WEARABLE_SDK"
        )
    )

    private val hexColorRegex = Regex("^#[0-9a-fA-F]{6}$")

    fun parseHexRgb(hex: String): Triple<Int, Int, Int>? {
        val clean = hex.trim()
        if (!hexColorRegex.matches(clean)) return null
        val r = clean.substring(1, 3).toIntOrNull(16) ?: return null
        val g = clean.substring(3, 5).toIntOrNull(16) ?: return null
        val b = clean.substring(5, 7).toIntOrNull(16) ?: return null
        return Triple(r, g, b)
    }

    fun relativeLuminance(hex: String): Double? {
        val (r, g, b) = parseHexRgb(hex) ?: return null
        fun toLinear(c: Int): Double {
            val s = c / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * toLinear(r) + 0.7152 * toLinear(g) + 0.0722 * toLinear(b)
    }

    fun computeWcagContrastRatio(fgHex: String, bgHex: String): Double {
        val l1 = relativeLuminance(fgHex) ?: return 0.0
        val l2 = relativeLuminance(bgHex) ?: return 0.0
        val hi = max(l1, l2)
        val lo = min(l1, l2)
        val raw = (hi + 0.05) / (lo + 0.05)
        return (raw * 100.0).roundToInt() / 100.0
    }

    fun auditAndApplyThemePack(candidate: PluginThemePack): ThemePackAuditReport {
        val checks = mutableListOf<ContrastPairCheck>()
        val failingReasons = mutableListOf<String>()

        fun checkPalette(mode: String, p: ThemeVariantPalette) {
            data class PairReq(val label: String, val fg: String, val bg: String, val min: Double)
            val pairs = listOf(
                PairReq("text on bg", p.text, p.bg, 4.5),
                PairReq("text on surface", p.text, p.surface, 4.5),
                PairReq("text2 on surface", p.text2, p.surface, 4.5),
                PairReq("onPrimary on primary", p.onPrimary, p.primary, 4.5),
                PairReq("emberText on surface", p.emberText, p.surface, 3.0)
            )
            pairs.forEach { pair ->
                val ratio = computeWcagContrastRatio(pair.fg, pair.bg)
                val passed = ratio >= pair.min
                checks += ContrastPairCheck(
                    mode = mode,
                    pairLabel = pair.label,
                    fgHex = pair.fg,
                    bgHex = pair.bg,
                    ratio = ratio,
                    minRequired = pair.min,
                    passed = passed
                )
                if (!passed) {
                    failingReasons += "$mode ${pair.label} (${pair.fg} on ${pair.bg}) = $ratio:1 < ${pair.min}:1 minimum"
                }
            }
        }

        checkPalette("light", candidate.light)
        checkPalette("dark", candidate.dark)

        val valid = failingReasons.isEmpty()
        return ThemePackAuditReport(
            valid = valid,
            passedWcagAa = valid,
            rolledBackToDefault = !valid,
            effectivePack = if (valid) candidate else BUILTIN_THEME_PACKS.first(),
            checks = checks,
            failingReasons = failingReasons
        )
    }

    fun validateFontPack(pack: PluginFontPack): FontPackValidationResult {
        val issues = mutableListOf<String>()
        if (!ALLOWLISTED_FONT_STACK_LABELS.containsKey(pack.displayFont)) {
            issues += "Display font '${pack.displayFont}' is outside local allowlist."
        }
        if (!ALLOWLISTED_FONT_STACK_LABELS.containsKey(pack.bodyFont)) {
            issues += "Body font '${pack.bodyFont}' is outside local allowlist."
        }
        if (pack.monoFont != "mono-tabular" && pack.monoFont != "system-mono") {
            issues += "Mono font '${pack.monoFont}' is outside local allowlist."
        }
        if (pack.scaleFactor.isNaN() || pack.scaleFactor < 0.9 || pack.scaleFactor > 2.0) {
            issues += "Font scaleFactor ${pack.scaleFactor} must stay within 0.9x..2.0x accessibility bounds."
        }
        val rounded = (pack.scaleFactor * 100.0).roundToInt() / 100.0
        return FontPackValidationResult(
            valid = issues.isEmpty(),
            issues = issues,
            normalizedPack = if (issues.isEmpty()) pack.copy(scaleFactor = rounded) else BUILTIN_FONT_PACKS.first()
        )
    }

    fun resolveEffectiveMotion(pack: PluginMotionPack, hostReducedMotion: Boolean): ResolvedMotionRuntime {
        val issues = mutableListOf<String>()
        if (pack.durationMs < 0 || pack.durationMs > 350) {
            issues += "Animation duration ${pack.durationMs}ms exceeds 350ms safety cap."
        }
        if (!pack.obeysReducedMotion) {
            issues += "Motion pack must declare obeysReducedMotion = true."
        }
        if (hostReducedMotion || issues.isNotEmpty() || pack.durationMs == 0) {
            return ResolvedMotionRuntime(
                effectiveDurationMs = 0,
                easing = "linear",
                motionMode = "reduced_static",
                validationIssues = issues,
                packName = "Reduced Static (0ms)"
            )
        }
        return ResolvedMotionRuntime(
            effectiveDurationMs = pack.durationMs,
            easing = pack.easing,
            motionMode = "bounded_compositor",
            validationIssues = emptyList(),
            packName = pack.name
        )
    }

    fun validateAudioPack(pack: PluginAudioPack): AudioPackValidationResult {
        val issues = mutableListOf<String>()
        if (pack.alarmChannelTouched) {
            issues += "Audio pack must set alarmChannelTouched = false (strict AlarmManager isolation)."
        }
        if (pack.tones.isEmpty() || pack.tones.size > 12) {
            issues += "Audio pack must contain 1..12 bounded procedural tones."
        }
        pack.tones.forEach { t ->
            if (t.channelIsolation != "NON_ALARM_MEDIA_ONLY") {
                issues += "Tone '${t.toneId}' must declare channelIsolation = NON_ALARM_MEDIA_ONLY."
            }
            if (t.durationMs < 80 || t.durationMs > 2500) {
                issues += "Tone '${t.toneId}' duration ${t.durationMs}ms outside 80..2500ms cap."
            }
            if (t.gainCap <= 0.0 || t.gainCap > 0.45) {
                issues += "Tone '${t.toneId}' gainCap ${t.gainCap} outside 0.01..0.45 cap."
            }
            if (t.frequenciesHz.isEmpty() || t.frequenciesHz.any { it < 110.0 || it > 1760.0 }) {
                issues += "Tone '${t.toneId}' frequencies must stay in 110..1760 Hz."
            }
        }
        return AudioPackValidationResult(valid = issues.isEmpty(), issues = issues)
    }

    fun requestGuardedRingtoneAssignment(
        tone: PluginAudioToneSpec,
        userConfirmed: Boolean,
        isAlarmChannelTarget: Boolean
    ): RingtoneCatalogAssignmentResult {
        if (isAlarmChannelTarget) {
            return RingtoneCatalogAssignmentResult(
                ok = false,
                status = "rejected",
                message = "Blocked: Protected AlarmChannelManager & Direct Boot alarm channels cannot be overridden by plugins."
            )
        }
        if (tone.channelIsolation != "NON_ALARM_MEDIA_ONLY") {
            return RingtoneCatalogAssignmentResult(
                ok = false,
                status = "rejected",
                message = "Tone does not enforce NON_ALARM_MEDIA_ONLY channel isolation."
            )
        }
        if (!userConfirmed) {
            return RingtoneCatalogAssignmentResult(
                ok = false,
                status = "cancelled",
                message = "Explicit user confirmation required before changing mindfulness cue tone."
            )
        }
        return RingtoneCatalogAssignmentResult(
            ok = true,
            status = "assigned_preview_cue",
            message = "Assigned '${tone.label}' as optional mindfulness/timer cue (non-alarm media channel).",
            assignedToneId = tone.toneId
        )
    }

    /**
     * Plays a strictly bounded procedural sine/triangle chime using USAGE_MEDIA (never USAGE_ALARM).
     * Safely returns false if invoked in a headless JVM test without an Android audio mixer.
     */
    fun previewAudioToneSafe(tone: PluginAudioToneSpec): Boolean {
        if (tone.channelIsolation != "NON_ALARM_MEDIA_ONLY") return false
        return runCatching {
            val sampleRate = 22050
            val totalMs = tone.durationMs.coerceIn(80, 1800)
            val numSamples = (sampleRate * totalMs) / 1000
            val pcm = ShortArray(numSamples)
            val freqs = tone.frequenciesHz.ifEmpty { listOf(432.0) }
            val stepSamples = max(1, numSamples / freqs.size)
            val cappedGain = tone.gainCap.coerceIn(0.01, 0.35)
            for (i in 0 until numSamples) {
                val freqIdx = min(freqs.lastIndex, i / stepSamples)
                val freq = freqs[freqIdx].coerceIn(110.0, 1760.0)
                val localPos = (i % stepSamples).toDouble() / stepSamples.toDouble()
                val env = min(1.0, localPos * 8.0) * (1.0 - localPos).coerceAtLeast(0.0)
                val phase = 2.0 * PI * freq * (i.toDouble() / sampleRate.toDouble())
                val wave = if (tone.waveform == "triangle") {
                    2.0 / PI * kotlin.math.asin(sin(phase))
                } else {
                    sin(phase)
                }
                pcm[i] = (wave * env * cappedGain * Short.MAX_VALUE).roundToInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            stopAudioPreviewSafe()
            val generation = previewGeneration.incrementAndGet()
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(pcm.size * 2)
                .build()
            activePreviewTrack.set(track)
            track.write(pcm, 0, pcm.size)
            track.play()
            previewReleaseExecutor.schedule(
                {
                    runCatching {
                        if (previewGeneration.get() == generation && activePreviewTrack.compareAndSet(track, null)) {
                            runCatching { track.stop() }
                            runCatching { track.release() }
                        }
                    }
                },
                totalMs.coerceIn(50, 15_000).toLong() + 120L,
                TimeUnit.MILLISECONDS
            )
            true
        }.getOrDefault(false)
    }

    fun validateAppearancePackBundle(bundle: PluginAppearancePackBundle?): AudioPackValidationResult {
        if (bundle == null) return AudioPackValidationResult(valid = true, issues = emptyList())
        val issues = mutableListOf<String>()
        bundle.themePack?.let { tp ->
            val audit = auditAndApplyThemePack(tp)
            if (!audit.valid) issues.addAll(audit.failingReasons)
        }
        bundle.fontPack?.let { fp ->
            val fr = validateFontPack(fp)
            if (!fr.valid) issues.addAll(fr.issues)
        }
        bundle.motionPack?.let { mp ->
            val mr = resolveEffectiveMotion(mp, hostReducedMotion = false)
            issues.addAll(mr.validationIssues)
        }
        bundle.audioPack?.let { ap ->
            val ar = validateAudioPack(ap)
            if (!ar.valid) issues.addAll(ar.issues)
        }
        bundle.watchCatalog.orEmpty().forEach { w ->
            if (w.syncStatus != "PREVIEW_ONLY_NO_WEARABLE_SDK") {
                issues += "Watch preset '${w.dialId}' must declare syncStatus = PREVIEW_ONLY_NO_WEARABLE_SDK."
            }
        }
        return AudioPackValidationResult(valid = issues.isEmpty(), issues = issues)
    }

    fun builtinAppearanceCatalog(): DiscoveredAppearanceCatalog = DiscoveredAppearanceCatalog(
        themePacks = BUILTIN_THEME_PACKS.map {
            DiscoveredThemePackEntry(it, "host.builtin", "Cairn Built-In", passedWcagAa = true)
        },
        fontPacks = BUILTIN_FONT_PACKS.map {
            DiscoveredFontPackEntry(it, "host.builtin", "Cairn Built-In")
        },
        motionPacks = BUILTIN_MOTION_PACKS.map {
            DiscoveredMotionPackEntry(it, "host.builtin", "Cairn Built-In")
        },
        audioPacks = listOf(
            DiscoveredAudioPackEntry(BUILTIN_AUDIO_PACK, "host.builtin", "Cairn Built-In")
        ),
        watchDials = BUILTIN_WATCH_DIAL_CATALOG.map {
            DiscoveredWatchDialEntry(it, "host.builtin", "Cairn Built-In")
        }
    )

    fun discoverInstalledAppearanceCatalog(
        store: IsolatedPluginStore,
        hostProfile: HostCompatibilityProfile = HostCompatibilityProfile()
    ): DiscoveredAppearanceCatalog {
        val base = builtinAppearanceCatalog()
        val themePacks = base.themePacks.toMutableList()
        val fontPacks = base.fontPacks.toMutableList()
        val motionPacks = base.motionPacks.toMutableList()
        val audioPacks = base.audioPacks.toMutableList()
        val watchDials = base.watchDials.toMutableList()

        val registry = store.loadRegistrySafe()
        for (rec in registry.plugins) {
            if (rec.lifecycleState != PluginLifecycleState.ENABLED.id) continue
            val bundle = store.loadActivePackage(rec.pluginId, hostProfile).getOrNull() ?: continue
            val pack = bundle.document.appearancePack ?: continue
            val caps = rec.approvedCapabilities.toSet()

            if (pack.themePack != null && PluginCapability.PLUGIN_APPEARANCE_THEME_PACK.id in caps) {
                val audit = auditAndApplyThemePack(pack.themePack)
                if (audit.valid) {
                    val entry = DiscoveredThemePackEntry(pack.themePack, rec.pluginId, rec.displayName, passedWcagAa = true)
                    val idx = themePacks.indexOfFirst { it.pack.packId == pack.themePack.packId }
                    if (idx >= 0) themePacks[idx] = entry else themePacks += entry
                }
            }

            if (pack.fontPack != null && PluginCapability.PLUGIN_APPEARANCE_FONT_PACK.id in caps) {
                val fc = validateFontPack(pack.fontPack)
                if (fc.valid) {
                    val entry = DiscoveredFontPackEntry(fc.normalizedPack, rec.pluginId, rec.displayName)
                    val idx = fontPacks.indexOfFirst { it.pack.packId == fc.normalizedPack.packId }
                    if (idx >= 0) fontPacks[idx] = entry else fontPacks += entry
                }
            }

            if (pack.motionPack != null && PluginCapability.PLUGIN_APPEARANCE_MOTION_PACK.id in caps) {
                val mr = resolveEffectiveMotion(pack.motionPack, hostReducedMotion = false)
                if (mr.validationIssues.isEmpty()) {
                    val entry = DiscoveredMotionPackEntry(pack.motionPack, rec.pluginId, rec.displayName)
                    val idx = motionPacks.indexOfFirst { it.pack.packId == pack.motionPack.packId }
                    if (idx >= 0) motionPacks[idx] = entry else motionPacks += entry
                }
            }

            if (pack.audioPack != null && (PluginCapability.PLUGIN_MEDIA_AUDIO_PACK.id in caps || PluginCapability.PLUGIN_MEDIA_RINGTONE_CATALOG.id in caps)) {
                val ac = validateAudioPack(pack.audioPack)
                if (ac.valid) {
                    val entry = DiscoveredAudioPackEntry(pack.audioPack, rec.pluginId, rec.displayName)
                    val idx = audioPacks.indexOfFirst { it.pack.packId == pack.audioPack.packId }
                    if (idx >= 0) audioPacks[idx] = entry else audioPacks += entry
                }
            }

            if (!pack.watchCatalog.isNullOrEmpty() &&
                PluginCapability.PLUGIN_APPEARANCE_WATCH_CATALOG.id in caps
            ) {
                pack.watchCatalog.forEach { dial ->
                    if (dial.syncStatus == "PREVIEW_ONLY_NO_WEARABLE_SDK") {
                        val entry = DiscoveredWatchDialEntry(dial, rec.pluginId, rec.displayName)
                        val idx = watchDials.indexOfFirst { it.dial.dialId == dial.dialId }
                        if (idx >= 0) watchDials[idx] = entry else watchDials += entry
                    }
                }
            }
        }

        return DiscoveredAppearanceCatalog(
            themePacks = themePacks,
            fontPacks = fontPacks,
            motionPacks = motionPacks,
            audioPacks = audioPacks,
            watchDials = watchDials
        )
    }

    fun formatWatchDialProjectionSummary(
        dial: WatchDialPreset,
        todayProj: TodaySummaryProjection,
        timeBlockProj: TimeBlockSummaryProjection
    ): WatchDialProjectionSummary {
        val total = max(0, todayProj.totalHabitsCount)
        val completed = todayProj.completedHabitsCount.coerceIn(0, total)
        val progressPercent = if (total > 0) ((completed.toDouble() / total.toDouble()) * 100.0).roundToInt() else 0
        val primaryMetric = if (dial.showsHabitRatio) {
            "$completed/$total habits"
        } else {
            "${timeBlockProj.completedMinutesTotal}/${timeBlockProj.plannedMinutesTotal} min"
        }
        return WatchDialProjectionSummary(
            dialId = dial.dialId,
            dialName = dial.name,
            primaryMetric = primaryMetric,
            progressPercent = progressPercent,
            nextWindowText = if (dial.showsNextBlockWindow) timeBlockProj.nextWindowLabel else "Preview dial focus only",
            energyModeLabel = if (todayProj.energyMode == "low_energy") "Low-Energy" else "Standard",
            showsHabitRatio = dial.showsHabitRatio,
            showsNextBlockWindow = dial.showsNextBlockWindow,
            syncStatus = dial.syncStatus
        )
    }
}
