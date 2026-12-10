package com.fluidisland.app.service

import android.app.Notification
import android.content.ComponentName
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.ui.graphics.Color
import com.fluidisland.app.FluidIslandApp
import com.fluidisland.app.data.model.IslandConfig
import com.fluidisland.app.data.model.IslandEvent
import com.fluidisland.app.data.model.NotificationActionItem
import com.fluidisland.app.data.model.ProgressSegmentData
import com.fluidisland.app.data.repository.IslandStateRepository
import com.fluidisland.app.util.BitmapScaler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class IslandNotificationListener : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaTracker: MediaSessionTracker? = null
    private var latestConfig = IslandConfig()

    companion object {
        // Android 16 (API 36) Notification.FLAG_PROMOTED_ONGOING bitmask
        private const val FLAG_PROMOTED_ONGOING_COMPAT = 0x00040000
        private const val EXTRA_REQUEST_PROMOTED = "android.requestPromotedOngoing"
        private const val EXTRA_SHORT_CRITICAL_TEXT = "android.shortCriticalText"
        private const val EXTRA_PROGRESS_SEGMENTS = "android.progressSegments"
    }

    override fun onCreate() {
        super.onCreate()
        scope.launch {
            FluidIslandApp.instance.configDataStore.configFlow.collect { cfg ->
                latestConfig = cfg
                mediaTracker?.setEnabled(cfg.enabled && cfg.enableMedia)
            }
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        val component = ComponentName(this, IslandNotificationListener::class.java)
        mediaTracker = MediaSessionTracker(this, component).also {
            it.setEnabled(latestConfig.enabled && latestConfig.enableMedia)
            it.start()
        }
        try {
            activeNotifications?.forEach { parseAndPublish(it, isInitialScan = true) }
        } catch (_: Exception) {
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        mediaTracker?.stop()
        mediaTracker = null
        // Auto-rebind guard against Samsung One UI aggressive background sleep
        try {
            requestRebind(ComponentName(this, IslandNotificationListener::class.java))
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        mediaTracker?.stop()
        mediaTracker = null
        scope.cancel()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (sbn.packageName == packageName) return
        if (!latestConfig.enabled) return
        parseAndPublish(sbn, isInitialScan = false)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null) return
        IslandStateRepository.removeEvent("notif_${sbn.key}")
    }

    private fun parseAndPublish(sbn: StatusBarNotification, isInitialScan: Boolean) {
        val notif = sbn.notification ?: return
        val extras = notif.extras ?: return

        val template = extras.getString(Notification.EXTRA_TEMPLATE).orEmpty()
        // Media is already rendered with album art & seekbar by MediaSessionTracker
        if (template.contains("MediaStyle", ignoreCase = true)) return

        val isGroupSummary = (notif.flags and Notification.FLAG_GROUP_SUMMARY) != 0
        if (isGroupSummary) return

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()
            ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        if (title.isEmpty() && text.isEmpty()) return

        val actions = notif.actions?.mapNotNull { action ->
            val intent = action.actionIntent ?: return@mapNotNull null
            val label = action.title?.toString()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            NotificationActionItem(title = label, pendingIntent = intent)
        }?.take(2).orEmpty()

        val appName = getAppLabel(sbn.packageName)
        val iconBitmap = extractAppIcon(sbn)
        val eventId = "notif_${sbn.key}"

        // 1. Ongoing Call detection (Android CallStyle & Samsung Phone)
        if (notif.category == Notification.CATEGORY_CALL || template.contains("CallStyle", ignoreCase = true)) {
            IslandStateRepository.upsertEvent(
                event = IslandEvent.OngoingCall(
                    id = eventId,
                    callerName = title.ifEmpty { "Active Call" },
                    statusText = text.ifEmpty { "In Call" },
                    baseTimeMs = notif.`when`.takeIf { it > 0 } ?: System.currentTimeMillis(),
                    actions = actions,
                    contentIntent = notif.contentIntent
                ),
                autoExpandMs = if (isInitialScan) null else 3500L
            )
            return
        }

        // 2. Android 16/17 Live Updates (FLAG_PROMOTED_ONGOING / ProgressStyle / MetricStyle)
        //    + Classic Ongoing Timers, Chronometers, Delivery & Navigation Progress
        val isOngoing = (notif.flags and Notification.FLAG_ONGOING_EVENT) != 0
        val isPromotedFlag = (notif.flags and FLAG_PROMOTED_ONGOING_COMPAT) != 0
        val requestedPromoted = extras.getBoolean(EXTRA_REQUEST_PROMOTED, false)
        val isProgressStyle = template.contains("ProgressStyle", ignoreCase = true)
        val isMetricStyle = template.contains("MetricStyle", ignoreCase = true)
        val isSamsungOngoingActivity = extras.getInt("android.ongoingActivityNoti.style", 0) > 0

        val isLiveUpdate = latestConfig.captureLiveUpdates &&
            (isPromotedFlag || requestedPromoted || isProgressStyle || isMetricStyle || isSamsungOngoingActivity)

        val showChronometer = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false)
        val progressMax = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        val progress = extras.getInt(Notification.EXTRA_PROGRESS, 0)

        if (isLiveUpdate || (isOngoing && (showChronometer || progressMax > 0))) {
            val isCountDown = extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN, false)
            val shortCritical = extras.getCharSequence(EXTRA_SHORT_CRITICAL_TEXT)?.toString()?.trim()
                ?.takeIf { it.isNotBlank() }

            val segments = extractProgressSegments(extras)
            val totalSegmentMax = segments.sumOf { it.length }.takeIf { it > 0 } ?: progressMax
            val safeMax = totalSegmentMax.coerceAtLeast(if (isProgressStyle) 100 else 0)
            val safeProgress = progress.coerceIn(0, safeMax.coerceAtLeast(1))

            val accent = when {
                notif.color != 0 -> Color(notif.color)
                isProgressStyle -> Color(0xFF38BDF8)
                isMetricStyle -> Color(0xFF4ADE80)
                showChronometer -> Color(0xFFFB923C)
                else -> Color(0xFF38BDF8)
            }

            IslandStateRepository.upsertEvent(
                event = IslandEvent.TimerOrProgress(
                    id = eventId,
                    packageName = sbn.packageName,
                    appName = appName,
                    title = title.ifEmpty { appName },
                    subtitle = text,
                    shortChipText = shortCritical,
                    isPromotedLiveUpdate = isLiveUpdate,
                    isChronometer = showChronometer,
                    baseTimeMs = notif.`when`.takeIf { it > 0 } ?: System.currentTimeMillis(),
                    isCountDown = isCountDown,
                    progress = safeProgress,
                    maxProgress = safeMax,
                    segments = segments,
                    iconBitmap = iconBitmap,
                    actions = actions,
                    accentColor = accent,
                    contentIntent = notif.contentIntent
                )
            )
            return
        }

        // 3. Transient Heads-Up Notification (Skip silent/ongoing alerts on initial scan)
        if (!latestConfig.enableNotifications || isInitialScan || isOngoing) return

        val accent = if (notif.color != 0) Color(notif.color) else Color(0xFF60A5FA)

        IslandStateRepository.upsertEvent(
            event = IslandEvent.NotificationAlert(
                id = eventId,
                packageName = sbn.packageName,
                appName = appName,
                title = title.ifEmpty { appName },
                text = text,
                iconBitmap = iconBitmap,
                actions = actions,
                accentColor = accent,
                contentIntent = notif.contentIntent
            ),
            autoExpandMs = 4200L,
            autoRemoveMs = 5500L
        )
    }

    private fun extractProgressSegments(extras: Bundle): List<ProgressSegmentData> {
        return try {
            val bundles: ArrayList<Bundle>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                extras.getParcelableArrayList(EXTRA_PROGRESS_SEGMENTS, Bundle::class.java)
            } else {
                @Suppress("DEPRECATION")
                extras.getParcelableArrayList(EXTRA_PROGRESS_SEGMENTS)
            }
            bundles?.mapNotNull { b ->
                val len = b.getInt("length", 0)
                val col = b.getInt("color", 0)
                if (len > 0) {
                    ProgressSegmentData(
                        length = len,
                        color = if (col != 0) Color(col) else Color(0xFF38BDF8)
                    )
                } else {
                    null
                }
            }.orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun getAppLabel(pkg: String): String {
        return try {
            val info = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(info).toString()
        } catch (_: Exception) {
            pkg.substringAfterLast('.')
        }
    }

    private fun extractAppIcon(sbn: StatusBarNotification): Bitmap? {
        return try {
            val drawable = packageManager.getApplicationIcon(sbn.packageName)
            BitmapScaler.drawableToSmallBitmap(drawable, 96)
        } catch (_: Exception) {
            null
        }
    }
}
