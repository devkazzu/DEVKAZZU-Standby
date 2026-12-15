package com.devkazzu.standby.feature.music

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
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.devkazzu.standby.core.media.MediaSessionHub
import com.devkazzu.standby.ui.components.AccentButton
import kotlinx.coroutines.delay

@Composable
fun MusicPage(onOpenAccessSettings: () -> Unit) {
    val music by MediaSessionHub.snapshot.collectAsState()
    var position by remember { mutableLongStateOf(music.positionMs) }
    var seeking by remember { mutableStateOf(false) }

    LaunchedEffect(music.playing, music.positionMs, music.durationMs, seeking) {
        if (!seeking) position = music.positionMs.coerceAtLeast(0L)
        while (music.playing && !seeking && music.durationMs > 0L) {
            delay(1_000L)
            position = (position + 1_000L).coerceAtMost(music.durationMs)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 25.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("NOW PLAYING", color = Color(0xFF858585), fontSize = 10.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(20.dp))
        Box(
            modifier = Modifier
                .size(210.dp)
                .clip(RoundedCornerShape(30.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF32272B), Color(0xFF161B22), Color(0xFF0D0D0D)))),
            contentAlignment = Alignment.Center,
        ) {
            if (music.artworkUri != null) {
                AsyncImage(
                    model = music.artworkUri,
                    contentDescription = "Album artwork",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = Color(0xFFB9B9B9), modifier = Modifier.size(56.dp))
            }
        }
        Spacer(Modifier.height(25.dp))
        Text(
            text = music.title.ifBlank { if (music.accessGranted) "Nothing playing" else "Connect your music" },
            color = Color(0xFFF2F2F2),
            fontSize = 21.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = music.artist.ifBlank { if (music.accessGranted) "Start playback in a media app" else "Grant media session access to continue" },
            color = Color(0xFF898989),
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        )

        if (music.accessGranted && music.hasTrack) {
            Spacer(Modifier.height(18.dp))
            Slider(
                value = if (music.durationMs > 0L) (position.toFloat() / music.durationMs).coerceIn(0f, 1f) else 0f,
                onValueChange = { fraction ->
                    seeking = true
                    position = (fraction * music.durationMs).toLong()
                },
                onValueChangeFinished = {
                    MediaSessionHub.seekTo(position)
                    seeking = false
                },
                enabled = music.durationMs > 0L,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatDuration(position), color = Color(0xFF777777), fontSize = 10.sp)
                Text(formatDuration(music.durationMs), color = Color(0xFF777777), fontSize = 10.sp)
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                IconButton(onClick = MediaSessionHub::skipPrevious, modifier = Modifier.size(52.dp)) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous track", tint = Color.White, modifier = Modifier.size(30.dp))
                }
                Surface(
                    onClick = MediaSessionHub::playPause,
                    shape = CircleShape,
                    color = Color.White,
                    contentColor = Color.Black,
                    modifier = Modifier.size(64.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (music.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (music.playing) "Pause" else "Play",
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }
                IconButton(onClick = MediaSessionHub::skipNext, modifier = Modifier.size(52.dp)) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Next track", tint = Color.White, modifier = Modifier.size(30.dp))
                }
            }
        } else if (!music.accessGranted) {
            Spacer(Modifier.height(20.dp))
            AccentButton("Allow media controls", onClick = onOpenAccessSettings)
            Spacer(Modifier.height(10.dp))
            Text(
                "Android opens its notification access page. Standby only reads active media session details and sends playback controls.",
                color = Color(0xFF6F6F6F),
                fontSize = 10.sp,
                lineHeight = 15.sp,
                textAlign = TextAlign.Center,
            )
        } else {
            Spacer(Modifier.height(20.dp))
            Surface(color = Color(0xFF161616), shape = RoundedCornerShape(50)) {
                Text("No active media session", color = Color(0xFF929292), fontSize = 11.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp))
            }
        }
    }
}

private fun formatDuration(millis: Long): String {
    val totalSeconds = (millis.coerceAtLeast(0L) / 1_000L).toInt()
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}
