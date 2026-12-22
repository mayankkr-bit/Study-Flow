# Google Mobile Ads SDK
-keep public class com.google.android.gms.ads.** { public *; }
-keep public class com.google.ads.** { public *; }

# Firebase Analytics
-keepattributes *Annotation*
-keep class com.google.firebase.** { *; }

# DataStore & Coroutines
-keep class androidx.datastore.** { *; }
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
