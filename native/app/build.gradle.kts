plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.selfcarehero.nativeapp"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.aistudio.selfcarehero.kzpvqw.native"
        minSdk = 26
        targetSdk = 36
        versionCode = 4
        versionName = "3.0.0-rebootfix"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    val releaseStorePath = System.getenv("RELEASE_KEYSTORE_PATH")
        ?: (findProperty("RELEASE_STORE_FILE") as String?)
    val hasReleaseSigning = !releaseStorePath.isNullOrBlank() && file(releaseStorePath).exists()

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
                storeFile = file(releaseStorePath!!)
                storePassword = System.getenv("RELEASE_KEYSTORE_PASSWORD")
                    ?: (findProperty("RELEASE_STORE_PASSWORD") as String? ?: "")
                keyAlias = System.getenv("RELEASE_KEY_ALIAS")
                    ?: (findProperty("RELEASE_KEY_ALIAS") as String? ?: "selfcarehero_release")
                keyPassword = System.getenv("RELEASE_KEY_PASSWORD")
                    ?: (findProperty("RELEASE_KEY_PASSWORD") as String? ?: "")
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        debug {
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
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
    arg("room.incremental", "true")
}

dependencies {
    implementation(libs.androidx.core.ktx)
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
    debugImplementation(libs.androidx.ui.tooling)
}
