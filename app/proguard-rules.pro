# Keep readable stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Gson: models are instantiated via reflection
-keep class com.moreplex.moreplexplus.data.remote.dto.** { *; }
-keep class com.moreplex.moreplexplus.domain.model.** { *; }
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# Retrofit / OkHttp
-keepattributes Exceptions
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-dontwarn okhttp3.**
-dontwarn okio.**

# OPay Checkout SDK
-keep class team.opay.** { *; }
-dontwarn team.opay.**

# Play Core (in-app updates)
-keep class com.google.android.play.core.** { *; }

# Firebase Cloud Messaging
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**

-keepclassmembers class **.R$* {
    public static <fields>;
}
