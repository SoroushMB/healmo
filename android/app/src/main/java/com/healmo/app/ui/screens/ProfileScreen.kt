package com.healmo.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.healmo.app.R
import com.healmo.app.data.AssetKind
import com.healmo.app.data.HealmoConstants
import com.healmo.app.data.resolveBadgeDrawable
import com.healmo.app.data.resolveDrawableRes
import com.healmo.app.rust.HealmoRustBridge
import com.healmo.app.ui.HealmoUiState
import com.healmo.app.ui.HealmoViewModel
import com.healmo.app.ui.ToastTone
import com.healmo.app.ui.components.copyTextToClipboard
import com.healmo.app.ui.theme.HealmoTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    state: HealmoUiState,
    viewModel: HealmoViewModel,
) {
    val colors = HealmoTheme.colors
    val context = LocalContext.current
    val profile = state.profileData
    val user = profile?.user ?: state.user
    val stats = profile?.stats
    val topBadges = (profile?.badges.orEmpty()).take(3)

    var editSheetOpen by remember { mutableStateOf(false) }
    var editName by remember { mutableStateOf("") }
    var editCity by remember { mutableStateOf("") }
    var editBio by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState()),
    ) {
        // Twilight Skyline Hero Banner (matching Right Screen in Layout.png)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp),
        ) {
            Image(
                painter = painterResource(resolveDrawableRes(user?.bannerUrl, AssetKind.BANNER)),
                contentDescription = "پس‌زمینه پروفایل هیلمو",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0x70090B2A),
                                Color.Transparent,
                                colors.background,
                            ),
                        ),
                    ),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { viewModel.logout() },
                    shape = CircleShape,
                    color = Color(0xAA0B0C0E),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Text("خروج", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
            }
        }

        // Overlapping Centered Circular Avatar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-48).dp),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(resolveDrawableRes(user?.avatarUrl, AssetKind.AVATAR)),
                contentDescription = user?.fullName ?: "پروفایل کاربر",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(98.dp)
                    .clip(CircleShape)
                    .border(5.dp, colors.background, CircleShape),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-34).dp)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = user?.fullName?.ifBlank { null } ?: "آرمان کاظمی",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary,
                )
                val email = user?.email.orEmpty()
                if (email.isNotBlank()) {
                    Text(
                        text = email,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.LocationOn, null, tint = colors.textMuted, modifier = Modifier.size(14.dp))
                    Text(
                        text = user?.city?.ifBlank { null } ?: "تهران، سعادت‌آباد",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                val bio = user?.bio.orEmpty()
                if (bio.isNotBlank()) {
                    Text(
                        text = bio,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                    )
                }
            }

            // Dual Pill CTA Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        editName = user?.fullName ?: ""
                        editCity = user?.city ?: HealmoConstants.CITY_OPTIONS.first()
                        editBio = user?.bio ?: ""
                        editSheetOpen = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.lime, contentColor = colors.onLime),
                ) {
                    Text("ویرایش پروفایل", style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = {
                        val m = stats?.matchesPlayed ?: 18
                        val h = stats?.hoursOnCourt ?: 27
                        val o = stats?.onTimeRate ?: 92
                        val n = stats?.noShowRate ?: 1
                        val summary = """
                            آمار فصل من در هیلمو (${user?.fullName ?: "آرمان کاظمی"}، ${user?.city ?: "تهران"}):
                            • بازی‌های انجام‌شده: ${HealmoRustBridge.toPersian(m)}
                            • زمان حضور در زمین: ${HealmoRustBridge.toPersian(h)} ساعت
                            • حضور به‌موقع: ${HealmoRustBridge.toPersian(o)}٪
                            • نرخ عدم حضور: ${HealmoRustBridge.toPersian(n)}٪
                        """.trimIndent()
                        copyTextToClipboard(context, "آمار هیلمو", summary)
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, summary)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "اشتراک‌گذاری آمار هیلمو"))
                        viewModel.showToast("خلاصه آمار کپی و آماده اشتراک‌گذاری شد!", ToastTone.SUCCESS)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, colors.border),
                ) {
                    Icon(Icons.Rounded.Share, null, tint = colors.limeAccentText, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("اشتراک‌گذاری آمار", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                }
            }

            // Theme Switcher & Preferences Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border),
                shadowElevation = if (colors.isDark) 0.dp else 2.dp,
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text("پوسته ظاهری برنامه", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text("پیش‌فرض روشن با امکان تغییر به تیره", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surfaceSubtle,
                            border = BorderStroke(1.dp, colors.border),
                        ) {
                            Row(modifier = Modifier.padding(3.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { viewModel.setDarkMode(false) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (!state.isDarkMode) colors.surface else Color.Transparent,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(Icons.Rounded.LightMode, null, tint = Color(0xFFF59E0B), modifier = Modifier.size(14.dp))
                                        Text("روشن", style = MaterialTheme.typography.labelSmall, color = colors.textPrimary)
                                    }
                                }
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { viewModel.setDarkMode(true) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (state.isDarkMode) Color(0xFF1F2430) else Color.Transparent,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(Icons.Rounded.DarkMode, null, tint = colors.lime, modifier = Modifier.size(14.dp))
                                        Text(
                                            "تیره",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (state.isDarkMode) colors.lime else colors.textSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.openResurveyFromProfile() },
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, colors.border),
                        ) {
                            Icon(Icons.Rounded.Tune, null, tint = colors.cobalt, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("تنظیم نظرسنجی علایق", style = MaterialTheme.typography.labelSmall, color = colors.textPrimary)
                        }

                        OutlinedButton(
                            onClick = { viewModel.logout() },
                            modifier = Modifier.height(40.dp),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, colors.dangerBorder),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = colors.dangerText, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("خروج", style = MaterialTheme.typography.labelSmall, color = colors.dangerText)
                        }
                    }
                }
            }

            // 2x2 «خلاصه فصل» Bento Stat Grid
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "خلاصه فصل",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SeasonStatCard(
                        icon = Icons.Rounded.EmojiEvents,
                        value = HealmoRustBridge.toPersian(stats?.matchesPlayed ?: 18),
                        label = "بازی‌های انجام‌شده",
                        modifier = Modifier.weight(1f),
                    )
                    SeasonStatCard(
                        icon = Icons.Rounded.HourglassBottom,
                        value = "${HealmoRustBridge.toPersian(stats?.hoursOnCourt ?: 27)} ساعت",
                        label = "زمان حضور در زمین",
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SeasonStatCard(
                        icon = Icons.Rounded.Schedule,
                        value = "${HealmoRustBridge.toPersian(stats?.onTimeRate ?: 92)}٪",
                        label = "حضور به‌موقع",
                        modifier = Modifier.weight(1f),
                    )
                    SeasonStatCard(
                        icon = Icons.Rounded.EventBusy,
                        value = "${HealmoRustBridge.toPersian(stats?.noShowRate ?: 1)}٪",
                        label = "نرخ عدم حضور",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // «نشان‌ها» 3-Column Showcase
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("نشان‌ها", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    Text(
                        text = "مشاهده همه",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (colors.isDark) colors.lime else colors.cobalt,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { viewModel.openBadgesSheet() }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    topBadges.forEach { badge ->
                        val artRes = resolveBadgeDrawable(badge.slug)
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { viewModel.openBadgesSheet() },
                            shape = RoundedCornerShape(18.dp),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border),
                            shadowElevation = if (colors.isDark) 0.dp else 2.dp,
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (artRes != null) {
                                    Image(
                                        painter = painterResource(artRes),
                                        contentDescription = badge.title,
                                        modifier = Modifier.size(56.dp),
                                    )
                                } else {
                                    Icon(
                                        Icons.Rounded.WorkspacePremium,
                                        null,
                                        tint = colors.limeAccentText,
                                        modifier = Modifier.size(40.dp),
                                    )
                                }
                                Text(
                                    text = HealmoRustBridge.toPersian(badge.title),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Edit Profile ModalBottomSheet
    if (editSheetOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { editSheetOpen = false },
            sheetState = sheetState,
            containerColor = colors.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("ویرایش پروفایل", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    IconButton(onClick = { editSheetOpen = false }) {
                        Icon(Icons.Rounded.Close, "بستن", tint = colors.textMuted)
                    }
                }

                if (!state.profileEditError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.dangerBg,
                        border = BorderStroke(1.dp, colors.dangerBorder),
                    ) {
                        Text(
                            text = state.profileEditError,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.dangerText,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                OutlinedTextField(
                    value = editName,
                    onValueChange = { editName = it },
                    label = { Text("نام و نام خانوادگی") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                )

                Text("شهر و محله", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HealmoConstants.CITY_OPTIONS.forEach { c ->
                        val active = editCity == c
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { editCity = c },
                            shape = CircleShape,
                            color = if (active) colors.limeSoftBg else colors.surfaceInput,
                            border = BorderStroke(1.dp, if (active) colors.limeAccentText else colors.border),
                        ) {
                            Text(
                                text = c,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) colors.limeAccentText else colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = editBio,
                    onValueChange = { editBio = it },
                    label = { Text("معرفی کوتاه") },
                    minLines = 3,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                )

                Button(
                    onClick = {
                        viewModel.updateProfile(editName, editCity, editBio) {
                            editSheetOpen = false
                        }
                    },
                    enabled = !state.profileSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.lime, contentColor = colors.onLime),
                ) {
                    Text(
                        text = if (state.profileSaving) "در حال ذخیره..." else "ذخیره تغییرات",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }

    // All Badges ModalBottomSheet
    if (state.badgesSheetOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { viewModel.closeBadgesSheet() },
            sheetState = sheetState,
            containerColor = colors.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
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
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(colors.limeSoftBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = colors.limeAccentText)
                        }
                        Column {
                            Text("نشان‌های هیلمو", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                            Text(
                                text = "${HealmoRustBridge.toPersian(state.badgesEarnedCount)} از ${HealmoRustBridge.toPersian(state.badgesTotalCount)} نشان کسب شده",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted,
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.closeBadgesSheet() }) {
                        Icon(Icons.Rounded.Close, "بستن", tint = colors.textMuted)
                    }
                }

                state.allBadges.forEach { badge ->
                    val artRes = resolveBadgeDrawable(badge.slug)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (badge.earned) 1f else 0.72f),
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surfaceInput,
                        border = BorderStroke(1.dp, if (badge.earned) colors.limeSoftBorder else colors.border),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.surface),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (artRes != null) {
                                    Image(
                                        painter = painterResource(artRes),
                                        contentDescription = badge.title,
                                        modifier = Modifier
                                            .size(42.dp)
                                            .alpha(if (badge.earned) 1f else 0.45f),
                                    )
                                } else {
                                    Icon(Icons.Rounded.WorkspacePremium, null, tint = colors.limeAccentText)
                                }
                            }

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = HealmoRustBridge.toPersian(badge.title),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.textPrimary,
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = if (badge.earned) colors.limeSoftBg else colors.surfaceSubtle,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (badge.earned) Icons.Rounded.Check else Icons.Rounded.Lock,
                                                contentDescription = null,
                                                tint = if (badge.earned) colors.limeAccentText else colors.textMuted,
                                                modifier = Modifier.size(12.dp),
                                            )
                                            Text(
                                                text = if (badge.earned) "کسب‌شده" else "قفل",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (badge.earned) colors.limeAccentText else colors.textMuted,
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = HealmoRustBridge.toPersian(badge.description),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                )
                                Text(
                                    text = if (badge.earned && !badge.earnedAt.isNullOrBlank()) {
                                        "تاریخ دریافت: ${HealmoRustBridge.toPersian(badge.earnedAt)}"
                                    } else {
                                        "شرط دریافت: ${HealmoRustBridge.toPersian(badge.requirement)}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeasonStatCard(
    icon: ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    val colors = HealmoTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = if (colors.isDark) 0.dp else 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.limeSoftBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = colors.limeAccentText, modifier = Modifier.size(18.dp))
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
            )
        }
    }
}
