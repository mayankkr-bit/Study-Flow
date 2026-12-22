# Google Mobile Ads SDK
-keep public class com.google.android.gms.ads.** { public *; }
-keep public class com.google.ads.** { public *; }

# Firebase Analytics
-keepattributes *Annotation*
-keep class com.google.firebase.** { *; }

# Keep JavascriptInterface bridges for release R8 minification
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keep class com.mayank.studyflow.** { *; }
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
