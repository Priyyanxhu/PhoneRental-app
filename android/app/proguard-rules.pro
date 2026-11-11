# Retrofit / OkHttp / Moshi
-keep class com.phonerental.app.data.remote.dto.** { *; }
-keep class com.phonerental.app.data.local.** { *; }
-keep class com.phonerental.app.domain.model.** { *; }
-keep class kotlin.Metadata { *; }
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
}
-keepattributes Signature
-keepattributes *Annotation*

# Razorpay
-keep class com.razorpay.** { *; }
-dontwarn com.razorpay.**
