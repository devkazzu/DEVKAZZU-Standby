package com.devkazzu.standby.feature.photos

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.devkazzu.standby.core.format.formatClockDate
import com.devkazzu.standby.core.format.formatClockTime
import com.devkazzu.standby.domain.model.StandbySettings
import com.devkazzu.standby.ui.components.AccentButton
import kotlinx.coroutines.delay
import java.time.ZonedDateTime

@Composable
fun PhotosPage(
    settings: StandbySettings,
    now: ZonedDateTime,
    nightMode: Boolean,
    burnInStep: Int,
    onPickPhotos: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val photos = settings.photoUris
    var index by remember(photos) { mutableIntStateOf(0) }
    val shifts = listOf(-3 to -2, 2 to -3, 3 to 2, -2 to 3)
    val (shiftX, shiftY) = shifts[burnInStep.mod(shifts.size)]

    LaunchedEffect(photos, settings.photoIntervalSeconds) {
        if (photos.size > 1) {
            while (true) {
                delay(settings.photoIntervalSeconds.coerceIn(5, 60) * 1_000L)
                index = (index + 1) % photos.size
            }
        }
    }

    if (photos.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(Modifier.size(74.dp).background(Color(0xFF171717), CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, tint = Color(0xFF999999), modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.height(22.dp))
            Text("Make this moment yours", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Light, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text("Choose photos for a private ambient slideshow. Images stay on your device.", color = Color(0xFF888888), fontSize = 13.sp, lineHeight = 20.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(22.dp))
            AccentButton("Choose photos", onClick = onPickPhotos)
            Text("Photo settings", color = Color(0xFF8E8E8E), fontSize = 12.sp, modifier = Modifier.padding(top = 12.dp).clickable(onClick = onOpenSettings).padding(12.dp))
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 7.dp)
                .pointerInput(photos, index) {
                    detectTapGestures { offset ->
                        if (offset.x < size.width * 0.24f) index = (index - 1 + photos.size) % photos.size
                        else if (offset.x > size.width * 0.76f) index = (index + 1) % photos.size
                    }
                },
        ) {
            AsyncImage(
                model = Uri.parse(photos[index.coerceIn(0, photos.lastIndex)]),
                contentDescription = "Photo ${index + 1} of ${photos.size}",
                modifier = Modifier.fillMaxSize(),
                contentScale = if (settings.photoCrop) ContentScale.Crop else ContentScale.Fit,
            )
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = settings.photoDarkenAmount.coerceIn(0f, 0.75f))))
            Column(Modifier.align(Alignment.TopStart).padding(14.dp)) {
                Text("PHOTO MODE", color = Color.White.copy(alpha = 0.76f), fontSize = 9.sp, letterSpacing = 2.sp)
                Text("${index + 1}  /  ${photos.size}", color = Color.White.copy(alpha = 0.53f), fontSize = 9.sp)
            }
            Column(Modifier.align(Alignment.BottomStart).offset(x = shiftX.dp, y = shiftY.dp).padding(start = 20.dp, end = 20.dp, bottom = 18.dp)) {
                Text(
                    text = formatClockTime(now, settings.timeFormat24Hour, settings.showSeconds && !(nightMode && settings.nightHideSeconds)),
                    color = if (nightMode) Color(0xFFFF6D62) else Color.White,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-0.7).sp,
                )
                if (settings.showDate) Text(formatClockDate(now), color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
            }
            Row(
                modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { index = (index - 1 + photos.size) % photos.size }) {
                    Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous photo", tint = Color.White.copy(alpha = 0.85f))
                }
                IconButton(onClick = { index = (index + 1) % photos.size }) {
                    Icon(Icons.Outlined.ChevronRight, contentDescription = "Next photo", tint = Color.White.copy(alpha = 0.85f))
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Photo settings", tint = Color.White.copy(alpha = 0.85f))
                }
            }
        }
    }
}
