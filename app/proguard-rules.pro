# Keep Kotlinx Serialization models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.auramusic.app.**$$serializer { *; }
-keepclassmembers class com.auramusic.app.** { *** Companion; }
-keepclasseswithmembers class com.auramusic.app.** { kotlinx.serialization.KSerializer serializer(...); }

# Keep TubeX & WebView JS interfaces
-keep class com.vivimusic.tubex.** { *; }
-keepclassmembers class com.vivimusic.tubex.** { *; }
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-dontwarn com.vivimusic.tubex.**
-dontwarn io.ktor.**
-dontwarn org.slf4j.**

# Keep NewPipeExtractor / Rhino JS engine
-keep class org.schabi.newpipe.extractor.** { *; }
-keep class org.mozilla.javascript.** { *; }
-dontwarn org.mozilla.javascript.**
-dontwarn org.mozilla.classfile.**
-dontwarn javax.naming.**
-dontwarn java.lang.management.**
-dontwarn org.jsoup.**

