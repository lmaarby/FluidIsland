package com.fluidisland.app.service

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.fluidisland.app.FluidIslandApp
import com.fluidisland.app.data.model.IslandConfig
import com.fluidisland.app.data.repository.IslandStateRepository
import com.fluidisland.app.ui.overlay.IslandOverlayRoot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class IslandAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private var overlayView: ComposeView? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var systemEventReceiver: SystemEventReceiver? = null
    private var latestConfig: IslandConfig = IslandConfig.GALAXY_A54_PRESET

    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val isLand = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        IslandStateRepository.setLandscape(isLand)

        attachOverlay()

        systemEventReceiver = SystemEventReceiver { latestConfig }.also {
            it.register(this)
        }

        serviceScope.launch {
            combine(
                FluidIslandApp.instance.configDataStore.configFlow,
                IslandStateRepository.uiState
            ) { config, uiState ->
                config to uiState.isExpanded
            }.collect { (config, isExpanded) ->
                latestConfig = config
                updateWindowParams(config, isExpanded)
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachOverlay() {
        if (overlayView != null) return

        val owner = OverlayLifecycleOwner().apply {
            performRestore(null)
            handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            handleLifecycleEvent(Lifecycle.Event.ON_START)
            handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
        lifecycleOwner = owner

        val params = createLayoutParams(latestConfig, isExpanded = false)
        layoutParams = params

        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)

            setOnTouchListener { _, event ->
                if (event.action == MotionEvent.ACTION_OUTSIDE &&
                    IslandStateRepository.uiState.value.isExpanded
                ) {
                    IslandStateRepository.setExpanded(false)
                }
                false
            }

            setContent {
                val config by FluidIslandApp.instance.configDataStore.configFlow.collectAsState(
                    initial = latestConfig
                )
                val uiState by IslandStateRepository.uiState.collectAsState()
                IslandOverlayRoot(
                    uiState = uiState,
                    config = config
                )
            }
        }

        overlayView = composeView
        try {
            windowManager.addView(composeView, params)
        } catch (_: Exception) {
            overlayView = null
        }
    }

    private fun createLayoutParams(config: IslandConfig, isExpanded: Boolean): WindowManager.LayoutParams {
        val density = resources.displayMetrics.density
        var flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS

        if (isExpanded) {
            flags = flags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        }

        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = (config.offsetX * density).toInt()
            y = (config.offsetY * density).toInt()
            layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
    }

    private fun updateWindowParams(config: IslandConfig, isExpanded: Boolean) {
        val view = overlayView ?: return
        val params = layoutParams ?: return
        val density = resources.displayMetrics.density

        var flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS

        if (isExpanded) {
            flags = flags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        }

        params.flags = flags
        params.x = (config.offsetX * density).toInt()
        params.y = (config.offsetY * density).toInt()

        try {
            windowManager.updateViewLayout(view, params)
        } catch (_: Exception) {
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        IslandStateRepository.setLandscape(newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    }

    override fun onInterrupt() {
    }

    override fun onDestroy() {
        systemEventReceiver?.unregister(this)
        systemEventReceiver = null
        overlayView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
            }
        }
        overlayView = null
        lifecycleOwner?.clear()
        lifecycleOwner = null
        serviceScope.cancel()
        super.onDestroy()
    }
}
