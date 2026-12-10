package com.fluidisland.app.util

import android.content.Context
import android.os.Build
import android.view.WindowManager
import com.fluidisland.app.data.model.IslandConfig
import kotlin.math.roundToInt

data class DetectedCutoutMetrics(
    val offsetX: Int,
    val offsetY: Int,
    val compactHeightDp: Int,
    val cameraGapDp: Int
)

/**
 * Automatically reads the Galaxy A54's physical punch-hole DisplayCutout bounds
 * via Android's WindowMetrics API, adapting cleanly to custom One UI Screen Zoom / DPI settings.
 */
object CutoutDetector {

    fun detect(context: Context): DetectedCutoutMetrics {
        val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                val metrics = wm?.currentWindowMetrics
                val cutout = metrics?.windowInsets?.displayCutout
                val topRect = cutout?.boundingRectTop
                val screenWidthPx = metrics?.bounds?.width() ?: context.resources.displayMetrics.widthPixels

                if (topRect != null && !topRect.isEmpty) {
                    val cutoutCenterX = topRect.exactCenterX()
                    val screenCenterX = screenWidthPx / 2f
                    val offsetXDp = ((cutoutCenterX - screenCenterX) / density).roundToInt()

                    val cutoutHeightDp = (topRect.height() / density).roundToInt()
                    val cutoutWidthDp = (topRect.width() / density).roundToInt()

                    // Hugging the Galaxy A54 punch hole with balanced vertical padding
                    val pillHeight = (cutoutHeightDp + 6).coerceIn(30, 44)
                    val topY = ((topRect.top / density).roundToInt() + 2).coerceIn(2, 24)
                    val cameraGap = (cutoutWidthDp + 6).coerceIn(22, 48)

                    return DetectedCutoutMetrics(
                        offsetX = offsetXDp,
                        offsetY = topY,
                        compactHeightDp = pillHeight,
                        cameraGapDp = cameraGap
                    )
                }
            } catch (_: Exception) {
            }
        }
        val preset = IslandConfig.GALAXY_A54_PRESET
        return DetectedCutoutMetrics(
            offsetX = preset.offsetX,
            offsetY = preset.offsetY,
            compactHeightDp = preset.compactHeightDp,
            cameraGapDp = preset.cameraGapDp
        )
    }
}
