package com.devkazzu.standby.domain.model

/** Persisted user choices for the ambient display. Keep this model Android-free. */
data class StandbySettings(
    val onboardingComplete: Boolean = false,
    val standbyEnabled: Boolean = true,
    val keepScreenOn: Boolean = true,
    val immersiveMode: Boolean = true,
    val autoStartWhileCharging: Boolean = false,
    val orientation: String = OrientationChoice.AUTO.id,
    val timeFormat24Hour: Boolean = false,
    val showSeconds: Boolean = false,
    val showDate: Boolean = true,
    val clockStyle: ClockStyle = ClockStyle.DIGITAL,
    val clockScale: Float = 1f,
    val fontFamily: String = FontChoice.SANS.id,
    val clockColorHex: String = "#E8E8E8",
    val theme: ThemeChoice = ThemeChoice.RED,
    val timeZoneId: String = "system",
    val selectedWidgets: List<String> = listOf("calendar", "weather", "battery", "music"),
    val widgetSize: String = "standard",
    val customText: String = "YOUR PHONE. A SMART DISPLAY.",
    val photoUris: List<String> = emptyList(),
    val photoIntervalSeconds: Int = 12,
    val photoDarkenAmount: Float = 0.28f,
    val photoCrop: Boolean = true,
    val weatherCity: String = "",
    val weatherApiKey: String = "",
    val temperatureCelsius: Boolean = true,
    val cachedWeatherJson: String = "",
    val nightModeEnabled: Boolean = false,
    val nightStartMinutes: Int = 22 * 60,
    val nightEndMinutes: Int = 7 * 60,
    val nightHideSeconds: Boolean = true,
    val nightReduceBrightness: Boolean = true,
    val burnInProtection: Boolean = true,
    val reducedMotion: Boolean = false,
    val brightnessOverride: Float? = null,
    val defaultPage: Int = 0,
)

enum class ClockStyle(val id: String, val title: String) {
    DIGITAL("digital", "Digital"),
    MINIMAL("minimal", "Minimal"),
    FLIP("flip", "Flip"),
    ANALOG("analog", "Analog"),
    WORLD("world", "World clock"),
    GRADIENT("gradient", "Gradient"),
    NEON("neon", "Neon"),
    LARGE("large", "Large type");

    companion object {
        fun fromId(id: String): ClockStyle = entries.firstOrNull { it.id == id } ?: DIGITAL
    }
}

enum class ThemeChoice(val id: String, val title: String, val accentHex: String) {
    RED("red", "Ember", "#FF453A"),
    BLUE("blue", "Glacier", "#4DA3FF"),
    PURPLE("purple", "Ultraviolet", "#BF5AF2"),
    GREEN("green", "Verdant", "#30D158"),
    ORANGE("orange", "Solar", "#FF9F0A");

    companion object {
        fun fromId(id: String): ThemeChoice = entries.firstOrNull { it.id == id } ?: RED
    }
}

enum class OrientationChoice(val id: String, val title: String) {
    AUTO("auto", "Auto rotate"),
    PORTRAIT("portrait", "Portrait"),
    LANDSCAPE("landscape", "Landscape");

    companion object {
        fun fromId(id: String): OrientationChoice = entries.firstOrNull { it.id == id } ?: AUTO
    }
}

enum class FontChoice(val id: String, val title: String) {
    SANS("sans", "Modern sans"),
    SERIF("serif", "Editorial serif"),
    MONO("mono", "Technical mono");

    companion object {
        fun fromId(id: String): FontChoice = entries.firstOrNull { it.id == id } ?: SANS
    }
}

object StandbyWidgets {
    const val CLOCK = "clock"
    const val CALENDAR = "calendar"
    const val WEATHER = "weather"
    const val BATTERY = "battery"
    const val MUSIC = "music"
    const val ALARM = "alarm"
    const val TEXT = "text"
    const val PHOTO = "photo"

    val all: List<Pair<String, String>> = listOf(
        CLOCK to "Clock",
        CALENDAR to "Calendar",
        WEATHER to "Weather",
        BATTERY to "Battery",
        MUSIC to "Music",
        ALARM to "Next alarm",
        TEXT to "Custom text",
        PHOTO to "Photo frame",
    )

    fun label(id: String): String = all.firstOrNull { it.first == id }?.second ?: "Widget"
}
