# Keep Room entities, DAOs, and database classes
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class com.example.data.** { *; }

# Keep Firebase AI Logic / App Check models & reflection targets
-keepclassmembers class * {
    @com.google.firebase.** <fields>;
    @com.google.firebase.** <methods>;
}
-keep class com.google.firebase.ai.** { *; }
-dontwarn com.google.firebase.ai.**

# Keep AndroidX DataStore & Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler

# Keep WebView Chrome/View clients
-keepclassmembers class * extends android.webkit.WebViewClient {
    public *;
}
-keepclassmembers class * extends android.webkit.WebChromeClient {
    public *;
}

# Strip verbose and debug logs in release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
}

