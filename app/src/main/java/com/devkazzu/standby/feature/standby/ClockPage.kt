package com.devkazzu.standby.feature.standby

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devkazzu.standby.core.battery.BatterySnapshot
import com.devkazzu.standby.core.format.formatClockDate
import com.devkazzu.standby.domain.model.StandbySettings
import com.devkazzu.standby.feature.clock.ClockFace
import java.time.ZonedDateTime

@Composable
fun ClockPage(
    settings: StandbySettings,
    now: ZonedDateTime,
    battery: BatterySnapshot,
    nightMode: Boolean,
    burnInStep: Int,
    onClockTap: () -> Unit,
    onLongPress: () -> Unit,
    onDoubleTap: () -> Unit,
    onBatteryTap: () -> Unit,
) {
    val shifts = listOf(-3 to -2, 2 to -3, 3 to 2, -2 to 3)
    val (shiftX, shiftY) = shifts[burnInStep.mod(shifts.size)]
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (settings.showDate) {
            Text(
                text = formatClockDate(now),
                color = if (nightMode) Color(0xFFB66B65) else Color(0xFF9B9B9B),
                fontSize = 13.sp,
                letterSpacing = 1.3.sp,
                textAlign = TextAlign.Center,
            )
        } else {
            Text("YOUR PHONE. A SMART DISPLAY.", color = Color(0xFF555555), fontSize = 9.sp, letterSpacing = 1.6.sp)
        }
        Spacer(Modifier.height(8.dp))
        Spacer(Modifier.weight(0.14f))
        ClockFace(
            time = now,
            settings = settings,
            accent = androidx.compose.material3.MaterialTheme.colorScheme.primary,
            nightMode = nightMode,
            modifier = Modifier.fillMaxWidth().weight(1f).offset(x = shiftX.dp, y = shiftY.dp),
            onTap = onClockTap,
            onLongPress = onLongPress,
            onDoubleTap = onDoubleTap,
        )
        Spacer(Modifier.weight(0.13f))
        Surface(
            onClick = onBatteryTap,
            modifier = Modifier
                .semantics { contentDescription = "Battery ${battery.percent} percent, ${battery.statusLabel}. Open battery details." },
            shape = RoundedCornerShape(50),
            color = Color(0xFF151515),
            contentColor = Color(0xFFE6E6E6),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.BatteryChargingFull, contentDescription = null, tint = if (battery.isCharging) Color(0xFF55D68A) else Color(0xFF9C9C9C), modifier = Modifier.height(16.dp))
                Text("${battery.percent}%", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text("·", color = Color(0xFF666666), fontSize = 12.sp)
                Text(battery.statusLabel, color = Color(0xFF9A9A9A), fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(9.dp))
        Text(
            text = if (nightMode) "A softer display for the night" else "A quiet display for your day",
            color = Color(0xFF5F5F5F),
            fontSize = 10.sp,
            letterSpacing = 0.35.sp,
        )
        Spacer(Modifier.height(7.dp))
    }
}
