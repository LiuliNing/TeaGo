# TeaGo ProGuard rules
-keep class com.teago.data.local.entity.** { *; }
-keep class com.teago.data.sync.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class com.teago.data.local.TeaGoDatabase_Impl { *; }
