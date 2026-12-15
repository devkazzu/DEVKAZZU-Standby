package com.devkazzu.standby.feature.widgets

import android.app.AlarmManager
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.devkazzu.standby.core.battery.BatterySnapshot
import com.devkazzu.standby.core.format.formatClockTime
import com.devkazzu.standby.core.media.MediaSessionHub
import com.devkazzu.standby.data.settings.SettingsRepository
import com.devkazzu.standby.domain.model.StandbySettings
import com.devkazzu.standby.domain.model.StandbyWidgets
import com.devkazzu.standby.feature.settings.SettingsDestination
import com.devkazzu.standby.feature.weather.WeatherTile
import java.time.Instant
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun WidgetsPage(
    settings: StandbySettings,
    repository: SettingsRepository,
    now: java.time.ZonedDateTime,
    battery: BatterySnapshot,
    onOpenSettings: (SettingsDestination) -> Unit,
    onPickPhotos: () -> Unit,
    onMusicTap: () -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 3.dp, vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("YOUR WIDGETS", color = Color(0xFFEDEDED), fontSize = 16.sp, letterSpacing = 1.3.sp, fontWeight = FontWeight.Medium)
                Text("A glance at what matters", color = Color(0xFF777777), fontSize = 11.sp)
            }
            Text(
                "EDIT",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 10.sp,
                letterSpacing = 1.3.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onOpenSettings(SettingsDestination.WIDGETS) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }

        if (settings.selectedWidgets.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(bottom = 28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Your space, your choice", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Light)
                Spacer(Modifier.height(8.dp))
                Text("Add a widget to make this page yours.", color = Color(0xFF858585), fontSize = 13.sp)
                Spacer(Modifier.height(18.dp))
                Text("ADD WIDGETS", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, letterSpacing = 1.3.sp, modifier = Modifier.clickable { onOpenSettings(SettingsDestination.WIDGETS) }.padding(12.dp))
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 146.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(11.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                items(settings.selectedWidgets, key = { it }) { id ->
                    WidgetTile(
                        id = id,
                        settings = settings,
                        repository = repository,
                        now = now,
                        battery = battery,
                        onOpenSettings = onOpenSettings,
                        onPickPhotos = onPickPhotos,
                        onMusicTap = onMusicTap,
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetTile(
    id: String,
    settings: StandbySettings,
    repository: SettingsRepository,
    now: java.time.ZonedDateTime,
    battery: BatterySnapshot,
    onOpenSettings: (SettingsDestination) -> Unit,
    onPickPhotos: () -> Unit,
    onMusicTap: () -> Unit,
) {
    val height = when (settings.widgetSize) {
        "small" -> 132.dp
        "large" -> 202.dp
        else -> 166.dp
    }
    when (id) {
        StandbyWidgets.WEATHER -> WeatherTile(
            settings = settings,
            repository = repository,
            modifier = Modifier.fillMaxWidth().height(height),
            onOpenSettings = { onOpenSettings(SettingsDestination.WEATHER) },
        )
        StandbyWidgets.CLOCK -> WidgetSurface(
            height = height,
            title = "LOCAL TIME",
            icon = Icons.Outlined.Schedule,
            onClick = { onOpenSettings(SettingsDestination.CLOCK) },
        ) {
            Text(formatClockTime(now, settings.timeFormat24Hour, false), color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Light, maxLines = 1)
            Text(now.zone.id, color = Color(0xFF777777), fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        StandbyWidgets.CALENDAR -> WidgetSurface(
            height = height,
            title = now.month.getDisplayName(TextStyle.FULL, Locale.getDefault()).uppercase(Locale.getDefault()),
            icon = Icons.Outlined.CalendarMonth,
        ) {
            Text(now.dayOfMonth.toString().padStart(2, '0'), color = Color.White, fontSize = 50.sp, fontWeight = FontWeight.ExtraLight)
            Text(now.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault()), color = Color(0xFF909090), fontSize = 12.sp)
            Spacer(Modifier.height(3.dp))
            Text("${now.year} · Calendar", color = Color(0xFF686868), fontSize = 9.sp)
        }
        StandbyWidgets.BATTERY -> WidgetSurface(
            height = height,
            title = "BATTERY",
            icon = Icons.Outlined.BatteryChargingFull,
            onClick = { onOpenSettings(SettingsDestination.DISPLAY) },
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text("${battery.percent}", color = Color.White, fontSize = 43.sp, fontWeight = FontWeight.Light)
                Text("%", color = Color(0xFF9B9B9B), fontSize = 18.sp, modifier = Modifier.padding(bottom = 7.dp, start = 2.dp))
            }
            Text(battery.statusLabel, color = if (battery.isCharging) Color(0xFF72D79A) else Color(0xFF888888), fontSize = 11.sp)
        }
        StandbyWidgets.MUSIC -> MusicWidget(height, onMusicTap)
        StandbyWidgets.ALARM -> AlarmWidget(height)
        StandbyWidgets.TEXT -> WidgetSurface(
            height = height,
            title = "YOUR NOTE",
            icon = Icons.Outlined.TextFields,
            onClick = { onOpenSettings(SettingsDestination.WIDGETS) },
        ) {
            Text(
                settings.customText.ifBlank { "Add a note in widget settings." },
                color = Color(0xFFE6E6E6),
                fontSize = 16.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Light,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
        }
        StandbyWidgets.PHOTO -> PhotoWidget(settings, height, onPickPhotos)
        else -> WidgetSurface(height = height, title = StandbyWidgets.label(id), icon = Icons.Outlined.Schedule) {
            Text("Widget unavailable", color = Color(0xFF888888), fontSize = 12.sp)
        }
    }
}

@Composable
private fun WidgetSurface(
    height: androidx.compose.ui.unit.Dp,
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: (() -> Unit)? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Surface(
        onClick = onClick ?: {},
        enabled = onClick != null,
        modifier = Modifier.fillMaxWidth().height(height),
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF141414),
    ) {
        Column(Modifier.fillMaxSize().padding(15.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(title, color = Color(0xFF858585), fontSize = 9.sp, letterSpacing = 1.4.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Icon(icon, contentDescription = null, tint = Color(0xFF666666), modifier = Modifier.size(16.dp))
            }
            content()
        }
    }
}

@Composable
private fun MusicWidget(height: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    val music by MediaSessionHub.snapshot.collectAsState()
    WidgetSurface(height, "NOW PLAYING", Icons.Outlined.MusicNote, onClick) {
        Text(
            text = music.title.ifBlank { if (music.accessGranted) "Nothing playing" else "Connect media" },
            color = Color(0xFFE9E9E9),
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(music.artist.ifBlank { "Tap to open controls" }, color = Color(0xFF888888), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun AlarmWidget(height: androidx.compose.ui.unit.Dp) {
    val context = LocalContext.current
    val alarm = runCatching { context.getSystemService(AlarmManager::class.java)?.nextAlarmClock }.getOrNull()
    val next = alarm?.triggerTime?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()) }
    WidgetSurface(height, "NEXT ALARM", Icons.Outlined.Alarm) {
        if (next == null) {
            Text("No alarm set", color = Color(0xFFE5E5E5), fontSize = 18.sp, fontWeight = FontWeight.Light)
            Text("Your next alarm appears here", color = Color(0xFF777777), fontSize = 10.sp)
        } else {
            Text(formatClockTime(next, false, false), color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Light)
            Text("${next.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())} · ${next.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())} ${next.dayOfMonth}", color = Color(0xFF888888), fontSize = 10.sp)
        }
    }
}

@Composable
private fun PhotoWidget(settings: StandbySettings, height: androidx.compose.ui.unit.Dp, onPickPhotos: () -> Unit) {
    Surface(
        onClick = onPickPhotos,
        modifier = Modifier.fillMaxWidth().height(height),
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF141414),
    ) {
        Box(Modifier.fillMaxSize()) {
            val photo = settings.photoUris.firstOrNull()
            if (photo != null) {
                AsyncImage(
                    model = Uri.parse(photo),
                    contentDescription = "Selected photo frame",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = if (settings.photoCrop) ContentScale.Crop else ContentScale.Fit,
                )
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = settings.photoDarkenAmount)))
            }
            Column(Modifier.align(Alignment.BottomStart).padding(15.dp)) {
                Icon(Icons.Outlined.Image, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.height(9.dp))
                Text(if (photo == null) "Add a photo" else "PHOTO FRAME", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Text(if (photo == null) "Choose images from your device" else "Tap to add more", color = Color(0xFFCACACA), fontSize = 9.sp)
            }
        }
    }
}
