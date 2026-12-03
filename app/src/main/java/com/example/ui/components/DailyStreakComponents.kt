package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DailyStreakCatalog
import com.example.data.DailyStreakRewardResult
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.WarningAmber

@Composable
fun DailyStreakPill(
    streakCount: Long,
    claimedToday: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = if (claimedToday) WarningAmber.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
        modifier = modifier
            .testTag("daily_streak_pill")
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StreakFlameVector(size = 14.dp, active = true)
            Text(
                text = "${streakCount}d",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                color = WarningAmber
            )
        }
    }
}

@Composable
fun DailyStreakBonusCard(
    streakCount: Long,
    bestStreak: Long,
    lastStreakRewardDate: String?,
    lastStreakBonusRebels: Long,
    onClaimClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = DailyStreakCatalog.todayDateString()
    val claimedToday = lastStreakRewardDate == today
    val activeDay = streakCount.coerceAtLeast(1L)
    val nextDay = if (claimedToday) activeDay + 1L else activeDay
    val nextReward = DailyStreakCatalog.rewardForStreakDay(nextDay)
    val todaysAwarded = if (lastStreakBonusRebels > 0L) lastStreakBonusRebels else DailyStreakCatalog.rewardForStreakDay(activeDay)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_streak_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            WarningAmber.copy(alpha = 0.12f),
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = WarningAmber.copy(alpha = 0.18f),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            StreakFlameVector(size = 26.dp, active = true)
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Daily Login Streak",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$activeDay consecutive ${if (activeDay == 1L) "day" else "days"} • Best: ${maxOf(bestStreak, activeDay)}d",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = if (claimedToday) SuccessMint.copy(alpha = 0.16f) else WarningAmber.copy(alpha = 0.2f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (claimedToday) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = SuccessMint,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = if (claimedToday) "+$todaysAwarded R Today" else "+$nextReward R Ready",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = if (claimedToday) SuccessMint else WarningAmber
                        )
                    }
                }
            }

            StreakMilestoneRow(
                currentStreakDay = activeDay,
                claimedToday = claimedToday
            )

            if (claimedToday) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tomorrow (Day $nextDay)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "+$nextReward Rebels",
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            } else {
                Button(
                    onClick = onClaimClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("claim_daily_streak_button")
                ) {
                    Icon(Icons.Rounded.Stars, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text("Claim Day $nextDay Bonus (+$nextReward Rebels)")
                }
            }
        }
    }
}

@Composable
fun StreakMilestoneRow(
    currentStreakDay: Long,
    claimedToday: Boolean,
    modifier: Modifier = Modifier
) {
    val effectiveDay = currentStreakDay.coerceIn(1L, 7L).toInt()
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        DailyStreakCatalog.tiers.forEach { tier ->
            val reached = if (claimedToday) {
                tier.day <= effectiveDay
            } else {
                tier.day < effectiveDay
            }
            val isTarget = tier.day == effectiveDay
            val bgColor = when {
                reached -> SuccessMint.copy(alpha = 0.16f)
                isTarget -> WarningAmber.copy(alpha = 0.18f)
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            }
            val borderColor = when {
                isTarget && claimedToday -> SuccessMint
                isTarget -> WarningAmber
                reached -> SuccessMint.copy(alpha = 0.4f)
                else -> Color.Transparent
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bgColor)
                    .then(
                        if (borderColor != Color.Transparent) {
                            Modifier.border(1.dp, borderColor, RoundedCornerShape(12.dp))
                        } else {
                            Modifier
                        }
                    )
                    .padding(vertical = 8.dp, horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (tier.day == 7) "D7+" else "D${tier.day}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        reached -> SuccessMint
                        isTarget -> WarningAmber
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1
                )
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                reached -> SuccessMint
                                isTarget -> WarningAmber.copy(alpha = 0.25f)
                                else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (reached) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Day ${tier.day} completed",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Day ${tier.day} reward",
                            tint = if (isTarget) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
                Text(
                    text = "+${tier.bonusRebels}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
        }
    }
}

@Composable
fun DailyStreakCelebrationDialog(
    reward: DailyStreakRewardResult,
    onDismiss: () -> Unit,
    onOpenWallet: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = WarningAmber.copy(alpha = 0.16f),
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    StreakFlameVector(size = 40.dp, active = true)
                }
            }
        },
        title = {
            Text(
                text = "Day ${reward.streakDay} Streak Bonus",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SuccessMint.copy(alpha = 0.16f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "+${reward.bonusRebels} Rebels Credited",
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = SuccessMint
                        )
                        Text(
                            text = "Wallet Balance: ${reward.newBalance} R • Best Streak: ${reward.bestStreak}d",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Text(
                    text = if (reward.continuedStreak) {
                        "Consecutive login streak active. Come back tomorrow for +${DailyStreakCatalog.rewardForStreakDay(reward.streakDay + 1L)} Rebels!"
                    } else {
                        "Log in consecutive days to unlock higher daily Rebels bonuses up to +100 R/day."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                StreakMilestoneRow(
                    currentStreakDay = reward.streakDay,
                    claimedToday = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("streak_dialog_dismiss")
            ) {
                Text("Awesome")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    onDismiss()
                    onOpenWallet()
                },
                modifier = Modifier.testTag("streak_dialog_wallet")
            ) {
                Text("View Ledger")
            }
        }
    )
}
