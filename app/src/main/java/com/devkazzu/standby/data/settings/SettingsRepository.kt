package com.devkazzu.standby.data.settings

import android.content.Context
import java.io.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.preferences.core.stringPreferencesKey
import com.devkazzu.standby.domain.model.ClockStyle
import com.devkazzu.standby.domain.model.FontChoice
import com.devkazzu.standby.domain.model.OrientationChoice
import com.devkazzu.standby.domain.model.StandbySettings
import com.devkazzu.standby.domain.model.ThemeChoice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.standbyDataStore by preferencesDataStore(name = "standby_preferences")

interface SettingsRepository {
    val settings: Flow<StandbySettings>
    suspend fun update(transform: (StandbySettings) -> StandbySettings)
    suspend fun reset()
}

class DataStoreSettingsRepository(context: Context) : SettingsRepository {
    private val store = context.applicationContext.standbyDataStore

    override val settings: Flow<StandbySettings> = store.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences -> preferences.toStandbySettings() }

    override suspend fun update(transform: (StandbySettings) -> StandbySettings) {
        store.edit { preferences ->
            preferences.write(transform(preferences.toStandbySettings()))
        }
    }

    override suspend fun reset() {
        store.edit { it.clear() }
    }
}

private fun Preferences.toStandbySettings(): StandbySettings = StandbySettings(
    onboardingComplete = this[Keys.onboarding] ?: false,
    standbyEnabled = this[Keys.enabled] ?: true,
    keepScreenOn = this[Keys.keepScreenOn] ?: true,
    immersiveMode = this[Keys.immersive] ?: true,
    autoStartWhileCharging = this[Keys.autoStart] ?: false,
    orientation = this[Keys.orientation] ?: OrientationChoice.AUTO.id,
    timeFormat24Hour = this[Keys.time24] ?: false,
    showSeconds = this[Keys.seconds] ?: false,
    showDate = this[Keys.date] ?: true,
    clockStyle = ClockStyle.fromId(this[Keys.clockStyle] ?: ClockStyle.DIGITAL.id),
    clockScale = (this[Keys.clockScale] ?: 1f).coerceIn(0.7f, 1.35f),
    fontFamily = FontChoice.fromId(this[Keys.font] ?: FontChoice.SANS.id).id,
    clockColorHex = this[Keys.clockColor] ?: "#E8E8E8",
    theme = ThemeChoice.fromId(this[Keys.theme] ?: ThemeChoice.RED.id),
    timeZoneId = this[Keys.timeZone] ?: "system",
    selectedWidgets = this[Keys.widgets]
        ?.split(WIDGET_SEPARATOR)
        ?.filter(String::isNotBlank)
        ?.distinct()
        ?.ifEmpty { listOf("calendar", "weather", "battery", "music") }
        ?: listOf("calendar", "weather", "battery", "music"),
    widgetSize = this[Keys.widgetSize] ?: "standard",
    customText = this[Keys.customText] ?: "YOUR PHONE. A SMART DISPLAY.",
    photoUris = this[Keys.photoUris]
        ?.split(PHOTO_SEPARATOR)
        ?.filter(String::isNotBlank)
        ?: emptyList(),
    photoIntervalSeconds = (this[Keys.photoInterval] ?: 12).coerceIn(5, 60),
    photoDarkenAmount = (this[Keys.photoDarken] ?: 0.28f).coerceIn(0f, 0.75f),
    photoCrop = this[Keys.photoCrop] ?: true,
    weatherCity = this[Keys.weatherCity] ?: "",
    weatherApiKey = this[Keys.weatherKey] ?: "",
    temperatureCelsius = this[Keys.celsius] ?: true,
    cachedWeatherJson = this[Keys.weatherCache] ?: "",
    nightModeEnabled = this[Keys.nightEnabled] ?: false,
    nightStartMinutes = (this[Keys.nightStart] ?: 22 * 60).coerceIn(0, 1439),
    nightEndMinutes = (this[Keys.nightEnd] ?: 7 * 60).coerceIn(0, 1439),
    nightHideSeconds = this[Keys.nightHideSeconds] ?: true,
    nightReduceBrightness = this[Keys.nightReduceBrightness] ?: true,
    burnInProtection = this[Keys.burnIn] ?: true,
    reducedMotion = this[Keys.reducedMotion] ?: false,
    brightnessOverride = this[Keys.brightness]?.coerceIn(0.02f, 1f),
    defaultPage = (this[Keys.defaultPage] ?: 0).coerceIn(0, 3),
)

