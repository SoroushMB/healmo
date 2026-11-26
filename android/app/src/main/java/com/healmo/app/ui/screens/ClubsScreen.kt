package com.healmo.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.healmo.app.data.AssetKind
import com.healmo.app.data.Club
import com.healmo.app.data.HealmoConstants
import com.healmo.app.data.resolveDrawableRes
import com.healmo.app.rust.HealmoRustBridge
import com.healmo.app.ui.HealmoUiState
import com.healmo.app.ui.HealmoViewModel
import com.healmo.app.ui.theme.HealmoTheme
import com.healmo.app.ui.theme.PeydaFontFamily

@Composable
fun ClubsScreen(
    state: HealmoUiState,
    viewModel: HealmoViewModel,
    onBack: () -> Unit,
) {
    val colors = HealmoTheme.colors

    LaunchedEffect(Unit) {
        viewModel.loadClubs()
    }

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
                            Text("باشگاه‌ها", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                            Text("گروه‌های ورزشی هفتگی و حلقه‌های تمرینی", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.border),
                    ) {
                        Text(
                            text = "${HealmoRustBridge.toPersian(state.clubs.size)} باشگاه",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        )
                    }
                }

                // Search
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = CircleShape,
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Search, null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (state.clubsQuery.isEmpty()) {
                                Text(
                                    text = "جست‌وجوی باشگاه، محله یا رشته...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted,
                                )
                            }
                            BasicTextField(
                                value = state.clubsQuery,
                                onValueChange = { viewModel.setClubsFilter(query = it) },
                                singleLine = true,
                                cursorBrush = SolidColor(colors.cobalt),
                                textStyle = TextStyle(
                                    fontFamily = PeydaFontFamily,
                                    fontSize = 13.sp,
                                    color = colors.textPrimary,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (state.clubsQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { viewModel.setClubsFilter(query = "") },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(Icons.Rounded.Close, "پاک کردن", tint = colors.textMuted, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HealmoConstants.CLUB_SPORTS.forEach { sp ->
                        val active = state.clubsSport == sp
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { viewModel.setClubsFilter(sport = sp) },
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.clubs.isEmpty() && !state.clubsLoading) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.border),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("باشگاهی با این مشخصات پیدا نشد", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Button(
                                onClick = { viewModel.setClubsFilter(query = "", sport = "همه") },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = colors.lime, contentColor = colors.onLime),
                            ) {
                                Text("نمایش همه باشگاه‌ها", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            } else {
                items(state.clubs, key = { it.id }) { club ->
                    ClubCard(
                        club = club,
                        toggling = state.togglingClubId == club.id,
                        onToggleJoin = { viewModel.toggleJoinClub(club) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ClubCard(
    club: Club,
    toggling: Boolean,
    onToggleJoin: () -> Unit,
) {
    val colors = HealmoTheme.colors
    val imgRes = resolveDrawableRes(club.imageUrl, AssetKind.ACTIVITY, club.sport)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = if (colors.isDark) 0.dp else 3.dp,
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp),
            ) {
                Image(
                    painter = painterResource(imgRes),
                    contentDescription = club.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.2f),
                                    Color.Black.copy(alpha = 0.72f),
                                ),
                            ),
                        ),
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(shape = CircleShape, color = Color(0xCC0B0C0E)) {
                        Text(
                            text = club.sport,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Surface(shape = CircleShape, color = Color(0xAA0B0C0E)) {
                        Text(
                            text = club.levelLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFE2E8F0),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                    shape = CircleShape,
                    color = Color(0xCC0B0C0E),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(Icons.Rounded.Groups, null, tint = colors.lime, modifier = Modifier.size(14.dp))
                        Text(
                            text = "${HealmoRustBridge.toPersian(club.membersCount)} عضو",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(club.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Text(club.description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.LocationOn, null, tint = colors.limeAccentText, modifier = Modifier.size(15.dp))
                    Text(club.city, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.CalendarMonth, null, tint = colors.limeAccentText, modifier = Modifier.size(15.dp))
                    Text(HealmoRustBridge.toPersian(club.scheduleLabel), style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                }

                HorizontalDivider(color = colors.border)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(enabled = !toggling, onClick = onToggleJoin),
                        shape = CircleShape,
                        color = if (club.isJoined) colors.limeSoftBg else colors.lime,
                        border = if (club.isJoined) BorderStroke(1.dp, colors.limeSoftBorder) else null,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (toggling) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = colors.onLime)
                            } else if (club.isJoined) {
                                Icon(Icons.Rounded.Check, null, tint = colors.limeAccentText, modifier = Modifier.size(15.dp))
                                Text("عضو هستید", style = MaterialTheme.typography.labelMedium, color = colors.limeAccentText)
                            } else {
                                Text("عضویت در باشگاه", style = MaterialTheme.typography.labelMedium, color = colors.onLime)
                            }
                        }
                    }
                }
            }
        }
    }
}
