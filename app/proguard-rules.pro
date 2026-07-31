# CheckInApp ProGuard / R8 rules
# Referenced by release buildType. Safe defaults for Hilt, Room, and Compose
# if minify is enabled later.

# Keep generic signature of Call, Response (with Types).
-keepattributes Signature
-keepattributes *Annotation*
-keepattributes SourceFile,LineNumberTable
-keepattributes Exceptions,InnerClasses,EnclosingMethod

# Kotlin
-dontwarn kotlin.**
-keep class kotlin.Metadata { *; }

# Hilt / Dagger
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep class * extends dagger.hilt.android.internal.managers.ViewComponentManager$FragmentContextWrapper { *; }
-keepclasseswithmembers class * {
    @dagger.hilt.* <methods>;
}
-keep class **_HiltModules* { *; }
-keep class **_Factory { *; }
-keep class **_MembersInjector { *; }

# Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Enums used by TypeConverters
-keepclassmembers enum com.checkin.app.data.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep Parcelable / Serializable if added later
-keepclassmembers class * implements android.os.Parcelable {
    public static final ** CREATOR;
}

# Compose (keep when minify is on)
-dontwarn androidx.compose.**
