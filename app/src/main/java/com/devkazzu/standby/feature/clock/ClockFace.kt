package com.devkazzu.standby.feature.clock

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.gestures.detectTapGestures
import com.devkazzu.standby.core.format.formatClockTime
import com.devkazzu.standby.core.format.nowInZone
import com.devkazzu.standby.domain.model.ClockStyle
import com.devkazzu.standby.domain.model.FontChoice
import com.devkazzu.standby.domain.model.StandbySettings
import java.time.ZonedDateTime
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun ClockFace(
    time: ZonedDateTime,
    settings: StandbySettings,
    accent: Color,
    nightMode: Boolean,
    modifier: Modifier = Modifier,
    onTap: () -> Unit = {},
    onLongPress: () -> Unit = {},
    onDoubleTap: () -> Unit = {},
) {
    val showSeconds = settings.showSeconds && !(nightMode && settings.nightHideSeconds)
    val timeText = formatClockTime(time, settings.timeFormat24Hour, showSeconds)
    val clockColor = if (nightMode) Color(0xFFFF453A) else settings.clockColorHex.toComposeColor(accent)
    val fontFamily = settings.fontFamily.toClockFontFamily()
    val zone = nowInZone(settings.timeZoneId).zone
    val zoneLabel = zone.getDisplayName(JavaTextStyle.SHORT, Locale.getDefault())
    val accessibilityText = "Clock, $timeText. Double tap to dim the display; long press to edit."

    BoxWithConstraints(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onTap() },
                    onLongPress = { onLongPress() },
                    onDoubleTap = { onDoubleTap() },
                )
            }
            .semantics { contentDescription = accessibilityText },
        contentAlignment = Alignment.Center,
    ) {
        val scale = settings.clockScale.coerceIn(0.7f, 1.35f)
        val maximumFont = min(
            maxWidth.value / (4.8f * scale),
            maxHeight.value * 0.42f / scale,
        ).coerceAtLeast(34f)
        when (settings.clockStyle) {
            ClockStyle.ANALOG -> AnalogClock(
                time = time,
                color = clockColor,
                showSeconds = showSeconds,
                modifier = Modifier.size(minOf(250.dp, minOf(maxWidth, maxHeight) * 0.88f)),
            )
            ClockStyle.FLIP -> FlipClock(value = timeText, color = clockColor, fontFamily = fontFamily)
            ClockStyle.WORLD -> Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = timeText,
                    color = clockColor,
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Light,
                    fontSize = (maximumFont * settings.clockScale * 0.83f).sp,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = zoneLabel.uppercase(Locale.getDefault()),
                    color = accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            ClockStyle.MINIMAL -> androidx.compose.foundation.layout.Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = timeText,
                    color = clockColor,
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.ExtraLight,
                    fontSize = (maximumFont * settings.clockScale * 0.8f).sp,
                    letterSpacing = (-1.5).sp,
                    maxLines = 1,
                )
                Box(Modifier.width(42.dp).height(2.dp).background(accent.copy(alpha = 0.8f), RoundedCornerShape(2.dp)))
            }
            ClockStyle.GRADIENT -> Text(
                text = timeText,
                style = TextStyle(
                    brush = Brush.linearGradient(listOf(Color(0xFFFAFAFA), accent, Color(0xFF767676))),
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Light,
                    fontSize = (maximumFont * settings.clockScale).sp,
                    letterSpacing = (-2).sp,
                    textAlign = TextAlign.Center,
                ),
                maxLines = 1,
            )
            ClockStyle.NEON -> Text(
                text = timeText,
                style = TextStyle(
                    color = clockColor,
                    shadow = Shadow(color = accent.copy(alpha = 0.72f), blurRadius = 28f),
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Light,
                    fontSize = (maximumFont * settings.clockScale).sp,
                    letterSpacing = (-1.5).sp,
                    textAlign = TextAlign.Center,
                ),
                maxLines = 1,
            )
            ClockStyle.LARGE -> Text(
                text = timeText,
                color = clockColor,
                fontFamily = fontFamily,
                fontWeight = FontWeight.Light,
                fontSize = (maximumFont * settings.clockScale * 1.08f).sp,
                letterSpacing = (-3).sp,
                lineHeight = (maximumFont * 1.08f).sp,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
            ClockStyle.DIGITAL -> Text(
                text = timeText,
                color = clockColor,
                fontFamily = fontFamily,
                fontWeight = FontWeight.ExtraLight,
                fontSize = (maximumFont * settings.clockScale).sp,
                letterSpacing = (-2).sp,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun FlipClock(value: String, color: Color, fontFamily: FontFamily) {
    val compact = value.removeSuffix(" AM").removeSuffix(" PM")
    val meridiem = value.takeLast(2).takeIf { it == "AM" || it == "PM" }.orEmpty()
    androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            compact.forEach { character ->
                if (character.isDigit()) {
                    Surface(
                        modifier = Modifier.shadow(14.dp, RoundedCornerShape(9.dp)),
                        color = Color(0xFF171717),
                        shape = RoundedCornerShape(9.dp),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                character.toString(),
                                color = color,
                                fontFamily = fontFamily,
                                fontSize = 50.sp,
                                fontWeight = FontWeight.Light,
                            )
                        }
                    }
                } else {
                    Text(character.toString(), color = color.copy(alpha = 0.72f), fontSize = 40.sp)
                }
            }
        }
        if (meridiem.isNotBlank()) {
            Text(meridiem, color = color.copy(alpha = 0.55f), fontSize = 11.sp, letterSpacing = 3.sp)
        }
    }
}

