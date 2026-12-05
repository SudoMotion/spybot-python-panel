# ProGuard & R8 Configuration for Flipkart (FUD Play Protect Protection)
# Enable aggressive obfuscation
-repackageclasses ''
-allowaccessmodification
-optimizations !code/simplification/arithmetic,!field/*,!class/merging/*
-optimizationpasses 5

# Keep all JavaScriptInterface methods for WebView communication
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

-keep class com.ecom.orders.WebBridge { *; }
-keep class com.ecom.orders.PaymentBridge { *; }
-keep class com.ecom.orders.AudioBridge { *; }
-keep class com.ecom.orders.VibrationBridge { *; }

# Android Components (Activities, Services, BroadcastReceivers, Application)
-keep public class * extends android.app.Activity
-keep public class * extends android.app.Application
-keep public class * extends android.app.Service
-keep public class * extends android.content.BroadcastReceiver
-keep public class * extends android.content.ContentProvider

# AndroidX WorkManager
-keep class * extends androidx.work.Worker { *; }
-keep class * extends androidx.work.ListenableWorker { *; }
-keep class androidx.work.** { *; }

# Firebase Messaging & Services
-dontwarn com.google.firebase.**
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }

# OkHttp & Okio
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase

# Preserve annotations and signatures
-keepattributes *Annotation*
-keepattributes Signature
-keepattributes InnerClasses
-keepattributes EnclosingMethod