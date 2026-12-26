import java.security.MessageDigest
import java.time.Instant
import java.time.temporal.ChronoUnit
import org.gradle.testing.jacoco.plugins.JacocoTaskExtension
import org.gradle.testing.jacoco.tasks.JacocoReport

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    id("jacoco")
}

jacoco {
    toolVersion = "0.8.12"
}

fun computeNativeSourceHash(projectRoot: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val allowedExtensions = setOf("kt", "java", "xml", "pro", "kts", "toml")
    val files = projectRoot.walkTopDown()
        .onEnter { dir -> dir.name != "build" && dir.name != ".gradle" && dir.name != "dist" }
        .filter { f -> f.isFile && f.extension.lowercase() in allowedExtensions }
        .sortedBy { f -> f.relativeTo(projectRoot).invariantSeparatorsPath }
        .toList()
    for (file in files) {
        val rel = file.relativeTo(projectRoot).invariantSeparatorsPath
        digest.update(rel.toByteArray(Charsets.UTF_8))
        digest.update(0)
        digest.update(file.readBytes())
        digest.update(0)
    }
    return digest.digest().joinToString("") { "%02x".format(it) }.take(12)
}

// Keep BUILD_TIME_UTC deterministic by default so local Gradle cache hits across builds.
// CI and release / manual APK builds pass CAIRN_BUILD_TIME_UTC, CAIRN_GIT_COMMIT_SHA,
// CAIRN_BUILD_RUN_ID, and (debug builds only) CAIRN_DEBUG_MARKER.
fun sanitizeBuildIdentityToken(raw: String?, fallback: String): String {
    val cleaned = raw?.trim().orEmpty().replace(Regex("[^A-Za-z0-9._:/+-]"), "").take(64)
    return cleaned.ifEmpty { fallback }
}
val nativeBuildTimeUtc: String = sanitizeBuildIdentityToken(System.getenv("CAIRN_BUILD_TIME_UTC"), "deterministic")
val nativeGitCommitSha: String = sanitizeBuildIdentityToken(
    System.getenv("CAIRN_GIT_COMMIT_SHA")?.takeIf { it.isNotBlank() } ?: System.getenv("GITHUB_SHA"),
    "local"
)
val nativeBuildRunId: String = sanitizeBuildIdentityToken(
    System.getenv("CAIRN_BUILD_RUN_ID")?.takeIf { it.isNotBlank() } ?: System.getenv("GITHUB_RUN_ID"),
    "local"
)
val nativeDebugMarker: String = sanitizeBuildIdentityToken(System.getenv("CAIRN_DEBUG_MARKER"), "")
val nativeSourceHash: String = computeNativeSourceHash(rootDir)

val releaseStorePath = System.getenv("RELEASE_KEYSTORE_PATH")?.takeIf { it.isNotBlank() }
    ?: (findProperty("RELEASE_STORE_FILE") as String?)?.takeIf { it.isNotBlank() }
val releaseStorePassword = System.getenv("RELEASE_KEYSTORE_PASSWORD")?.takeIf { it.isNotBlank() }
    ?: (findProperty("RELEASE_STORE_PASSWORD") as String?)?.takeIf { it.isNotBlank() }
val releaseKeyAlias = System.getenv("RELEASE_KEY_ALIAS")?.takeIf { it.isNotBlank() }
    ?: (findProperty("RELEASE_KEY_ALIAS") as String?)?.takeIf { it.isNotBlank() }
    ?: "selfcarehero_release"
val releaseKeyPassword = System.getenv("RELEASE_KEY_PASSWORD")?.takeIf { it.isNotBlank() }
    ?: (findProperty("RELEASE_KEY_PASSWORD") as String?)?.takeIf { it.isNotBlank() }
val releaseStoreFile = releaseStorePath?.let { file(it) }
val missingReleaseSigningFields = buildList {
    if (releaseStorePath.isNullOrBlank()) {
        add("RELEASE_KEYSTORE_PATH (or property RELEASE_STORE_FILE)")
    } else if (releaseStoreFile == null || !releaseStoreFile.isFile || releaseStoreFile.length() <= 0L) {
        add("existing non-empty keystore file at RELEASE_KEYSTORE_PATH")
    }
    if (releaseStorePassword.isNullOrBlank()) {
        add("RELEASE_KEYSTORE_PASSWORD (or property RELEASE_KEYSTORE_PASSWORD)")
    }
    if (releaseKeyPassword.isNullOrBlank()) {
        add("RELEASE_KEY_PASSWORD (or property RELEASE_KEY_PASSWORD)")
    }
    if (releaseKeyAlias.isBlank()) {
        add("RELEASE_KEY_ALIAS (or property RELEASE_KEY_ALIAS)")
    }
}
val hasReleaseSigning = missingReleaseSigningFields.isEmpty()

