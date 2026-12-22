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

val appVersionCode: Int = System.getenv("VERSION_CODE")?.toIntOrNull() ?: 2
val appVersionName: String = System.getenv("VERSION_NAME")?.takeIf { it.isNotBlank() } ?: "2.0.0"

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

    buildTypes {
        debug {
            isMinifyEnabled = false
            isDebuggable = true
            buildConfigField("boolean", "USE_TEST_ADS", "true")
            // Official Google Mobile Ads test IDs keep your AdMob account safe during testing
            buildConfigField("String", "REWARDED_AD_UNIT_ID", "\"ca-app-pub-3940256099942544/5224354917\"")
            buildConfigField("String", "BANNER_AD_UNIT_ID", "\"ca-app-pub-3940256099942544/9214589741\"")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            buildConfigField("boolean", "USE_TEST_ADS", "false")
            buildConfigField("String", "REWARDED_AD_UNIT_ID", "\"ca-app-pub-5819250339610214/3124613828\"")
            buildConfigField(
                "String",
                "BANNER_AD_UNIT_ID",
                "\"${System.getenv("ADMOB_BANNER_AD_UNIT_ID")?.trim().orEmpty()}\""
            )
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
    // Jetpack Compose BOM (pairs cleanly with Kotlin 2.1.21 + AGP 8.11.1 + API 36)
    val composeBom = platform("androidx.compose:compose-bom:2025.02.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // Core AndroidX
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

    // Local persistence (fast, zero KSP overhead)
    implementation("androidx.datastore:datastore-preferences:1.1.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // Google Mobile Ads (AdMob)
    implementation("com.google.android.gms:play-services-ads:23.6.0")

    // Firebase Analytics SDK (active when app/google-services.json is provided)
    implementation(platform("com.google.firebase:firebase-bom:33.10.0"))
    implementation("com.google.firebase:firebase-analytics-ktx")
}
