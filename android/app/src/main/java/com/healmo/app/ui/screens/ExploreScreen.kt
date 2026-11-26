package com.healmo.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.healmo.app.data.AssetKind
import com.healmo.app.data.HealmoConstants
import com.healmo.app.data.Venue
import com.healmo.app.data.resolveDrawableRes
import com.healmo.app.rust.HealmoRustBridge
import com.healmo.app.ui.ExploreMode
import com.healmo.app.ui.HealmoUiState
import com.healmo.app.ui.HealmoViewModel
import com.healmo.app.ui.components.ActivityCard
import com.healmo.app.ui.components.SportBadgeInline
import com.healmo.app.ui.theme.HealmoTheme
import com.healmo.app.ui.theme.PeydaFontFamily

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
    state: HealmoUiState,
    viewModel: HealmoViewModel,
    onBackHome: () -> Unit,
) {
    val colors = HealmoTheme.colors
    var modeMenuOpen by remember { mutableStateOf(false) }
    var filterSheetOpen by remember { mutableStateOf(false) }
    var sortSheetOpen by remember { mutableStateOf(false) }

    val hasActiveFilters = state.exploreSportFilter != "همه" || state.exploreCityFilter != "همه"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sticky Header
            Surface(
                color = colors.background,
                tonalElevation = 0.dp,
            ) {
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
                                        contentDescription = "بازگشت به خانه",
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Text(
                                text = "جست‌وجو",
                                style = MaterialTheme.typography.headlineSmall,
                                color = colors.textPrimary,
                            )
                        }

                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { viewModel.setCityPickerOpen(true) },
                            shape = CircleShape,
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.limeSoftBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = colors.limeAccentText,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = state.activeCity,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    }

                    // Search Pill + Embedded Mode Switcher (مجموعه‌ها / فعالیت‌ها)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = CircleShape,
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.border),
                        shadowElevation = if (colors.isDark) 0.dp else 2.dp,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 14.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(18.dp),
                            )
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (state.exploreQuery.isEmpty()) {
                                    Text(
                                        text = if (state.exploreMode == ExploreMode.VENUES) {
                                            "جست‌وجوی مجموعه یا ورزش..."
                                        } else {
                                            "جست‌وجوی رویداد، ورزش یا محله..."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                BasicTextField(
                                    value = state.exploreQuery,
                                    onValueChange = { viewModel.setExploreQuery(it) },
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

                            if (state.exploreQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { viewModel.setExploreQuery("") },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(Icons.Rounded.Close, "پاک کردن", tint = colors.textMuted, modifier = Modifier.size(16.dp))
                                }
                            }

                            Box {
                                Surface(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { modeMenuOpen = true },
                                    shape = CircleShape,
                                    color = if (colors.isDark) Color.White else colors.textPrimary,
                                    shadowElevation = 2.dp,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = if (state.exploreMode == ExploreMode.VENUES) "مجموعه‌ها" else "فعالیت‌ها",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (colors.isDark) Color(0xFF0B0C0E) else Color.White,
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = null,
                                            tint = if (colors.isDark) Color(0xFF0B0C0E) else Color.White,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = modeMenuOpen,
                                    onDismissRequest = { modeMenuOpen = false },
                                    containerColor = colors.surfaceElevated,
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("مجموعه‌ها", color = colors.textPrimary) },
                                        trailingIcon = {
                                            if (state.exploreMode == ExploreMode.VENUES) {
                                                Icon(Icons.Rounded.Check, null, tint = colors.limeAccentText)
                                            }
                                        },
                                        onClick = {
                                            modeMenuOpen = false
                                            viewModel.setExploreMode(ExploreMode.VENUES)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("فعالیت‌ها", color = colors.textPrimary) },
                                        trailingIcon = {
                                            if (state.exploreMode == ExploreMode.ACTIVITIES) {
                                                Icon(Icons.Rounded.Check, null, tint = colors.limeAccentText)
                                            }
                                        },
                                        onClick = {
                                            modeMenuOpen = false
                                            viewModel.setExploreMode(ExploreMode.ACTIVITIES)
                                        },
                                    )
                                }
                            }
                        }
                    }

                    if (hasActiveFilters) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (state.exploreSportFilter != "همه") {
                                Surface(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            viewModel.setExploreFilters("همه", state.exploreCityFilter)
                                        },
                                    shape = CircleShape,
                                    color = colors.limeSoftBg,
                                    border = BorderStroke(1.dp, colors.limeSoftBorder),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = "ورزش: ${state.exploreSportFilter}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.limeAccentText,
                                        )
                                        Icon(Icons.Rounded.Close, null, tint = colors.limeAccentText, modifier = Modifier.size(13.dp))
                                    }
                                }
                            }
                            if (state.exploreCityFilter != "همه") {
                                Surface(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            viewModel.setExploreFilters(state.exploreSportFilter, "همه")
                                        },
                                    shape = CircleShape,
                                    color = colors.limeSoftBg,
                                    border = BorderStroke(1.dp, colors.limeSoftBorder),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = "محدوده: ${state.exploreCityFilter}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.limeAccentText,
                                        )
                                        Icon(Icons.Rounded.Close, null, tint = colors.limeAccentText, modifier = Modifier.size(13.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = colors.border)

            // Main Scrollable Content
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 14.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (state.exploreMode == ExploreMode.VENUES) {
                    if (state.featuredVenues.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "مجموعه‌های ویژه",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    items(state.featuredVenues, key = { it.id }) { venue ->
                                        FeaturedVenueCard(
                                            venue = venue,
                                            onClick = { viewModel.openVenueBooking(venue) },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "نمایش ${HealmoRustBridge.toPersian(state.venues.size)} مجموعه در نزدیکی شما",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }

                    if (state.venues.isEmpty() && !state.exploreLoading) {
                        item {
                            EmptyFilterCard(
                                title = "مجموعه‌ای با این فیلترها پیدا نشد",
                                subtitle = "عبارت جست‌وجو یا فیلتر ورزش و محله را تغییر دهید.",
                                actionLabel = "پاک کردن فیلترها",
                                onAction = {
                                    viewModel.setExploreQuery("")
                                    viewModel.setExploreFilters("همه", "همه")
                                },
                            )
                        }
                    } else {
                        items(state.venues, key = { it.id }) { venue ->
                            VenueListCard(
                                venue = venue,
                                onClick = { viewModel.openVenueBooking(venue) },
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }
                } else {
                    // Activities Mode
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "${HealmoRustBridge.toPersian(state.activities.size)} رویداد ورزشی فعال",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                )
                                Surface(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { viewModel.setHostSheetOpen(true) },
                                    shape = CircleShape,
                                    color = colors.lime,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(Icons.Rounded.Add, null, tint = colors.onLime, modifier = Modifier.size(16.dp))
                                        Text("میزبانی رویداد", style = MaterialTheme.typography.labelSmall, color = colors.onLime)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                HealmoConstants.SPORT_FILTER_OPTIONS.take(7).forEach { sp ->
                                    val selected = state.exploreSportFilter == sp
                                    Surface(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { viewModel.setExploreFilters(sp, state.exploreCityFilter) },
                                        shape = CircleShape,
                                        color = if (selected) colors.lime else colors.surface,
                                        border = BorderStroke(1.dp, if (selected) colors.lime else colors.border),
                                    ) {
                                        Text(
                                            text = sp,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) colors.onLime else colors.textSecondary,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (state.activities.isEmpty() && !state.exploreLoading) {
                        item {
                            EmptyFilterCard(
                                title = "رویدادی مطابق جست‌وجوی شما یافت نشد",
                                subtitle = "می‌توانید فیلترها را تغییر دهید یا خودتان میزبان باشید.",
                                actionLabel = "خودتان میزبان شوید",
                                onAction = { viewModel.setHostSheetOpen(true) },
                            )
                        }
                    } else {
                        items(state.activities, key = { it.id }) { activity ->
                            ActivityCard(
                                activity = activity,
                                onToggleJoin = { viewModel.toggleJoinActivity(activity) },
                                joining = state.joiningActivityId == activity.id,
                                isCarousel = false,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }
                }
            }
        }

        // Sticky Floating Filter & Sort Pills (matching Layout.png)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { filterSheetOpen = true },
                shape = CircleShape,
                color = colors.lime,
                shadowElevation = 8.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.Tune, null, tint = colors.onLime, modifier = Modifier.size(16.dp))
                    Text("فیلتر", style = MaterialTheme.typography.labelLarge, color = colors.onLime)
                    if (hasActiveFilters) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(colors.onLime),
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { sortSheetOpen = true },
                shape = CircleShape,
                color = colors.surfaceElevated,
                border = BorderStroke(1.dp, colors.border),
                shadowElevation = 8.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.SwapVert, null, tint = colors.limeAccentText, modifier = Modifier.size(17.dp))
                    Text("مرتب‌سازی", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                }
            }
        }
    }

    // Filter Bottom Sheet
    if (filterSheetOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { filterSheetOpen = false },
            sheetState = sheetState,
            containerColor = colors.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("فیلتر پیشرفته", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    Text(
                        text = "بازنشانی همه",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.limeAccentText,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { viewModel.setExploreFilters("همه", "همه") }
                            .padding(6.dp),
                    )
                }

                Text("رشته ورزشی", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HealmoConstants.SPORT_FILTER_OPTIONS.forEach { sp ->
                        val active = state.exploreSportFilter == sp
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { viewModel.setExploreFilters(sp, state.exploreCityFilter) },
                            shape = CircleShape,
                            color = if (active) colors.lime else colors.surfaceInput,
                            border = BorderStroke(1.dp, if (active) colors.lime else colors.border),
                        ) {
                            Text(
                                text = sp,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) colors.onLime else colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                            )
                        }
                    }
                }

                Text("شهر و محله", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HealmoConstants.VENUE_CITY_CHIPS.forEach { ct ->
                        val active = state.exploreCityFilter == ct
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { viewModel.setExploreFilters(state.exploreSportFilter, ct) },
                            shape = CircleShape,
                            color = if (active) colors.lime else colors.surfaceInput,
                            border = BorderStroke(1.dp, if (active) colors.lime else colors.border),
                        ) {
                            Text(
                                text = ct,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) colors.onLime else colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                            )
                        }
                    }
                }

                Button(
                    onClick = { filterSheetOpen = false },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.lime, contentColor = colors.onLime),
                ) {
                    Text("اعمال فیلتر", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }

    // Sort Bottom Sheet
    if (sortSheetOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { sortSheetOpen = false },
            sheetState = sheetState,
            containerColor = colors.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("مرتب‌سازی نتایج", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                HealmoConstants.VENUE_SORT_OPTIONS.forEach { opt ->
                    val selected = state.exploreSort == opt.key
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                viewModel.setExploreSort(opt.key)
                                sortSheetOpen = false
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) colors.limeSoftBg else colors.surfaceInput,
                        border = BorderStroke(1.dp, if (selected) colors.limeAccentText else colors.border),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(opt.label, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Text(opt.hint, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                            }
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(colors.lime),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Check, null, tint = colors.onLime, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeaturedVenueCard(
    venue: Venue,
    onClick: () -> Unit,
) {
    val colors = HealmoTheme.colors
    val imgRes = resolveDrawableRes(venue.imageUrl, AssetKind.VENUE)
    Surface(
        modifier = Modifier
            .width(190.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = if (colors.isDark) 0.dp else 3.dp,
    ) {
        Column {
            Image(
                painter = painterResource(imgRes),
                contentDescription = venue.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp),
            )
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = venue.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "شروع از",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = HealmoRustBridge.formatCompactTomanLabel(venue.priceFromToman, "/ساعت"),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (colors.isDark) colors.lime else colors.cobalt,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        shape = CircleShape,
                        color = colors.surfaceInput,
                        border = BorderStroke(1.dp, colors.border),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(Icons.Rounded.Star, null, tint = colors.starGold, modifier = Modifier.size(12.dp))
                            Text(
                                text = HealmoRustBridge.toPersianDecimal(venue.rating),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VenueListCard(
    venue: Venue,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HealmoTheme.colors
    val imgRes = resolveDrawableRes(venue.imageUrl, AssetKind.VENUE)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = if (colors.isDark) 0.dp else 3.dp,
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(164.dp),
            ) {
                Image(
                    painter = painterResource(imgRes),
                    contentDescription = venue.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.22f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.65f),
                                ),
                            ),
                        ),
                )

                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                    shape = CircleShape,
                    color = Color(0xCC0B0C0E),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Rounded.Star, null, tint = colors.starGold, modifier = Modifier.size(14.dp))
                        Text(
                            text = HealmoRustBridge.toPersianDecimal(venue.rating),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp),
                    shape = CircleShape,
                    color = Color(0xD90B0C0E),
                    border = BorderStroke(1.dp, colors.lime.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = HealmoRustBridge.toPersian(venue.priceLabel),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.lime,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = venue.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Text(
                    text = "${venue.neighborhood} • ${HealmoRustBridge.toPersian(venue.distanceLabel)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
                FlowRow(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    venue.sports.forEach { sport ->
                        SportBadgeInline(sport = sport)
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyFilterCard(
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    val colors = HealmoTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
            Button(
                onClick = onAction,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = colors.lime, contentColor = colors.onLime),
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
