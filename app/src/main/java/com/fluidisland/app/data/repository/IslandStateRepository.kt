package com.fluidisland.app.data.repository

import com.fluidisland.app.data.model.IslandEvent
import com.fluidisland.app.data.model.IslandUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

object IslandStateRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val autoDismissJobs = ConcurrentHashMap<String, Job>()

    private val _uiState = MutableStateFlow(IslandUiState())
    val uiState: StateFlow<IslandUiState> = _uiState.asStateFlow()

    var mediaControlCallback: MediaControlCallback? = null

    interface MediaControlCallback {
        fun playPause()
        fun skipNext()
        fun skipPrevious()
        fun seekTo(positionMs: Long)
    }

    fun upsertEvent(
        event: IslandEvent,
        autoExpandMs: Long? = null,
        autoRemoveMs: Long? = null
    ) {
        _uiState.update { current ->
            val mutable = current.events.toMutableList()
            val existingIdx = mutable.indexOfFirst { it.id == event.id }
            if (existingIdx >= 0) {
                mutable[existingIdx] = event
            } else {
                mutable.add(event)
            }
            val sorted = mutable.sortedWith(
                compareByDescending<IslandEvent> { it.priority.weight }
                    .thenByDescending { it.timestamp }
            )
            val newPrimaryIdx = if (autoExpandMs != null) {
                sorted.indexOfFirst { it.id == event.id }.coerceAtLeast(0)
            } else {
                current.primaryIndex.coerceIn(0, (sorted.size - 1).coerceAtLeast(0))
            }
            current.copy(
                events = sorted,
                primaryIndex = newPrimaryIdx,
                isExpanded = if (autoExpandMs != null) true else current.isExpanded,
                isTemporarilyHidden = false
            )
        }

        if (autoExpandMs != null || autoRemoveMs != null) {
            autoDismissJobs.remove(event.id)?.cancel()
            autoDismissJobs[event.id] = scope.launch {
                if (autoExpandMs != null) {
                    delay(autoExpandMs)
                    _uiState.update { state ->
                        if (state.primaryEvent?.id == event.id) {
                            state.copy(isExpanded = false)
                        } else {
                            state
                        }
                    }
                }
                if (autoRemoveMs != null) {
                    val remaining = (autoRemoveMs - (autoExpandMs ?: 0L)).coerceAtLeast(0L)
                    if (remaining > 0) delay(remaining)
                    removeEvent(event.id)
                }
            }
        }
    }

    fun removeEvent(eventId: String) {
        autoDismissJobs.remove(eventId)?.cancel()
        _uiState.update { current ->
            val filtered = current.events.filterNot { it.id == eventId }
            val nextIndex = if (filtered.isEmpty()) 0 else current.primaryIndex.coerceIn(0, filtered.size - 1)
            current.copy(
                events = filtered,
                primaryIndex = nextIndex,
                isExpanded = if (filtered.isEmpty()) false else current.isExpanded
            )
        }
    }

    fun setExpanded(expanded: Boolean) {
        _uiState.update { current ->
            if (current.events.isEmpty()) current.copy(isExpanded = false)
            else current.copy(isExpanded = expanded, isTemporarilyHidden = false)
        }
    }

    fun toggleExpanded() {
        _uiState.update { current ->
            if (current.events.isEmpty()) current.copy(isExpanded = false)
            else current.copy(isExpanded = !current.isExpanded)
        }
    }

    fun cycleNext(direction: Int = 1) {
        _uiState.update { current ->
            if (current.events.size <= 1) return@update current
            val size = current.events.size
            val next = ((current.primaryIndex + direction) % size + size) % size
            current.copy(primaryIndex = next)
        }
    }

    fun swapSecondaryToPrimary(expand: Boolean = false) {
        _uiState.update { current ->
            if (current.events.size < 2) return@update current
            val next = (current.primaryIndex + 1) % current.events.size
            current.copy(primaryIndex = next, isExpanded = expand)
        }
    }

    fun dismissCurrentOrHide() {
        _uiState.update { current ->
            val active = current.primaryEvent
            if (active is IslandEvent.NotificationAlert || active is IslandEvent.SystemToast) {
                val filtered = current.events.filterNot { it.id == active.id }
                current.copy(
                    events = filtered,
                    primaryIndex = 0,
                    isExpanded = false
                )
            } else {
                current.copy(isExpanded = false, isTemporarilyHidden = true)
            }
        }
    }

    fun setLandscape(landscape: Boolean) {
        _uiState.update {
            it.copy(
                isLandscape = landscape,
                isExpanded = if (landscape) false else it.isExpanded
            )
        }
    }

    fun setDeviceLocked(locked: Boolean) {
        _uiState.update {
            it.copy(
                isDeviceLocked = locked,
                isExpanded = if (locked) false else it.isExpanded
            )
        }
    }

    fun clearAllDemoEvents() {
        _uiState.update { current ->
            val remaining = current.events.filterNot { it.id.startsWith("demo_") }
            current.copy(
                events = remaining,
                primaryIndex = 0,
                isExpanded = false
            )
        }
    }
}
