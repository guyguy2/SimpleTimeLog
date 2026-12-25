# Keep Hilt / Dagger generated classes and entry points
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep class **_HiltModules { *; }
-keep class **_Factory { *; }
-keep class **_MembersInjector { *; }
-keep class hilt_aggregated_deps.** { *; }
-keep class **Hilt_* { *; }
-keepclassmembers class * {
    @javax.inject.Inject <fields>;
    @javax.inject.Inject <init>(...);
}
-keep class com.happypuppy.simpletimelog.widget.WidgetEntryPoint { *; }

# Keep Room database, entities, DAOs, and generated Impl classes
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keep class **_Impl { *; }
-keep class com.happypuppy.simpletimelog.data.dao.TrackerStatsRow { *; }

# Keep domain enums used for DataStore / Room string serialization
-keepclassmembers enum com.happypuppy.simpletimelog.domain.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep Glance widget receiver and action callbacks
-keep class com.happypuppy.simpletimelog.widget.** { *; }

# Preserve source file and line numbers for readable crash traces
-keepattributes SourceFile,LineNumberTable
