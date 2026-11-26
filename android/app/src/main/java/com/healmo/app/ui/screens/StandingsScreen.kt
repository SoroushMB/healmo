package com.healmo.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.healmo.app.data.AssetKind
import com.healmo.app.data.HealmoConstants
import com.healmo.app.data.Standing
import com.healmo.app.data.resolveDrawableRes
import com.healmo.app.rust.HealmoRustBridge
import com.healmo.app.ui.HealmoUiState
import com.healmo.app.ui.HealmoViewModel
import com.healmo.app.ui.theme.HealmoTheme

@Composable
fun StandingsScreen(
    state: HealmoUiState,
    viewModel: HealmoViewModel,
    onBack: () -> Unit,
) {
    val colors = HealmoTheme.colors

    LaunchedEffect(Unit) {
        viewModel.loadStandings()
    }

    val topThree = state.standings.take(3)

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
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onBack),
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
                        Column {
                            Text("رده‌بندی", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                            Text("جدول امتیازات فصل پاییز هیلمو", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = colors.limeSoftBg,
                        border = BorderStroke(1.dp, colors.limeSoftBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, null, tint = colors.limeAccentText, modifier = Modifier.size(14.dp))
                            Text(
                                text = "${HealmoRustBridge.toPersian(state.standings.size)} بازیکن",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.limeAccentText,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HealmoConstants.STANDING_SPORTS.forEach { sp ->
                        val active = state.standingsSport == sp
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { viewModel.setStandingsSport(sp) },
                            shape = CircleShape,
                            color = if (active) colors.lime else colors.surface,
                            border = BorderStroke(1.dp, if (active) colors.lime else colors.border),
                        ) {
                            Text(
                                text = sp,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) colors.onLime else colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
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
            if (!state.standingsLoading && topThree.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        topThree.forEachIndexed { idx, player ->
                            val isFirst = idx == 0
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(18.dp),
                                color = if (player.isCurrentUser) colors.limeSoftBg else colors.surface,
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        player.isCurrentUser -> colors.limeAccentText
                                        isFirst -> Color(0xFFF59E0B)
                                        else -> colors.border
                                    },
                                ),
                                shadowElevation = if (colors.isDark) 0.dp else 2.dp,
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (isFirst) Icons.Rounded.EmojiEvents else Icons.Rounded.WorkspacePremium,
                                            contentDescription = null,
                                            tint = if (isFirst) Color(0xFFF59E0B) else colors.limeAccentText,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "رتبه ${HealmoRustBridge.toPersian(player.rank)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textPrimary,
                                        )
                                    }

                                    if (player.avatarUrl.isNotBlank()) {
                                        Image(
                                            painter = painterResource(resolveDrawableRes(player.avatarUrl, AssetKind.AVATAR)),
                                            contentDescription = player.playerName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(CircleShape)
                                                .border(
                                                    2.dp,
                                                    if (player.isCurrentUser) colors.lime else if (isFirst) Color(0xFFF59E0B) else colors.border,
                                                    CircleShape,
                                                ),
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(CircleShape)
                                                .background(colors.surfaceSubtle)
                                                .border(2.dp, if (isFirst) Color(0xFFF59E0B) else colors.border, CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = player.playerName.take(1),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = colors.textPrimary,
                                            )
                                        }
                                    }

                                    Text(
                                        text = player.playerName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${HealmoRustBridge.toPersian(player.points)} امتیاز",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (colors.isDark) colors.lime else colors.cobalt,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (state.standings.isEmpty() && !state.standingsLoading) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.border),
                    ) {
                        Text(
                            text = "بازیکنی در این رشته ثبت نشده است.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(24.dp),
                        )
                    }
                }
            } else {
                items(state.standings, key = { it.id }) { row ->
                    StandingRowCard(row = row)
                }
            }
        }
    }
}

@Composable
private fun StandingRowCard(row: Standing) {
    val colors = HealmoTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = if (row.isCurrentUser) colors.limeSoftBg else colors.surface,
        border = BorderStroke(1.dp, if (row.isCurrentUser) colors.limeAccentText else colors.border),
        shadowElevation = if (colors.isDark) 0.dp else 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                row.rank == 1 -> Color(0xFFF59E0B)
                                row.isCurrentUser -> colors.lime
                                else -> colors.surfaceSubtle
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = HealmoRustBridge.toPersian(row.rank),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (row.rank == 1 || row.isCurrentUser) Color(0xFF0B0C0E) else colors.textPrimary,
                    )
                }

                if (row.avatarUrl.isNotBlank()) {
                    Image(
                        painter = painterResource(resolveDrawableRes(row.avatarUrl, AssetKind.AVATAR)),
                        contentDescription = row.playerName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceSubtle),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(row.playerName.take(1), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = row.playerName,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (row.isCurrentUser) {
                            Surface(shape = CircleShape, color = colors.lime) {
                                Text(
                                    text = "شما",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onLime,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = "${row.sport} • ${row.city}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = HealmoRustBridge.toPersian(row.points),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (colors.isDark) colors.lime else colors.cobalt,
                )
                Text(
                    text = "${HealmoRustBridge.toPersian(row.wins)} برد (${HealmoRustBridge.toPersian(row.winRate)}٪)",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                )
            }
        }
    }
}
