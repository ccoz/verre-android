plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

val releaseVersionName = (findProperty("verreVersionName") as String?)?.ifBlank { null } ?: "1.0.0"
val releaseVersionCode = (findProperty("verreVersionCode") as String?)?.toIntOrNull() ?: 10000

val customKeystorePath = System.getenv("ANDROID_KEYSTORE_PATH")?.takeIf { it.isNotBlank() }
val customKeystorePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")?.takeIf { it.isNotBlank() }
val customKeyAlias = System.getenv("ANDROID_KEY_ALIAS")?.takeIf { it.isNotBlank() }
val customKeyPassword = System.getenv("ANDROID_KEY_PASSWORD")?.takeIf { it.isNotBlank() }
val requireReleaseSigning = System.getenv("REQUIRE_RELEASE_SIGNING").equals("true", ignoreCase = true)
val skipGradleReleaseSigning = System.getenv("SKIP_GRADLE_RELEASE_SIGNING").equals("true", ignoreCase = true)

val hasReleaseSigning = !skipGradleReleaseSigning &&
    customKeystorePath != null &&
    customKeystorePassword != null &&
    customKeyAlias != null &&
    customKeyPassword != null

if (!skipGradleReleaseSigning && customKeystorePath != null && !hasReleaseSigning) {
    throw GradleException(
        "Incomplete release signing config: ANDROID_KEYSTORE_PATH is set, so ANDROID_KEYSTORE_PASSWORD, " +
            "ANDROID_KEY_ALIAS, and ANDROID_KEY_PASSWORD must all be provided."
    )
}

if (!skipGradleReleaseSigning && requireReleaseSigning && !hasReleaseSigning) {
    throw GradleException(
        "Release signing is required (REQUIRE_RELEASE_SIGNING=true), but GitHub Secrets / env vars " +
            "(ANDROID_KEYSTORE_PATH, ANDROID_KEYSTORE_PASSWORD, ANDROID_KEY_ALIAS, ANDROID_KEY_PASSWORD) are missing."
    )
}

android {
    namespace = "dev.verre.mobile"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.verre.mobile"
        minSdk = 26
        targetSdk = 35
        versionCode = releaseVersionCode
        versionName = releaseVersionName

        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64")
        }
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(customKeystorePath!!)
                storePassword = customKeystorePassword!!
                keyAlias = customKeyAlias!!
                keyPassword = customKeyPassword!!
                // Sign with V1 + V2 + V3 so both Android 8+ (V2/V3) and OEM certificate scanners
                // that inspect META-INF/*.RSA (V1) verify the developer certificate cleanly.
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            vcsInfo {
                include = false
            }
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            applicationIdSuffix = ".debug"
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

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    packaging {
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "/META-INF/*.version",
                "/META-INF/version-control-info.textproto",
                "/META-INF/com/android/build/gradle/**",
            )
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.02.00")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-process:2.8.7")
    implementation("androidx.navigation:navigation-compose:2.8.7")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.0")

    // Required by UniFFI Kotlin bindings to call libverre_mobile_ffi.so
    implementation("net.java.dev.jna:jna:5.17.0@aar")

    // Encrypted session storage backed by Android Keystore
    implementation("androidx.security:security-crypto:1.1.0-alpha06")

    // Offline QR scanner without Google Play Services
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
