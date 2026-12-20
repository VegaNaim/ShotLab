package com.shotlab.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shotlab.app.R
import com.shotlab.app.physics.GoalOutcome
import com.shotlab.app.ui.theme.ShotLabTheme
import com.shotlab.app.ui.utils.rememberShotLabHaptics

@Composable
fun ResultStatCard(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val haptics = rememberShotLabHaptics()
    ElevatedCard(
        onClick = {
            haptics.lightTap()
            onClick?.invoke()
        },
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun OutcomeBadge(
    outcome: GoalOutcome,
    modifier: Modifier = Modifier
) {
    val extended = ShotLabTheme.extendedColors
    val (containerColor, contentColor, labelRes) = when (outcome) {
        GoalOutcome.GOAL -> Triple(
            extended.outcomeGoalContainer,
            extended.outcomeGoal,
            R.string.outcome_goal
        )
        GoalOutcome.OVER_BAR -> Triple(
            extended.outcomeOverBarContainer,
            extended.outcomeOverBar,
            R.string.outcome_over_bar
        )
        GoalOutcome.SHORT -> Triple(
            extended.outcomeShortContainer,
            extended.outcomeShort,
            R.string.outcome_short
        )
        GoalOutcome.HIT_POST -> Triple(
            extended.outcomePostContainer,
            extended.outcomePost,
            R.string.outcome_hit_post
        )
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor,
        contentColor = contentColor,
        shadowElevation = 2.dp
    ) {
        Text(
            text = stringResource(id = labelRes),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
        )
    }
}
