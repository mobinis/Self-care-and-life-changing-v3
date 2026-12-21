# Cairn — Voice and Communication Practice Specification

**Phase:** 2.5 | **Status:** `PROPOSED` *(Documentation-Only; Phase 3 NOT Authorized)* | **Reconciles:** `OD-11` (Optional voice recording & speech analysis), `OD-06` (English speaking & communication), `OD-03`, `OD-07`  
**Date:** 2026-12-21  
**Codebase Baseline (`VERIFIED FACT`):** `0` audio recording, playback, or speech recognition classes exist in the current repository (`NONE_FOUND`).  
**Platform Research Grounding (`2026-12-21`):** Android `developer.android.com` foreground service (`foregroundServiceType="microphone"`), `RECORD_AUDIO`, and `SpeechRecognizer` main-thread/lifecycle requirements (API 34–36).  
**Governance Authority:** [`CAIRN_MASTER_CONTEXT.md`](../../governance/CAIRN_MASTER_CONTEXT.md) · [`CURRENT_PROJECT_STATE.md`](../../governance/CURRENT_PROJECT_STATE.md) · [`DECISION_REGISTER.md`](../../governance/DECISION_REGISTER.md) · [`PRODUCT_ROADMAP.md`](../../governance/PRODUCT_ROADMAP.md) · [`ENGINEERING_LESSONS.md`](../../governance/ENGINEERING_LESSONS.md) · [`VERIFICATION_LEDGER.md`](../../governance/VERIFICATION_LEDGER.md)

---

## 1. Design Philosophy & Hard Honesty Boundaries (`OD-11`)

Voice practice must help the user improve real speaking clarity, pacing, structure, and English articulation **without violating privacy or faking intelligence**:
1. **100% Optional:** All communication, English, and psychology drills remain fully usable with **no microphone permission** (silent timed speaking prompt + self-check rubric).
2. **Local-First by Default:** Audio files live exclusively in private encrypted/sandboxed app storage and never leave the device unless the user explicitly exports a clip or opts into a cloud transcription/AI review step.
3. **Zero Pseudoscientific Claims:** Cairn **never** claims to detect *"confidence"*, *"truthfulness"*, *"intelligence"*, *"charisma"*, or *"emotional pathology"* from pitch, volume, or waveform data.

---

## 2. Recording Lifecycle, Storage & Android OS Constraints (API 26–36)

### 2.1 Permission & Foreground Constraints
- **Just-In-Time Permission:** Do **not** ask for `RECORD_AUDIO` at app onboarding. Request `RECORD_AUDIO` only when the user explicitly taps **"Record Practice"**; if denied or permanently denied, display a calm inline alternative (*"Practise silently with timer, or open Android Settings to enable Mic"*).
- **Foreground Scope Default (Recommended v1):** Keep recording **strictly bound to active foreground practice screen** (`WakeLock`/screen-on optional while drill running), stopping and finalizing cleanly in `onStop` / incoming phone call (`AudioManager` audio focus loss). *Rationale:* Avoids needing `FOREGROUND_SERVICE_MICROPHONE` (`API 34+`) persistent notification complexity unless the user explicitly toggles background recording later.
- **If Background Recording Added Later:** Manifest must declare `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MICROPHONE`, and `android:foregroundServiceType="microphone"` launched strictly from foreground user interaction per Android 14–16 rules.

### 2.2 File Format, Encryption & Backup Rules
- **Format:** Record `AAC/M4A` (`MediaRecorder` / `MediaCodec`, 16–44.1 kHz mono) for compact storage (~`0.5 MB/min`), OR temporary PCM stream during active recording to compute local DSP metrics before finalizing M4A.
- **Storage Location:** `context.filesDir/voice_recordings/{uuid}.m4a` (excluded from `backup_rules.xml` and `data_extraction_rules.xml` by default, matching `imported_media` hygiene!). Optional **AES-GCM encrypted-at-rest wrapper** (decrypt-to-temp-memory or `MediaDataSource` stream on playback) so rooted/device-dump backups cannot read raw audio.
- **Audio Interruptions:** Handle `AUDIOFOCUS_LOSS`, Bluetooth HFP headset switches, low-storage errors (`< 50 MB` free guard), and process death (flush partial file metadata safely rather than corrupting container).

