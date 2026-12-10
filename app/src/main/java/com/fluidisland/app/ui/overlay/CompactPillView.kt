package com.fluidisland.app.ui.overlay

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fluidisland.app.data.model.IslandEvent
import com.fluidisland.app.data.model.SystemToastType
import com.fluidisland.app.ui.overlay.components.AudioWaveformVisualizer
import com.fluidisland.app.ui.overlay.components.CircularProgressRing
import kotlinx.coroutines.delay
import kotlin.math.abs

@Composable
fun CompactPillContent(
    event: IslandEvent,
    cameraGapDp: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            CompactLeftSlot(event)
        }

        // Physical Galaxy A54 Punch-Hole Camera Dead-Zone
        Spacer(modifier = Modifier.width(cameraGapDp.dp))

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterEnd
        ) {
            CompactRightSlot(event)
        }
    }
}

@Composable
private fun CompactLeftSlot(event: IslandEvent) {
    when (event) {
        is IslandEvent.Media -> {
            if (event.albumArt != null) {
                Image(
                    bitmap = event.albumArt.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(6.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(event.accentColor.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = event.accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        is IslandEvent.NotificationAlert -> {
            if (event.iconBitmap != null) {
                Image(
                    bitmap = event.iconBitmap.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Notifications,
                    contentDescription = null,
                    tint = event.accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        is IslandEvent.OngoingCall -> {
            Icon(
                imageVector = Icons.Rounded.Call,
                contentDescription = null,
                tint = event.accentColor,
                modifier = Modifier.size(18.dp)
            )
        }

        is IslandEvent.TimerOrProgress -> {
            if (event.iconBitmap != null && event.isPromotedLiveUpdate) {
                Image(
                    bitmap = event.iconBitmap.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                )
            } else {
                Icon(
                    imageVector = if (event.isPromotedLiveUpdate) Icons.Rounded.LocalShipping else Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = event.accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        is IslandEvent.SystemToast -> {
            val icon = when (event.type) {
                SystemToastType.CHARGING -> Icons.Rounded.BatteryChargingFull
                SystemToastType.BLUETOOTH -> Icons.Rounded.BluetoothAudio
                SystemToastType.RINGER_NORMAL -> Icons.Rounded.NotificationsActive
                SystemToastType.RINGER_VIBRATE -> Icons.Rounded.Vibration
                SystemToastType.RINGER_SILENT -> Icons.Rounded.NotificationsOff
            }
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = event.accentColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun CompactRightSlot(event: IslandEvent) {
    when (event) {
        is IslandEvent.Media -> {
            AudioWaveformVisualizer(
                isPlaying = event.isPlaying,
                color = event.accentColor
            )
        }

        is IslandEvent.NotificationAlert -> {
            Text(
                text = event.appName,
                color = Color.White.copy(alpha = 0.88f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        is IslandEvent.OngoingCall -> {
            LiveChronometerText(
                baseTimeMs = event.baseTimeMs,
                isCountDown = false,
                color = event.accentColor
            )
        }

        is IslandEvent.TimerOrProgress -> {
            when {
                !event.shortChipText.isNullOrBlank() -> {
                    Text(
                        text = event.shortChipText,
                        color = event.accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                event.isChronometer -> {
                    LiveChronometerText(
                        baseTimeMs = event.baseTimeMs,
                        isCountDown = event.isCountDown,
                        color = event.accentColor
                    )
                }
                event.maxProgress > 0 -> {
                    CircularProgressRing(
                        progress = event.progress.toFloat() / event.maxProgress.toFloat(),
                        color = event.accentColor
                    )
                }
                else -> {
                    Text(
                        text = event.appName,
                        color = event.accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        is IslandEvent.SystemToast -> {
            if (event.percent != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${event.percent}%",
                        color = event.accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    CircularProgressRing(
                        progress = event.percent / 100f,
                        color = event.accentColor,
                        size = 15.dp,
                        strokeWidth = 2.dp
                    )
                }
            } else {
                Text(
                    text = event.title,
                    color = event.accentColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SecondaryBubbleIcon(event: IslandEvent) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        CompactLeftSlot(event)
    }
}

@Composable
fun LiveChronometerText(
    baseTimeMs: Long,
    isCountDown: Boolean,
    color: Color
) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(baseTimeMs) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val deltaSec = if (isCountDown) {
        ((baseTimeMs - now) / 1000L).coerceAtLeast(0L)
    } else {
        abs((now - baseTimeMs) / 1000L)
    }
    val mins = deltaSec / 60
    val secs = deltaSec % 60
    Text(
        text = "%d:%02d".format(mins, secs),
        color = color,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1
    )
}
