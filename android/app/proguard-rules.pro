# Google Mobile Ads SDK
-keep public class com.google.android.gms.ads.** { public *; }
-keep public class com.google.ads.** { public *; }

# Firebase & Credential Manager (Auth, Firestore, Analytics, Google Sign-In)
-keepattributes *Annotation*
-keep class com.google.firebase.** { *; }
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn androidx.credentials.**
-dontwarn com.google.android.libraries.identity.googleid.**

# Media3 / ExoPlayer & optional transitive references
-keep class androidx.media3.exoplayer.** { *; }
-keep class androidx.media3.ui.** { *; }
-dontwarn androidx.media3.**
-dontwarn com.google.android.exoplayer2.**
-dontwarn com.google.common.util.concurrent.**
-dontwarn org.checkerframework.**
-dontwarn com.google.j2objc.annotations.**

# Google Play In-App Updates
-keep class com.google.android.play.core.appupdate.** { *; }
-keep class com.google.android.play.core.install.** { *; }
-dontwarn com.google.android.play.core.**

# App models and classes
-keep class com.mayank.studyflow.** { *; }
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
