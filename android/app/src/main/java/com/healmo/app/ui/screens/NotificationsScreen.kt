package com.healmo.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.healmo.app.data.AppNotification
import com.healmo.app.rust.HealmoRustBridge
import com.healmo.app.ui.HealmoUiState
import com.healmo.app.ui.HealmoViewModel
import com.healmo.app.ui.NotifTab
import com.healmo.app.ui.theme.HealmoTheme

@Composable
fun NotificationsScreen(
    state: HealmoUiState,
    viewModel: HealmoViewModel,
    onBackHome: () -> Unit,
) {
    val colors = HealmoTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Surface(color = colors.background) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onBackHome),
                            shape = CircleShape,
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "بازگشت",
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        Text("اعلان‌ها", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)

                        if (state.unreadCount > 0) {
                            Surface(shape = CircleShape, color = colors.lime) {
                                Text(
                                    text = "${HealmoRustBridge.toPersian(state.unreadCount)} خوانده‌نشده",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.onLime,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                )
                            }
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = colors.surfaceSubtle,
                                border = BorderStroke(1.dp, colors.border),
                            ) {
                                Text(
                                    text = "همه خوانده شد",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(enabled = state.unreadCount > 0 && !state.markingAllRead) {
                                viewModel.markAllNotificationsRead()
                            },
                        shape = CircleShape,
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.border),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                Icons.Rounded.DoneAll,
                                null,
                                tint = if (state.unreadCount > 0) colors.limeAccentText else colors.textMuted,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "خواندن همه",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state.unreadCount > 0) colors.limeAccentText else colors.textMuted,
                            )
                        }
                    }
                }

                // Tabs
                Surface(
                    shape = CircleShape,
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val allSelected = state.notifTab == NotifTab.ALL
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .clickable { viewModel.setNotifTab(NotifTab.ALL) },
                            shape = CircleShape,
                            color = if (allSelected) colors.lime else Color.Transparent,
                        ) {
                            Text(
                                text = "همه",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (allSelected) colors.onLime else colors.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .clickable { viewModel.setNotifTab(NotifTab.UNREAD) },
                            shape = CircleShape,
                            color = if (!allSelected) colors.lime else Color.Transparent,
                        ) {
                            Text(
                                text = "خوانده‌نشده (${HealmoRustBridge.toPersian(state.unreadCount)})",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (!allSelected) colors.onLime else colors.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = colors.border)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (state.notifications.isEmpty() && !state.notificationsLoading) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.border),
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.limeSoftBg),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.DoneAll, null, tint = colors.limeAccentText)
                            }
                            Text(
                                text = "اعلان خوانده‌نشده‌ای باقی نمانده است",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "وقتی در رویدادی شرکت کنید یا رزروی انجام دهید، اعلان جدید اینجا نمایش داده می‌شود.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            } else {
                items(state.notifications, key = { it.id }) { notif ->
                    NotificationCard(
                        notif = notif,
                        onClick = { viewModel.markNotificationRead(notif) },
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(
    notif: AppNotification,
    onClick: () -> Unit,
) {
    val colors = HealmoTheme.colors
    val icon = when (notif.type) {
        "reminder" -> Icons.Rounded.Schedule
        "badge" -> Icons.Rounded.EmojiEvents
        "standing" -> Icons.AutoMirrored.Rounded.TrendingUp
        "club" -> Icons.Rounded.Groups
        "booking" -> Icons.Rounded.CalendarToday
        "venue" -> Icons.Rounded.LocationOn
        "stats" -> Icons.Rounded.AutoAwesome
        "system" -> Icons.Rounded.Shield
        else -> Icons.Rounded.Notifications
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(
            1.dp,
            if (notif.isRead) colors.border else colors.limeSoftBorder,
        ),
        shadowElevation = if (colors.isDark || notif.isRead) 0.dp else 2.dp,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (notif.isRead) colors.surfaceSubtle else colors.limeSoftBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (notif.isRead) colors.textMuted else colors.limeAccentText,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = notif.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = HealmoRustBridge.toPersian(notif.timeLabel),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                        )
                        if (!notif.isRead) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(colors.lime),
                            )
                        }
                    }
                }
                Text(
                    text = HealmoRustBridge.toPersian(notif.message),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }
    }
}
