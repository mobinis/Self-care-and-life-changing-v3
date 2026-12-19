# Cairn — Confirmed Kotlin Compile Fixes (Manual Application)

Repository: `mobinis/Self-care-and-life-changing-v3`  
Base commit inspected: `3e0967809fdefc5c792ba77738ad30271c831b82`

These are the exact source-level corrections identified from the failed Android GitHub Actions log. Apply them to the matching files in the current checkout. If the current code has changed since the inspected commit, inspect the surrounding code and adapt only when the same API mismatch is still present.

## 1. `WellnessAndNutritionEngine.kt`

Path:

`native/app/src/main/java/com/selfcarehero/nativeapp/domain/WellnessAndNutritionEngine.kt`

### Fix A — date helper

Find:

```kotlin
DateTimeUtils.daysAgoDateFrom(todayStr, 6)
```

Replace with:

```kotlin
DateTimeUtils.addDays(todayStr, -6)
```

### Fix B — circadian window API

Find:

```kotlin
val windows = CircadianSleepEngine.computeWindows(cfg)
```

Replace with:

```kotlin
val windows = CircadianSleepEngine.computeCircadianWindows(
    wakeTime = cfg.wakeTimeStr,
    bedTime = cfg.bedTimeStr,
    caffeineCutoffHoursBeforeSleep = cfg.caffeineCutoffHoursBeforeSleep,
    screenCurfewHoursBeforeSleep = cfg.screenCurfewHoursBeforeSleep
)
```

Keep the surrounding logic and types unchanged.

## 2. `GrowthScreen.kt`

Path:

`native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/GrowthScreen.kt`

### Fix A — radar dimensions

Find the label expression:

```kotlin
label = "Lv.${prog.level} · ${radar.size} pillars",
```

Replace it with:

```kotlin
label = "Lv.${prog.level} · ${radar.dimensions.size} pillars",
```

### Fix B — define the sample-resource flags

Find this existing block:

```kotlin
val coursesCount = filteredCourses.size
val booksCount = filteredBooks.size
val videosCount = filteredVideos.size
val queuedCount = summary.queuedCount
```

Insert the following declarations between `videosCount` and `queuedCount`:

```kotlin
val hasSampleCourses = courses.any {
    CourseAndLearningProgressionEngine.isSeededSampleCourse(it)
}
val hasSampleBooks = appState.bookResources.any {
    LibraryResourceEngine.isSeededSampleBook(it)
}
val hasSampleVideos = appState.videoResources.any {
    LibraryResourceEngine.isSeededSampleVideo(it)
}
```

The resulting block should be:

```kotlin
val coursesCount = filteredCourses.size
val booksCount = filteredBooks.size
val videosCount = filteredVideos.size
val hasSampleCourses = courses.any {
    CourseAndLearningProgressionEngine.isSeededSampleCourse(it)
}
val hasSampleBooks = appState.bookResources.any {
    LibraryResourceEngine.isSeededSampleBook(it)
}
val hasSampleVideos = appState.videoResources.any {
    LibraryResourceEngine.isSeededSampleVideo(it)
}
val queuedCount = summary.queuedCount
```

Do not invent sample IDs, broaden deletion behavior, or remove user-created resources. Reuse the existing seeded-sample predicates exactly.

## 3. Required verification

After applying the changes, run from the `native` Gradle project directory (or use the repository's documented Gradle wrapper path):

```bash
./gradlew :app:testDebugUnitTest --no-daemon --max-workers=1 --console=plain --stacktrace
./gradlew :app:lintDebug -Pandroid.lint.checkTestSources=false --no-daemon --max-workers=1 --console=plain --stacktrace
./gradlew :app:assembleDebug --no-daemon --max-workers=1 --console=plain --stacktrace
```

If a command fails, capture the complete error and fix the actual root cause. Do not skip tests or lint to obtain an APK. Run all three again after the final source change.

## Important boundaries

- Preserve the Cairn product identity and Android application ID `io.github.mobinis.cairn`.
- Do not reset, reseed, delete, or overwrite user data.
- Do not make unrelated UI/product changes while applying these compile fixes.
- Do not claim tests, lint, build, device checks, or feature verification passed unless they were actually run and their results were inspected.
- These fixes address the confirmed compile errors only. They do not establish that D-10 Home, D-11 AI harness, the full feature-preservation matrix, security, performance, or physical-device acceptance are complete.
