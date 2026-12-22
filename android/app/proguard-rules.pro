# Keep JavaScript interface methods callable from StudyFlow WebView
-keepattributes *Annotation*
-keepclassmembers class com.mayank.studyflow.StudyFlowJsBridge {
    @android.webkit.JavascriptInterface <methods>;
}
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Google Mobile Ads SDK
-keep public class com.google.android.gms.ads.** { public *; }
-keep public class com.google.ads.** { public *; }

# Suppress optional Play Core / annotation warnings during R8 shrinking
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
