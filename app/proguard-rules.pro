# Keep Firebase / OkHttp / AdMob models
-keepattributes *Annotation*
-keepclassmembers class com.prankscreenfx.app.data.model.** { *; }
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.ads.** { *; }
-keep class com.google.android.ump.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