@Composable
private fun AnalogClock(time: ZonedDateTime, color: Color, showSeconds: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.semantics { contentDescription = "Analog clock" }) {
        val center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
        val radius = min(size.width, size.height) * 0.47f
        val outline = color.copy(alpha = 0.34f)
        drawCircle(color = outline, radius = radius, center = center, style = Stroke(width = radius * 0.012f))
        for (tick in 0 until 60) {
            val radians = Math.toRadians(tick * 6.0 - 90.0)
            val length = if (tick % 5 == 0) radius * 0.085f else radius * 0.032f
            val innerRadius = radius - length
            val outer = androidx.compose.ui.geometry.Offset(
                center.x + cos(radians).toFloat() * radius * 0.93f,
                center.y + sin(radians).toFloat() * radius * 0.93f,
            )
            val inner = androidx.compose.ui.geometry.Offset(
                center.x + cos(radians).toFloat() * innerRadius,
                center.y + sin(radians).toFloat() * innerRadius,
            )
            drawLine(
                color = if (tick % 5 == 0) color.copy(alpha = 0.86f) else outline,
                start = inner,
                end = outer,
                strokeWidth = if (tick % 5 == 0) radius * 0.018f else radius * 0.008f,
            )
        }
        val hourFraction = (time.hour % 12) + time.minute / 60f
        val minuteFraction = time.minute + time.second / 60f
        drawHand(center, radius * 0.5f, hourFraction / 12f * 360f, color, radius * 0.038f)
        drawHand(center, radius * 0.72f, minuteFraction / 60f * 360f, color, radius * 0.022f)
        if (showSeconds) {
            drawHand(center, radius * 0.78f, time.second / 60f * 360f, Color(0xFFFF453A), radius * 0.008f)
        }
        drawCircle(color = Color(0xFFFF453A), radius = radius * 0.035f, center = center)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawHand(
    center: androidx.compose.ui.geometry.Offset,
    length: Float,
    clockwiseDegrees: Float,
    color: Color,
    width: Float,
) {
    val radians = Math.toRadians(clockwiseDegrees.toDouble() - 90.0)
    val end = androidx.compose.ui.geometry.Offset(
        center.x + cos(radians).toFloat() * length,
        center.y + sin(radians).toFloat() * length,
    )
    drawLine(color = color, start = center, end = end, strokeWidth = width)
}

private fun String.toClockFontFamily(): FontFamily = when (FontChoice.fromId(this)) {
    FontChoice.SERIF -> FontFamily.Serif
    FontChoice.MONO -> FontFamily.Monospace
    FontChoice.SANS -> FontFamily.SansSerif
}

private fun String.toComposeColor(fallback: Color): Color = try {
    Color(android.graphics.Color.parseColor(this))
} catch (_: IllegalArgumentException) {
    fallback
}
