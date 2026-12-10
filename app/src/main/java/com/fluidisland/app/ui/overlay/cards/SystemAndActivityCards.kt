package com.fluidisland.app.ui.overlay.cards

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fluidisland.app.data.model.IslandEvent
import com.fluidisland.app.data.model.SystemToastType
import com.fluidisland.app.data.repository.IslandStateRepository
import com.fluidisland.app.ui.overlay.LiveChronometerText
import com.fluidisland.app.ui.overlay.components.CircularProgressRing

@Composable
fun CallExpandedCard(
    event: IslandEvent.OngoingCall,
    onOpenSource: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenSource() }
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(event.accentColor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Call,
                    contentDescription = null,
                    tint = event.accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.callerName,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = event.statusText,
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 12.sp
                )
            }
            LiveChronometerText(
                baseTimeMs = event.baseTimeMs,
                isCountDown = false,
                color = event.accentColor
            )
        }

        if (event.actions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                event.actions.forEachIndexed { idx, action ->
                    val pillColor = if (idx == 0) Color(0xFFEF4444) else Color(0xFF22C55E)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(pillColor.copy(alpha = 0.25f))
                            .clickable {
                                try {
                                    action.pendingIntent.send()
                                } catch (_: Exception) {
                                }
                                IslandStateRepository.setExpanded(false)
                            }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = action.title,
                            color = pillColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TimerProgressExpandedCard(
    event: IslandEvent.TimerOrProgress,
    onOpenSource: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenSource() }
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (event.iconBitmap != null && event.isPromotedLiveUpdate) {
                Image(
                    bitmap = event.iconBitmap.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(event.accentColor.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (event.isPromotedLiveUpdate) Icons.Rounded.LocalShipping else Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = event.accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                if (event.isPromotedLiveUpdate) {
                    Text(
                        text = "${event.appName} • Live Update",
                        color = event.accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = event.title,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (event.subtitle.isNotBlank()) {
                    Text(
                        text = event.subtitle,
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            when {
                !event.shortChipText.isNullOrBlank() -> {
                    Text(
                        text = event.shortChipText,
                        color = event.accentColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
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
                    val pct = ((event.progress * 100) / event.maxProgress).coerceIn(0, 100)
                    Text(
                        text = "$pct%",
                        color = event.accentColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Segmented Android 16 ProgressStyle bar OR standard progress bar
        if (event.segments.isNotEmpty() && event.maxProgress > 0) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                var consumed = 0
                event.segments.forEach { seg ->
                    val weight = seg.length.toFloat().coerceAtLeast(1f)
                    val filled = ((event.progress - consumed).toFloat() / seg.length.toFloat()).coerceIn(0f, 1f)
                    consumed += seg.length
                    Box(
                        modifier = Modifier
                            .weight(weight)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                    ) {
                        if (filled > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(filled)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(seg.color)
                            )
                        }
                    }
                }
            }
        } else if (event.maxProgress > 0) {
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { (event.progress.toFloat() / event.maxProgress.toFloat()).coerceIn(0f, 1f) },
                color = event.accentColor,
                trackColor = Color.White.copy(alpha = 0.16f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
        }

        if (event.actions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                event.actions.forEach { action ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                            .clickable {
                                try {
                                    action.pendingIntent.send()
                                } catch (_: Exception) {
                                }
                                IslandStateRepository.setExpanded(false)
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = action.title,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SystemToastExpandedCard(event: IslandEvent.SystemToast) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val icon = when (event.type) {
                SystemToastType.CHARGING -> Icons.Rounded.BatteryChargingFull
                SystemToastType.BLUETOOTH -> Icons.Rounded.BluetoothAudio
                SystemToastType.RINGER_NORMAL -> Icons.Rounded.NotificationsActive
                SystemToastType.RINGER_VIBRATE -> Icons.Rounded.Vibration
                SystemToastType.RINGER_SILENT -> Icons.Rounded.NotificationsOff
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(event.accentColor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = event.accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = event.title,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = event.subtitle,
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 12.sp
                )
            }
        }

        if (event.percent != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${event.percent}%",
                    color = event.accentColor,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                CircularProgressRing(
                    progress = event.percent / 100f,
                    color = event.accentColor,
                    size = 24.dp,
                    strokeWidth = 3.dp
                )
            }
        }
    }
}
