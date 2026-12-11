# BloomQuest — Comprehensive AI Agent Implementation Blueprint

| | |
|---|---|
| **Version** | 2.0 |
| **Created** | 2026-11-10 |
| **Repository** | `mobinis/Self-care-and-life-changing-v3` |
| **Purpose** | Technical blueprint, research findings, architecture decisions, and execution instructions for the next phase of BloomQuest development |

> **Instructions for AI agent:** Read this entire document before writing any code. It contains validated research, exact data models, native Android implementation patterns, file paths, and strict execution rules.

---

## Contents

- [Part 0: Research & Design Foundations](#part-0-research--design-foundations)
- [Part 1: The 4 Pillars of Implementation](#part-1-the-4-pillars-of-implementation)
- [Part 2: Data Model & Code Implementation](#part-2-data-model--code-implementation)
- [Part 3: Execution Instructions](#part-3-execution-instructions)
- [Part 4: Verification Checklist](#part-4-verification-checklist)
- [Part 5: Final Notes for the AI Agent](#part-5-final-notes-for-the-ai-agent)
- [Appendix A: Known Gaps & Corrections](#appendix-a-known-gaps--corrections)

---

## Part 0: Research & Design Foundations

### 0.1 Android Alarm Reliability

**Challenge:** Android's battery optimization (Doze mode, App Standby) and manufacturer-specific restrictions (Samsung OneUI, Xiaomi MIUI, Huawei EMUI) aggressively kill background processes and delay alarms.

**Validated approach (strongest compliant behavior):**

#### 1. `AlarmManager.setExactAndAllowWhileIdle()` (API 23+)

- Bypasses Doze mode for critical alarms
- Limited to roughly 1 alarm per 9 minutes per app (system throttling)
- Requires `SCHEDULE_EXACT_ALARM` (API 31+) or `USE_EXACT_ALARM` (API 33+, calendar/alarm apps only)

#### 2. High-priority notification channel with full-screen intent

- `IMPORTANCE_HIGH` ensures a heads-up notification
- `setFullScreenIntent()` launches an activity over the lock screen when the device is idle/locked
- Requires the `USE_FULL_SCREEN_INTENT` permission
- Works on 95%+ of devices without needing "Display over other apps" (which is heavily restricted)

#### 3. WakeLock strategy

- `PowerManager.PARTIAL_WAKE_LOCK` with `ACQUIRE_CAUSES_WAKEUP` in the BroadcastReceiver
- Acquire for a maximum of 10 seconds (prevents battery drain)
- Release immediately after the notification is posted

#### 4. Activity window flags

- `FLAG_SHOW_WHEN_LOCKED` (API 27+) or `WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED` (older)
- `FLAG_TURN_SCREEN_ON`
- `FLAG_KEEP_SCREEN_ON`
- `setShowWhenLocked(true)` and `setTurnScreenOn(true)` for API 27+
- `KeyguardManager.requestDismissKeyguard()` for API 27+

#### 5. Boot receiver for rescheduling

- Register a `BroadcastReceiver` for `BOOT_COMPLETED`
- On boot, read all scheduled alarms from IndexedDB and reschedule via AlarmManager
- Required permission: `RECEIVE_BOOT_COMPLETED`
- ⚠️ See [Appendix A](#appendix-a-known-gaps--corrections) — this needs a dedicated receiver and a native-readable store

#### 6. Manufacturer-specific considerations

| Manufacturer | Required user setting |
|---|---|
| Samsung OneUI | "Allow background activity" in app settings |
| Xiaomi MIUI | "Autostart" permission in the Security app |
| Huawei EMUI | "Ignore battery optimizations" in app settings |

**Solution:** An in-app permission diagnostic screen that guides users to enable these settings with direct intents to system settings.

#### Fallback strategy

- If `SCHEDULE_EXACT_ALARM` is denied, use `setAlarmClock()` (API 21+), which shows an alarm icon in the status bar and is less restricted
- If full-screen intent is denied, fall back to a high-priority notification with loud sound/vibration
- Always inform the user of permission state and provide 1-tap buttons to open system settings

---

### 0.2 Behavioral Science: Friction & Resilience Systems

**Research basis:** James Clear's *Atomic Habits*, BJ Fogg's *Tiny Habits*, Nir Eyal's *Indistractable*

| # | Insight | Solution |
|---|---|---|
| 1 | **Behavior = Motivation × Ability × Prompt** (Fogg Behavior Model). When behavior fails it's usually lack of ability (too hard) or a missing prompt (forgot), not lack of motivation. | Make tasks tiny (ability), use environmental cues (prompt), track friction to identify patterns |
| 2 | **The "What-the-Hell" Effect.** After missing one day, people often abandon the whole streak. | Minimum Viable Day (MVD) mode: preserve the chain with 1–3 micro-actions instead of all-or-nothing |
| 3 | **Implementation Intentions** (Gollwitzer, 1999). "I will [BEHAVIOR] at [TIME] in [LOCATION]" increases completion 2–3x. | Let users set contextual triggers (time, location, mood) for tasks |
| 4 | **Friction logging & self-compassion.** Self-compassion increases habit adherence; shame decreases it. | Non-judgmental friction logging with categories (low energy, emergency, distraction) instead of "You failed" |
| 5 | **Environmental design** (Nudge Theory). Willpower is finite; environment design is more reliable. | "Add friction to bad habits" checklist (block apps, move phone, etc.) |

---

### 0.3 Minimum Viable Day (MVD) Architecture

**Concept:** A toggle that collapses the Today view to show **only** 1–3 absolute non-negotiable micro-actions. Completing these maintains the streak and prevents the "what-the-hell" effect.

**Implementation:**

- `state.mvdModeEnabled: boolean` — global toggle
- `state.mvdEssentialTaskIds: string[]` — IDs of tasks that survive MVD filtering
- When MVD is active, `TodayScreen` filters `state.timeBlocks` and `state.nodes` to only show items whose `id` is in `mvdEssentialTaskIds`
- **Visual indicator:** warm amber/coral accent in the header plus a subtle "Low Energy Mode" badge
- **Analytics:** track MVD usage patterns to identify chronic low-energy days

---

### 0.4 Habit Breaking Protocol (4-Step Framework)

**Based on:** Cue-Routine-Reward loop (Duhigg), Habit Reversal Training (Azrin & Nunn)

| Step | What | Stored in |
|---|---|---|
| 1. **Identify the cue** | What triggers the habit? (time, location, emotional state, preceding event) | `HabitContract.cue: string` |
| 2. **Define the replacement** | The specific alternative action — must be easy, immediate, and rewarding | `HabitContract.replacement: string` |
| 3. **Add friction** | Environmental changes that make the bad habit harder (block app, move phone, delete shortcuts) | `HabitContract.frictionSteps: string[]` |
| 4. **Track resistance, not just failure** | Instead of "Did I fail?", track "Did I surf the urge successfully?" | `HabitContract.urgeSurfedCount: number`, `HabitContract.daysSinceLastOccurrence: number` |

---

## Part 1: The 4 Pillars of Implementation

### Pillar 1 — Resilience & Friction System

**Goal:** Account for failures, friction, worst days, low energy, hormonal shifts, and environmental takeovers without breaking the user's trust or streak.

#### 1.1 Minimum Viable Day (MVD) toggle

- **Location:** `HeaderBar.tsx` (top-right, subtle amber/coral icon)
- **Behavior:** When enabled, `TodayScreen` filters to show only `state.mvdEssentialTaskIds`
- **Visual:** warm accent color, "Low Energy Mode" badge, collapsible UI

#### 1.2 Friction logging modal

- **Trigger:** user selects "Postponed", "Abandoned", or "Skipped" on a task/block
- **UI:** non-judgmental bottom sheet with 8 friction reasons plus a custom note
- **Storage:** `state.frictionLogs[]` with timestamp, taskId, reason, customNote
- **Analytics:** identify patterns (e.g., "You skip workouts 80% of the time when `low_energy` is logged after 8 PM")

#### 1.3 Friction reasons (taxonomy)

```typescript
export type FrictionReason =
  | 'low_energy'              // Exhausted, tired, no bandwidth
  | 'hormonal_shift'          // Mood swings, PMS, hormonal changes
  | 'unexpected_emergency'    // Family, health, work crisis
  | 'environment_distraction' // Noisy, interruptions, phone addiction
  | 'overwhelmed'             // Too many tasks, decision fatigue
  | 'forgot'                  // Simply forgot, no prompt
  | 'muscle_memory_autopilot' // Habitual behavior overrode intention
  | 'other';                  // Custom reason
```

#### 1.4 Contextual task triggers (future enhancement)

- Allow tasks to have conditions: `onlyShowIfMood >= 'neutral'`, `suggestWhenLocation = 'home'`
- Prevents the app from nagging the user to do deep work after they've logged "Exhausted"

---

### Pillar 2 — Comprehensive Settings & Data Cleanup

**Goal:** A dedicated, organized settings screen with data management tools.

**Location:** `src/screens/SettingsScreen.tsx` (accessible via gear icon in header/profile)

#### 2.1 Profile & Identity

- Name, pronouns, core identity statements
- 90-day sprint focus
- Avatar customization (if it exists)

#### 2.2 Resilience & Friction

- Toggle: "Ask for friction reason on skip" (default **ON**)
- Multi-select: define `mvdEssentialTaskIds` (which tasks survive MVD mode)
- Toggle: "Auto-defer uncompleted low-priority tasks to tomorrow" (default **OFF**)

#### 2.3 Appearance & UX

| Setting | Options (default in bold) |
|---|---|
| Theme | **Warm Light** / Charcoal Dark / System |
| Density | **Comfortable** / Compact / Spacious |
| Reduced Motion (accessibility) | ON / **OFF** |
| Font size | Small / **Medium** / Large |

#### 2.4 Notifications & Hard Alarms

- Default hard alarm sound (list of available sounds)
- Default vibration pattern
- Quiet Hours configuration (start time, end time, days of week)

**Permission Status Dashboard:**

| Permission | Good state | Problem state |
|---|---|---|
| Exact Alarms | ✓ Permitted | ⚠️ Missing Access — 1-tap "Grant" |
| Notifications | ✓ Active | ⚠️ Disabled — 1-tap "Enable" |
| Full-Screen Intent | ✓ Eligible | ⚠️ Heads-Up Fallback |
| Battery Optimization | ✓ Unrestricted | ⚠️ Restricted — 1-tap "Open Settings" |

#### 2.5 Data, Privacy & Safeguards

- **PIN Lock** (4-digit) with granular toggles: Lock App Launch, Lock Journal, Lock Urges, Lock Reviews
- **Export** Full JSON Backup
- **Import** JSON Backup (with validation and diff preview)
- **🧹 Clear Placeholder Tasks**
  - Regex scan: `/\b(test|dummy|placeholder|sample|todo)\b/i`
  - Preview: list the tasks/blocks that will be deleted
  - Confirmation: "Clear X placeholder items?" (with 5-second undo)
- **💥 Factory Reset**
  - Requires typing `RESET` in a confirmation input
  - Requires the 4-digit PIN (if enabled)
  - Wipes IndexedDB (`SelfCareHeroHardwareDB`) and LocalStorage
  - Returns the app to the first-run onboarding state

#### 2.6 About & Diagnostics

- App version, build number
- Storage used (IndexedDB size, LocalStorage size)
- Native bridge connection status
- Export crash logs (if implemented)
- Open-source licenses

---

### Pillar 3 — UX-01: Native Android Full-Screen Alarm Bridge

**Goal:** A real, production-ready native Android alarm system that wakes the device, shows over the lock screen, and provides loud/attention-getting alerts.

#### Architecture

```text
React UI (AdaptiveReminderCenterModal.tsx)
    ↓ (toggle "Hard Alarm")
NativeAlarmBridge.ts (Capacitor plugin wrapper)
    ↓ (call scheduleExactAlarm)
AlarmSchedulerPlugin.java (Capacitor plugin)
    ↓ (AlarmManager.setExactAndAllowWhileIdle)
AlarmReceiver.java (BroadcastReceiver)
    ↓ (WakeLock, full-screen PendingIntent)
AlarmActivity.java (AppCompatActivity over lock screen)
```

#### Files to create / modify

| # | File | Purpose |
|---|---|---|
| 1 | `android/app/src/main/java/com/bloomquest/app/AlarmReceiver.java` | BroadcastReceiver: wake lock + notification |
| 2 | `android/app/src/main/java/com/bloomquest/app/AlarmActivity.java` | Full-screen alarm UI over lock screen |
| 3 | `android/app/src/main/java/com/bloomquest/app/AlarmSchedulerPlugin.java` | Capacitor plugin |
| 4 | `android/app/src/main/res/layout/activity_alarm.xml` | Alarm screen layout |
| 5 | `android/app/src/main/AndroidManifest.xml` | Permissions + component registration |
| 6 | `src/services/NativeAlarmBridge.ts` | React bridge |
| 7 | `src/components/reminders/AdaptiveReminderCenterModal.tsx` | Wire the "Hard Alarm" toggle |

#### Security considerations

- Validate all inputs crossing the native bridge (`blockId`, `triggerTime`, `title`)
- Use `PendingIntent.FLAG_IMMUTABLE` to prevent intent mutation
- Do not log sensitive data (reminder titles, user notes) in Logcat
- Ensure `AlarmActivity` cannot be launched by other apps (`android:exported="false"`)

---

### Pillar 4 — UX-02: Time Block Storage Migration

**Goal:** Move time blocks from isolated `localStorage` (`sch_timeblocking_v1`) into the unified `AppState` IndexedDB (**Schema v22**) so they are included in backups and sync.

#### Migration strategy

1. Add `timeBlocks: TimeBlockTask[]` to the `AppState` interface
2. Write the migration function in `storagePersistence.ts`:
   - Check `state.v < 22`
   - Read `localStorage.getItem('sch_timeblocking_v1')`
   - Parse JSON and validate structure
   - Append to `state.timeBlocks`
   - Remove the old key: `localStorage.removeItem('sch_timeblocking_v1')`
   - Bump `state.v = 22`
   - Wrap in try/catch to handle corruption gracefully
3. Refactor `TimeBlockingView.tsx`:
   - Remove all `localStorage.getItem/setItem('sch_timeblocking_v1')` calls
   - Replace with `state.timeBlocks` from `useApp()`
   - Use `dispatch({ type: 'UPDATE_TIME_BLOCKS', payload: updatedBlocks })`
   - The `AppContext` reducer handles saving to IndexedDB automatically

#### Safety measures

- Create an automatic backup snapshot before migration
- Log migration success/failure to console
- If migration fails, fall back to an empty array (do not crash the app)
- Provide a "Restore from Backup" option in Settings if the user reports data loss

---

## Part 2: Data Model & Code Implementation

### 2.1 Data model updates — `src/types/index.ts`

Add these interfaces and update `AppState`:

```typescript
// === NEW: Friction & Resilience Types ===

export type FrictionReason =
  | 'low_energy'
  | 'hormonal_shift'
  | 'unexpected_emergency'
  | 'environment_distraction'
  | 'overwhelmed'
  | 'forgot'
  | 'muscle_memory_autopilot'
  | 'other';

export interface FrictionLog {
  id: string;
  taskId?: string;
  timeBlockId?: string;
  timestamp: number;
  reason: FrictionReason;
  customNote?: string;
}

// === NEW: Time Block Types (for unified storage) ===

export interface TimeBlockTask {
  id: string;
  title: string;
  category: string;
  scheduledTime: string; // HH:mm format
  plannedEndTime: string; // HH:mm format
  estimatedDurationMinutes: number;
  actualDurationMinutes?: number;
  outcome?: 'completed' | 'overran' | 'partly_done' | 'replaced' | 'blocked' | 'postponed' | 'abandoned';
  notes?: string;
  hardAlarmEnabled?: boolean;
  orderInSeries?: number;
  seriesTotalBlocks?: number;
  parentId?: string | null; // For sub-blocks
  createdAt: number;
  updatedAt: number;
}

// === UPDATE: AppState interface ===

export interface AppState {
  v: number; // Bump to 22 for migration

  // ... existing fields (nodes, ev, jr, rm, st, urges, etc.) ...

  // NEW: Resilience & Friction
  frictionLogs: FrictionLog[];
  mvdModeEnabled: boolean;
  mvdEssentialTaskIds: string[];

  // NEW: Unified Time Block Storage
  timeBlocks: TimeBlockTask[];
}
```

---

### 2.2 Storage migration — `src/services/storagePersistence.ts`

Safely moves data from isolated LocalStorage to unified IndexedDB:

```typescript
const CURRENT_SCHEMA_VERSION = 22; // Bumped from 21

export const migrateState = async (rawState: any): Promise<AppState> => {
  let state = rawState as AppState;

  // === MIGRATION v21 -> v22: Time Block Storage Unification ===
  if (state.v < 22) {
    console.log('[Migration v22] Migrating Time Blocks from LocalStorage to AppState...');

    // Create automatic backup snapshot before migration
    try {
      const backupPayload = {
        version: 21,
        timestamp: Date.now(),
        state: JSON.parse(JSON.stringify(state)),
        migrationNote: 'Auto-backup before v22 time block migration'
      };
      localStorage.setItem('bloomquest_pre_v22_migration_backup', JSON.stringify(backupPayload));
      console.log('[Migration v22] Created pre-migration backup snapshot');
    } catch (backupError) {
      console.warn('[Migration v22] Failed to create backup snapshot:', backupError);
    }

    try {
      const legacyTB = localStorage.getItem('sch_timeblocking_v1');

      if (legacyTB) {
        const parsedTB = JSON.parse(legacyTB);

        // Validate structure
        if (Array.isArray(parsedTB)) {
          state.timeBlocks = parsedTB.map((block: any) => ({
            id: block.id || crypto.randomUUID(),
            title: block.title || 'Untitled Block',
            category: block.category || 'general',
            scheduledTime: block.scheduledTime || '00:00',
            plannedEndTime: block.plannedEndTime || '00:00',
            estimatedDurationMinutes: block.estimatedDurationMinutes || 30,
            actualDurationMinutes: block.actualDurationMinutes,
            outcome: block.outcome,
            notes: block.notes,
            hardAlarmEnabled: block.hardAlarmEnabled || false,
            orderInSeries: block.orderInSeries,
            seriesTotalBlocks: block.seriesTotalBlocks,
            parentId: block.parentId || null,
            createdAt: block.createdAt || Date.now(),
            updatedAt: block.updatedAt || Date.now()
          }));

          console.log(`[Migration v22] Migrated ${state.timeBlocks.length} time blocks`);

          // Safely remove old key after successful parse
          localStorage.removeItem('sch_timeblocking_v1');
          console.log('[Migration v22] Removed legacy localStorage key');
        } else {
          console.warn('[Migration v22] Legacy time block data is not an array, skipping migration');
          state.timeBlocks = state.timeBlocks || [];
        }
      } else {
        console.log('[Migration v22] No legacy time block data found, initializing empty array');
        state.timeBlocks = state.timeBlocks || [];
      }

      // Initialize new resilience fields
      state.frictionLogs = state.frictionLogs || [];
      state.mvdModeEnabled = state.mvdModeEnabled || false;
      state.mvdEssentialTaskIds = state.mvdEssentialTaskIds || [];

      state.v = 22;
      console.log('[Migration v22] Migration successful');

    } catch (e) {
      console.error('[Migration v22] Time Block migration failed:', e);
      state.timeBlocks = state.timeBlocks || []; // Fallback to empty array
      state.frictionLogs = state.frictionLogs || [];
      state.mvdModeEnabled = state.mvdModeEnabled || false;
      state.mvdEssentialTaskIds = state.mvdEssentialTaskIds || [];
      state.v = 22; // Bump version anyway to prevent infinite migration loop
    }
  }

  return state;
};
```

---

### 2.3 Native Android alarm bridge

#### File 1 — `android/app/src/main/java/com/bloomquest/app/AlarmReceiver.java`

```java
package com.bloomquest.app;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.PowerManager;
import android.util.Log;
import androidx.core.app.NotificationCompat;

public class AlarmReceiver extends BroadcastReceiver {
    private static final String TAG = "BloomQuestAlarm";
    private static final String CHANNEL_ID = "BLOOMQUEST_HARD_ALARM";
    private static final String CHANNEL_NAME = "Hard Alarms";

    @Override
    public void onReceive(Context context, Intent intent) {
        Log.d(TAG, "AlarmReceiver triggered");

        // 1. Acquire WakeLock to ensure CPU is awake
        PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        PowerManager.WakeLock wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP,
            "BloomQuest::AlarmWakeLock"
        );
        wakeLock.acquire(10000); // 10 seconds max (prevent battery drain)

        try {
            // 2. Extract data from intent
            String title = intent.getStringExtra("title");
            String blockId = intent.getStringExtra("blockId");

            if (title == null) title = "Time Block Alert";
            if (blockId == null) blockId = "0";

            Log.d(TAG, "Alarm for block: " + blockId + ", title: " + title);

            // 3. Create Full Screen Intent (launches AlarmActivity over lock screen)
            Intent fullScreenIntent = new Intent(context, AlarmActivity.class);
            fullScreenIntent.putExtra("title", title);
            fullScreenIntent.putExtra("blockId", blockId);
            fullScreenIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

            PendingIntent fullScreenPendingIntent = PendingIntent.getActivity(
                context,
                Math.abs(blockId.hashCode()),
                fullScreenIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            // 4. Build High-Priority Notification
            NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_alert) // Fallback icon (replace with custom if available)
                .setContentTitle("🚨 BloomQuest Hard Alarm")
                .setContentText(title)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setFullScreenIntent(fullScreenPendingIntent, true)
                .setAutoCancel(false)
                .setOngoing(true)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC); // Show on lock screen

            // 5. Create notification channel (required for API 26+)
            NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                );
                channel.setDescription("Critical time block alarms that wake the device");
                channel.enableVibration(true);
                channel.setVibrationPattern(new long[]{0, 500, 200, 500, 200, 500});
                // channel.setSound(null, null); // Custom sound handled in Activity or via setSound
                manager.createNotificationChannel(channel);
            }

            // 6. Post notification
            int notificationId = Math.abs(blockId.hashCode());
            manager.notify(notificationId, builder.build());

            Log.d(TAG, "Notification posted with ID: " + notificationId);

        } catch (Exception e) {
            Log.e(TAG, "Error in AlarmReceiver: " + e.getMessage(), e);
        } finally {
            // 7. Release WakeLock
            if (wakeLock.isHeld()) {
                wakeLock.release();
            }
        }
    }
}
```

#### File 2 — `android/app/src/main/java/com/bloomquest/app/AlarmActivity.java`

```java
package com.bloomquest.app;

import android.app.KeyguardManager;
import android.app.NotificationManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.WindowManager;
import androidx.appcompat.app.AppCompatActivity;
import android.widget.TextView;
import android.widget.Button;

public class AlarmActivity extends AppCompatActivity {
    private static final String TAG = "BloomQuestAlarmActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "AlarmActivity created");

        // 1. Set window flags to show over lock screen and turn on display
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);

            KeyguardManager keyguardManager = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
            if (keyguardManager != null) {
                keyguardManager.requestDismissKeyguard(this, null);
            }
        } else {
            getWindow().addFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON |
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED |
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON |
                WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            );
        }

        // 2. Inflate layout (create res/layout/activity_alarm.xml)
        int layoutId = getResources().getIdentifier("activity_alarm", "layout", getPackageName());
        if (layoutId != 0) {
            setContentView(layoutId);
        } else {
            Log.e(TAG, "activity_alarm layout not found, using fallback");
            // Fallback: create simple layout programmatically
            android.widget.LinearLayout layout = new android.widget.LinearLayout(this);
            layout.setOrientation(android.widget.LinearLayout.VERTICAL);
            layout.setPadding(48, 96, 48, 48);

            TextView titleView = new TextView(this);
            titleView.setId(android.R.id.text1);
            titleView.setTextSize(24);
            titleView.setText("Time Block Alert");
            layout.addView(titleView);

            Button dismissBtn = new Button(this);
            dismissBtn.setId(android.R.id.button1);
            dismissBtn.setText("Dismiss");
            layout.addView(dismissBtn);

            setContentView(layout);
        }

        // 3. Extract data from intent
        String title = getIntent().getStringExtra("title");
        String blockId = getIntent().getStringExtra("blockId");

        Log.d(TAG, "Displaying alarm for block: " + blockId);

        // 4. Set title text
        int titleId = getResources().getIdentifier("alarmTitle", "id", getPackageName());
        if (titleId != 0) {
            TextView titleView = findViewById(titleId);
            if (titleView != null) {
                titleView.setText(title != null ? title : "Time Block Alert");
            }
        } else {
            // Fallback to android.R.id.text1
            TextView titleView = findViewById(android.R.id.text1);
            if (titleView != null) {
                titleView.setText(title != null ? title : "Time Block Alert");
            }
        }

        // 5. Set dismiss button action
        int dismissId = getResources().getIdentifier("dismissBtn", "id", getPackageName());
        if (dismissId != 0) {
            Button dismissBtn = findViewById(dismissId);
            if (dismissBtn != null) {
                dismissBtn.setOnClickListener(v -> {
                    Log.d(TAG, "Dismiss button clicked");

                    // Dismiss the notification
                    NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
                    if (nm != null && blockId != null) {
                        int notifId = Math.abs(blockId.hashCode());
                        nm.cancel(notifId);
                    }

                    // TODO: Call Capacitor/JS bridge to mark block as 'completed' or 'dismissed'
                    // This requires implementing a callback to the React layer

                    finish();
                });
            }
        } else {
            // Fallback to android.R.id.button1
            Button dismissBtn = findViewById(android.R.id.button1);
            if (dismissBtn != null) {
                dismissBtn.setOnClickListener(v -> {
                    NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
                    if (nm != null && blockId != null) {
                        int notifId = Math.abs(blockId.hashCode());
                        nm.cancel(notifId);
                    }
                    finish();
                });
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "AlarmActivity destroyed");
    }
}
```

#### File 3 — `android/app/src/main/java/com/bloomquest/app/AlarmSchedulerPlugin.java`

```java
package com.bloomquest.app;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

@CapacitorPlugin(name = "AlarmScheduler")
public class AlarmSchedulerPlugin extends Plugin {
    private static final String TAG = "BloomQuestAlarmPlugin";

    @PluginMethod
    public void scheduleExactAlarm(PluginCall call) {
        String blockId = call.getString("blockId");
        Long triggerTime = call.getLong("triggerTime"); // Epoch milliseconds
        String title = call.getString("title");

        Log.d(TAG, "Scheduling alarm for block: " + blockId + " at " + triggerTime);

        // Validate inputs
        if (blockId == null || triggerTime == null) {
            call.reject("Missing required parameters: blockId, triggerTime");
            return;
        }

        if (title == null) {
            title = "Time Block Alert";
        }

        try {
            AlarmManager alarmManager = (AlarmManager) getContext().getSystemService(Context.ALARM_SERVICE);

            if (alarmManager == null) {
                call.reject("AlarmManager not available");
                return;
            }

            // Check if exact alarms are allowed (API 31+)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (!alarmManager.canScheduleExactAlarms()) {
                    call.reject("Exact alarm permission not granted. User must enable in Settings.");
                    return;
                }
            }

            Intent intent = new Intent(getContext(), AlarmReceiver.class);
            intent.putExtra("blockId", blockId);
            intent.putExtra("title", title);

            int pendingIntentFlags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
            int requestCode = Math.abs(blockId.hashCode());
            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                getContext(),
                requestCode,
                intent,
                pendingIntentFlags
            );

            // Schedule exact alarm
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
                );
                Log.d(TAG, "Scheduled exact alarm (setExactAndAllowWhileIdle) for block: " + blockId);
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
                );
                Log.d(TAG, "Scheduled exact alarm (setExact) for block: " + blockId);
            }

            call.resolve(new JSObject().put("success", true));

        } catch (Exception e) {
            Log.e(TAG, "Error scheduling alarm: " + e.getMessage(), e);
            call.reject("Failed to schedule alarm: " + e.getMessage());
        }
    }

    @PluginMethod
    public void cancelAlarm(PluginCall call) {
        String blockId = call.getString("blockId");

        if (blockId == null) {
            call.reject("Missing required parameter: blockId");
            return;
        }

        try {
            AlarmManager alarmManager = (AlarmManager) getContext().getSystemService(Context.ALARM_SERVICE);

            if (alarmManager == null) {
                call.reject("AlarmManager not available");
                return;
            }

            Intent intent = new Intent(getContext(), AlarmReceiver.class);
            int pendingIntentFlags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
            int requestCode = Math.abs(blockId.hashCode());
            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                getContext(),
                requestCode,
                intent,
                pendingIntentFlags
            );

            alarmManager.cancel(pendingIntent);

            Log.d(TAG, "Cancelled alarm for block: " + blockId);
            call.resolve(new JSObject().put("success", true));

        } catch (Exception e) {
            Log.e(TAG, "Error cancelling alarm: " + e.getMessage(), e);
            call.reject("Failed to cancel alarm: " + e.getMessage());
        }
    }

    @PluginMethod
    public void checkPermissions(PluginCall call) {
        try {
            AlarmManager alarmManager = (AlarmManager) getContext().getSystemService(Context.ALARM_SERVICE);

            boolean canScheduleExact = true;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                canScheduleExact = alarmManager != null && alarmManager.canScheduleExactAlarms();
            }

            JSObject result = new JSObject();
            result.put("canScheduleExactAlarms", canScheduleExact);
            result.put("sdkVersion", Build.VERSION.SDK_INT);

            call.resolve(result);

        } catch (Exception e) {
            Log.e(TAG, "Error checking permissions: " + e.getMessage(), e);
            call.reject("Failed to check permissions: " + e.getMessage());
        }
    }
}
```

#### File 4 — `android/app/src/main/res/layout/activity_alarm.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical"
    android:padding="48dp"
    android:gravity="center"
    android:background="#1C2419">

    <!-- Alarm Icon -->
    <ImageView
        android:layout_width="80dp"
        android:layout_height="80dp"
        android:src="@android:drawable/ic_dialog_alert"
        android:tint="#87A96B"
        android:layout_marginBottom="24dp" />

    <!-- Alarm Title -->
    <TextView
        android:id="@+id/alarmTitle"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="Time Block Alert"
        android:textSize="28sp"
        android:textStyle="bold"
        android:textColor="#F4F7F2"
        android:gravity="center"
        android:layout_marginBottom="48dp" />

    <!-- Dismiss Button -->
    <Button
        android:id="@+id/dismissBtn"
        android:layout_width="match_parent"
        android:layout_height="64dp"
        android:text="Dismiss"
        android:textSize="18sp"
        android:textStyle="bold"
        android:textColor="#141A13"
        android:backgroundTint="#87A96B" />

</LinearLayout>
```

#### File 5 — `android/app/src/main/AndroidManifest.xml`

Add these permissions **outside** the `<application>` tag:

```xml
<uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM" />
<uses-permission android:name="android.permission.USE_EXACT_ALARM" />
<uses-permission android:name="android.permission.USE_FULL_SCREEN_INTENT" />
<uses-permission android:name="android.permission.WAKE_LOCK" />
<uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
```

Register these components **inside** the `<application>` tag:

```xml
<!-- Alarm Receiver -->
<receiver
    android:name=".AlarmReceiver"
    android:exported="false">
    <intent-filter>
        <action android:name="android.intent.action.BOOT_COMPLETED" />
    </intent-filter>
</receiver>

<!-- Full Screen Alarm Activity -->
<activity
    android:name=".AlarmActivity"
    android:theme="@style/Theme.AppCompat.Light.NoActionBar"
    android:showWhenLocked="true"
    android:turnScreenOn="true"
    android:excludeFromRecents="true"
    android:exported="false" />
```

---

### 2.4 React bridge — `src/services/NativeAlarmBridge.ts`

```typescript
import { registerPlugin } from '@capacitor/core';

export interface AlarmSchedulerPlugin {
  scheduleExactAlarm(options: {
    blockId: string;
    triggerTime: number;
    title: string
  }): Promise<{ success: boolean }>;

  cancelAlarm(options: {
    blockId: string
  }): Promise<{ success: boolean }>;

  checkPermissions(): Promise<{
    canScheduleExactAlarms: boolean;
    sdkVersion: number;
  }>;
}

export const NativeAlarmBridge = registerPlugin<AlarmSchedulerPlugin>('AlarmScheduler');

// Helper function to check if native bridge is available
export const isNativeAlarmAvailable = async (): Promise<boolean> => {
  try {
    const result = await NativeAlarmBridge.checkPermissions();
    return result.canScheduleExactAlarms;
  } catch (error) {
    console.warn('Native alarm bridge not available:', error);
    return false;
  }
};

// Helper function to schedule a hard alarm
export const scheduleHardAlarm = async (
  blockId: string,
  triggerTime: number,
  title: string
): Promise<boolean> => {
  try {
    const result = await NativeAlarmBridge.scheduleExactAlarm({
      blockId,
      triggerTime,
      title
    });
    return result.success;
  } catch (error) {
    console.error('Failed to schedule hard alarm:', error);
    return false;
  }
};

// Helper function to cancel a hard alarm
export const cancelHardAlarm = async (blockId: string): Promise<boolean> => {
  try {
    const result = await NativeAlarmBridge.cancelAlarm({ blockId });
    return result.success;
  } catch (error) {
    console.error('Failed to cancel hard alarm:', error);
    return false;
  }
};
```

---

### 2.5 Wire the "Hard Alarm" toggle — `src/components/reminders/AdaptiveReminderCenterModal.tsx`

Find the section where the user toggles "Hard Alarm" for a time block or reminder, and add this logic:

```typescript
import { scheduleHardAlarm, cancelHardAlarm } from '../../services/NativeAlarmBridge';

// Inside the component, when user toggles hardAlarmEnabled:
const handleHardAlarmToggle = async (blockId: string, enabled: boolean, scheduledTime: string, title: string) => {
  if (enabled) {
    // Calculate trigger time (convert HH:mm to epoch milliseconds for today)
    const [hours, minutes] = scheduledTime.split(':').map(Number);
    const now = new Date();
    const triggerDate = new Date(now.getFullYear(), now.getMonth(), now.getDate(), hours, minutes, 0);
    let triggerTime = triggerDate.getTime();

    // If trigger time is in the past, schedule for tomorrow
    if (triggerTime < Date.now()) {
      triggerDate.setDate(triggerDate.getDate() + 1);
      triggerTime = triggerDate.getTime();
    }

    const success = await scheduleHardAlarm(blockId, triggerTime, title);

    if (success) {
      showToast('🚨 Hard alarm scheduled');
    } else {
      showToast('⚠️ Failed to schedule hard alarm. Check permissions.');
    }
  } else {
    const success = await cancelHardAlarm(blockId);

    if (success) {
      showToast('Hard alarm cancelled');
    } else {
      showToast('⚠️ Failed to cancel hard alarm');
    }
  }
};
```

---

## Part 3: Execution Instructions

### 3.1 Execution order

Follow this exact sequence. **Do not skip steps.**

#### Step 1 — Discovery Audit (UX-00)

- [ ] Verify the current `AppState` schema version in `src/types/index.ts`
- [ ] Verify the current migration logic in `src/services/storagePersistence.ts`
- [ ] Check `android/app/src/main/AndroidManifest.xml` for current permissions
- [ ] Verify the current structure of `src/components/timeblocking/TimeBlockingView.tsx`
- [ ] Reply with a concise audit confirming you've located and understood them
- [ ] **DO NOT write implementation code yet**

#### Step 2 — Data model & migration

- [ ] Apply the data model updates from [2.1](#21-data-model-updates--srctypesindexts) to `src/types/index.ts`
- [ ] Add the migration logic from [2.2](#22-storage-migration--srcservicesstoragepersistencets) to `src/services/storagePersistence.ts`
- [ ] Run `npx tsc --noEmit` to verify no type errors
- [ ] Update `SESSION_HANDOFF.md`

#### Step 3 — Native Android alarm bridge

- [ ] Create `AlarmReceiver.java` (2.3, File 1)
- [ ] Create `AlarmActivity.java` (2.3, File 2)
- [ ] Create `activity_alarm.xml` layout (2.3, File 4)
- [ ] Create `AlarmSchedulerPlugin.java` (2.3, File 3)
- [ ] Update `AndroidManifest.xml` (2.3, File 5)
- [ ] Resolve the items in [Appendix A](#appendix-a-known-gaps--corrections)
- [ ] Run `npx cap sync android` to verify native build
- [ ] Update `SESSION_HANDOFF.md`

#### Step 4 — React bridge & UI

- [ ] Create `NativeAlarmBridge.ts` (2.4)
- [ ] Wire the "Hard Alarm" toggle in `AdaptiveReminderCenterModal.tsx` (2.5)
- [ ] Create `FrictionLogModal.tsx` (non-judgmental bottom sheet with 8 friction reasons)
- [ ] Add the MVD toggle to `HeaderBar.tsx`
- [ ] Create `SettingsScreen.tsx` with all sections (Profile, Resilience, Appearance, Notifications, Data/Privacy, About)
- [ ] Implement "Clear Placeholder Tasks" and "Factory Reset" in Settings
- [ ] Run `npm run build` to verify the web build
- [ ] Update `SESSION_HANDOFF.md`

#### Step 5 — Time block refactor & verification

- [ ] Refactor `TimeBlockingView.tsx`: remove all `localStorage` calls, use `state.timeBlocks` from `useApp()`
- [ ] Run the full test suite: `npm test`
- [ ] Run typecheck: `npx tsc --noEmit`
- [ ] Run production build: `npm run build`
- [ ] Run native sync: `npx cap sync android`
- [ ] **Manual test (required):** build the APK locally or via CI, install on a device, grant "Exact Alarms" and "Notifications" permissions, schedule a block 2 minutes in the future, lock the phone, and verify the full-screen `AlarmActivity` wakes the device
- [ ] Update `SESSION_HANDOFF.md` with final verification results

---

### 3.2 Session handoff template

After each step, update `docs/SESSION_HANDOFF.md` using this exact format:

```markdown
# BloomQuest Session Handoff
Updated: YYYY-MM-DD HH:MM TZ
Repository: mobinis/Self-care-and-life-changing-v3
Branch: main
HEAD: <commit hash>
Working tree: <clean/modified; explain>

## Current phase
<phase and chunk, e.g., "UX-01 Step 3: Native Android Alarm Bridge">

## Verified completed work
- [x] <task> — <files/commit/evidence/tests>

## Partial work
- [~] <task> — <what is implemented; what remains>

## Blockers
- [!] <blocker> — <why; exact dependency or decision needed>

## Not started
- [ ] <next tasks>

## Checks performed
- Command: <exact command>
- Result: <actual result, including failures/skips>

## Preview/device verification
- <exact flow tested and observed result>

## Known issues / risks
- <issue, impact, and location>

## Exact next action
1. <first concrete action>
2. <acceptance criteria>

## User approvals required
- <only genuinely required approvals, otherwise None>
```

---

## Part 4: Verification Checklist

Before marking any task as `[x] DONE — VERIFIED`, confirm:

- [ ] Code is implemented (not just planned or scaffolded)
- [ ] Code is connected to the real app (not a disconnected mock)
- [ ] TypeScript compiles without errors (`npx tsc --noEmit`)
- [ ] Web build succeeds (`npm run build`)
- [ ] Native sync succeeds (`npx cap sync android`)
- [ ] UI is visually inspected in preview or on-device
- [ ] Data persistence is tested (create, read, update, delete, migration)
- [ ] Native integration is tested end-to-end (for Android features)
- [ ] `SESSION_HANDOFF.md` is updated with exact results

---

## Part 5: Final Notes for the AI Agent

1. **Preserve existing functionality.** Do not delete or break working features.
2. **Be conservative with migrations.** Always create a backup snapshot before migrating data.
3. **Test on real devices where possible.** Emulators do not accurately simulate manufacturer-specific alarm restrictions.
4. **Document everything.** If you encounter a blocker, record it in `SESSION_HANDOFF.md` with exact details.
5. **Do not claim success without evidence.** If a test fails, report it. If a feature cannot be verified, mark it `[~] PARTIAL` or `[!] BLOCKED`.

---

## Appendix A: Known Gaps & Corrections

Added while reformatting this document. Verify each against the real repo during Step 1 / Step 3.

### Corrections already applied in the code above

| Where | Was | Now | Why |
|---|---|---|---|
| 2.5 `handleHardAlarmToggle` | `const triggerTime = …` then reassigned | `let triggerTime = …` | Reassigning a `const` throws at runtime / fails type-check |
| 2.3 File 5 manifest | `android:showOnLockScreen="true"` | `android:showWhenLocked="true"` | `showOnLockScreen` is not a valid manifest attribute |

### Gaps the agent must resolve

1. **Boot rescheduling is incomplete.**
   `AlarmReceiver` is registered for `BOOT_COMPLETED`, but its `onReceive` treats *every* broadcast as an alarm, so a reboot would post a blank "Time Block Alert". Create a separate `BootReceiver` for `BOOT_COMPLETED`. Native code also cannot read the WebView's IndexedDB directly, so scheduled alarms need a native-readable copy (e.g., SharedPreferences or SQLite) written when `scheduleExactAlarm` is called, or the app must reschedule from JS on next launch.

2. **Capacitor plugin registration.**
   A local plugin must be registered in `MainActivity` (e.g., `registerPlugin(AlarmSchedulerPlugin.class);` before `super.onCreate(...)`), otherwise `registerPlugin('AlarmScheduler')` on the JS side finds nothing. Not covered in the steps above.

3. **Play Store policy on restricted permissions.**
   `USE_EXACT_ALARM` and `USE_FULL_SCREEN_INTENT` are restricted by Google Play to alarm/calendar/calling-style apps. A sideloaded APK is fine; a Play listing may require a declaration or be rejected. Decide the distribution route before relying on them.

4. **Permission request flow.**
   `SCHEDULE_EXACT_ALARM` (API 31+) and notification permission (API 33+) are not auto-granted. The Settings permission dashboard (2.4) must deep-link to the system screens (`ACTION_REQUEST_SCHEDULE_EXACT_ALARM`, notification settings, battery optimization settings), and `AlarmSchedulerPlugin` has no method yet for opening them.

5. **Dismiss callback to React is a TODO.**
   `AlarmActivity` does not yet mark the block as completed/dismissed in app state.

---

**END OF BLUEPRINT**
