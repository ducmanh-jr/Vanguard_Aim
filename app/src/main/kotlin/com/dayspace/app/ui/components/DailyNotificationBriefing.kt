package com.dayspace.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dayspace.app.R
import com.dayspace.app.data.database.DailyJournalEntity
import com.dayspace.app.data.database.GoalEntity
import com.dayspace.app.data.database.TaskEntity
import com.dayspace.app.domain.model.TaskStatus
import com.dayspace.app.data.update.AppUpdateInfo
import com.dayspace.app.data.update.UpdateDownloadState
import com.dayspace.app.ui.theme.DaySpaceTheme

enum class DailyMissionType {
    GOAL_TODAY,
    JOURNAL_TODAY,
    TASKS_TODAY
}

data class DailyNotificationMission(
    val type: DailyMissionType,
    val title: String,
    val subtitle: String,
    val actionLabel: String,
    val isCompleted: Boolean
)

/**
 * Computes the 3 daily focus missions shown under the top Notification bell:
 * 1) Today's goal created/updated
 * 2) Today's journal entry written
 * 3) Today's tasks progressed or cleared
 */
fun buildDailyNotificationMissions(
    goals: List<GoalEntity>,
    journals: List<DailyJournalEntity>,
    tasks: List<TaskEntity>,
    todayKey: String,
    todayStartMillis: Long,
    isEnglish: Boolean
): List<DailyNotificationMission> {
    val hasGoalToday = goals.any { it.startDate >= todayStartMillis || it.updatedAt >= todayStartMillis }
    val hasJournalToday = journals.any { it.dateKey == todayKey }
    val pendingTasksCount = tasks.count { it.status != TaskStatus.DONE.name }
    val doneTodayCount = tasks.count { it.status == TaskStatus.DONE.name && it.updatedAt >= todayStartMillis }
    val tasksDoneToday = tasks.isNotEmpty() && (doneTodayCount > 0 || pendingTasksCount == 0)

    return listOf(
        DailyNotificationMission(
            type = DailyMissionType.GOAL_TODAY,
            title = when {
                hasGoalToday && isEnglish -> "Today's goal is set"
                hasGoalToday -> "Đã có mục tiêu hôm nay"
                isEnglish -> "Create today's goal"
                else -> "Hãy tạo mục tiêu hôm nay"
            },
            subtitle = when {
                hasGoalToday && isEnglish -> "Target locked in for today"
                hasGoalToday -> "Bạn đã đặt mục tiêu cho ngày hôm nay"
                isEnglish -> "Set one clear focus goal for today"
                else -> "Đặt một mục tiêu rõ ràng cho hôm nay"
            },
            actionLabel = when {
                hasGoalToday && isEnglish -> "Done"
                hasGoalToday -> "Xong"
                isEnglish -> "Create"
                else -> "Tạo ngay"
            },
            isCompleted = hasGoalToday
        ),
        DailyNotificationMission(
            type = DailyMissionType.JOURNAL_TODAY,
            title = when {
                hasJournalToday && isEnglish -> "Journaled today"
                hasJournalToday -> "Đã viết nhật ký hôm nay"
                isEnglish -> "Have you journaled today?"
                else -> "Bạn hôm nay viết nhật ký chưa?"
            },
            subtitle = when {
                hasJournalToday && isEnglish -> "Today's reflection is saved"
                hasJournalToday -> "Nhật ký hôm nay đã được lưu"
                isEnglish -> "Capture a quick reflection or lesson"
                else -> "Ghi lại vài dòng cảm nhận trong ngày"
            },
            actionLabel = when {
                hasJournalToday && isEnglish -> "Done"
                hasJournalToday -> "Xong"
                isEnglish -> "Write"
                else -> "Viết ngay"
            },
            isCompleted = hasJournalToday
        ),
        DailyNotificationMission(
            type = DailyMissionType.TASKS_TODAY,
            title = when {
                tasksDoneToday && isEnglish -> "Today's tasks completed"
                tasksDoneToday -> "Đã xong việc cần làm hôm nay"
                pendingTasksCount > 0 && isEnglish -> "To-do · $pendingTasksCount pending"
                pendingTasksCount > 0 -> "Việc cần làm · còn $pendingTasksCount việc"
                isEnglish -> "Add a task for today"
                else -> "Việc cần làm hôm nay"
            },
            subtitle = when {
                tasksDoneToday && doneTodayCount > 0 && isEnglish -> "Completed $doneTodayCount task(s) today"
                tasksDoneToday && doneTodayCount > 0 -> "Hoàn tất $doneTodayCount việc trong hôm nay"
                tasksDoneToday && isEnglish -> "All queued tasks are clear"
                tasksDoneToday -> "Tất cả việc cần làm đều đã xong"
                pendingTasksCount > 0 && isEnglish -> "Finish at least 1 to-do task today"
                pendingTasksCount > 0 -> "Hoàn thành ít nhất 1 đầu việc hôm nay"
                isEnglish -> "Create your first task in Workspace"
                else -> "Thêm đầu việc muốn hoàn thành hôm nay"
            },
            actionLabel = when {
                tasksDoneToday && isEnglish -> "Done"
                tasksDoneToday -> "Xong"
                isEnglish -> "Open"
                else -> "Mở việc"
            },
            isCompleted = tasksDoneToday
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyNotificationSheet(
    missions: List<DailyNotificationMission>,
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    onMissionClick: (DailyMissionType) -> Unit,
    availableUpdate: AppUpdateInfo? = null,
    updateDownloadState: UpdateDownloadState = UpdateDownloadState.Idle,
    onInstallUpdateClick: () -> Unit = {}
) {
    val completedCount = missions.count { it.isCompleted }
    val remainingCount = (missions.size - completedCount).coerceAtLeast(0)
    val allDone = missions.isNotEmpty() && remainingCount == 0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isEnglish) "Daily Missions" else "Nhiệm vụ hôm nay",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    Text(
                        text = if (allDone) {
                            if (isEnglish) "All 3 essentials checked off" else "Đã hoàn tất trọn vẹn 3/3 mục"
                        } else {
                            if (isEnglish) "$remainingCount essential(s) left today" else "Còn $remainingCount việc cần hoàn thành"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = DaySpaceTheme.colors.textSecondary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (allDone) {
                        DaySpaceTheme.colors.success.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    }
                ) {
                    Text(
                        text = "$completedCount/${missions.size}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (allDone) DaySpaceTheme.colors.success else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            if (availableUpdate != null && updateDownloadState !is UpdateDownloadState.Idle) {
                val isReady = updateDownloadState is UpdateDownloadState.ReadyToInstall
                val isDownloading = updateDownloadState is UpdateDownloadState.Downloading
                val accentColor = if (isReady) DaySpaceTheme.colors.success else MaterialTheme.colorScheme.primary
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = accentColor.copy(alpha = 0.08f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.85.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SystemUpdate,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when (updateDownloadState) {
                                        is UpdateDownloadState.Downloading -> if (isEnglish) {
                                            "Updating to v${availableUpdate.versionName} (${updateDownloadState.progressPercent}%)"
                                        } else {
                                            "Đang cập nhật v${availableUpdate.versionName} (${updateDownloadState.progressPercent}%)"
                                        }
                                        is UpdateDownloadState.ReadyToInstall -> if (isEnglish) {
                                            "Update v${availableUpdate.versionName} ready!"
                                        } else {
                                            "Bản mới v${availableUpdate.versionName} đã tải xong!"
                                        }
                                        is UpdateDownloadState.Error -> if (isEnglish) {
                                            "Update failed: ${updateDownloadState.message}"
                                        } else {
                                            "Lỗi cập nhật: ${updateDownloadState.message}"
                                        }
                                        UpdateDownloadState.Idle -> ""
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DaySpaceTheme.colors.textPrimary
                                )
                                Text(
                                    text = when {
                                        isDownloading -> if (isEnglish) "Keep using the app normally" else "Bạn cứ sử dụng bình thường"
                                        isReady -> if (isEnglish) "Tap below to install & restart" else "Nhấn bên dưới để cài đặt & khởi động lại"
                                        else -> if (isEnglish) "Tap to retry download" else "Nhấn để thử tải lại"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DaySpaceTheme.colors.textSecondary
                                )
                            }
                        }
                        if (isDownloading) {
                            LinearProgressIndicator(
                                progress = { ((updateDownloadState as UpdateDownloadState.Downloading).progressPercent / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Button(
                                onClick = {
                                    onDismiss()
                                    onInstallUpdateClick()
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (isReady) {
                                        if (isEnglish) "Install & Restart" else "Cài đặt & Khởi động lại"
                                    } else {
                                        if (isEnglish) "Retry" else "Thử lại"
                                    },
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            if (allDone) {
                PremiumAllMissionsDoneBanner(isEnglish = isEnglish)
            } else {
                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
            }

            missions.forEachIndexed { index, mission ->
                StaggeredItemReveal(index = index) {
                    DailyMissionRowCard(
                        mission = mission,
                        onClick = {
                            onDismiss()
                            onMissionClick(mission.type)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PremiumAllMissionsDoneBanner(isEnglish: Boolean) {
    val transition = rememberInfiniteTransition(label = "premiumBanner")
    val shimmerProgress by transition.animateFloat(
        initialValue = -0.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerProgress"
    )
    val starPulse by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "starPulse"
    )
    val primaryColor = MaterialTheme.colorScheme.primary
    val successColor = DaySpaceTheme.colors.success
    val goldAccent = Color(0xFFF59E0B)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.08f),
                        successColor.copy(alpha = 0.09f),
                        Color.White
                    )
                )
            )
            .drawBehind {
                val sheenWidth = size.width * 0.42f
                val startX = shimmerProgress * (size.width + sheenWidth) - sheenWidth
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.55f),
                            goldAccent.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        start = Offset(startX, 0f),
                        end = Offset(startX + sheenWidth, size.height)
                    )
                )
            }
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.32f),
                        successColor.copy(alpha = 0.38f),
                        goldAccent.copy(alpha = 0.32f)
                    )
                ),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DaySpaceLottieAnimation(
                rawRes = R.raw.lottie_success_check,
                size = 44.dp,
                iterations = 1
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isEnglish) "Day Mastered · 3/3 Complete" else "Trọn vẹn 3/3 hôm nay",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = DaySpaceTheme.colors.textPrimary
                )
                Text(
                    text = if (isEnglish) {
                        "Goal, journal, and daily focus are all done."
                    } else {
                        "Mục tiêu, nhật ký và việc cần làm đều đã hoàn tất."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = DaySpaceTheme.colors.textSecondary
                )
            }
        }
    }
}

@Composable
private fun DailyMissionRowCard(
    mission: DailyNotificationMission,
    onClick: () -> Unit
) {
    val icon = when (mission.type) {
        DailyMissionType.GOAL_TODAY -> Icons.Filled.Flag
        DailyMissionType.JOURNAL_TODAY -> Icons.Filled.EditNote
        DailyMissionType.TASKS_TODAY -> Icons.Filled.CheckCircle
    }
    val successColor = DaySpaceTheme.colors.success
    val primaryColor = MaterialTheme.colorScheme.primary

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (mission.isCompleted) {
            DaySpaceTheme.colors.surfaceSubtle.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 0.75.dp,
                color = if (mission.isCompleted) {
                    successColor.copy(alpha = 0.28f)
                } else {
                    DaySpaceTheme.colors.divider
                },
                shape = RoundedCornerShape(14.dp)
            )
            .clip(RoundedCornerShape(14.dp))
            .bouncyPress(pressedScale = 0.97f)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (mission.isCompleted) {
                            successColor.copy(alpha = 0.14f)
                        } else {
                            primaryColor.copy(alpha = 0.10f)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (mission.isCompleted) Icons.Filled.Check else icon,
                    contentDescription = null,
                    tint = if (mission.isCompleted) successColor else primaryColor,
                    modifier = Modifier.size(19.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mission.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (mission.isCompleted) DaySpaceTheme.colors.textSecondary else DaySpaceTheme.colors.textPrimary,
                    textDecoration = if (mission.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = mission.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = DaySpaceTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (mission.isCompleted) {
                    successColor.copy(alpha = 0.14f)
                } else {
                    primaryColor
                }
            ) {
                Text(
                    text = mission.actionLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (mission.isCompleted) successColor else MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

/**
 * Clean 4-point diamond sparkle glyph rendered directly on Canvas.
 */
@Composable
fun FourPointSparkleGlyph(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = minOf(cx, cy)
        val inner = r * 0.28f
        val path = Path().apply {
            moveTo(cx, cy - r)
            quadraticTo(cx + inner * 0.45f, cy - inner * 0.45f, cx + r, cy)
            quadraticTo(cx + inner * 0.45f, cy + inner * 0.45f, cx, cy + r)
            quadraticTo(cx - inner * 0.45f, cy + inner * 0.45f, cx - r, cy)
            quadraticTo(cx - inner * 0.45f, cy - inner * 0.45f, cx, cy - r)
            close()
        }
        drawPath(path = path, color = color)
    }
}