private fun androidx.datastore.preferences.core.MutablePreferences.write(settings: StandbySettings) {
    this[Keys.onboarding] = settings.onboardingComplete
    this[Keys.enabled] = settings.standbyEnabled
    this[Keys.keepScreenOn] = settings.keepScreenOn
    this[Keys.immersive] = settings.immersiveMode
    this[Keys.autoStart] = settings.autoStartWhileCharging
    this[Keys.orientation] = settings.orientation
    this[Keys.time24] = settings.timeFormat24Hour
    this[Keys.seconds] = settings.showSeconds
    this[Keys.date] = settings.showDate
    this[Keys.clockStyle] = settings.clockStyle.id
    this[Keys.clockScale] = settings.clockScale.coerceIn(0.7f, 1.35f)
    this[Keys.font] = FontChoice.fromId(settings.fontFamily).id
    this[Keys.clockColor] = settings.clockColorHex
    this[Keys.theme] = settings.theme.id
    this[Keys.timeZone] = settings.timeZoneId
    this[Keys.widgets] = settings.selectedWidgets.distinct().joinToString(WIDGET_SEPARATOR)
    this[Keys.widgetSize] = settings.widgetSize
    this[Keys.customText] = settings.customText
    this[Keys.photoUris] = settings.photoUris.distinct().joinToString(PHOTO_SEPARATOR)
    this[Keys.photoInterval] = settings.photoIntervalSeconds.coerceIn(5, 60)
    this[Keys.photoDarken] = settings.photoDarkenAmount.coerceIn(0f, 0.75f)
    this[Keys.photoCrop] = settings.photoCrop
    this[Keys.weatherCity] = settings.weatherCity
    this[Keys.weatherKey] = settings.weatherApiKey
    this[Keys.celsius] = settings.temperatureCelsius
    this[Keys.weatherCache] = settings.cachedWeatherJson
    this[Keys.nightEnabled] = settings.nightModeEnabled
    this[Keys.nightStart] = settings.nightStartMinutes.coerceIn(0, 1439)
    this[Keys.nightEnd] = settings.nightEndMinutes.coerceIn(0, 1439)
    this[Keys.nightHideSeconds] = settings.nightHideSeconds
    this[Keys.nightReduceBrightness] = settings.nightReduceBrightness
    this[Keys.burnIn] = settings.burnInProtection
    this[Keys.reducedMotion] = settings.reducedMotion
    if (settings.brightnessOverride == null) remove(Keys.brightness)
    else this[Keys.brightness] = settings.brightnessOverride.coerceIn(0.02f, 1f)
    this[Keys.defaultPage] = settings.defaultPage.coerceIn(0, 3)
}

private const val WIDGET_SEPARATOR = "\u001f"
private const val PHOTO_SEPARATOR = "\n"

private object Keys {
    val onboarding = booleanPreferencesKey("onboarding_complete")
    val enabled = booleanPreferencesKey("standby_enabled")
    val keepScreenOn = booleanPreferencesKey("keep_screen_on")
    val immersive = booleanPreferencesKey("immersive_mode")
    val autoStart = booleanPreferencesKey("auto_start_charging")
    val orientation = stringPreferencesKey("orientation")
    val time24 = booleanPreferencesKey("time_24_hour")
    val seconds = booleanPreferencesKey("show_seconds")
    val date = booleanPreferencesKey("show_date")
    val clockStyle = stringPreferencesKey("clock_style")
    val clockScale = floatPreferencesKey("clock_scale")
    val font = stringPreferencesKey("font_family")
    val clockColor = stringPreferencesKey("clock_color")
    val theme = stringPreferencesKey("theme")
    val timeZone = stringPreferencesKey("time_zone")
    val widgets = stringPreferencesKey("selected_widgets")
    val widgetSize = stringPreferencesKey("widget_size")
    val customText = stringPreferencesKey("custom_text")
    val photoUris = stringPreferencesKey("photo_uris")
    val photoInterval = intPreferencesKey("photo_interval")
    val photoDarken = floatPreferencesKey("photo_darken")
    val photoCrop = booleanPreferencesKey("photo_crop")
    val weatherCity = stringPreferencesKey("weather_city")
    val weatherKey = stringPreferencesKey("weather_api_key")
    val celsius = booleanPreferencesKey("temperature_celsius")
    val weatherCache = stringPreferencesKey("weather_cache")
    val nightEnabled = booleanPreferencesKey("night_enabled")
    val nightStart = intPreferencesKey("night_start")
    val nightEnd = intPreferencesKey("night_end")
    val nightHideSeconds = booleanPreferencesKey("night_hide_seconds")
    val nightReduceBrightness = booleanPreferencesKey("night_reduce_brightness")
    val burnIn = booleanPreferencesKey("burn_in_protection")
    val reducedMotion = booleanPreferencesKey("reduced_motion")
    val brightness = floatPreferencesKey("brightness_override")
    val defaultPage = intPreferencesKey("default_page")
}
