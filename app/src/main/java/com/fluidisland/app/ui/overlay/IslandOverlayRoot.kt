package com.fluidisland.app.ui.overlay

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fluidisland.app.data.model.IslandConfig
import com.fluidisland.app.data.model.IslandDisplayMode
import com.fluidisland.app.data.model.IslandEvent
import com.fluidisland.app.data.model.IslandUiState
import com.fluidisland.app.data.repository.IslandStateRepository
import com.fluidisland.app.util.HapticHelper
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IslandOverlayRoot(
    uiState: IslandUiState,
    config: IslandConfig
) {
    val context = LocalContext.current
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val displayMode = uiState.resolveDisplayMode(config)

    if (displayMode == IslandDisplayMode.HIDDEN) return

    // Fits Galaxy A54's 412dp width cleanly with balanced margins
    val expandedWidth = (screenWidthDp - 24).coerceIn(280, 388).dp
    val targetWidth = when (displayMode) {
        IslandDisplayMode.IDLE_CUTOUT -> (config.cameraGapDp + 44).dp
        IslandDisplayMode.COMPACT -> config.compactWidthDp.dp
        IslandDisplayMode.SPLIT -> config.compactWidthDp.dp
        IslandDisplayMode.EXPANDED -> expandedWidth
        IslandDisplayMode.HIDDEN -> 0.dp
    }

    val targetCornerRadius = when (displayMode) {
        IslandDisplayMode.EXPANDED -> 32.dp
        else -> (config.compactHeightDp / 2).dp
    }

    // Tuned for 120Hz Super AMOLED fluid overshoot & snappy settle
    val motionSpec = if (displayMode == IslandDisplayMode.EXPANDED) {
        spring<Dp>(dampingRatio = 0.68f, stiffness = 380f)
    } else {
        spring<Dp>(dampingRatio = 0.84f, stiffness = 500f)
    }

    val animatedWidth by animateDpAsState(
        targetValue = targetWidth,
        animationSpec = motionSpec,
        label = "islandWidth"
    )
    val animatedCorner by animateDpAsState(
        targetValue = targetCornerRadius,
        animationSpec = motionSpec,
        label = "islandCorner"
    )

    val borderModifier = if (config.showBorder) {
        Modifier.border(
            width = 1.dp,
            color = Color(0xFF262630),
            shape = RoundedCornerShape(animatedCorner)
        )
    } else {
        Modifier
    }

    var dragTotalX by remember { mutableFloatStateOf(0f) }
    var dragTotalY by remember { mutableFloatStateOf(0f) }

    val primaryEvent = uiState.primaryEvent
    val secondaryEvent = uiState.secondaryEvent

    val triggerOpenSource: (IslandEvent) -> Unit = { event ->
        val intent = event.contentIntent
        if (intent != null) {
            try {
                intent.send()
            } catch (_: Exception) {
            }
        } else if (event is IslandEvent.Media) {
            try {
                val launch = context.packageManager.getLaunchIntentForPackage(event.packageName)
                launch?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (launch != null) context.startActivity(launch)
            } catch (_: Exception) {
            }
        }
    }

    Row(
        modifier = Modifier.padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        val baseContainerModifier = Modifier
            .width(animatedWidth)
            .then(
                if (displayMode == IslandDisplayMode.EXPANDED) {
                    Modifier.wrapContentHeight()
                } else {
                    Modifier.height(config.compactHeightDp.dp)
                }
            )
            .clip(RoundedCornerShape(animatedCorner))
            .background(Color.Black)
            .then(borderModifier)
            .combinedClickable(
                onClick = {
                    val event = primaryEvent ?: return@combinedClickable
                    HapticHelper.tick(context, strong = false)
                    if (displayMode == IslandDisplayMode.EXPANDED) {
                        IslandStateRepository.setExpanded(false)
                    } else if (config.tapExpands) {
                        IslandStateRepository.setExpanded(true)
                    } else {
                        triggerOpenSource(event)
                    }
                },
                onLongClick = {
                    val event = primaryEvent ?: return@combinedClickable
                    HapticHelper.tick(context, strong = true)
                    if (config.tapExpands) {
                        triggerOpenSource(event)
                    } else {
                        IslandStateRepository.toggleExpanded()
                    }
                }
            )
            .pointerInput(uiState.events.size, displayMode) {
                detectDragGestures(
                    onDragStart = {
                        dragTotalX = 0f
                        dragTotalY = 0f
                    },
                    onDrag = { _, dragAmount ->
                        dragTotalX += dragAmount.x
                        dragTotalY += dragAmount.y
                    },
                    onDragEnd = {
                        if (abs(dragTotalX) > abs(dragTotalY)) {
                            if (dragTotalX > 60f) {
                                HapticHelper.tick(context)
                                if (uiState.events.size > 1) {
                                    IslandStateRepository.cycleNext(direction = 1)
                                } else {
                                    IslandStateRepository.dismissCurrentOrHide()
                                }
                            } else if (dragTotalX < -60f) {
                                HapticHelper.tick(context)
                                if (uiState.events.size > 1) {
                                    IslandStateRepository.cycleNext(direction = -1)
                                } else {
                                    IslandStateRepository.dismissCurrentOrHide()
                                }
                            }
                        } else {
                            if (dragTotalY < -45f && displayMode == IslandDisplayMode.EXPANDED) {
                                HapticHelper.tick(context)
                                IslandStateRepository.setExpanded(false)
                            } else if (dragTotalY > 45f && displayMode != IslandDisplayMode.EXPANDED) {
                                HapticHelper.tick(context)
                                IslandStateRepository.setExpanded(true)
                            }
                        }
                        dragTotalX = 0f
                        dragTotalY = 0f
                    }
                )
            }

        Box(
            modifier = baseContainerModifier,
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = Pair(displayMode, primaryEvent),
                contentKey = { (mode, ev) -> "${mode}_${ev?.id}" },
                transitionSpec = {
                    (fadeIn() + scaleIn(initialScale = 0.88f)) togetherWith
                        (fadeOut() + scaleOut(targetScale = 0.92f))
                },
                label = "islandBody"
            ) { (mode, event) ->
                when {
                    event == null || mode == IslandDisplayMode.IDLE_CUTOUT -> {
                        Box(modifier = Modifier.size(1.dp))
                    }
                    mode == IslandDisplayMode.EXPANDED -> {
                        ExpandedCardDispatcher(event = event, context = context)
                    }
                    else -> {
                        CompactPillContent(
                            event = event,
                            cameraGapDp = config.cameraGapDp
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = displayMode == IslandDisplayMode.SPLIT && secondaryEvent != null,
            enter = fadeIn() + scaleIn(initialScale = 0.6f),
            exit = fadeOut() + scaleOut(targetScale = 0.6f)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(config.compactHeightDp.dp)
                        .clip(CircleShape)
                        .background(Color.Black)
                        .then(
                            if (config.showBorder) {
                                Modifier.border(1.dp, Color(0xFF262630), CircleShape)
                            } else {
                                Modifier
                            }
                        )
                        .clickable {
                            HapticHelper.tick(context)
                            IslandStateRepository.swapSecondaryToPrimary(expand = true)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    secondaryEvent?.let { SecondaryBubbleIcon(it) }
                }
            }
        }
    }
}
