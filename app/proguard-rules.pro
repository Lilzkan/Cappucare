# Reglas de ofuscación/optimización para el build release.

# Gson usa reflexión sobre los DTOs y modelos Room/Retrofit.
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.example.cappucare.data.model.** { *; }
-keep class com.example.cappucare.data.remote.** { *; }
-keepclassmembers class com.example.cappucare.data.model.** { *; }
-keepclassmembers class com.example.cappucare.data.remote.** { *; }

# Retrofit / OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-dontwarn javax.annotation.**

# Room genera implementaciones en tiempo de compilación.
-keep class * extends androidx.room.RoomDatabase
