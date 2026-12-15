package com.devkazzu.standby.feature.settings

import android.Manifest
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.devkazzu.standby.BuildConfig
import com.devkazzu.standby.domain.model.ClockStyle
import com.devkazzu.standby.domain.model.FontChoice
import com.devkazzu.standby.domain.model.OrientationChoice
import com.devkazzu.standby.domain.model.StandbySettings
import com.devkazzu.standby.domain.model.StandbyWidgets
import com.devkazzu.standby.domain.model.ThemeChoice
import com.devkazzu.standby.data.settings.SettingsRepository
import com.devkazzu.standby.ui.components.AccentButton
import com.devkazzu.standby.ui.components.AppBackdrop
import com.devkazzu.standby.ui.components.SectionLabel
import com.devkazzu.standby.ui.components.SettingActionRow
import com.devkazzu.standby.ui.components.SettingCard
import com.devkazzu.standby.ui.components.SettingSwitchRow
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.util.Locale

private const val SYSTEM_ZONE = "system"
private val CLOCK_COLORS = listOf(
    "Pearl" to "#E8E8E8",
    "Warm" to "#F4D7B2",
    "Rose" to "#FF453A",
    "Glacier" to "#4DA3FF",
    "Mint" to "#72D79A",
)

enum class SettingsDestination(val title: String, val subtitle: String) {
    HOME("Settings", "Make Standby yours"),
    GENERAL("General", "How Standby behaves"),
    CLOCK("Clock & appearance", "Time, style and colour"),
    WIDGETS("Widgets", "Choose what appears"),
    PHOTOS("Photo mode", "A private ambient slideshow"),
    WEATHER("Weather", "Optional local conditions"),
    DISPLAY("Display", "Screen and brightness"),
    NIGHT("Night mode", "A quieter display after dark"),
    ADVANCED("Advanced", "Permissions and device settings"),
    PRIVACY("Privacy", "Your phone, your information"),
    ABOUT("About", "DEVKAZZU Standby"),
}

@Composable
fun SettingsScreen(
    settings: StandbySettings,
    repository: SettingsRepository,
    destination: SettingsDestination,
    onNavigate: (SettingsDestination) -> Unit,
    onBack: () -> Unit,
    onPickPhotos: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val update: ((StandbySettings) -> StandbySettings) -> Unit = { transform ->
        scope.launch { repository.update(transform) }
    }
    var resetConfirmation by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) update { it.copy(autoStartWhileCharging = true) }
        else Toast.makeText(context, "Notifications are needed for the charging shortcut.", Toast.LENGTH_LONG).show()
    }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            val coordinates = getLastKnownCoordinates(context)
            if (coordinates != null) update { it.copy(weatherCity = coordinates) }
            else Toast.makeText(context, "No last-known location. Enter a city name instead.", Toast.LENGTH_LONG).show()
        } else {
            Toast.makeText(context, "Location is optional. You can enter a city manually.", Toast.LENGTH_LONG).show()
        }
    }

    BackHandler(enabled = true) {
        if (destination == SettingsDestination.HOME) onBack() else onNavigate(SettingsDestination.HOME)
    }

    AppBackdrop {
        Column(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            SettingsHeader(
                destination = destination,
                onBack = { if (destination == SettingsDestination.HOME) onBack() else onNavigate(SettingsDestination.HOME) },
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                when (destination) {
                    SettingsDestination.HOME -> SettingsHome(onNavigate)
                    SettingsDestination.GENERAL -> GeneralSettings(
                        settings = settings,
                        update = update,
                        onNotificationsPermission = {
                            if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else update { it.copy(autoStartWhileCharging = true) }
                        },
                    )
                    SettingsDestination.CLOCK -> ClockSettings(settings, update)
                    SettingsDestination.WIDGETS -> WidgetSettings(settings, update)
                    SettingsDestination.PHOTOS -> PhotoSettings(settings, update, onPickPhotos)
                    SettingsDestination.WEATHER -> WeatherSettings(
                        settings = settings,
                        update = update,
                        onRequestLocation = {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                                val coordinates = getLastKnownCoordinates(context)
                                if (coordinates != null) update { it.copy(weatherCity = coordinates) }
                                else Toast.makeText(context, "No last-known location. Enter a city name instead.", Toast.LENGTH_LONG).show()
                            } else locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        },
                    )
                    SettingsDestination.DISPLAY -> DisplaySettings(settings, update) {
                        openSystemSettings(context, Settings.ACTION_DISPLAY_SETTINGS)
                    }
                    SettingsDestination.NIGHT -> NightSettings(settings, update)
                    SettingsDestination.ADVANCED -> AdvancedSettings(
                        context = context,
                        onReset = { resetConfirmation = true },
                        onNavigate = onNavigate,
                    )
                    SettingsDestination.PRIVACY -> PrivacySettings()
                    SettingsDestination.ABOUT -> AboutSettings(onPrivacy = { onNavigate(SettingsDestination.PRIVACY) })
                }
                Spacer(Modifier.height(28.dp))
            }
        }
    }

    if (resetConfirmation) {
        AlertDialog(
            onDismissRequest = { resetConfirmation = false },
            containerColor = Color(0xFF1B1B1B),
            title = { Text("Reset all settings?", color = Color.White) },
            text = { Text("This clears your preferences, saved weather and selected photo references. Your original photos remain untouched.", color = Color(0xFF9B9B9B)) },
            confirmButton = {
                TextButton(onClick = {
                    resetConfirmation = false
                    scope.launch { repository.reset() }
                }) { Text("Reset", color = Color(0xFFFF6B60)) }
            },
            dismissButton = { TextButton(onClick = { resetConfirmation = false }) { Text("Cancel", color = Color(0xFFAAAAAA)) } },
        )
    }
}

