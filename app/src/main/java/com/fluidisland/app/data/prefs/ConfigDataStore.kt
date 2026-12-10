package com.fluidisland.app.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.fluidisland.app.data.model.IslandConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "fluid_island_oneui9_config")

class ConfigDataStore(private val context: Context) {

    private object Keys {
        val ENABLED = booleanPreferencesKey("enabled")
        val OFFSET_X = intPreferencesKey("offset_x")
        val OFFSET_Y = intPreferencesKey("offset_y")
        val COMPACT_WIDTH = intPreferencesKey("compact_width")
        val COMPACT_HEIGHT = intPreferencesKey("compact_height")
        val CAMERA_GAP = intPreferencesKey("camera_gap")
        val SHOW_BORDER = booleanPreferencesKey("show_border")
        val SHOW_IDLE_CUTOUT = booleanPreferencesKey("show_idle_cutout")
        val TAP_EXPANDS = booleanPreferencesKey("tap_expands")
        val HIDE_IN_LANDSCAPE = booleanPreferencesKey("hide_in_landscape")
        val HIDE_ON_LOCK_SCREEN = booleanPreferencesKey("hide_on_lock_screen")
        val CAPTURE_LIVE_UPDATES = booleanPreferencesKey("capture_live_updates")
        val ENABLE_MEDIA = booleanPreferencesKey("enable_media")
        val ENABLE_NOTIFICATIONS = booleanPreferencesKey("enable_notifications")
        val ENABLE_CHARGING = booleanPreferencesKey("enable_charging")
        val ENABLE_BLUETOOTH = booleanPreferencesKey("enable_bluetooth")
        val ENABLE_RINGER = booleanPreferencesKey("enable_ringer")
    }

    private fun readFromPrefs(prefs: Preferences): IslandConfig = IslandConfig(
        enabled = prefs[Keys.ENABLED] ?: true,
        offsetX = prefs[Keys.OFFSET_X] ?: IslandConfig.GALAXY_A54_PRESET.offsetX,
        offsetY = prefs[Keys.OFFSET_Y] ?: IslandConfig.GALAXY_A54_PRESET.offsetY,
        compactWidthDp = prefs[Keys.COMPACT_WIDTH] ?: IslandConfig.GALAXY_A54_PRESET.compactWidthDp,
        compactHeightDp = prefs[Keys.COMPACT_HEIGHT] ?: IslandConfig.GALAXY_A54_PRESET.compactHeightDp,
        cameraGapDp = prefs[Keys.CAMERA_GAP] ?: IslandConfig.GALAXY_A54_PRESET.cameraGapDp,
        showBorder = prefs[Keys.SHOW_BORDER] ?: true,
        showIdleCutout = prefs[Keys.SHOW_IDLE_CUTOUT] ?: false,
        tapExpands = prefs[Keys.TAP_EXPANDS] ?: true,
        hideInLandscape = prefs[Keys.HIDE_IN_LANDSCAPE] ?: true,
        hideOnLockScreen = prefs[Keys.HIDE_ON_LOCK_SCREEN] ?: false,
        captureLiveUpdates = prefs[Keys.CAPTURE_LIVE_UPDATES] ?: true,
        enableMedia = prefs[Keys.ENABLE_MEDIA] ?: true,
        enableNotifications = prefs[Keys.ENABLE_NOTIFICATIONS] ?: true,
        enableChargingToast = prefs[Keys.ENABLE_CHARGING] ?: true,
        enableBluetoothToast = prefs[Keys.ENABLE_BLUETOOTH] ?: true,
        enableRingerToast = prefs[Keys.ENABLE_RINGER] ?: true
    )

    val configFlow: Flow<IslandConfig> = context.dataStore.data.map(::readFromPrefs)

    suspend fun updateConfig(transform: (IslandConfig) -> IslandConfig) {
        context.dataStore.edit { prefs ->
            val updated = transform(readFromPrefs(prefs))
            prefs[Keys.ENABLED] = updated.enabled
            prefs[Keys.OFFSET_X] = updated.offsetX
            prefs[Keys.OFFSET_Y] = updated.offsetY
            prefs[Keys.COMPACT_WIDTH] = updated.compactWidthDp
            prefs[Keys.COMPACT_HEIGHT] = updated.compactHeightDp
            prefs[Keys.CAMERA_GAP] = updated.cameraGapDp
            prefs[Keys.SHOW_BORDER] = updated.showBorder
            prefs[Keys.SHOW_IDLE_CUTOUT] = updated.showIdleCutout
            prefs[Keys.TAP_EXPANDS] = updated.tapExpands
            prefs[Keys.HIDE_IN_LANDSCAPE] = updated.hideInLandscape
            prefs[Keys.HIDE_ON_LOCK_SCREEN] = updated.hideOnLockScreen
            prefs[Keys.CAPTURE_LIVE_UPDATES] = updated.captureLiveUpdates
            prefs[Keys.ENABLE_MEDIA] = updated.enableMedia
            prefs[Keys.ENABLE_NOTIFICATIONS] = updated.enableNotifications
            prefs[Keys.ENABLE_CHARGING] = updated.enableChargingToast
            prefs[Keys.ENABLE_BLUETOOTH] = updated.enableBluetoothToast
            prefs[Keys.ENABLE_RINGER] = updated.enableRingerToast
        }
    }
}
