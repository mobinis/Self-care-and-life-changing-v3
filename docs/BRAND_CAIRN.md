# BRAND_CAIRN.md: name, mark, voice and rename checklist

Save as `docs/BRAND_CAIRN.md`. Companion to `docs/DESIGN_TOKENS.md` (Ink and ember). The visible name of the app is **Cairn**.

---

## 1. The decision

**Cairn** (Scottish Gaelic *càrn*): a stack of stones that marks a route. Travellers add one stone and keep going. In fog or bad weather the cairn shows the way back to the trail.

Why it fits this app and its owner:
- The app's whole job is small daily stones (practices) stacked into steady systems, and a calm way back after a missed stretch (the Life Systems "recovery" step).
- It matches the loop: area → system → practice → today's action → reminder → completion or recovery → review.
- It is short, easy to say and type, and not tied to one culture or religion. Stone markers exist on trails worldwide.
- The mark is the simplest of the candidates: three flat shapes. It works as an adaptive icon, a themed monochrome icon and a one-colour status-bar icon.
- It carries no guilt. A cairn is never "broken". A fallen stone is picked up and placed again.

Tagline: **Small stones, steady days.**

Candidates not chosen: Vespera (strong for evenings, but narrow and tied to a liturgical hour), Klepsydra (hard to spell and say), Gnomon (precise, but obscure and cold), Solstice (a crowded name, seasonal). Fallback if the user wants time-first: Gnomon.

## 2. Name rules

- Visible name everywhere: **Cairn**. Working repo and project name stays "Self-Care Hero".
- Internal names do not change now: Kotlin package `com.selfcarehero.nativeapp`, `Sanctuary*` classes, Room database file name, DataStore names. **Never rename the database file or DataStore name. That would orphan user data.**
- Never write "BloomQuest" or "Sanctuary" in anything the user sees.

## 3. The mark

Three flat, rounded stones stacked with small gaps, slightly offset like a hand-built cairn. Solid shapes only: no gradients, glow, shadow or outline.

- **Launcher icon:** ink `#151515` stones on paper `#F6F5F2`. Monochrome only.
- **Dark use (in-app, About, splash on dark):** paper `#F1F0EC` stones on `#0C0C0C`.
- **Ember variant (in-app only):** the top stone in ember (`#E4572E` light, `#FF7A45` dark) means "today's stone". Use it in the splash, empty states and About. Never in the launcher icon, themed icon or notification icon.
- Minimum size 16dp. Clear space around the mark is at least the height of the top stone. Do not rotate, stretch, outline or add effects.

### Geometry (108 x 108 canvas, everything inside the 66dp safe circle)

| Stone | x range | y range | corner radius |
|---|---|---|---|
| Bottom | 30 to 78 | 62 to 76 | 7 |
| Middle | 34.5 to 70.5 | 46 to 59 | 6.5 |
| Top | 44.5 to 66.5 | 32 to 43 | 5.5 |

### `res/drawable/ic_launcher_foreground.xml`

```xml
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp" android:height="108dp"
    android:viewportWidth="108" android:viewportHeight="108">
    <path android:fillColor="#151515"
        android:pathData="M37,62 H71 A7,7 0 0 1 78,69 A7,7 0 0 1 71,76 H37 A7,7 0 0 1 30,69 A7,7 0 0 1 37,62 Z"/>
    <path android:fillColor="#151515"
        android:pathData="M41,46 H64 A6.5,6.5 0 0 1 70.5,52.5 A6.5,6.5 0 0 1 64,59 H41 A6.5,6.5 0 0 1 34.5,52.5 A6.5,6.5 0 0 1 41,46 Z"/>
    <path android:fillColor="#151515"
        android:pathData="M50,32 H61 A5.5,5.5 0 0 1 66.5,37.5 A5.5,5.5 0 0 1 61,43 H50 A5.5,5.5 0 0 1 44.5,37.5 A5.5,5.5 0 0 1 50,32 Z"/>
</vector>
```

### `res/drawable/ic_launcher_monochrome.xml`

Identical to the foreground, with `android:fillColor="#000000"` on all three paths. The system tints it on Android 13 and up.

### `res/values/ic_launcher_background.xml`

```xml
<resources>
    <color name="ic_launcher_background">#F6F5F2</color>
</resources>
```

### `res/mipmap-anydpi-v26/ic_launcher.xml` and `ic_launcher_round.xml`

```xml
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/ic_launcher_background"/>
    <foreground android:drawable="@drawable/ic_launcher_foreground"/>
    <monochrome android:drawable="@drawable/ic_launcher_monochrome"/>
</adaptive-icon>
```

### `res/drawable/ic_stat_cairn.xml` (notification small icon, white only)

