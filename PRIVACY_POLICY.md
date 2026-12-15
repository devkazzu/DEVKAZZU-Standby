# DEVKAZZU Standby — Privacy Policy

**Effective date:** December 14, 2026
**Developer:** DEVKAZZU
**Application ID:** `com.devkazzu.standby`

DEVKAZZU Standby is designed to work without an account, advertising, analytics or hidden tracking. The app does not operate a DEVKAZZU server and does not upload photos or local preferences.

## Information and permissions

### Photos

Photo mode uses Android's system Photo Picker. When you select images, Android grants this app access to the selected content URIs. Standby stores those references on the device so the slideshow can continue later, where the Android picker/provider supports persistent access. Image bytes are read locally by the app and are **not uploaded**. Removing a photo reference does not delete the original photo.

### Weather and location

Weather is optional. You may enter a city manually, or explicitly ask Android for approximate location. If you grant approximate location, the app checks an already available last-known location while the Weather settings screen is open; it does not request background or continuous location updates.

If weather is configured, the chosen city or coordinates and the OpenWeather API key you enter are sent directly from your device to `api.openweathermap.org` over HTTPS to retrieve current conditions. DEVKAZZU does not receive this request. The app stores the latest weather result in app-private preferences so it can be shown when offline. The API key is stored in app-private Android DataStore; it is not bundled in the application, shared with DEVKAZZU, or written to logs by this app. Review OpenWeather's own terms and privacy practices before using its service.

### Music controls

Music controls are optional. If you enable DEVKAZZU Standby's notification-listener access in Android settings, Android allows the app to inspect active media sessions. Standby uses active session metadata (such as title, artist and album art URI) to render the player and sends supported playback commands to the session. It does not read message notifications, bypass other apps' security or transmit media metadata to DEVKAZZU.

### Charging notification

The optional charging shortcut uses Android's power-connected broadcast and posts a local notification. Notification permission is requested only if needed when you enable this option. Tapping the notification opens the app; Standby does not launch an activity over other apps in the background.

### Device and app settings

Clock choices, widget order, night-mode schedule, brightness choice, time zone and other preferences are stored in app-private Preferences DataStore. Battery state comes from Android's sticky battery broadcast. Alarm details come from Android's next-alarm API. These values are used locally and are not transmitted by DEVKAZZU Standby.

## Data retention and deletion

Settings and the weather cache remain in app-private storage until you use **Settings → Advanced → Reset settings**, clear the app's storage or uninstall the app. Reset clears saved preferences and photo URI references but does not delete source images. Android may retain the URI permission grant until the app is uninstalled or the provider revokes it.

## Sharing and sale

DEVKAZZU Standby does not sell personal information and does not share it with DEVKAZZU. The only optional network transfer implemented by the app is the direct weather request to OpenWeather described above.

## Children's privacy

The app does not knowingly collect personal information from children or any other users. It has no registration or account features.

## Security

Network weather requests use HTTPS. API keys and preferences are kept in the app's private data area. No software can guarantee absolute security; protect access to your Android device and review permissions periodically in system settings.

## Changes and contact

This policy may be updated when app behavior changes. The current version is included in the app and repository. For questions, use the DEVKAZZU Standby repository's public issue tracker.

---

This policy describes the behavior of the application source in this repository. External providers (including Android's photo picker and OpenWeather) are governed by their own policies.
