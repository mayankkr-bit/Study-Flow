# Google Mobile Ads SDK
-keep public class com.google.android.gms.ads.** { public *; }
-keep public class com.google.ads.** { public *; }

# Firebase Analytics
-keepattributes *Annotation*
-keep class com.google.firebase.** { *; }

# Media3 / ExoPlayer & optional transitive references
-keep class androidx.media3.exoplayer.** { *; }
-keep class androidx.media3.ui.** { *; }
-dontwarn androidx.media3.**
-dontwarn com.google.android.exoplayer2.**
-dontwarn com.google.common.util.concurrent.**
-dontwarn org.checkerframework.**
-dontwarn com.google.j2objc.annotations.**

# App models and classes
-keep class com.mayank.studyflow.** { *; }
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
