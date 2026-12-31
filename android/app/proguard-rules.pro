# =============================================================================
# StudyFlow R8 Optimization, Shrinking & Safe Obfuscation Rules
# Replaces blanket -keep rules so Play Console DEX obfuscation exceeds threshold
# while keeping crash stack traces readable and all serialization/SDKs safe.
# =============================================================================

# Preserve readable stack traces & hide local source paths (paired with mapping.txt / ReTrace)
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve reflection, generics, annotations, and nested class metadata
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,Exceptions
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,AnnotationDefault

# Keep BuildConfig and R resources accessed dynamically via resources.getIdentifier(...)
-keep class com.mayank.studyflow.BuildConfig { *; }
-keep class com.mayank.studyflow.R$* {
    public static <fields>;
}

# AndroidManifest entry points (Application, Activities, Services, BroadcastReceiver)
-keep public class com.mayank.studyflow.StudyFlowApp { *; }
-keep public class com.mayank.studyflow.MainActivity { *; }
-keep public class com.mayank.studyflow.BlockInterventionActivity { *; }
-keep public class com.mayank.studyflow.FocusTimerService { *; }
-keep public class com.mayank.studyflow.FloatingBuddyService { *; }
-keep public class com.mayank.studyflow.StudyFlowBlockerService { *; }
-keep public class com.mayank.studyflow.StudyFlowTileService { *; }
-keep public class com.mayank.studyflow.StudyFlowMessagingService { *; }
-keep public class com.mayank.studyflow.ReminderReceiver { *; }

# Keep @Keep annotated classes and members
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Keep Gson / Firestore field-mapped properties if ever used via reflection
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
}

# Kotlin enums (preserve values() / valueOf() for safe lookup & serialization)
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Google Mobile Ads (AdMob) SDK public API
-keep public class com.google.android.gms.ads.** { public *; }
-keep public class com.google.ads.** { public *; }
-keep class com.google.android.gms.ads.identifier.** { *; }

# Google Sign-In & Android Credential Manager (prevent R8 stripping in release builds)
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-keep class com.google.android.gms.auth.api.signin.** { *; }

# Keep Kotlin Metadata interface (required by reflection-aware libraries; does not block obfuscation)
-keep class kotlin.Metadata { *; }

# Suppress warnings from optional transitive annotations/dependencies
# (Firebase, Firestore, gRPC, Credential Manager, Compose, Coroutines, and Play Core
#  all ship their own targeted consumer ProGuard rules inside their AARs.)
-dontwarn com.google.android.gms.**
-dontwarn com.google.firebase.**
-dontwarn com.google.firestore.**
-dontwarn io.grpc.**
-dontwarn androidx.credentials.**
-dontwarn com.google.android.libraries.identity.googleid.**
-dontwarn com.google.android.play.core.**
-dontwarn com.google.gson.**
-dontwarn org.checkerframework.**
-dontwarn com.google.j2objc.annotations.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn java.lang.invoke.**
