# Audited R8 keeps. This app uses Ktor, kotlinx.serialization and Room 3.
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

# Crashlytics stack traces (keep line numbers, hide local file paths).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Ignore build-time-only / optional annotations and Firebase Messaging warning.
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
-dontwarn com.google.firebase.messaging.TopicOperation$TopicOperations
-dontwarn java.lang.invoke.StringConcatFactory

-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
