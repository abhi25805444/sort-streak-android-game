# ProGuard & R8 rules for Sort Streak: Color Puzzle

# Preserve source file names and line numbers for Crashlytics stack traces
-keepattributes SourceFile,LineNumberTable,*Annotation*

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# DataStore & Moshi
-keepclassmembers class * {
    @com.squareup.moshi.* <fields>;
}

# Firebase & Play Core In-App Update/Review
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**
-keep class com.google.android.play.core.** { *; }
-dontwarn com.google.android.play.core.**

# Jetpack Compose runtime
-keep class androidx.compose.runtime.** { *; }
