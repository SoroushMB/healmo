package com.healmo.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.healmo.app.R
import com.healmo.app.rust.HealmoRustBridge
import com.healmo.app.ui.ExploreMode
import com.healmo.app.ui.HealmoUiState
import com.healmo.app.ui.HealmoViewModel
import com.healmo.app.ui.ToastTone
import com.healmo.app.ui.components.ActivityCard
import com.healmo.app.ui.components.CustomizedOfferCard
import com.healmo.app.ui.components.copyTextToClipboard
import com.healmo.app.ui.theme.HealmoTheme
import com.healmo.app.ui.theme.PeydaFontFamily

private data class QuickCategoryItem(
    val id: String,
    val label: String,
    val iconRes: Int,
)

@Composable
fun HomeScreen(
    state: HealmoUiState,
    viewModel: HealmoViewModel,
    onNavigateExplore: (ExploreMode, String?) -> Unit,
    onNavigateStandings: () -> Unit,
    onNavigateClubs: () -> Unit,
    onNavigatePerformance: () -> Unit,
    onNavigateNotifications: () -> Unit,
) {
    val colors = HealmoTheme.colors
    val context = LocalContext.current
    var searchTerm by remember { mutableStateOf("") }

    val quickCategories = remember {
        listOf(
            QuickCategoryItem("activities", "فعالیت‌ها", R.drawable.cat_activities),
            QuickCategoryItem("host", "میزبانی", R.drawable.cat_host),
            QuickCategoryItem("venues", "مجموعه‌ها", R.drawable.cat_venues),
            QuickCategoryItem("standings", "رده‌بندی", R.drawable.cat_standings),
            QuickCategoryItem("clubs", "باشگاه‌ها", R.drawable.cat_clubs),
        )
    }

    val displayName = state.homeData?.user?.fullName?.ifBlank { null }
        ?: state.user?.fullName?.ifBlank { null }
        ?: "آرمان کاظمی"
    val featuredActivities = state.homeData?.featuredActivities.orEmpty()
    val quickStats = state.homeData?.quickStats

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState()),
    ) {
        // Illustrated Hero Court Header (matching Left Screen in Layout.png)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(262.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.hero_court),
                contentDescription = "زمین ورزشی شبانه هیلمو",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xCC090B2A),
                                Color(0x330B0C0E),
                                Color(0x880B0C0E),
                            ),
                        ),
                    ),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(colors.lime),
                            )
                            Text(
                                text = "هیلمو",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "صبح بخیر،",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Notifications Bell Pill + Unread Badge
                    Box {
                        Surface(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onNavigateNotifications),
                            shape = CircleShape,
                            color = Color(0xCC101216),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = "اعلان‌ها",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        if (state.unreadCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 3.dp, y = (-3).dp)
                                    .clip(CircleShape)
                                    .background(colors.lime)
                                    .border(1.5.dp, Color(0xFF090B2A), CircleShape)
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = HealmoRustBridge.toPersian(state.unreadCount),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    color = colors.onLime,
                                )
                            }
                        }
                    }

                    // City Picker Pill
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { viewModel.setCityPickerOpen(true) },
                        shape = CircleShape,
                        color = Color(0xCC101216),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = colors.lime,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = state.activeCity,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.75f),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }

        // Overlapping Rounded Sheet
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-26).dp),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = colors.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                // Search Bar Pill
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(50.dp),
                    shape = CircleShape,
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                    shadowElevation = if (colors.isDark) 0.dp else 2.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = colors.textMuted,
                            modifier = Modifier.size(20.dp),
                        )
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (searchTerm.isEmpty()) {
                                Text(
                                    text = "فعالیت بعدی خود را پیدا کنید",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textMuted,
                                )
                            }
                            BasicTextField(
                                value = searchTerm,
                                onValueChange = { searchTerm = it },
                                singleLine = true,
                                cursorBrush = SolidColor(colors.cobalt),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        onNavigateExplore(ExploreMode.ACTIVITIES, searchTerm.trim())
                                    },
                                ),
                                textStyle = TextStyle(
                                    fontFamily = PeydaFontFamily,
                                    fontSize = 14.sp,
                                    color = colors.textPrimary,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        if (searchTerm.isNotBlank()) {
                            Surface(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        onNavigateExplore(ExploreMode.ACTIVITIES, searchTerm.trim())
                                    },
                                shape = CircleShape,
                                color = colors.lime,
                            ) {
                                Text(
                                    text = "جست‌وجو",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onLime,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }

                // 5 Quick-Action Category Tiles
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    quickCategories.forEach { item ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    when (item.id) {
                                        "activities" -> onNavigateExplore(ExploreMode.ACTIVITIES, null)
                                        "host" -> viewModel.setHostSheetOpen(true)
                                        "venues" -> onNavigateExplore(ExploreMode.VENUES, null)
                                        "standings" -> onNavigateStandings()
                                        "clubs" -> onNavigateClubs()
                                    }
                                }
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                modifier = Modifier.size(56.dp),
                                shape = RoundedCornerShape(18.dp),
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.border),
                                shadowElevation = if (colors.isDark) 0.dp else 2.dp,
                            ) {
                                Image(
                                    painter = painterResource(item.iconRes),
                                    contentDescription = item.label,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(7.dp),
                                )
                            }
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }

                // Readiness Summary Teaser Card (Rust Sports-Science Engine)
                ReadinessSummaryTeaserCard(
                    score = state.healthSnapshot.readinessScore,
                    label = state.healthSnapshot.readinessLabel,
                    sleepHours = state.dailyHealth.sleepHours,
                    waterMl = state.dailyHealth.waterMl,
                    steps = state.dailyHealth.steps,
                    onClick = onNavigatePerformance,
                )

                // Personalized Customized Offers Section (Rust + Go /api/offers)
                if (state.customizedOffers.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = colors.limeAccentText,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "پیشنهادهای اختصاصی برای شما",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.textPrimary,
                                )
                            }

                            Text(
                                text = "تنظیم علایق",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (colors.isDark) colors.lime else colors.cobalt,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { viewModel.openResurveyFromProfile() }
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(state.customizedOffers, key = { it.id }) { offer ->
                                CustomizedOfferCard(
                                    offer = offer,
                                    onActionClick = {
                                        val vId = offer.effectiveVenueId
                                        if (vId != null) {
                                            onNavigateExplore(ExploreMode.VENUES, null)
                                            viewModel.openVenueById(vId)
                                        } else {
                                            onNavigateExplore(ExploreMode.ACTIVITIES, offer.sport)
                                        }
                                    },
                                    onCopyPromo = { code ->
                                        copyTextToClipboard(context, "کد تخفیف هیلمو", code)
                                        viewModel.showToast("کد تخفیف $code کپی شد!", ToastTone.SUCCESS)
                                    },
                                )
                            }
                        }
                    }
                }

                // «رویداد پیشِ رو» Section
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "رویداد پیشِ رو",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                        )
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onNavigateExplore(ExploreMode.ACTIVITIES, null) }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "مشاهده همه",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (colors.isDark) colors.lime else colors.cobalt,
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = null,
                                tint = if (colors.isDark) colors.lime else colors.cobalt,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    if (state.homeLoading && featuredActivities.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            repeat(2) {
                                Surface(
                                    modifier = Modifier.size(width = 288.dp, height = 250.dp),
                                    shape = RoundedCornerShape(22.dp),
                                    color = colors.surface,
                                    border = BorderStroke(1.dp, colors.border),
                                ) {}
                            }
                        }
                    } else if (featuredActivities.isEmpty()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(22.dp),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border),
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "هنوز رویدادی در این محدوده ثبت نشده است",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = "می‌توانید شهر را تغییر دهید یا اولین میزبان در این محله باشید.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted,
                                )
                                Button(
                                    onClick = { viewModel.setHostSheetOpen(true) },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.lime,
                                        contentColor = colors.onLime,
                                    ),
                                ) {
                                    Text("میزبانی اولین رویداد", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    } else {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(featuredActivities, key = { it.id }) { activity ->
                                ActivityCard(
                                    activity = activity,
                                    onToggleJoin = { viewModel.toggleJoinActivity(activity) },
                                    joining = state.joiningActivityId == activity.id,
                                    isCarousel = true,
                                )
                            }
                        }
                    }
                }

                // Live Ecosystem Pulse Strip
                if (quickStats != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        PulseStatTile(
                            value = HealmoRustBridge.toPersian(quickStats.upcomingActivities),
                            label = "رویداد فعال",
                            highlight = true,
                            onClick = { onNavigateExplore(ExploreMode.ACTIVITIES, null) },
                            modifier = Modifier.weight(1f),
                        )
                        PulseStatTile(
                            value = HealmoRustBridge.toPersian(quickStats.availableVenues),
                            label = "مجموعه ورزشی",
                            highlight = false,
                            onClick = { onNavigateExplore(ExploreMode.VENUES, null) },
                            modifier = Modifier.weight(1f),
                        )
                        PulseStatTile(
                            value = HealmoRustBridge.toPersian(quickStats.activeClubs),
                            label = "باشگاه فعال",
                            highlight = false,
                            onClick = onNavigateClubs,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PulseStatTile(
    value: String,
    label: String,
    highlight: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HealmoTheme.colors
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = if (colors.isDark) 0.dp else 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = if (highlight) (if (colors.isDark) colors.lime else colors.cobalt) else colors.textPrimary,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ReadinessSummaryTeaserCard(
    score: Int,
    label: String,
    sleepHours: Double,
    waterMl: Int,
    steps: Int,
    onClick: () -> Unit,
) {
    val colors = HealmoTheme.colors
    val ringColor = if (score >= 80) Color(0xFF10B981) else if (score >= 60) colors.cobalt else Color(0xFFF59E0B)
    val trackColor = colors.surfaceSubtle

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.limeSoftBorder.copy(alpha = if (colors.isDark) 0.45f else 0.9f)),
        shadowElevation = if (colors.isDark) 0.dp else 3.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier.size(60.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 6.dp.toPx()
                    drawArc(
                        color = trackColor,
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = 135f,
                        sweepAngle = 270f * (score.coerceIn(0, 100) / 100f),
                        useCenter = false,
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
                Text(
                    text = HealmoRustBridge.toPersian(score),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = colors.textPrimary,
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "آمادگی امروز: $label",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                    )
                }
                Text(
                    text = "خواب ${HealmoRustBridge.toPersianDecimal(sleepHours, 1)}س • آب ${HealmoRustBridge.toPersian(waterMl)} م‌ل • ${HealmoRustBridge.toPersian(steps)} گام",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Surface(
                shape = CircleShape,
                color = colors.lime,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "تحلیل",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.onLime,
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = null,
                        tint = colors.onLime,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}
