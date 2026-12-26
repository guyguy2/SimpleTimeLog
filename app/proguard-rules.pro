# Keep Hilt @EntryPoint accessed via EntryPointAccessors from the Glance widget
-keep interface com.happypuppy.simpletimelog.widget.WidgetEntryPoint { *; }

# Keep Glance ActionCallback instantiated reflectively by GlanceAppWidgetReceiver
-keep class com.happypuppy.simpletimelog.widget.ToggleTrackerWidgetAction {
    public <init>();
}

# Keep domain enums used for DataStore / Room string serialization
-keepclassmembers enum com.happypuppy.simpletimelog.domain.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Preserve source file and line numbers for readable crash traces
-keepattributes SourceFile,LineNumberTable
