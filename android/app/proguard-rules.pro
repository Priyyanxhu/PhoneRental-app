# Retrofit / OkHttp / Moshi / Room
-keep class com.phonerental.app.data.remote.dto.** { *; }
-keep class com.phonerental.app.data.local.** { *; }
-keep class com.phonerental.app.domain.model.** { *; }
-keep class kotlin.Metadata { *; }
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
}
-keepattributes Signature
-keepattributes *Annotation*

# Room Database
-keep class androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# DataStore & Protobuf / Preference
-keep class androidx.datastore.** { *; }

# Razorpay
-keep class com.razorpay.** { *; }
-dontwarn com.razorpay.**

