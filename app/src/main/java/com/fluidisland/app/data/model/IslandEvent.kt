package com.fluidisland.app.data.model

import android.app.PendingIntent
import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color

enum class IslandPriority(val weight: Int) {
    CALL(100),
    SYSTEM_TOAST(90),
    HEADS_UP_NOTIFICATION(80),
    LIVE_UPDATE(70),
    TIMER_PROGRESS(60),
    MEDIA(50)
}

enum class SystemToastType {
    CHARGING,
    BLUETOOTH,
    RINGER_NORMAL,
    RINGER_VIBRATE,
    RINGER_SILENT
}

data class NotificationActionItem(
    val title: String,
    val pendingIntent: PendingIntent
)

data class ProgressSegmentData(
    val length: Int,
    val color: Color
)

sealed interface IslandEvent {
    val id: String
    val priority: IslandPriority
    val timestamp: Long
    val accentColor: Color
    val contentIntent: PendingIntent?

    data class Media(
        override val id: String = "media_active",
        val packageName: String,
        val title: String,
        val artist: String,
        val albumArt: Bitmap?,
        val isPlaying: Boolean,
        val durationMs: Long,
        val positionMs: Long,
        val positionUpdateTimeMs: Long,
        val playbackSpeed: Float,
        override val accentColor: Color = Color(0xFF38BDF8),
        override val contentIntent: PendingIntent? = null,
        override val timestamp: Long = System.currentTimeMillis()
    ) : IslandEvent {
        override val priority: IslandPriority = IslandPriority.MEDIA
    }

    data class NotificationAlert(
        override val id: String,
        val packageName: String,
        val appName: String,
        val title: String,
        val text: String,
        val iconBitmap: Bitmap?,
        val actions: List<NotificationActionItem> = emptyList(),
        override val accentColor: Color = Color(0xFF60A5FA),
        override val contentIntent: PendingIntent? = null,
        override val timestamp: Long = System.currentTimeMillis()
    ) : IslandEvent {
        override val priority: IslandPriority = IslandPriority.HEADS_UP_NOTIFICATION
    }

    data class OngoingCall(
        override val id: String,
        val callerName: String,
        val statusText: String,
        val baseTimeMs: Long,
        val actions: List<NotificationActionItem> = emptyList(),
        override val accentColor: Color = Color(0xFF22C55E),
        override val contentIntent: PendingIntent? = null,
        override val timestamp: Long = System.currentTimeMillis()
    ) : IslandEvent {
        override val priority: IslandPriority = IslandPriority.CALL
    }

    /**
     * Handles Android 16/17 Live Updates (FLAG_PROMOTED_ONGOING, ProgressStyle, MetricStyle)
     * as well as standard ongoing timers, chronometers, and delivery/navigation progress.
     */
    data class TimerOrProgress(
        override val id: String,
        val packageName: String,
        val appName: String,
        val title: String,
        val subtitle: String,
        val shortChipText: String? = null,
        val isPromotedLiveUpdate: Boolean = false,
        val isChronometer: Boolean,
        val baseTimeMs: Long,
        val isCountDown: Boolean,
        val progress: Int,
        val maxProgress: Int,
        val segments: List<ProgressSegmentData> = emptyList(),
        val iconBitmap: Bitmap?,
        val actions: List<NotificationActionItem> = emptyList(),
        override val accentColor: Color = Color(0xFFFB923C),
        override val contentIntent: PendingIntent? = null,
        override val timestamp: Long = System.currentTimeMillis()
    ) : IslandEvent {
        override val priority: IslandPriority =
            if (isPromotedLiveUpdate) IslandPriority.LIVE_UPDATE else IslandPriority.TIMER_PROGRESS
    }

    data class SystemToast(
        override val id: String,
        val type: SystemToastType,
        val title: String,
        val subtitle: String,
        val percent: Int? = null,
        override val accentColor: Color = Color(0xFF4ADE80),
        override val contentIntent: PendingIntent? = null,
        override val timestamp: Long = System.currentTimeMillis()
    ) : IslandEvent {
        override val priority: IslandPriority = IslandPriority.SYSTEM_TOAST
    }
}
