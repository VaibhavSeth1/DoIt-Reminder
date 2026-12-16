# Keep Room entities & generated classes
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Keep DataStore & Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# Keep Glance Widget receivers
-keep class com.vaibhavseth.doit.widget.** { *; }

# Keep Android receivers & services
-keep class com.vaibhavseth.doit.receiver.** { *; }
-keep class com.vaibhavseth.doit.service.** { *; }
