package com.realworldmagic.parkpin.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.realworldmagic.parkpin.domain.MeterLevel
import com.realworldmagic.parkpin.domain.ParkingTimes
import com.realworldmagic.parkpin.ui.theme.StatusOk
import com.realworldmagic.parkpin.ui.theme.StatusSoon
import com.realworldmagic.parkpin.ui.theme.StatusUrgent
import com.realworldmagic.parkpin.ui.util.formatCountdown
import kotlinx.coroutines.delay

/**
 * Parking meter as a draining ring: green, amber under 15 min, red under 5 min / expired.
 * Ticks every second; TalkBack hears minute resolution only.
 */
@Composable
fun MeterRing(startMs: Long, expiresAtMs: Long, modifier: Modifier = Modifier, size: Dp = 112.dp) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(expiresAtMs) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val level = ParkingTimes.meterLevel(expiresAtMs, now)
    val target = when (level) {
        MeterLevel.OK -> StatusOk
        MeterLevel.SOON -> StatusSoon
        MeterLevel.URGENT, MeterLevel.EXPIRED -> StatusUrgent
    }
    val color by animateColorAsState(target, label = "meterColor")
    val fraction by animateFloatAsState(ParkingTimes.meterFractionLeft(startMs, expiresAtMs, now), label = "meterFraction")
    val track = MaterialTheme.colorScheme.surfaceVariant
    val remaining = expiresAtMs - now
    val minutesLeft = ((remaining + 59_999L) / 60_000L).coerceAtLeast(0)
    val spoken = if (level == MeterLevel.EXPIRED) "Parking meter expired" else "Parking meter: $minutesLeft minutes left"

    Box(modifier.size(size).clearAndSetSemantics { contentDescription = spoken }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val stroke = 10.dp.toPx()
            drawArc(track, startAngle = -90f, sweepAngle = 360f, useCenter = false, style = Stroke(stroke))
            drawArc(
                color,
                startAngle = -90f,
                sweepAngle = 360f * fraction,
                useCenter = false,
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                if (level == MeterLevel.EXPIRED) "0:00" else formatCountdown(remaining),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = if (level == MeterLevel.OK) MaterialTheme.colorScheme.onSurface else color,
            )
            Text(
                if (level == MeterLevel.EXPIRED) "expired" else "meter",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
