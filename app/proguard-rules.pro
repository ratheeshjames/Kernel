# Kernel ProGuard / R8 Keep Rules

# Preserve source line numbers for readable crash diagnostics
-keepattributes SourceFile,LineNumberTable
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,*Annotation*

# Kotlin metadata & serialization support
-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.kernel.ide.**$$serializer { *; }
-keepclassmembers class com.kernel.ide.** {
    *** Companion;
}
-keepclasseswithmembers class com.kernel.ide.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Pure Domain Core models & schema-v1 manifest (workspace.manifest.json)
-keep class com.kernel.ide.domain.model.** { *; }
-keepclassmembers enum com.kernel.ide.domain.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keep class com.kernel.ide.domain.core.ManifestDomain { *; }
-keep class com.kernel.ide.domain.core.ManifestDomain$** { *; }

# Runtime port interfaces for future native CPython / PTY adapters
-keep interface com.kernel.ide.data.ports.** { *; }

# Debugger payload & UI snapshot models
-keep class com.kernel.ide.ui.model.DebugFrame { *; }
-keep class com.kernel.ide.ui.model.DebugVariable { *; }
-keep class com.kernel.ide.ui.model.DebugSnapshot { *; }
-keep class com.kernel.ide.ui.model.CapturedPlot { *; }

# Moshi reflection & generated adapters (if enabled by external adapters)
-keepclasseswithmembers class * {
    @com.squareup.moshi.FromJson <methods>;
    @com.squareup.moshi.ToJson <methods>;
}
-keep @com.squareup.moshi.JsonClass class * { *; }
-keep class * extends com.squareup.moshi.JsonAdapter {
    public <init>(com.squareup.moshi.Moshi);
}

# Preserve ViewModel constructors invoked by ViewModelProvider
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    public <init>(...);
}

# Preserve Core Splash Screen theme hooks
-keep class androidx.core.splashscreen.** { *; }
