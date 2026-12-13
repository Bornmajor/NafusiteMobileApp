package com.majasociet.nafusitemobileapp.features.orders.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.majasociet.nafusitemobileapp.R
import com.majasociet.nafusitemobileapp.features.orders.domain.model.OrderProgress
import com.majasociet.nafusitemobileapp.features.orders.domain.model.ProgressStep
import com.majasociet.nafusitemobileapp.features.orders.domain.model.StepState
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme

/**
 * Vertical order tracker: a tick for each finished step, a ringed marker for the one being waited on and hollow
 * circles for the steps still ahead. When the order is cancelled every marker is grey.
 *
 * @param progress the steps to draw
 * @param placedAt epoch millis the order was placed, shown on the first step
 * @param updatedAt epoch millis of the last change, shown on the current step or the last finished one
 */
@Composable
fun OrderProgressTimeline(
    progress: OrderProgress,
    placedAt: Long,
    updatedAt: Long,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        progress.steps.forEachIndexed { index, item ->
            val isLast = index == progress.steps.lastIndex
            val date = when {
                index == 0 -> formatShortDate(placedAt)
                item.state == StepState.CURRENT -> "Updated ${formatShortDate(updatedAt)}"
                progress.current == null && !progress.isCancelled && isLast -> formatShortDate(updatedAt)
                else -> null
            }
            TimelineRow(
                item = item,
                number = index + 1,
                total = progress.total,
                date = date,
                isLast = isLast,
                muted = progress.isCancelled,
                nextDone = progress.steps.getOrNull(index + 1)?.state == StepState.DONE,
            )
        }
    }
}

@Composable
private fun TimelineRow(
    item: ProgressStep,
    number: Int,
    total: Int,
    date: String?,
    isLast: Boolean,
    muted: Boolean,
    nextDone: Boolean,
) {
    val primary = if (muted) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary
    val ahead = MaterialTheme.colorScheme.outlineVariant
    val stateText = when (item.state) {
        StepState.DONE -> "done"
        StepState.CURRENT -> "current"
        StepState.UPCOMING -> "upcoming"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .semantics(mergeDescendants = true) {
                contentDescription = "Step $number of $total, ${item.step.title()}, $stateText"
            },
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium)
    ) {
        Column(
            modifier = Modifier.width(24.dp).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Marker(state = item.state, primary = primary, ahead = ahead)
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .background(if (nextDone) primary else ahead)
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f).padding(bottom = if (isLast) 0.dp else AppTheme.spacing.medium),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = item.step.title(),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (item.state == StepState.CURRENT) FontWeight.Bold else FontWeight.Normal,
                    color = if (item.state == StepState.UPCOMING) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface
                )
                if (date != null) {
                    Text(
                        text = date,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (item.state == StepState.CURRENT) {
                Text(
                    text = item.step.waitingText(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun Marker(state: StepState, primary: androidx.compose.ui.graphics.Color, ahead: androidx.compose.ui.graphics.Color) {
    when (state) {
        StepState.DONE -> Box(
            modifier = Modifier.size(24.dp).clip(CircleShape).background(primary),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.check_24px),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(16.dp)
            )
        }

        StepState.CURRENT -> Box(
            modifier = Modifier.size(24.dp).border(BorderStroke(2.dp, primary), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(primary))
        }

        StepState.UPCOMING -> Box(
            modifier = Modifier.size(24.dp).border(BorderStroke(2.dp, ahead), CircleShape)
        )
    }
}
