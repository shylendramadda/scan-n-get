# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# Preserve line numbers and source file names for debugging stack traces
-keepattributes SourceFile,LineNumberTable
-keepattributes *Annotation*,Signature,EnclosingMethod

# Dagger 2
-keep class dagger.* { *; }
-dontwarn dagger.internal.codegen.**

# Room
-keepclassmembers class * extends androidx.room.RoomDatabase {
    *;
}
-keep class androidx.room.** { *; }
-dontwarn androidx.room.**

# Gson & Models
-keepattributes Signature
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-keep class com.geeklabs.myscanner.models.** { *; }

# Retrofit
-keepattributes *Annotation*
-keepclassmembers class * {
    @retrofit2.http.* <methods>;
}

# RxJava
-dontwarn rx.**
-dontwarn io.reactivex.**
-keep class io.reactivex.** { *; }

# ZXing
-keep class com.google.zxing.** { *; }
-keep class com.journeyapps.barcodescanner.** { *; }

# Keep App classes & DI components
-keep class com.geeklabs.myscanner.App { *; }
-keep class com.geeklabs.myscanner.di.** { *; }
-keepclassmembers class com.geeklabs.myscanner.ui.MainActivity {
    *;
}
-keep class com.geeklabs.myscanner.local.** { *; }
-keep class com.geeklabs.myscanner.usecase.** { *; }
