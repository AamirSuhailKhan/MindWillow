# StillFocus Release R8 / ProGuard Rules

# Preserve entry points invoked by Android system / manifest
-keep class com.stillfocus.app.StillFocusApp { *; }
-keep class com.stillfocus.app.MainActivity { *; }
-keep class com.stillfocus.app.FocusAccessibility { *; }
-keep class com.stillfocus.app.FocusNotificationService { *; }
-keep class com.stillfocus.app.FocusWidgetProvider { *; }
-keep class com.stillfocus.app.FocusQuickTileService { *; }
-keep class com.stillfocus.app.FocusAlarmReceiver { *; }
-keep class com.stillfocus.app.AmbientAudioService { *; }
-keep class com.stillfocus.app.BootReceiver { *; }
-keep class com.stillfocus.app.UsageTracker { *; }

# Keep Google Play Billing & AdMob / UMP reflection classes cleanly
-keep class com.android.billingclient.api.** { *; }
-keep class com.google.android.gms.ads.** { *; }
-keep class com.google.android.ump.** { *; }