// Resolve Robolectric's pre-instrumented android-all JARs through Gradle so parallel
// unit test forks never race downloading 150-200 MB from Maven Central outside Gradle's cache.
// Keep BOTH:
//   - sdk34: runtimeSdk pinned by native/app/src/test/resources/robolectric.properties
//            and @Config(sdk = [34]) on all 22 Robolectric test classes.
//   - sdk35: compileSdk required by Robolectric 4.14.1's SandboxManager.getAndroidSandbox(),
//            which always resolves sdkCollection.getMaxSupportedSdk() (API 35) even when
//            every test runs at runtimeSdk = 34.
// Keep two separate configurations: Gradle's conflict resolution treats the
// android-all-instrumented artifacts as one module per configuration and would
// silently keep only the higher sdk35 version if both were added to the same
// configuration (leaving offline Robolectric unable to find the sdk34 jar).
val robolectricSdk34 = configurations.create("robolectricSdk34") {
    isCanBeConsumed = false
    isCanBeResolved = true
    isTransitive = false
}
val robolectricSdk35 = configurations.create("robolectricSdk35") {
    isCanBeConsumed = false
    isCanBeResolved = true
    isTransitive = false
}
val robolectricDepsDir = layout.buildDirectory.dir("robolectric-deps")
val prepareRobolectricDeps = tasks.register<Sync>("prepareRobolectricDeps") {
    group = "verification"
    description = "Copies Gradle-resolved Robolectric android-all-instrumented JARs for offline, race-free unit tests."
    from(robolectricSdk34)
    from(robolectricSdk35)
    into(robolectricDepsDir)
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

android {
    namespace = "com.selfcarehero.nativeapp"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.mobinis.cairn"
        minSdk = 26
        targetSdk = 36
        versionCode = 37
        versionName = "3.6.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "APP_DISPLAY_NAME", "\"Cairn\"")
        buildConfigField("String", "BUILD_TYPE_LABEL", "\"Native build\"")
        buildConfigField("String", "BUILD_TIME_UTC", "\"$nativeBuildTimeUtc\"")
        buildConfigField("String", "SOURCE_HASH", "\"$nativeSourceHash\"")
        buildConfigField("String", "GIT_COMMIT_SHA", "\"$nativeGitCommitSha\"")
        buildConfigField("String", "BUILD_RUN_ID", "\"$nativeBuildRunId\"")
        buildConfigField("String", "DEBUG_BUILD_MARKER", "\"\"")
    }

    signingConfigs {
        val keystoreFile = file("${rootDir}/debug-only.keystore")
        create("debugOnly") {
            storeFile = keystoreFile
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
        }
        if (hasReleaseSigning) {
            create("release") {
                storeFile = releaseStoreFile!!
                storePassword = releaseStorePassword!!
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword!!
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        debug {
            buildConfigField("String", "DEBUG_BUILD_MARKER", "\"$nativeDebugMarker\"")
            if (file("${rootDir}/debug-only.keystore").exists()) {
                signingConfig = signingConfigs.getByName("debugOnly")
            }
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    sourceSets {
        getByName("debug").assets.srcDirs("$projectDir/schemas")
        getByName("androidTest").assets.srcDirs("$projectDir/schemas")
        getByName("test").assets.srcDirs("$projectDir/schemas")
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.dependsOn(prepareRobolectricDeps)
                it.systemProperty("robolectric.offline", "true")
                it.systemProperty("robolectric.dependency.dir", robolectricDepsDir.get().asFile.absolutePath)
                val configuredMaxHeap = providers.environmentVariable("CAIRN_UNIT_TEST_MAX_HEAP")
                    .orNull?.trim().takeUnless { it.isNullOrEmpty() } ?: "2048m"
                val configuredMaxForks = providers.environmentVariable("CAIRN_UNIT_TEST_MAX_FORKS")
                    .orNull?.trim()?.toIntOrNull()?.coerceIn(1, 4)
                    ?: (Runtime.getRuntime().availableProcessors() / 2).coerceIn(1, 4)
                it.maxHeapSize = configuredMaxHeap
                it.maxParallelForks = configuredMaxForks
                it.jvmArgs("-XX:+UseG1GC", "-XX:+UseStringDeduplication")
                it.extensions.configure(JacocoTaskExtension::class.java) {
                    isIncludeNoLocationClasses = true
                    excludes = listOf("jdk.internal.*")
                }
            }
        }
    }

    lint {
        abortOnError = true
        warningsAsErrors = false
        checkReleaseBuilds = false
        disable += setOf(
            "GradleDependency",
            "NewerVersionAvailable",
            "ObsoleteLintCustomCheck",
            "OldTargetApi",
            "ExactAlarm"
        )
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
    arg("room.incremental", "true")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.biometric)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.room.testing)
    testImplementation(libs.androidx.work.testing)
    testImplementation(libs.robolectric)
    add(robolectricSdk34.name, libs.robolectric.android.all.sdk34)
    add(robolectricSdk35.name, libs.robolectric.android.all.sdk35)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.ui.test.junit4)

    androidTestImplementation(libs.junit)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.androidx.work.testing)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)

    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}

