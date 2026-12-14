package com.devkazzu.standby.feature.weather

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devkazzu.standby.data.settings.SettingsRepository
import com.devkazzu.standby.data.weather.OpenWeatherClient
import com.devkazzu.standby.data.weather.WeatherInfo
import com.devkazzu.standby.domain.model.StandbySettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun WeatherTile(
    settings: StandbySettings,
    repository: SettingsRepository,
    modifier: Modifier = Modifier,
    onOpenSettings: () -> Unit,
) {
    val cached = remember(settings.cachedWeatherJson) {
        WeatherInfo.fromCacheJson(settings.cachedWeatherJson)
    }
    var message by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var refreshNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(settings.weatherCity, settings.weatherApiKey, settings.temperatureCelsius, refreshNonce) {
        if (settings.weatherCity.isBlank() || settings.weatherApiKey.isBlank()) {
            message = null
            return@LaunchedEffect
        }
        loading = true
        message = null
        val result = runCatching {
            withContext(Dispatchers.IO) {
                OpenWeatherClient.fetch(
                    location = settings.weatherCity,
                    apiKey = settings.weatherApiKey,
                    celsius = settings.temperatureCelsius,
                )
            }
        }
        result.onSuccess { info ->
            message = null
            repository.update { it.copy(cachedWeatherJson = info.toCacheJson()) }
        }.onFailure { error ->
            message = error.message ?: "Weather is temporarily unavailable."
        }
        loading = false
    }

    Surface(
        modifier = modifier.clickable(onClick = onOpenSettings),
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF141414),
    ) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("WEATHER", color = Color(0xFF858585), fontSize = 10.sp, letterSpacing = 1.7.sp, modifier = Modifier.weight(1f))
                if (loading) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), color = Color(0xFFB9CFFF), strokeWidth = 1.5.dp)
                } else if (settings.weatherApiKey.isNotBlank() && settings.weatherCity.isNotBlank()) {
                    IconButton(onClick = { refreshNonce++ }, modifier = Modifier.height(28.dp)) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Refresh weather", tint = Color(0xFF888888))
                    }
                }
            }
            if (cached != null) {
                WeatherDetails(cached, message)
                val updated = if (cached.updatedAtEpochMs > 0L) {
                    DateUtils.getRelativeTimeSpanString(
                        cached.updatedAtEpochMs,
                        System.currentTimeMillis(),
                        DateUtils.MINUTE_IN_MILLIS,
                    ).toString()
                } else "Saved"
                Text(
                    text = if (message != null) "Offline · updated $updated" else "Updated $updated",
                    color = Color(0xFF777777),
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Icon(Icons.Outlined.Cloud, contentDescription = null, tint = Color(0xFF6D85A4), modifier = Modifier.height(27.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        message ?: "Set up weather",
                        color = Color(0xFFE6E6E6),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "Add your API key and location",
                        color = Color(0xFF777777),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun WeatherDetails(info: WeatherInfo, error: String?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f)) {
            Text(info.city, color = Color(0xFFF1F1F1), fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(info.condition, color = Color(0xFF929292), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(weatherGlyph(info.iconCode), fontSize = 22.sp)
        Text(
            "${info.temperature.toInt()}°${if (info.celsius) "C" else "F"}",
            color = Color(0xFFF8F8F8),
            fontSize = 28.sp,
            fontWeight = FontWeight.Light,
        )
    }
    Spacer(Modifier.height(5.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("H ${info.high.toInt()}°", color = Color(0xFF8E8E8E), fontSize = 10.sp)
        Text("L ${info.low.toInt()}°", color = Color(0xFF8E8E8E), fontSize = 10.sp)
        Text("Humidity ${info.humidityPercent}%", color = Color(0xFF8E8E8E), fontSize = 10.sp)
    }
    if (error != null) {
        Text(error, color = Color(0xFF9B7772), fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun weatherGlyph(code: String): String = when {
    code.startsWith("01") -> "☀"
    code.startsWith("02") || code.startsWith("03") || code.startsWith("04") -> "☁"
    code.startsWith("09") || code.startsWith("10") -> "☂"
    code.startsWith("11") -> "ϟ"
    code.startsWith("13") -> "❄"
    code.startsWith("50") -> "≋"
    else -> "◌"
}
