# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# --- Eclipse Studio release keeps (R8; see docs/SECURITY_AND_RELEASE.md) ---

# Keep line numbers for readable release stack traces, hide source names.
-keepattributes SourceFile,LineNumberTable,Signature,*Annotation*,InnerClasses,EnclosingMethod
-renamesourcefileattribute SourceFile

# Firestore maps documents onto these models reflectively by field name
# (Campaign/LibraryAsset also carry @Keep); enums are stored by name().
-keep class com.example.data.model.** { *; }
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Firebase/Firestore/Auth/App Check/AI, Media3 and Coil ship their own
# consumer ProGuard rules; only dontwarn for optional/reflective refs.
# (Blanket -keep of those packages made R8 run out of memory in local
# verification and defeats minification — do not re-add.)
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**
-dontwarn androidx.media3.**
-dontwarn coil.**

# OkHttp / Okio platform detection.
-dontwarn okhttp3.**
-dontwarn okio.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase

# Kotlin metadata / coroutines intrinsics.
-keep class kotlin.Metadata { *; }
-dontwarn kotlinx.coroutines.**
