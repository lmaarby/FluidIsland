package com.fluidisland.app.data.model

/**
 * Default values are tuned for the Samsung Galaxy A54 5G:
 * 6.4" Infinity-O Super AMOLED, 1080x2340 (412x892 dp, 2.625 density), centered punch-hole cutout.
 */
data class IslandConfig(
    val enabled: Boolean = true,
    val offsetX: Int = 0,
    val offsetY: Int = 6,
    val compactWidthDp: Int = 178,
    val compactHeightDp: Int = 34,
    val cameraGapDp: Int = 28,
    val showBorder: Boolean = true,
    val showIdleCutout: Boolean = false,
    val tapExpands: Boolean = true,
    val hideInLandscape: Boolean = true,
    val hideOnLockScreen: Boolean = false,
    val captureLiveUpdates: Boolean = true,
    val enableMedia: Boolean = true,
    val enableNotifications: Boolean = true,
    val enableChargingToast: Boolean = true,
    val enableBluetoothToast: Boolean = true,
    val enableRingerToast: Boolean = true
) {
    companion object {
        val GALAXY_A54_PRESET = IslandConfig(
            offsetX = 0,
            offsetY = 6,
            compactWidthDp = 178,
            compactHeightDp = 34,
            cameraGapDp = 28
        )
    }
}