```xml
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp" android:height="24dp"
    android:viewportWidth="24" android:viewportHeight="24">
    <path android:fillColor="#FFFFFF"
        android:pathData="M6,15.5 H18 A2,2 0 0 1 20,17.5 A2,2 0 0 1 18,19.5 H6 A2,2 0 0 1 4,17.5 A2,2 0 0 1 6,15.5 Z"/>
    <path android:fillColor="#FFFFFF"
        android:pathData="M8.5,10 H15.5 A2,2 0 0 1 17.5,12 A2,2 0 0 1 15.5,14 H8.5 A2,2 0 0 1 6.5,12 A2,2 0 0 1 8.5,10 Z"/>
    <path android:fillColor="#FFFFFF"
        android:pathData="M11,4.5 H13 A2,2 0 0 1 15,6.5 A2,2 0 0 1 13,8.5 H11 A2,2 0 0 1 9,6.5 A2,2 0 0 1 11,4.5 Z"/>
</vector>
```

Use it as the small icon for every notification channel (alarm, reminder, missed, system).

### Splash (Android 12+ SplashScreen API)

Use the `androidx.core:core-splashscreen` library. Background `@color/ic_launcher_background`, animated icon `@drawable/ic_launcher_foreground`, then switch to the normal app theme (`postSplashScreenTheme`). No white flash. No animation beyond the system default.

### SVG for docs (`docs/brand/cairn-mark.svg`)

```svg
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108" width="108" height="108">
  <rect width="108" height="108" fill="#F6F5F2"/>
  <path fill="#151515" d="M37,62 H71 A7,7 0 0 1 78,69 A7,7 0 0 1 71,76 H37 A7,7 0 0 1 30,69 A7,7 0 0 1 37,62 Z"/>
  <path fill="#151515" d="M41,46 H64 A6.5,6.5 0 0 1 70.5,52.5 A6.5,6.5 0 0 1 64,59 H41 A6.5,6.5 0 0 1 34.5,52.5 A6.5,6.5 0 0 1 41,46 Z"/>
  <path fill="#151515" d="M50,32 H61 A5.5,5.5 0 0 1 66.5,37.5 A5.5,5.5 0 0 1 61,43 H50 A5.5,5.5 0 0 1 44.5,37.5 A5.5,5.5 0 0 1 50,32 Z"/>
</svg>
```

## 4. Where the mark and name appear

Launcher and themed icon; notification small icon; splash; Settings → About (mark, "Cairn", tagline, the build-info line); Today empty state (ember top stone); self-test report header (text only); backup file name prefix `cairn-backup-YYYY-MM-DD`.

## 5. Voice

Calm, plain, kind, short. No guilt words ("failed", "broken", "behind", "streak lost"). Examples:

| Where | Text |
|---|---|
| Empty Today | "Nothing stacked yet. Add one small stone." |
| Reminder notification | "Walk · 07:30" |
| Missed | "Missed: Walk. Pick it up whenever you are ready." |
| Recovery | "Rough day? Do the smallest version and keep the trail." |
| Time tracking stopped | "Saved: Study, 1h 20m." |
| Backup done | "Backup saved. Keep the file somewhere safe." |

## 6. Rename checklist (visible text only)

1. `strings.xml`: `app_name` = "Cairn". Update the launcher label in the manifest.
2. Notification channel names stay functional ("Alarms", "Reminders", "Missed"). Notification titles and the widget label use "Cairn".
3. Settings → About: mark, name, tagline, version, build time, source hash.
4. Self-test and diagnostics report header: "Cairn Native · version · build time · source hash".
5. Backup file name prefix; share texts; window and screen titles in tests.
6. Docs titles and `THIRD_PARTY_NOTICES.md` header.
7. Do not rename the package, classes, database or DataStore names.

## 7. Permanent application id (decide before the first real install)

The native app has never been installed on the user's phone, so changing the id now costs nothing. After the first real install, changing it means uninstalling the app and losing its data. Google's developer verification registration is also tied to the package name and the signing key.

- **Recommended:** `io.github.mobinis.cairn` (based on the user's GitHub handle, no domain needed).
- The Gradle `namespace` stays `com.selfcarehero.nativeapp` so no source package renames are needed.
- After the change, search the code for anything that hard-codes the old id: FileProvider authorities, intent action strings, widget actions, `PendingIntent` actions, notification channel groups, WorkManager unique names, `google-services.json` use. Fix each one. All tests must stay green.
- The user may say "keep the old id". If so, keep `com.aistudio.selfcarehero.kzpvqw.native` and note it in the ledger as a risk.

## 8. Checks

1. The launcher icon shows the stones on circle, rounded and squircle masks without clipping (the mark sits inside the 66dp safe circle).
2. On Android 13 and up, the themed icon shows the stones in the system tint.
3. The notification icon is visible and white-only in the status bar.
4. No gradient, shadow or extra colour in any icon file.
5. About shows the mark, "Cairn", the tagline and the build-info line.
6. Search for "BloomQuest" and "Sanctuary" in user-visible strings: zero results.
7. Icon drawables are the only place raw hex colours are allowed outside the theme files.