tasks.register<JacocoReport>("jacocoTestDebugUnitTestReport") {
    group = "verification"
    description = "Generates XML and HTML JaCoCo code coverage reports for debug unit tests."
    dependsOn("testDebugUnitTest")

    reports {
        xml.required.set(true)
        html.required.set(true)
        xml.outputLocation.set(layout.buildDirectory.file("reports/jacoco/jacocoTestDebugUnitTestReport/jacocoTestDebugUnitTestReport.xml"))
        html.outputLocation.set(layout.buildDirectory.dir("reports/jacoco/jacocoTestDebugUnitTestReport/html"))
    }

    val excludes = listOf(
        "**/R.class",
        "**/R$*.class",
        "**/BuildConfig.*",
        "**/Manifest*.*",
        "**/*_Impl*.*",
        "**/ComposableSingletons$*.*"
    )
    val kotlinDebugTree = fileTree(layout.buildDirectory.dir("tmp/kotlin-classes/debug")) {
        exclude(excludes)
    }
    val javaDebugTree = fileTree(layout.buildDirectory.dir("intermediates/javac/debug/compileDebugJavaWithJavac/classes")) {
        exclude(excludes)
    }
    classDirectories.setFrom(files(kotlinDebugTree, javaDebugTree))
    sourceDirectories.setFrom(files("$projectDir/src/main/java"))
    executionData.setFrom(
        fileTree(layout.buildDirectory) {
            include(
                "jacoco/testDebugUnitTest.exec",
                "outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec"
            )
        }
    )
}

tasks.register("cairnQaReport") {
    group = "verification"
    description = "Generates JSON, Markdown, and HTML Cairn QA summary reports from JUnit XML, JaCoCo XML, and Android Lint results, failing non-zero on any failure."
    mustRunAfter("testDebugUnitTest", "jacocoTestDebugUnitTestReport", "lintDebug")
    doLast {
        val junitDir = layout.buildDirectory.dir("test-results/testDebugUnitTest").get().asFile
        val lintXml = layout.buildDirectory.file("reports/lint-results-debug.xml").get().asFile
        val jacocoXml = layout.buildDirectory.file("reports/jacoco/jacocoTestDebugUnitTestReport/jacocoTestDebugUnitTestReport.xml").get().asFile
        val testSrcDir = file("src/test/java")
        val androidTestSrcDir = file("src/androidTest/java")
        val outputDir = layout.buildDirectory.dir("reports/cairn-qa").get().asFile
        val scriptFile = rootDir.resolve("scripts/generate_qa_report.py")
        val catalogueFile = rootDir.parentFile.resolve("docs/quality/cairn_qa_test_catalogue.json")
        outputDir.mkdirs()

        val cmd = mutableListOf(
            "python3",
            scriptFile.absolutePath,
            "--junit-dir", junitDir.absolutePath,
            "--output-dir", outputDir.absolutePath,
            "--variant", "debug",
            "--min-tests", "950"
        )
        if (lintXml.exists()) {
            cmd.addAll(listOf("--lint-xml", lintXml.absolutePath))
        }
        if (jacocoXml.exists()) {
            cmd.addAll(listOf("--jacoco-xml", jacocoXml.absolutePath))
        }
        if (testSrcDir.exists()) {
            cmd.addAll(listOf("--test-src-dir", testSrcDir.absolutePath))
        }
        if (androidTestSrcDir.exists()) {
            cmd.addAll(listOf("--android-test-dir", androidTestSrcDir.absolutePath))
        }
        if (catalogueFile.exists()) {
            cmd.addAll(listOf("--catalogue-json", catalogueFile.absolutePath))
        }

        val process = ProcessBuilder(cmd)
            .redirectErrorStream(true)
            .start()
        val outputText = process.inputStream.bufferedReader().use { it.readText() }
        val exitCode = process.waitFor()
        logger.lifecycle(outputText)
        if (exitCode != 0) {
            throw GradleException("cairnQaReport failed (exit code $exitCode). Inspect ${outputDir.absolutePath}/summary.md")
        }
    }
}

tasks.register("cairnQaVerify") {
    group = "verification"
    description = "Runs Cairn's full debug unit test suite (including all QA suites), JaCoCo report, Android Lint, and generates verified QA summary reports."
    dependsOn("testDebugUnitTest", "jacocoTestDebugUnitTestReport", "lintDebug", "cairnQaReport")
}

tasks.register("verifyReleaseSigning") {
    group = "verification"
    description = "Enforces complete release keystore credentials before building release artifacts (TD-02 / P3-GATE-03)."
    doLast {
        if (missingReleaseSigningFields.isNotEmpty()) {
            throw GradleException(
                "Release signing configuration incomplete (TD-02 / P3-GATE-03). Refusing to produce an unsigned release artifact. Missing: ${missingReleaseSigningFields.joinToString(", ")}"
            )
        }
        logger.lifecycle("Verified release signing configuration (alias=$releaseKeyAlias).")
    }
}

val releaseSigningGatedTasks = setOf(
    "assembleRelease",
    "bundleRelease",
    "packageRelease",
    "packageReleaseBundle",
    "signReleaseBundle",
    "packageReleaseUniversalApk"
)
tasks.configureEach {
    if (name in releaseSigningGatedTasks) {
        dependsOn("verifyReleaseSigning")
    }
}

