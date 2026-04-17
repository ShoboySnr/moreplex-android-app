# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# Keep WebView JavaScript interfaces
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Keep WebView related classes
-keep public class android.webkit.WebView
-keep public class android.webkit.WebViewClient

# Keep Play Core library classes
-keep class com.google.android.play.core.** { *; }

# Preserve the line number information for debugging stack traces
-keepattributes SourceFile,LineNumberTable

# Hide the original source file name
-renamesourcefileattribute SourceFile

# Keep annotations and signature information
-keepattributes *Annotation*
-keepattributes Signature

# Keep R classes
-keepclassmembers class **.R$* {
    public static <fields>;
}

# Keep the support library components
-keep class androidx.** { *; }
-keep interface androidx.** { *; }