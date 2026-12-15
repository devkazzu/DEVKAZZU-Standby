# Keep Android component names and classes referenced by the platform.
-keep class com.devkazzu.standby.core.charging.ChargingReceiver { *; }
-keep class com.devkazzu.standby.core.media.MediaSessionMonitorService { *; }

# Compose, DataStore and Kotlin metadata are handled by their consumer rules.
