# Preserve readable stack traces & reflection/generic metadata in Release builds
-keepattributes SourceFile,LineNumberTable
-keepattributes *Annotation*
-keepattributes Signature
-keepattributes InnerClasses,EnclosingMethod,Exceptions
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,AnnotationDefault

# Keep BuildConfig and dynamically looked-up R resources
-keep class com.mayank.studyflow.BuildConfig { *; }
-keep class com.mayank.studyflow.R$* {
    public static <fields>;
}

# Keep all StudyFlow app classes, models, state, cloud sync, audio, and ad wrappers
-keep class com.mayank.studyflow.** { *; }
-keepclassmembers class com.mayank.studyflow.** {
    <init>(...);
    <fields>;
    <methods>;
}

# Kotlin Enums (prevent values()/valueOf() stripping or renaming)
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Kotlinx / Coroutines / org.json / Compose runtime
-keep class org.json.** { *; }
-dontwarn org.json.**
-keep class kotlin.Metadata { *; }
-keep class kotlinx.coroutines.** { *; }
-dontwarn kotlinx.coroutines.**
-keep class kotlinx.serialization.** { *; }
-dontwarn kotlinx.serialization.**
-keep class androidx.compose.runtime.** { *; }
-dontwarn androidx.compose.**

# Google Mobile Ads SDK & Play Services base/tasks
-keep public class com.google.android.gms.ads.** { public *; }
-keep public class com.google.ads.** { public *; }
-keep class com.google.android.gms.common.** { *; }
-keep class com.google.android.gms.tasks.** { *; }
-keep class com.google.android.gms.ads.identifier.** { *; }
-dontwarn com.google.android.gms.**

# Firebase Auth, Firestore, Analytics & Play Services integrations
-keep class com.google.firebase.** { *; }
-keepclassmembers class com.google.firebase.** { *; }
-keep class com.google.firestore.** { *; }
-keep class io.grpc.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.firestore.**
-dontwarn io.grpc.**

# Android Credential Manager + Google Identity (Google Sign-In)
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn androidx.credentials.**
-dontwarn com.google.android.libraries.identity.googleid.**

# @Keep annotated models/classes & Gson reflection safety
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}
-keep class com.google.gson.** { *; }
-keepattributes EnclosingMethod
-dontwarn com.google.gson.**
-keep class com.google.android.gms.auth.** { *; }
-dontwarn com.google.android.gms.auth.**

# Focus Blocker, Floating Study Buddy & Quick Settings Tile services/overlay
-keep public class com.mayank.studyflow.StudyFlowBlockerService { *; }
-keep public class com.mayank.studyflow.FloatingBuddyService { *; }
-keep public class com.mayank.studyflow.StudyFlowTileService { *; }
-keep public class com.mayank.studyflow.BlockInterventionActivity { *; }
-keep public class com.mayank.studyflow.FocusTimerService { *; }
-keep public class com.mayank.studyflow.ReminderReceiver { *; }
-keep public class com.mayank.studyflow.StudyFlowMessagingService { *; }

# Google Play In-App Updates & In-App Review (Play Core)
-keep class com.google.android.play.core.** { *; }
-keep class com.google.android.play.core.review.** { *; }
-keep class com.google.android.play.core.appupdate.** { *; }
-dontwarn com.google.android.play.core.**

# Media3 / ExoPlayer & optional transitive references
-keep class androidx.media3.** { *; }
-keepclassmembers class androidx.media3.** { *; }
-dontwarn androidx.media3.**
-dontwarn com.google.android.exoplayer2.**
-dontwarn com.google.common.util.concurrent.**
-dontwarn org.checkerframework.**
-dontwarn com.google.j2objc.annotations.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn java.lang.invoke.**
