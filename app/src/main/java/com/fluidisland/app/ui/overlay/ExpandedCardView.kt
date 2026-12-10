package com.fluidisland.app.ui.overlay

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import com.fluidisland.app.data.model.IslandEvent
import com.fluidisland.app.data.repository.IslandStateRepository
import com.fluidisland.app.ui.overlay.cards.CallExpandedCard
import com.fluidisland.app.ui.overlay.cards.MediaExpandedCard
import com.fluidisland.app.ui.overlay.cards.NotificationExpandedCard
import com.fluidisland.app.ui.overlay.cards.SystemToastExpandedCard
import com.fluidisland.app.ui.overlay.cards.TimerProgressExpandedCard

@Composable
fun ExpandedCardDispatcher(
    event: IslandEvent,
    context: Context
) {
    val openSource = {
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
        IslandStateRepository.setExpanded(false)
    }

    when (event) {
        is IslandEvent.Media -> MediaExpandedCard(event, onOpenSource = openSource)
        is IslandEvent.NotificationAlert -> NotificationExpandedCard(event, onOpenSource = openSource)
        is IslandEvent.OngoingCall -> CallExpandedCard(event, onOpenSource = openSource)
        is IslandEvent.TimerOrProgress -> TimerProgressExpandedCard(event, onOpenSource = openSource)
        is IslandEvent.SystemToast -> SystemToastExpandedCard(event)
    }
}
