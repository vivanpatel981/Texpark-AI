# =====================================================================
# Texpark AI - Release R8 / ProGuard Rules
# =====================================================================

# Preserve readable line numbers for Play Console & crash diagnostics
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,RuntimeInvisibleAnnotations
-renamesourcefileattribute SourceFile

# Keep @Keep annotated classes and members
-keep class androidx.annotation.Keep
-keep @androidx.annotation.Keep class * { *; }
-keepclasseswithmembers class * {
    @androidx.annotation.Keep <fields>;
}
-keepclasseswithmembers class * {
    @androidx.annotation.Keep <methods>;
}

# Strip verbose debug logs in release builds while retaining warnings/errors
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# ---------------------------------------------------------------------
# App Entry Points, Services & Data Models (Firestore POJO reflection)
# ---------------------------------------------------------------------
-keep class com.example.MainActivity { *; }
-keep class com.example.notifications.TexparkMessagingService { *; }

-keep class com.example.data.** { *; }
-keepclassmembers class com.example.data.** {
    <init>(...);
    public <methods>;
    private <fields>;
}

# ---------------------------------------------------------------------
# Firebase Core, Components, Firestore, Auth, Messaging & App Check
# ---------------------------------------------------------------------
-keep class * extends com.google.firebase.components.ComponentRegistrar
-keepclassmembers class * implements com.google.firebase.components.ComponentRegistrar {
    public <init>();
}

-keep class com.google.firebase.firestore.** { *; }
-keepclassmembers class * {
    @com.google.firebase.firestore.* <fields>;
    @com.google.firebase.firestore.* <methods>;
}
-dontwarn com.google.firebase.firestore.**

-keep class com.google.firebase.auth.** { *; }
-keep class com.google.firebase.analytics.** { *; }
-keep class com.google.firebase.crashlytics.** { *; }
-dontwarn com.google.firebase.crashlytics.**
-keep class com.google.android.gms.measurement.** { *; }
-dontwarn com.google.android.gms.measurement.**
-keep class com.google.firebase.messaging.** { *; }
-keep class com.google.firebase.appcheck.** { *; }
-keep class com.google.android.recaptcha.** { *; }
-dontwarn com.google.android.recaptcha.**

# ---------------------------------------------------------------------
# Firebase AI Logic, Ktor & Kotlinx Serialization
# ---------------------------------------------------------------------
-keep,includedescriptorclasses class com.google.firebase.ai.** { *; }
-keep,includedescriptorclasses class kotlinx.serialization.** { *; }
-keepclassmembers class kotlinx.serialization.json.** { *; }
-keepclassmembers class * {
    @kotlinx.serialization.* <fields>;
}
-dontnote kotlinx.serialization.SerializationKt
-dontwarn io.ktor.**
-dontwarn kotlinx.atomicfu.**

# ---------------------------------------------------------------------
# Credential Manager & Google Identity Services (Sign in with Google)
# ---------------------------------------------------------------------
-keep class androidx.credentials.** { *; }
-keep class * implements androidx.credentials.CredentialProvider {
    public <init>(android.content.Context);
}
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn androidx.credentials.**

# ---------------------------------------------------------------------
# Google AdMob (Mobile Ads SDK) & Play Services
# ---------------------------------------------------------------------
-keep class com.google.android.gms.ads.** { *; }
-keep public class com.google.android.gms.ads.internal.ClientApi {
    public <init>();
}
-keepclassmembers class * extends com.google.android.gms.ads.mediation.MediationAdapter { *; }
-dontwarn com.google.android.gms.ads.**

-keep class com.google.android.gms.auth.** { *; }
-keep class * extends com.google.android.gms.common.internal.safeparcel.AbstractSafeParcelable { *; }
-keepnames class * implements android.os.Parcelable {
    public static final ** CREATOR;
}
-dontwarn com.google.android.gms.**

# ---------------------------------------------------------------------
# Kotlin Coroutines & Coil
# ---------------------------------------------------------------------
-keepnames class kotlinx.coroutines.android.AndroidDispatcherFactory
-keepnames class kotlinx.coroutines.android.AndroidExceptionPreHandler
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}
-dontwarn kotlinx.coroutines.**
-dontwarn coil.**
