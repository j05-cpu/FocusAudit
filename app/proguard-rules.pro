# FocusAudit ProGuard rules
-keepclassmembers class * {
    @androidx.room.* *;
}
-keep class com.focusaudit.app.data.local.entity.** { *; }
