package com.stride.app.ui.progress

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stride.app.R
import com.stride.app.domain.model.Achievement
import com.stride.app.domain.model.AchievementType
import com.stride.app.ui.common.StrideCard
import kotlin.math.roundToInt

@StringRes
private fun AchievementType.titleRes(): Int = when (this) {
    AchievementType.FIRST_GOAL_DAY -> R.string.ach_first_goal_day_title
    AchievementType.STREAK_7 -> R.string.ach_streak_7_title
    AchievementType.STREAK_30 -> R.string.ach_streak_30_title
    AchievementType.STEPS_100K -> R.string.ach_steps_100k_title
    AchievementType.STEPS_1M -> R.string.ach_steps_1m_title
    AchievementType.FIRST_ACTIVITY -> R.string.ach_first_activity_title
    AchievementType.RUN_5K -> R.string.ach_run_5k_title
    AchievementType.RUN_10K -> R.string.ach_run_10k_title
    AchievementType.DISTANCE_100K -> R.string.ach_distance_100k_title
    AchievementType.CLIMB_1000M -> R.string.ach_climb_1000m_title
}

@StringRes
private fun AchievementType.descriptionRes(): Int = when (this) {
    AchievementType.FIRST_GOAL_DAY -> R.string.ach_first_goal_day_desc
    AchievementType.STREAK_7 -> R.string.ach_streak_7_desc
    AchievementType.STREAK_30 -> R.string.ach_streak_30_desc
    AchievementType.STEPS_100K -> R.string.ach_steps_100k_desc
    AchievementType.STEPS_1M -> R.string.ach_steps_1m_desc
    AchievementType.FIRST_ACTIVITY -> R.string.ach_first_activity_desc
    AchievementType.RUN_5K -> R.string.ach_run_5k_desc
    AchievementType.RUN_10K -> R.string.ach_run_10k_desc
    AchievementType.DISTANCE_100K -> R.string.ach_distance_100k_desc
    AchievementType.CLIMB_1000M -> R.string.ach_climb_1000m_desc
}

@Composable
fun AchievementsSection(achievements: List<Achievement>, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(R.string.achievements_title),
            style = MaterialTheme.typography.titleMedium
        )
        achievements.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { achievement ->
                    AchievementCard(achievement, Modifier.weight(1f))
                }
                if (pair.size == 1) {
                    Column(modifier = Modifier.weight(1f)) {}
                }
            }
        }
    }
}

@Composable
private fun AchievementCard(achievement: Achievement, modifier: Modifier = Modifier) {
    val unlocked = achievement.unlocked
    val animatedProgress by animateFloatAsState(
        targetValue = achievement.progress,
        animationSpec = tween(900),
        label = "achievementProgress"
    )
    StrideCard(
        modifier = modifier,
        containerColor = if (unlocked) {
            MaterialTheme.colorScheme.tertiaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        }
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (unlocked) Icons.Filled.EmojiEvents else Icons.Filled.Lock,
                    contentDescription = null,
                    tint = if (unlocked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline
                )
                Text(
                    text = stringResource(achievement.type.titleRes()),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = stringResource(achievement.type.descriptionRes()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (unlocked) {
                Text(
                    text = stringResource(R.string.ach_unlocked),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.tertiary
                )
            } else {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "${(achievement.progress * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
