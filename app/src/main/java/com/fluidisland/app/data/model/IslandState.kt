package com.fluidisland.app.data.model

enum class IslandDisplayMode {
    HIDDEN,
    IDLE_CUTOUT,
    COMPACT,
    SPLIT,
    EXPANDED
}

data class IslandUiState(
    val events: List<IslandEvent> = emptyList(),
    val primaryIndex: Int = 0,
    val isExpanded: Boolean = false,
    val isTemporarilyHidden: Boolean = false,
    val isLandscape: Boolean = false,
    val isDeviceLocked: Boolean = false
) {
    val primaryEvent: IslandEvent?
        get() = events.getOrNull(primaryIndex.coerceIn(0, (events.size - 1).coerceAtLeast(0)))

    val secondaryEvent: IslandEvent?
        get() {
            if (events.size < 2) return null
            val secondIdx = (primaryIndex + 1) % events.size
            return events.getOrNull(secondIdx)
        }

    fun resolveDisplayMode(config: IslandConfig): IslandDisplayMode {
        if (!config.enabled) return IslandDisplayMode.HIDDEN
        if (config.hideInLandscape && isLandscape) return IslandDisplayMode.HIDDEN
        if (config.hideOnLockScreen && isDeviceLocked) return IslandDisplayMode.HIDDEN
        if (isTemporarilyHidden) return IslandDisplayMode.HIDDEN
        if (events.isEmpty()) {
            return if (config.showIdleCutout) IslandDisplayMode.IDLE_CUTOUT else IslandDisplayMode.HIDDEN
        }
        return when {
            isExpanded -> IslandDisplayMode.EXPANDED
            events.size >= 2 -> IslandDisplayMode.SPLIT
            else -> IslandDisplayMode.COMPACT
        }
    }
}
