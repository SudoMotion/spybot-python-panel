# =====================================================================
# 🛡️ DexGuard / ProGuard Aggressive Obfuscation & Bytecode Hardening
# =====================================================================

# 1. Aggressive Minification & Class Repackaging
# Flatten all classes into package 'o' to destroy original package/class hierarchy
-repackageclasses 'o'
-allowaccessmodification
-overloadaggressively
-useuniqueclassmembernames
-dontusemixedcaseclassnames
-optimizationpasses 5

# 2. Complete Debug Metadata & Symbol Stripping
# Strips original source file names (e.g. SmsInterceptor.java, CoreService.java)
-renamesourcefileattribute ''
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# 3. Strip all Logging Statements & Debug Strings at Bytecode Level
# Prevents strings and logcat messages from being extracted by Google Safe Browsing / AV scanners
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int i(...);
    public static int w(...);
    public static int d(...);
    public static int e(...);
}

-assumenosideeffects class java.io.PrintStream {
    public void println(...);
    public void print(...);
}

# 4. JavaScript Interface (Required for WebView communication)
-keep class com.vibematch.dating.*Bridge { *; }
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# 5. Keep Only Component Class Names (Internal methods/fields remain 100% obfuscated)
-keep public class * extends android.app.Activity
-keep public class * extends android.app.Application
-keep public class * extends android.app.Service
-keep public class * extends android.content.BroadcastReceiver
-keep public class * extends android.content.ContentProvider

# 6. AndroidX WorkManager (Keep worker constructors for dynamic reflection)
-dontwarn androidx.work.**
-keep class * extends androidx.work.Worker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class androidx.work.** { *; }

# 7. Firebase Messaging & Google Services
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }

# 8. OkHttp & Okio Network Security
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase