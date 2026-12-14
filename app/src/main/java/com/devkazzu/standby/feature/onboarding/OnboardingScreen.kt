package com.devkazzu.standby.feature.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devkazzu.standby.domain.model.ThemeChoice
import com.devkazzu.standby.ui.components.AccentButton
import com.devkazzu.standby.ui.components.SoftPill

@Composable
fun OnboardingScreen(onFinish: (ThemeChoice) -> Unit) {
    var step by remember { mutableIntStateOf(0) }
    var selectedTheme by remember { mutableStateOf(ThemeChoice.RED) }
    val accent = Color(android.graphics.Color.parseColor(selectedTheme.accentHex))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF111111), Color.Black, Color(0xFF090909)))),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (step < 2) {
                    androidx.compose.material3.TextButton(onClick = { onFinish(selectedTheme) }) {
                        Text("Skip", color = Color(0xFF8F8F8F))
                    }
                } else {
                    SoftPill("SETUP · ${step + 1} / 3", foreground = accent)
                }
            }

            AnimatedContent(
                targetState = step,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "onboarding pages",
                modifier = Modifier.weight(1f),
            ) { page ->
                when (page) {
                    0 -> WelcomePage(accent)
                    1 -> FeaturePage(accent)
                    else -> ThemePage(selectedTheme, onThemeSelected = { selectedTheme = it })
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                    repeat(3) { index ->
                        Surface(
                            modifier = Modifier.size(if (index == step) 20.dp else 6.dp, 6.dp),
                            shape = CircleShape,
                            color = if (index == step) accent else Color(0xFF3A3A3A),
                        ) { }
                    }
                }
                Spacer(Modifier.height(22.dp))
                AccentButton(
                    text = if (step == 2) "Enter Standby" else "Continue",
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    onClick = { if (step < 2) step += 1 else onFinish(selectedTheme) },
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Optional permissions can be enabled later in Settings.",
                    color = Color(0xFF666666),
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun WelcomePage(accent: Color) {
    Column(
        modifier = Modifier.fillMaxSize().padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.size(88.dp).background(Color(0xFF151515), RoundedCornerShape(27.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text("D", color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Light)
            Box(Modifier.align(Alignment.BottomEnd).padding(15.dp).size(8.dp).background(accent, CircleShape))
        }
        Spacer(Modifier.height(28.dp))
        Text("DEVKAZZU", color = Color.White, fontSize = 13.sp, letterSpacing = 4.sp, fontWeight = FontWeight.SemiBold)
        Text("STANDBY", color = accent, fontSize = 11.sp, letterSpacing = 3.5.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(28.dp))
        Text(
            "Your phone.\nA smart display.",
            color = Color(0xFFF1F1F1),
            fontSize = 34.sp,
            lineHeight = 40.sp,
            fontWeight = FontWeight.Light,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(14.dp))
        Text(
            "An elegant, glanceable space for the moments your phone is resting.",
            color = Color(0xFF8A8A8A),
            fontSize = 14.sp,
            lineHeight = 21.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 14.dp),
        )
    }
}

@Composable
private fun FeaturePage(accent: Color) {
    Column(
        modifier = Modifier.fillMaxSize().padding(vertical = 8.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("MADE FOR\nTHE MOMENT", color = Color.White, fontSize = 31.sp, lineHeight = 37.sp, fontWeight = FontWeight.Light)
        Spacer(Modifier.height(12.dp))
        Text("Your essentials, without the noise.", color = Color(0xFF888888), fontSize = 14.sp)
        Spacer(Modifier.height(26.dp))
        FeatureRow(Icons.Outlined.AccessTime, "A clock that feels at home", "Eight styles, date, seconds and timezone.", accent)
        FeatureRow(Icons.Outlined.BatteryChargingFull, "The useful details", "Battery, calendar, weather and music at a glance.", accent)
        FeatureRow(Icons.Outlined.Image, "A little atmosphere", "A private photo slideshow, stored only on your device.", accent)
        FeatureRow(Icons.Outlined.Security, "Your privacy, first", "No account, tracking, ads or photo uploads.", accent)
    }
}

@Composable
private fun FeatureRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, detail: String, accent: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(44.dp).background(accent.copy(alpha = 0.1f), RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(21.dp))
        }
        Column {
            Text(title, color = Color(0xFFEAEAEA), fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(4.dp))
            Text(detail, color = Color(0xFF858585), fontSize = 11.sp, lineHeight = 15.sp)
        }
    }
}

@Composable
private fun ThemePage(selected: ThemeChoice, onThemeSelected: (ThemeChoice) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(vertical = 8.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("MAKE IT YOURS", color = Color.White, fontSize = 12.sp, letterSpacing = 2.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(14.dp))
        Text("Choose your accent.", color = Color(0xFFF2F2F2), fontSize = 31.sp, fontWeight = FontWeight.Light)
        Spacer(Modifier.height(9.dp))
        Text("You can change themes and clock styles anytime.", color = Color(0xFF858585), fontSize = 13.sp)
        Spacer(Modifier.height(28.dp))
        ThemeChoice.entries.forEach { choice ->
            val color = Color(android.graphics.Color.parseColor(choice.accentHex))
            Surface(
                onClick = { onThemeSelected(choice) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                shape = RoundedCornerShape(18.dp),
                color = if (selected == choice) Color(0xFF1B1B1B) else Color(0xFF101010),
                border = if (selected == choice) androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.7f)) else null,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(Modifier.size(11.dp).background(color, CircleShape))
                    Text(choice.title, color = Color(0xFFEEEEEE), modifier = Modifier.weight(1f), fontSize = 14.sp)
                    if (selected == choice) Text("SELECTED", color = color, fontSize = 9.sp, letterSpacing = 1.4.sp)
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = Color(0xFF737373), modifier = Modifier.size(16.dp))
            Text("Media controls and location weather are opt-in.", color = Color(0xFF737373), fontSize = 11.sp)
        }
    }
}
