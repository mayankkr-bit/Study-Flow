import java.io.File

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Activate Firebase Google Services automatically once app/google-services.json is placed
val hasGoogleServicesJson = file("google-services.json").exists()
if (hasGoogleServicesJson) {
    apply(plugin = "com.google.gms.google-services")
} else {
    logger.lifecycle(
        "[StudyFlow Firebase] app/google-services.json not found yet — building with " +
            "safe Measurement Protocol / no-op analytics adapter for project studyflowmk (G-RRLBPW4NXY). " +
            "Drop google-services.json into android/app/ to enable native Firebase Analytics SDK automatically."
    )
}

// Release signing reads ONLY from environment variables / GitHub Actions Secrets.
// NEVER generates a random keystore or commits signing credentials.
val releaseKeystoreFile: File = file(
    System.getenv("KEYSTORE_PATH")?.takeIf { it.isNotBlank() } ?: "release-keystore.p12"
)
val releaseKeystorePassword: String? = System.getenv("KEYSTORE_PASSWORD")?.takeIf { it.isNotBlank() }
val releaseKeyAlias: String? = System.getenv("KEY_ALIAS")?.takeIf { it.isNotBlank() }
val releaseKeyPassword: String? = System.getenv("KEY_PASSWORD")?.takeIf { it.isNotBlank() }

val hasReleaseSigning: Boolean =
    releaseKeystoreFile.exists() &&
        !releaseKeystorePassword.isNullOrBlank() &&
        !releaseKeyAlias.isNullOrBlank() &&
        !releaseKeyPassword.isNullOrBlank()

if (!hasReleaseSigning) {
    logger.lifecycle(
        "[StudyFlow Signing] Release signing secrets not set. Debug APK builds cleanly. " +
            "Add KEYSTORE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD in GitHub Secrets " +
            "to produce signed Play Store AAB/APK updates for com.mayank.studyflow."
    )
}

val appVersionCode: Int = System.getenv("VERSION_CODE")?.toIntOrNull() ?: 24
val appVersionName: String = System.getenv("VERSION_NAME")?.takeIf { it.isNotBlank() } ?: "2.2.3"

android {
    namespace = "com.mayank.studyflow"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.mayank.studyflow"
        minSdk = 24
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersionName

        manifestPlaceholders["admobAppId"] = "ca-app-pub-5819250339610214~3108625355"
        buildConfigField("String", "FIREBASE_PROJECT_ID", "\"studyflowmk\"")
        buildConfigField("String", "FIREBASE_APP_ID", "\"1:606676904203:web:254b52390cd9ebcfac1a0e\"")
        buildConfigField("String", "FIREBASE_AUTH_DOMAIN", "\"studyflowmk.firebaseapp.com\"")
        buildConfigField("String", "FIREBASE_STORAGE_BUCKET", "\"studyflowmk.firebasestorage.app\"")
        buildConfigField("String", "FIREBASE_MESSAGING_SENDER_ID", "\"606676904203\"")
        buildConfigField("String", "GA_MEASUREMENT_ID", "\"G-RRLBPW4NXY\"")
        buildConfigField("boolean", "HAS_GOOGLE_SERVICES", hasGoogleServicesJson.toString())
    }

    androidResources {
        localeFilters += listOf("en", "hi", "es", "fr", "de", "pt", "ja", "ko", "ar", "ru", "id", "tr", "it", "zh")
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = releaseKeystoreFile
                storeType = "PKCS12"
                storePassword = releaseKeystorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    val resolvedBannerAdUnitId = System.getenv("ADMOB_BANNER_AD_UNIT_ID")
        ?.trim()
        ?.takeIf { it.isNotBlank() }
        .orEmpty()
    val resolvedInterstitialAdUnitId = System.getenv("ADMOB_INTERSTITIAL_AD_UNIT_ID")
        ?.trim()
        .orEmpty()
    val resolvedRewardedInterstitialAdUnitId = System.getenv("ADMOB_REWARDED_INTERSTITIAL_AD_UNIT_ID")
        ?.trim()
        .orEmpty()

    buildTypes {
        debug {
            isMinifyEnabled = false
            isDebuggable = true
            buildConfigField("boolean", "USE_TEST_ADS", "true")
            buildConfigField("String", "BANNER_AD_UNIT_ID", "\"ca-app-pub-3940256099942544/6300978111\"")
            buildConfigField("String", "INTERSTITIAL_AD_UNIT_ID", "\"ca-app-pub-3940256099942544/1033173712\"")
            buildConfigField("String", "REWARDED_AD_UNIT_ID", "\"ca-app-pub-3940256099942544/5224354917\"")
            buildConfigField("String", "REWARDED_INTERSTITIAL_AD_UNIT_ID", "\"ca-app-pub-3940256099942544/5354046379\"")
        }
        release {
            // Shrink code & unused resources for smaller Play Store APK/AAB (protected by proguard-rules.pro)
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            buildConfigField("boolean", "USE_TEST_ADS", "false")
            buildConfigField("String", "REWARDED_AD_UNIT_ID", "\"ca-app-pub-5819250339610214/3124613828\"")
            buildConfigField("String", "BANNER_AD_UNIT_ID", "\"$resolvedBannerAdUnitId\"")
            buildConfigField("String", "INTERSTITIAL_AD_UNIT_ID", "\"$resolvedInterstitialAdUnitId\"")
            buildConfigField("String", "REWARDED_INTERSTITIAL_AD_UNIT_ID", "\"$resolvedRewardedInterstitialAdUnitId\"")
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    packaging {
        resources {
            excludes += setOf("/META-INF/{AL2.0,LGPL2.1}")
        }
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}

dependencies {
    // Core library desugaring for java.time APIs on API 24-25
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.4")

    // Core AndroidX
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.activity:activity-ktx:1.10.1")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")

    // Jetpack Compose + Material 3
    val composeBom = platform("androidx.compose:compose-bom:2025.02.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // Pure Jetpack Compose Canvas splash used (zero Media3/video bloat)

    // Google Mobile Ads (AdMob)
    implementation("com.google.android.gms:play-services-ads:23.6.0")

    // Firebase SDKs (active when app/google-services.json is provided)
    implementation(platform("com.google.firebase:firebase-bom:33.10.0"))
    implementation("com.google.firebase:firebase-analytics-ktx")
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("com.google.firebase:firebase-messaging")

    // Android Credential Manager + Google Identity (Google Sign-In)
    implementation("androidx.credentials:credentials:1.5.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.5.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    implementation("com.google.android.gms:play-services-auth:21.3.0")

    // Google Play In-App Updates (flexible update check, safely guarded on sideloaded APKs)
    implementation("com.google.android.play:app-update:2.1.0")
    implementation("com.google.android.play:app-update-ktx:2.1.0")

    // Google Play In-App Review (safe on sideloaded APKs / offline devices)
    implementation("com.google.android.play:review:2.0.2")
    implementation("com.google.android.play:review-ktx:2.0.2")

    // Unit testing
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
