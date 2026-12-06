# Retrofit does reflection on generic parameters. InnerClasses is required to use Signature and
# EnclosingMethod is required to use InnerClasses.
-keepattributes Signature, InnerClasses, EnclosingMethod

# Retrofit does reflection on method and parameter annotations.
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations

# Keep annotation default values (e.g., retrofit2.http.Field.encoded).
-keepattributes AnnotationDefault

# Retain service method parameters when optimizing.
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}

# Ignore annotation used for build tooling.

# Ignore JSR 305 annotations for embedding nullability information.
-dontwarn javax.annotation.**

-dontwarn javax.ws.rs.ext.**

-dontwarn org.glassfish.jersey.internal.spi.**

# Guarded by a NoClassDefFoundError try/catch and only used when on the classpath.
-dontwarn kotlin.Unit

# Top-level functions that can only be used by Kotlin.
-dontwarn retrofit2.KotlinExtensions
-dontwarn retrofit2.KotlinExtensions$*

# With R8 full mode, it sees no subtypes of Retrofit interfaces since they are created with a Proxy
# and replaces all potential values with null. Explicitly keeping the interfaces prevents this.
-if interface * { @retrofit2.http.* <methods>; }
-keep,allowobfuscation interface <1>

# Keep generic signature of Call, Response (R8 full mode strips signatures from non-kept items).
#noinspection ShrinkerUnresolvedReference
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
#noinspection ShrinkerUnresolvedReference
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}
# With R8 full mode generic signatures are stripped for classes that are not
# kept. Suspend functions are wrapped in continuations where the type argument
# is used.
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation

# Animal Sniffer compileOnly dependency to ensure APIs are compatible with older versions of Java.
-dontwarn org.codehaus.mojo.animal_sniffer.*

# Audited R8 keeps. This app uses Ktor, kotlinx.serialization and Room 3. No code of ours uses
# Gson, Retrofit 1/2, Guice, javax.inject, Apache HttpClient, RenderScript or sun.misc.Unsafe, so
# the old blanket `{ *; }` keeps for them (and for the whole support module) were dead weight.
# Libraries ship their own consumer rules (kotlinx.serialization, Room, WorkManager, Ktor, Coil).

# Room opens the database by loading the generated AppDatabase_Impl by name, so the database
# package (entities, DAOs, the generated *_Impl classes) stays whole.
-keep class io.github.raghavsatyadev.support.database.** { *; }

# Data models are saved as JSON and in Room, and are read back across app updates and backups: keep
# their names and fields as they are.
-keep class io.github.raghavsatyadev.support.models.** { *; }

# WorkManager stores a worker's class name in its database and builds it by name on the next run,
# so a renamed worker would break daily search after an update. Keep the names only; unused code
# can still be removed.
-keepnames class * extends androidx.work.ListenableWorker

#Crashlytics
-keepattributes SourceFile,LineNumberTable        # Keep file names and line numbers.
-keep public class * extends java.lang.Exception  # Optional: Keep custom exceptions.

-dontwarn rx.**
-dontwarn retrofit.**
-dontwarn javax.annotation.**
-dontwarn okio.**
-dontwarn okhttp3.**

#retrofit models
-keepattributes InnerClasses
-keepattributes Deprecated
-keepattributes EnclosingMethod
-keepattributes *Annotation*
-keepattributes SourceFile,LineNumberTable
# Retain generic type information for use by reflection by converters and adapters.
-keepattributes Signature
# Retain declared checked exceptions for use by a Proxy instance.
-keepattributes Exceptions
#Retrofit End

# Ignore annotation used for build tooling.
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement

#FCM
-dontwarn com.google.firebase.messaging.TopicOperation$TopicOperations

-dontwarn javax.annotation.Nullable

-dontwarn java.lang.invoke.StringConcatFactory