@Composable
private fun SettingsHeader(destination: SettingsDestination, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.Outlined.ArrowBack, contentDescription = "Back", tint = Color(0xFFE3E3E3))
        }
        Column(Modifier.weight(1f)) {
            Text(destination.title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Medium)
            Text(destination.subtitle, color = Color(0xFF858585), fontSize = 10.sp)
        }
        Text("D", color = MaterialTheme.colorScheme.primary, fontSize = 18.sp, fontWeight = FontWeight.Light, modifier = Modifier.padding(end = 14.dp))
    }
}

@Composable
private fun SettingsHome(onNavigate: (SettingsDestination) -> Unit) {
    Column {
        Surface(color = Color(0xFF141414), shape = RoundedCornerShape(25.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Text("YOUR PHONE. A SMART DISPLAY.", color = Color(0xFF858585), fontSize = 9.sp, letterSpacing = 1.6.sp)
                Spacer(Modifier.height(9.dp))
                Text("A space that feels like yours.", color = Color(0xFFEFEFEF), fontSize = 23.sp, fontWeight = FontWeight.Light)
                Spacer(Modifier.height(7.dp))
                Text("Tune the clock, choose a few useful details, and leave the rest quiet.", color = Color(0xFF8C8C8C), fontSize = 12.sp, lineHeight = 18.sp)
            }
        }
        Spacer(Modifier.height(25.dp))
        SectionLabel("Personalize")
        SettingCard {
            CategoryRow("General", "Standby activation and time format", "01", Icons.Outlined.Settings) { onNavigate(SettingsDestination.GENERAL) }
            CategoryDivider()
            CategoryRow("Clock & appearance", "Eight clock styles, themes, timezone", "02", Icons.Outlined.Schedule) { onNavigate(SettingsDestination.CLOCK) }
            CategoryDivider()
            CategoryRow("Widgets", "Add, remove and reorder your page", "03", Icons.Outlined.Tune) { onNavigate(SettingsDestination.WIDGETS) }
            CategoryDivider()
            CategoryRow("Photo mode", "Private slideshow and display treatment", "04", Icons.Outlined.PhotoLibrary) { onNavigate(SettingsDestination.PHOTOS) }
            CategoryDivider()
            CategoryRow("Weather", "API key, city and temperature units", "05", Icons.Outlined.WbSunny) { onNavigate(SettingsDestination.WEATHER) }
        }
        Spacer(Modifier.height(22.dp))
        SectionLabel("Display & privacy")
        SettingCard {
            CategoryRow("Display", "Brightness, orientation and screen timeout", "06", Icons.Outlined.BatteryChargingFull) { onNavigate(SettingsDestination.DISPLAY) }
            CategoryDivider()
            CategoryRow("Night mode", "Schedule a dim red evening palette", "07", Icons.Outlined.Schedule) { onNavigate(SettingsDestination.NIGHT) }
            CategoryDivider()
            CategoryRow("Advanced", "Media, notification and system guidance", "08", Icons.Outlined.Tune) { onNavigate(SettingsDestination.ADVANCED) }
            CategoryDivider()
            CategoryRow("Privacy policy", "What stays on this device", "09", Icons.Outlined.Lock) { onNavigate(SettingsDestination.PRIVACY) }
            CategoryDivider()
            CategoryRow("About DEVKAZZU", "Version and project details", "10", Icons.Outlined.Info) { onNavigate(SettingsDestination.ABOUT) }
        }
        Spacer(Modifier.height(16.dp))
        Text("Designed by DEVKAZZU · v${BuildConfig.VERSION_NAME}", color = Color(0xFF676767), fontSize = 10.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
private fun CategoryRow(title: String, subtitle: String, number: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(36.dp).background(Color(0xFF202020), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = Color(0xFFEAEAEA), fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(3.dp))
            Text(subtitle, color = Color(0xFF828282), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(number, color = Color(0xFF5B5B5B), fontSize = 9.sp)
    }
}

@Composable
private fun CategoryDivider() {
    Spacer(Modifier.fillMaxWidth().padding(start = 48.dp).height(1.dp).background(Color(0xFF252525)))
}

@Composable
private fun GeneralSettings(
    settings: StandbySettings,
    update: ((StandbySettings) -> StandbySettings) -> Unit,
    onNotificationsPermission: () -> Unit,
) {
    SectionLabel("Standby behavior", subtitle = "The app never forces itself over your lock screen or launches from the background.")
    SettingCard {
        SettingSwitchRow("Enable Standby", "Show the ambient display inside the app", settings.standbyEnabled) { update { current -> current.copy(standbyEnabled = it) } }
        SettingSwitchRow("Keep screen awake", "Only while Standby is open", settings.keepScreenOn) { update { current -> current.copy(keepScreenOn = it) } }
        SettingSwitchRow("Immersive fullscreen", "Hide system bars; swipe from an edge to reveal them", settings.immersiveMode) { update { current -> current.copy(immersiveMode = it) } }
        SettingSwitchRow(
            "Charging shortcut notification",
            "Android shows a tap-to-open notification when charging begins",
            settings.autoStartWhileCharging,
            onCheckedChange = { enabled -> if (enabled) onNotificationsPermission() else update { current -> current.copy(autoStartWhileCharging = false) } },
        )
    }
    Spacer(Modifier.height(22.dp))
    SectionLabel("Orientation", subtitle = "The display follows your selection while this app is open.")
    SettingCard {
        ChoiceRow(
            options = OrientationChoice.entries.map { it.title },
            selectedIndex = OrientationChoice.entries.indexOf(OrientationChoice.fromId(settings.orientation)).coerceAtLeast(0),
            onSelected = { index -> update { it.copy(orientation = OrientationChoice.entries[index].id) } },
        )
    }
    Spacer(Modifier.height(22.dp))
    SectionLabel("Time")
    SettingCard {
        SettingSwitchRow("24-hour clock", "Use 00:00–23:59 instead of AM / PM", settings.timeFormat24Hour) { update { current -> current.copy(timeFormat24Hour = it) } }
        SettingActionRow("Default page", "The first page shown when Standby opens", listOf("Clock", "Widgets", "Photos", "Music")[settings.defaultPage.coerceIn(0, 3)]) {
            update { it.copy(defaultPage = (it.defaultPage + 1) % 4) }
        }
        SettingSwitchRow("Reduced motion", "Use fewer decorative transitions", settings.reducedMotion) { update { current -> current.copy(reducedMotion = it) } }
    }
    Spacer(Modifier.height(15.dp))
    Text("Auto-start is implemented as a notification shortcut. Recent Android versions restrict background activity launches, so the app does not open itself on top of other apps.", color = Color(0xFF717171), fontSize = 10.sp, lineHeight = 15.sp, modifier = Modifier.padding(horizontal = 3.dp))
}

@Composable
private fun ClockSettings(settings: StandbySettings, update: ((StandbySettings) -> StandbySettings) -> Unit) {
    var styleMenu by remember { mutableStateOf(false) }
    var fontMenu by remember { mutableStateOf(false) }
    var showTimezoneDialog by remember { mutableStateOf(false) }
    SectionLabel("Clock style", subtitle = "Choose a look, then tune its size and typography.")
    SettingCard {
        Box {
            SettingActionRow("Style", "Eight original clock treatments", settings.clockStyle.title) { styleMenu = true }
            DropdownMenu(expanded = styleMenu, onDismissRequest = { styleMenu = false }) {
                ClockStyle.entries.forEach { style ->
                    DropdownMenuItem(
                        text = { Text(style.title) },
                        trailingIcon = if (settings.clockStyle == style) ({ Icon(Icons.Outlined.Check, contentDescription = null) }) else null,
                        onClick = { update { it.copy(clockStyle = style) }; styleMenu = false },
                    )
                }
            }
        }
        SettingSwitchRow("Show date", "Weekday and calendar date below the time", settings.showDate) { update { current -> current.copy(showDate = it) } }
        SettingSwitchRow("Show seconds", "Updates once each second while visible", settings.showSeconds) { update { current -> current.copy(showSeconds = it) } }
        Box {
            SettingActionRow("Font", "Uses built-in system font families", FontChoice.fromId(settings.fontFamily).title) { fontMenu = true }
            DropdownMenu(expanded = fontMenu, onDismissRequest = { fontMenu = false }) {
                FontChoice.entries.forEach { font ->
                    DropdownMenuItem(
                        text = { Text(font.title) },
                        trailingIcon = if (settings.fontFamily == font.id) ({ Icon(Icons.Outlined.Check, contentDescription = null) }) else null,
                        onClick = { update { it.copy(fontFamily = font.id) }; fontMenu = false },
                    )
                }
            }
        }
        Text("CLOCK SIZE · ${(settings.clockScale * 100).toInt()}%", color = Color(0xFF858585), fontSize = 10.sp, letterSpacing = 1.3.sp, modifier = Modifier.padding(top = 10.dp))
        Slider(value = settings.clockScale, onValueChange = { value -> update { it.copy(clockScale = value) } }, valueRange = 0.7f..1.35f)
    }
    Spacer(Modifier.height(22.dp))
    SectionLabel("Clock colour")
    SettingCard {
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            CLOCK_COLORS.forEach { (label, hex) ->
                val color = Color(android.graphics.Color.parseColor(hex))
                val selected = settings.clockColorHex.equals(hex, ignoreCase = true)
                Surface(
                    onClick = { update { it.copy(clockColorHex = hex) } },
                    modifier = Modifier.size(if (selected) 41.dp else 34.dp),
                    shape = CircleShape,
                    color = color,
                    border = if (selected) BorderStroke(2.dp, Color.White) else null,
                ) { }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            CLOCK_COLORS.forEach { (label, _) -> Text(label, color = Color(0xFF777777), fontSize = 8.sp) }
        }
        Text("Night mode uses its red-tinted clock instead.", color = Color(0xFF777777), fontSize = 9.sp, modifier = Modifier.padding(top = 10.dp, bottom = 5.dp))
    }
    Spacer(Modifier.height(22.dp))
    SectionLabel("Accent colour")
    SettingCard {
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            ThemeChoice.entries.forEach { theme ->
                val color = Color(android.graphics.Color.parseColor(theme.accentHex))
                val selected = settings.theme == theme
                Surface(
                    onClick = { update { it.copy(theme = theme) } },
                    modifier = Modifier.size(if (selected) 43.dp else 36.dp),
                    shape = CircleShape,
                    color = color.copy(alpha = if (selected) 1f else 0.72f),
                    border = if (selected) BorderStroke(2.dp, Color.White) else null,
                ) { }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            ThemeChoice.entries.forEach { Text(it.title, color = Color(0xFF777777), fontSize = 8.sp) }
        }
    }
    Spacer(Modifier.height(22.dp))
    SectionLabel("Time zone", subtitle = "System follows your device. You can choose a fixed world clock zone.")
    SettingCard {
        SettingActionRow("Clock time zone", if (settings.timeZoneId == SYSTEM_ZONE) "Follows Android's current time zone" else "Fixed zone · ${settings.timeZoneId}", if (settings.timeZoneId == SYSTEM_ZONE) "System" else settings.timeZoneId) {
            showTimezoneDialog = true
        }
    }
    Spacer(Modifier.height(22.dp))
    SectionLabel("Display themes")
    SettingCard {
        SettingActionRow("Current theme", "Accent color for controls and highlights", settings.theme.title) { }
        Text("Burn-in protection and night tint are configured under Night mode.", color = Color(0xFF777777), fontSize = 10.sp, lineHeight = 15.sp, modifier = Modifier.padding(bottom = 12.dp))
    }
    if (showTimezoneDialog) {
        TimeZonePickerDialog(
            selected = settings.timeZoneId,
            onSelect = { zone -> update { it.copy(timeZoneId = zone) }; showTimezoneDialog = false },
            onDismiss = { showTimezoneDialog = false },
        )
    }
}

@Composable
private fun TimeZonePickerDialog(selected: String, onSelect: (String) -> Unit, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val zones = remember(query) {
        buildList {
            add(SYSTEM_ZONE)
            addAll(ZoneId.getAvailableZoneIds().sorted().filter { query.isBlank() || it.contains(query, ignoreCase = true) })
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF191919),
        title = { Text("Choose time zone", color = Color.White) },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    label = { Text("Search zones") },
                    colors = darkFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(Modifier.heightIn(max = 390.dp)) {
                    items(zones, key = { it }) { zone ->
                        val label = if (zone == SYSTEM_ZONE) "System default" else zone
                        Text(
                            label,
                            color = if (zone == selected) MaterialTheme.colorScheme.primary else Color(0xFFE4E4E4),
                            fontSize = 13.sp,
                            modifier = Modifier.fillMaxWidth().clickable { onSelect(zone) }.padding(vertical = 12.dp, horizontal = 4.dp),
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = MaterialTheme.colorScheme.primary) } },
    )
}

@Composable
private fun WidgetSettings(settings: StandbySettings, update: ((StandbySettings) -> StandbySettings) -> Unit) {
    var addWidgetDialog by remember { mutableStateOf(false) }
    SectionLabel("Your layout", subtitle = "Swipe to this page from Standby. Reorder with the arrows; remove anything you do not need.")
    SettingCard {
        if (settings.selectedWidgets.isEmpty()) {
            Text("No widgets yet. Add one below to start your page.", color = Color(0xFF888888), fontSize = 12.sp, modifier = Modifier.padding(vertical = 13.dp))
        }
        settings.selectedWidgets.forEachIndexed { index, id ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${(index + 1).toString().padStart(2, '0')}", color = Color(0xFF666666), fontSize = 10.sp, modifier = Modifier.width(28.dp))
                Column(Modifier.weight(1f)) {
                    Text(StandbyWidgets.label(id), color = Color(0xFFE8E8E8), fontSize = 13.sp)
                    Text("Standby widget", color = Color(0xFF777777), fontSize = 9.sp)
                }
                IconButton(onClick = {
                    if (index > 0) update { current -> current.copy(selectedWidgets = current.selectedWidgets.toMutableList().apply { add(index - 1, removeAt(index)) }) }
                }, enabled = index > 0) {
                    Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move ${StandbyWidgets.label(id)} up", tint = if (index > 0) Color(0xFFBBBBBB) else Color(0xFF444444), modifier = Modifier.size(17.dp))
                }
                IconButton(onClick = {
                    if (index < settings.selectedWidgets.lastIndex) update { current -> current.copy(selectedWidgets = current.selectedWidgets.toMutableList().apply { add(index + 1, removeAt(index)) }) }
                }, enabled = index < settings.selectedWidgets.lastIndex) {
                    Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move ${StandbyWidgets.label(id)} down", tint = if (index < settings.selectedWidgets.lastIndex) Color(0xFFBBBBBB) else Color(0xFF444444), modifier = Modifier.size(17.dp))
                }
                IconButton(onClick = { update { current -> current.copy(selectedWidgets = current.selectedWidgets - id) } }) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove ${StandbyWidgets.label(id)}", tint = Color(0xFFFF756B), modifier = Modifier.size(18.dp))
                }
            }
        }
        TextButton(onClick = { addWidgetDialog = true }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Outlined.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(7.dp))
            Text("Add widget", color = MaterialTheme.colorScheme.primary)
        }
    }
    Spacer(Modifier.height(22.dp))
    SectionLabel("Widget size", subtitle = "Affects cards on the widgets page.")
    SettingCard {
        ChoiceRow(listOf("Compact", "Standard", "Roomy"), listOf("small", "standard", "large").indexOf(settings.widgetSize).coerceAtLeast(0)) { index ->
            update { it.copy(widgetSize = listOf("small", "standard", "large")[index]) }
        }
    }
    Spacer(Modifier.height(22.dp))
    SectionLabel("Custom text")
    SettingCard {
        OutlinedTextField(
            value = settings.customText,
            onValueChange = { value -> update { it.copy(customText = value.take(100)) } },
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            label = { Text("Your note") },
            placeholder = { Text("A reminder, phrase or name") },
            maxLines = 3,
            colors = darkFieldColors(),
        )
        Text("Stored on this device. Up to 100 characters.", color = Color(0xFF737373), fontSize = 10.sp, modifier = Modifier.padding(bottom = 10.dp))
    }
    if (addWidgetDialog) {
        val available = StandbyWidgets.all.filter { it.first !in settings.selectedWidgets }
        AlertDialog(
            onDismissRequest = { addWidgetDialog = false },
            containerColor = Color(0xFF191919),
            title = { Text("Add a widget", color = Color.White) },
            text = {
                if (available.isEmpty()) Text("All available widgets are on your page.", color = Color(0xFF999999))
                else Column {
                    available.forEach { (id, label) ->
                        TextButton(onClick = {
                            update { current -> current.copy(selectedWidgets = current.selectedWidgets + id) }
                            addWidgetDialog = false
                        }, modifier = Modifier.fillMaxWidth()) {
                            Text(label, color = Color(0xFFECECEC), modifier = Modifier.weight(1f))
                            Icon(Icons.Outlined.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { addWidgetDialog = false }) { Text("Done", color = MaterialTheme.colorScheme.primary) } },
        )
    }
}

@Composable
private fun PhotoSettings(settings: StandbySettings, update: ((StandbySettings) -> StandbySettings) -> Unit, onPickPhotos: () -> Unit) {
    SectionLabel("Private photo frame", subtitle = "Images are selected with Android Photo Picker and stay on your device.")
    SettingCard {
        Text("${settings.photoUris.size} photo${if (settings.photoUris.size == 1) "" else "s"} selected", color = Color(0xFFE8E8E8), fontSize = 14.sp, modifier = Modifier.padding(vertical = 11.dp))
        AccentButton("Choose photos", modifier = Modifier.fillMaxWidth(), onClick = onPickPhotos)
        if (settings.photoUris.isNotEmpty()) {
            TextButton(onClick = { update { it.copy(photoUris = emptyList()) } }, modifier = Modifier.fillMaxWidth()) {
                Text("Remove all photos", color = Color(0xFFFF766B), fontSize = 11.sp)
            }
        }
    }
    Spacer(Modifier.height(22.dp))
    SectionLabel("Slideshow")
    SettingCard {
        Text("CHANGE EVERY ${settings.photoIntervalSeconds} SECONDS", color = Color(0xFF898989), fontSize = 10.sp, letterSpacing = 1.2.sp, modifier = Modifier.padding(top = 10.dp))
        Slider(value = settings.photoIntervalSeconds.toFloat(), onValueChange = { value -> update { it.copy(photoIntervalSeconds = value.toInt()) } }, valueRange = 5f..60f, steps = 54)
        SettingSwitchRow("Crop to fill", "Turn off to fit the entire photo", settings.photoCrop) { update { current -> current.copy(photoCrop = it) } }
        Text("DARKEN OVERLAY · ${(settings.photoDarkenAmount * 100).toInt()}%", color = Color(0xFF898989), fontSize = 10.sp, letterSpacing = 1.1.sp, modifier = Modifier.padding(top = 13.dp))
        Slider(value = settings.photoDarkenAmount, onValueChange = { value -> update { it.copy(photoDarkenAmount = value) } }, valueRange = 0f..0.75f)
    }
    Spacer(Modifier.height(16.dp))
    Text("Selected photo grants are persisted by Android where supported. Removing a reference only clears it from Standby; it never deletes your source image.", color = Color(0xFF717171), fontSize = 10.sp, lineHeight = 15.sp, modifier = Modifier.padding(horizontal = 3.dp))
}

@Composable
private fun WeatherSettings(
    settings: StandbySettings,
    update: ((StandbySettings) -> StandbySettings) -> Unit,
    onRequestLocation: () -> Unit,
) {
    SectionLabel("Your weather source", subtitle = "Weather is optional and uses your own OpenWeather API key.")
    SettingCard {
        OutlinedTextField(
            value = settings.weatherCity,
            onValueChange = { value -> update { it.copy(weatherCity = value.take(100)) } },
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            label = { Text("City or coordinates") },
            placeholder = { Text("e.g. Aizawl or lat,lon") },
            singleLine = true,
            colors = darkFieldColors(),
        )
        TextButton(onClick = onRequestLocation, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Outlined.WbSunny, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(8.dp))
            Text("Use approximate current location", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
        }
        OutlinedTextField(
            value = settings.weatherApiKey,
            onValueChange = { value -> update { it.copy(weatherApiKey = value.take(180)) } },
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            label = { Text("OpenWeather API key") },
            placeholder = { Text("Paste your own key") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            colors = darkFieldColors(),
        )
        SettingSwitchRow("Use Celsius", "Switch off to display Fahrenheit", settings.temperatureCelsius) { update { current -> current.copy(temperatureCelsius = it) } }
    }
    Spacer(Modifier.height(16.dp))
    Text("Requests go directly from your device to api.openweathermap.org over HTTPS. Your key is stored in app-private preferences and is never bundled with the app. Cached conditions remain visible offline.", color = Color(0xFF737373), fontSize = 10.sp, lineHeight = 15.sp, modifier = Modifier.padding(horizontal = 3.dp))
}

@Composable
private fun DisplaySettings(settings: StandbySettings, update: ((StandbySettings) -> StandbySettings) -> Unit, openDisplaySettings: () -> Unit) {
    var brightness by remember(settings.brightnessOverride) { mutableStateOf(settings.brightnessOverride ?: 0.45f) }
    SectionLabel("App brightness", subtitle = "This only changes DEVKAZZU Standby's window. It does not write system settings.")
    SettingCard {
        Text(if (settings.brightnessOverride == null) "SYSTEM BRIGHTNESS" else "${(brightness * 100).toInt()}%", color = Color(0xFF8E8E8E), fontSize = 10.sp, letterSpacing = 1.3.sp, modifier = Modifier.padding(top = 10.dp))
        Slider(
            value = brightness,
            onValueChange = { brightness = it },
            onValueChangeFinished = { update { it.copy(brightnessOverride = brightness) } },
            valueRange = 0.02f..1f,
        )
        TextButton(onClick = { update { it.copy(brightnessOverride = null) } }, modifier = Modifier.fillMaxWidth()) { Text("Use system brightness", color = MaterialTheme.colorScheme.primary) }
    }
    Spacer(Modifier.height(22.dp))
    SectionLabel("Screen behavior")
    SettingCard {
        SettingSwitchRow("Keep screen awake", "Applied only while Standby is active", settings.keepScreenOn) { update { current -> current.copy(keepScreenOn = it) } }
        SettingSwitchRow("Immersive fullscreen", "System bars can be revealed with an edge swipe", settings.immersiveMode) { update { current -> current.copy(immersiveMode = it) } }
        Box {
            SettingActionRow("Orientation", "Set the app display orientation", OrientationChoice.fromId(settings.orientation).title) {
                val next = (OrientationChoice.entries.indexOf(OrientationChoice.fromId(settings.orientation)) + 1) % OrientationChoice.entries.size
                update { it.copy(orientation = OrientationChoice.entries[next].id) }
            }
        }
        SettingActionRow("Screen timeout", "Open Android display settings to adjust the device timeout", "Open") { openDisplaySettings() }
    }
    Spacer(Modifier.height(15.dp))
    Text("Android does not guarantee unrestricted always-on display behavior for third-party apps. Standby keeps the screen awake only while its activity is visible; device policies, battery saver and OEM behavior may still turn the screen off.", color = Color(0xFF737373), fontSize = 10.sp, lineHeight = 15.sp, modifier = Modifier.padding(horizontal = 3.dp))
}

@Composable
private fun NightSettings(settings: StandbySettings, update: ((StandbySettings) -> StandbySettings) -> Unit) {
    val context = LocalContext.current
    SectionLabel("Night schedule", subtitle = "The night palette uses AMOLED black and a restrained red clock tint.")
    SettingCard {
        SettingSwitchRow("Enable scheduled night mode", "Applies automatically during the chosen window", settings.nightModeEnabled) { update { current -> current.copy(nightModeEnabled = it) } }
        SettingActionRow("Starts", "Local device time", formatMinutes(settings.nightStartMinutes)) {
            showTimePicker(context, settings.nightStartMinutes, settings.timeFormat24Hour) { minutes -> update { it.copy(nightStartMinutes = minutes) } }
        }
        SettingActionRow("Ends", "Local device time", formatMinutes(settings.nightEndMinutes)) {
            showTimePicker(context, settings.nightEndMinutes, settings.timeFormat24Hour) { minutes -> update { it.copy(nightEndMinutes = minutes) } }
        }
    }
    Spacer(Modifier.height(22.dp))
    SectionLabel("Low-light display")
    SettingCard {
        SettingSwitchRow("Hide seconds at night", "Reduces constant visual updates", settings.nightHideSeconds) { update { current -> current.copy(nightHideSeconds = it) } }
        SettingSwitchRow("Reduce app brightness", "Caps this app's window brightness after dark", settings.nightReduceBrightness) { update { current -> current.copy(nightReduceBrightness = it) } }
        SettingSwitchRow("Burn-in protection", "Clock shifts a few pixels periodically while Standby is open", settings.burnInProtection) { update { current -> current.copy(burnInProtection = it) } }
    }
    Spacer(Modifier.height(15.dp))
    Text("Burn-in protection uses subtle layout offsets in this app; Android hardware-level pixel shifting is device-specific and cannot be controlled by ordinary apps.", color = Color(0xFF737373), fontSize = 10.sp, lineHeight = 15.sp, modifier = Modifier.padding(horizontal = 3.dp))
}

@Composable
private fun AdvancedSettings(context: Context, onReset: () -> Unit, onNavigate: (SettingsDestination) -> Unit) {
    SectionLabel("Optional access", subtitle = "Standby does not request any permission during setup.")
    SettingCard {
        SettingActionRow("Media controls", "Open Android notification access settings", "Manage") {
            openSystemSettings(context, Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        }
        SettingActionRow("Weather location", "Choose approximate location or keep using a typed city", "Weather") { onNavigate(SettingsDestination.WEATHER) }
        SettingActionRow("Notification permission", "Needed only for the charging shortcut", "App info") {
            openAppSettings(context)
        }
        SettingActionRow("App permission manager", "Review or revoke permissions at any time", "Open") { openAppSettings(context) }
    }
    Spacer(Modifier.height(22.dp))
    SectionLabel("System guidance")
    SettingCard {
        SettingActionRow("Battery optimization", "No background service is used, so exemption is not required", "Read") {
            openSystemSettings(context, Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        }
        SettingActionRow("Always-on display limitations", "Android and device makers control ambient display behavior", "About") {
            openSystemSettings(context, Settings.ACTION_DISPLAY_SETTINGS)
        }
    }
    Spacer(Modifier.height(22.dp))
    SectionLabel("Data and reset")
    SettingCard {
        SettingActionRow("Privacy policy", "How local settings, weather and photos work", "Read") { onNavigate(SettingsDestination.PRIVACY) }
        SettingActionRow("Reset settings", "Clear preferences and photo references", "Reset") { onReset() }
    }
    Spacer(Modifier.height(14.dp))
    Text("DEVKAZZU Standby does not run an always-on foreground service. Charging activation is a notification shortcut, and media actions are sent through Android MediaSession controls.", color = Color(0xFF737373), fontSize = 10.sp, lineHeight = 15.sp, modifier = Modifier.padding(horizontal = 3.dp))
}

@Composable
private fun PrivacySettings() {
    SectionLabel("Privacy by design")
    SettingCard {
        PrivacyParagraph("No account or tracking", "The app has no account system, analytics, ad SDK or third-party tracking.")
        PrivacyParagraph("Photos remain local", "Images are selected through Android Photo Picker. Standby holds only the granted content URI and reads it on your device; photos are never uploaded.")
        PrivacyParagraph("Weather is optional", "If configured, your city or approximate coordinates and your user-provided API key are sent directly to OpenWeather over HTTPS. The most recent result is cached in app-private storage for offline display.")
        PrivacyParagraph("Media access is optional", "If you enable notification listener access in Android settings, Standby reads active media session metadata and uses the session's supported play, pause, skip and seek controls. It does not inspect message notifications.")
        PrivacyParagraph("Local settings", "Preferences are stored in app-private Android DataStore. Uninstalling the app or using Reset removes them; source photos are not modified.")
        PrivacyParagraph("Permissions", "Approximate location is requested only when you ask to use it for weather. Notification permission is requested only if you enable the charging shortcut. Photo Picker requires no broad photo library permission.")
        PrivacyParagraph("Contact", "For privacy questions, contact DEVKAZZU through the repository's public issue tracker.")
    }
    Spacer(Modifier.height(15.dp))
    Text("Last updated: December 14, 2026 · Policy version 1.0", color = Color(0xFF707070), fontSize = 10.sp)
}

@Composable
private fun PrivacyParagraph(title: String, body: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 11.dp)) {
        Text(title, color = Color(0xFFE9E9E9), fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(5.dp))
        Text(body, color = Color(0xFF8B8B8B), fontSize = 11.sp, lineHeight = 17.sp)
    }
}

@Composable
private fun AboutSettings(onPrivacy: () -> Unit) {
    var showLicenses by remember { mutableStateOf(false) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Spacer(Modifier.height(22.dp))
        Box(Modifier.size(80.dp).background(Color(0xFF151515), RoundedCornerShape(24.dp)), contentAlignment = Alignment.Center) {
            Text("D", color = Color.White, fontSize = 46.sp, fontWeight = FontWeight.Light)
            Box(Modifier.align(Alignment.BottomEnd).padding(13.dp).size(7.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
        }
        Spacer(Modifier.height(16.dp))
        Text("DEVKAZZU STANDBY", color = Color.White, fontSize = 15.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Medium)
        Text("YOUR PHONE. A SMART DISPLAY.", color = MaterialTheme.colorScheme.primary, fontSize = 9.sp, letterSpacing = 1.8.sp)
        Spacer(Modifier.height(9.dp))
        Text("Version ${BuildConfig.VERSION_NAME} · Android ${Build.VERSION.RELEASE}", color = Color(0xFF858585), fontSize = 11.sp)
        Spacer(Modifier.height(23.dp))
        SettingCard {
            PrivacyParagraph("Developed by DEVKAZZU", "An original ambient display experience for Android, designed around glanceable information, privacy and a calm AMOLED interface.")
            SettingActionRow("Privacy policy", "Read how the app handles information", "Read", onClick = onPrivacy)
            SettingActionRow("Open-source licenses", "AndroidX, Jetpack Compose, Coil and Kotlin", "View") {
                showLicenses = true
            }
        }
        Spacer(Modifier.height(22.dp))
        Text("No ads. No account. No hidden tracking.", color = Color(0xFF777777), fontSize = 11.sp)
    }
    if (showLicenses) {
        AlertDialog(
            onDismissRequest = { showLicenses = false },
            containerColor = Color(0xFF191919),
            title = { Text("Open-source software", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("Kotlin · Apache License 2.0", color = Color(0xFFB8B8B8), fontSize = 12.sp)
                    Text("AndroidX and Jetpack Compose · Apache License 2.0", color = Color(0xFFB8B8B8), fontSize = 12.sp)
                    Text("Coil · Apache License 2.0", color = Color(0xFFB8B8B8), fontSize = 12.sp)
                }
            },
            confirmButton = { TextButton(onClick = { showLicenses = false }) { Text("Done", color = MaterialTheme.colorScheme.primary) } },
        )
    }
}

@Composable
private fun ChoiceRow(options: List<String>, selectedIndex: Int, onSelected: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Surface(
                onClick = { onSelected(index) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color(0xFF1D1D1D),
                border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)) else null,
            ) {
                Text(label, color = if (selected) MaterialTheme.colorScheme.primary else Color(0xFF9C9C9C), fontSize = 10.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp))
            }
        }
    }
}

@Composable
private fun darkFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color(0xFFF0F0F0),
    unfocusedTextColor = Color(0xFFE0E0E0),
    focusedContainerColor = Color(0xFF101010),
    unfocusedContainerColor = Color(0xFF101010),
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = Color(0xFF353535),
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = Color(0xFF8B8B8B),
    cursorColor = MaterialTheme.colorScheme.primary,
)

private fun formatMinutes(minutes: Int): String {
    val hour = minutes / 60
    val minute = minutes % 60
    return "%02d:%02d".format(Locale.getDefault(), hour, minute)
}

private fun showTimePicker(context: Context, minutes: Int, use24Hour: Boolean, onSelected: (Int) -> Unit) {
    TimePickerDialog(
        context,
        { _, hour, minute -> onSelected(hour * 60 + minute) },
        minutes / 60,
        minutes % 60,
        use24Hour,
    ).show()
}

private fun getLastKnownCoordinates(context: Context): String? {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) return null
    val manager = context.getSystemService(LocationManager::class.java) ?: return null
    val lastLocation = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER, LocationManager.GPS_PROVIDER)
        .mapNotNull { provider ->
            try { manager.getLastKnownLocation(provider) } catch (_: Exception) { null }
        }
        .maxByOrNull { it.time }
        ?: return null
    return String.format(Locale.US, "%.4f,%.4f", lastLocation.latitude, lastLocation.longitude)
}

private fun openAppSettings(context: Context) {
    openSystemSettings(context, Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
}

private fun openSystemSettings(context: Context, action: String, data: Uri? = null) {
    try {
        val intent = Intent(action).apply {
            if (data != null) this.data = data
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "This settings page is not available on this device.", Toast.LENGTH_SHORT).show()
    }
}
