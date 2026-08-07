# ---- Modelos serializados con Gson: se conservan nombres de campos ----
-keepclassmembers class araiza.david.tuinventariomovil.data.model.** {
    <fields>;
    <init>();
}
-keepattributes Signature, *Annotation*, EnclosingMethod, InnerClasses

# ---- Gson ----
-dontwarn sun.misc.**
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken

# ---- Retrofit / OkHttp ----
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keep,allowobfuscation interface araiza.david.tuinventariomovil.data.api.ApiService
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# ---- Glide ----
-keep public class * implements com.bumptech.glide.module.GlideModule
-keep class * extends com.bumptech.glide.module.AppGlideModule { <init>(...); }
-keep public enum com.bumptech.glide.load.ImageHeaderParser$** { **[] $VALUES; public *; }

# ---- ZXing ----
-dontwarn com.google.zxing.**