---

## 3. Three Distinct Analysis Tiers (Objective vs. Estimate vs. Subjective)

The UI **must visually separate** these three sources on every Practice Review card:

| Tier | Source | Exact Metrics / Outputs Shown | Explicit Limits & Consent |
|---|---|---|---|
| **Tier 1: Objective Signal Metrics** (100% On-Device DSP, Offline) | Pure Kotlin/PCM analyzer (`AudioRecord` / decoded frames) | - Total duration (`mm:ss`)<br>- Speaking vs. silence/pause percentage (calibrated noise-floor threshold)<br>- Longest pause duration<br>- Volume floor / clipping alert (*"Too quiet"* / *"Mic clipping"*)<br>- Simple cadence variability (syllable/energy envelope bursts) | Labeled **`Measured Audio Signal`**. Explicitly notes: *"Pauses can be intentional emphasis or hesitation—only you know which."* |
| **Tier 2: Optional Speech-to-Text & AI Review** (Opt-In) | **2A:** On-device `SpeechRecognizer` (Android main-thread lifecycle; availability varies by OEM/Google app)<br>**2B:** User-approved Cloud STT / Multimodal AI (`OD-03`) | - Draft transcript (`SpeechRecognizer` partial/final)<br>- Approximate words-per-minute (WPM)<br>- Repeated filler-word count (from transcript text, marked *approximate*)<br>- Optional AI critique of *argument clarity / structure / English phrasing* | **2A:** Requires explicit toggle; warns if offline recognizer not installed on device.<br>**2B:** Requires **separate explicit consent dialog** before sending any audio/transcript off-device. Labeled **`AI Estimate — May Contain Errors`**. |
| **Tier 3: User Self-Assessment Rubric** (Highest Learning Value) | User playback + A/B compare (`Attempt 1` vs `Attempt 2`) | Structured prompt checklist (e.g., *"Stated main point in first 10 seconds"*, *"Avoided rushing ending"*, *"Held boundary without apologizing"*) | Labeled **`Self-Check`**. Drives Competence (`OD-08`) far more reliably than automated scores. |

---

## 4. Playback, Retention, Deletion & Export Controls

1. **Instant A/B Playback:** Scrubbable waveform/progress bar, `0.85x / 1.0x / 1.25x` playback speed, side-by-side comparison of *Baseline Attempt* vs *Latest Attempt* for the same drill.
2. **Retention Policy Controls (`You -> Privacy -> Voice Retention`):**
   - Default: **Keep locally until user deletes** OR configurable auto-prune (*After 7 days / 30 days / Keep starred only*).
3. **Permanent Deletion:** Tapping **Delete Recording** deletes both the Room metadata row and physically unlinks the `.m4a`/encrypted file immediately (and zeroes temp buffers).
4. **Explicit User Export:** Single-clip Android ShareSheet export (`FileProvider`, temporary URI grant) or inclusion in password-encrypted `.scb` backup **only when user checks *"Include Voice Recordings (increases size)"***.

---

## 5. Grounded Speaking & Communication Practice Workflows (`OD-06`)
- **English Articulation & Fluency Drill:** Read/speak daily prompt (60s) -> replay waveform -> compare pronunciation clarity against self-notes -> log targeted phrase into `Learn` recall queue.
- **Unscripted Impromptu Speaking (PREP Method):** 60s timer (`Point -> Reason -> Example -> Point`) -> inspect pause ratio & pacing -> save best takeaway to `Vault -> Playbook`.
- **Assertive Boundary Rehearsal:** Practice saying a calm refusal out loud -> listen back to verify steady pace (not rushed) -> mark drill completed in Competence tracker (`OD-08`).
