package com.healmo.app.ui.components

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.webkit.WebView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.SportsBasketball
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.SportsTennis
import androidx.compose.material.icons.rounded.SportsVolleyball
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.healmo.app.R
import com.healmo.app.data.Activity
import com.healmo.app.data.AssetKind
import com.healmo.app.data.CustomizedOffer
import com.healmo.app.data.HealmoConstants
import com.healmo.app.data.Venue
import com.healmo.app.data.resolveDrawableRes
import com.healmo.app.rust.HealmoRustBridge
import com.healmo.app.ui.ToastBanner
import com.healmo.app.ui.ToastTone
import com.healmo.app.ui.theme.HealmoTheme

@Composable
fun HealmoLogoHeader(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val colors = HealmoTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = if (colors.isDark) Color.White else Color.Transparent,
        tonalElevation = 0.dp,
    ) {
        Image(
            painter = painterResource(if (compact) R.drawable.small_logo else R.drawable.full_logo),
            contentDescription = "هیلمو",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .padding(horizontal = if (colors.isDark) 10.dp else 0.dp, vertical = if (colors.isDark) 5.dp else 0.dp)
                .height(if (compact) 28.dp else 34.dp),
        )
    }
}

@Composable
fun ThemeTogglePill(
    isDark: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HealmoTheme.colors
    Surface(
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onToggle),
        shape = CircleShape,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = if (isDark) 0.dp else 2.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                contentDescription = null,
                tint = if (isDark) colors.lime else colors.limeAccentText,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = if (isDark) "حالت روشن" else "حالت تیره",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textPrimary,
            )
        }
    }
}

fun sportIconVector(sport: String): ImageVector {
    val norm = HealmoRustBridge.normalizePersianText(sport)
    return when {
        norm.contains("فوتسال") || norm.contains("فوتبال") -> Icons.Rounded.SportsSoccer
        norm.contains("بسکتبال") -> Icons.Rounded.SportsBasketball
        norm.contains("والیبال") -> Icons.Rounded.SportsVolleyball
        norm.contains("پدل") || norm.contains("تنیس") || norm.contains("بدمینتون") || norm.contains("اسکواش") -> Icons.Rounded.SportsTennis
        norm.contains("یوگا") || norm.contains("تندرستی") || norm.contains("پیلاتس") -> Icons.Rounded.SelfImprovement
        norm.contains("دو") -> Icons.AutoMirrored.Rounded.DirectionsRun
        else -> Icons.Rounded.FitnessCenter
    }
}

@Composable
fun SportBadgeInline(
    sport: String,
    modifier: Modifier = Modifier,
    textColor: Color = HealmoTheme.colors.textSecondary,
) {
    val colors = HealmoTheme.colors
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = sportIconVector(sport),
            contentDescription = null,
            tint = if (colors.isDark) colors.lime else colors.cobalt,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = sport,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun ActivityCard(
    activity: Activity,
    onToggleJoin: () -> Unit,
    joining: Boolean,
    isCarousel: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = HealmoTheme.colors
    val isFull = !activity.isJoined && activity.participantsCount >= activity.maxParticipants
    val imgRes = resolveDrawableRes(activity.imageUrl, AssetKind.ACTIVITY, activity.sport)
    val dotCount = activity.participantsCount.coerceIn(1, 3)
    val avatarColors = listOf(
        Color(0xFF6366F1) to Color.White,
        Color(0xFF10B981) to Color(0xFF0B0C0E),
        Color(0xFFFBBF24) to Color(0xFF0B0C0E),
    )
    val avatarInitials = listOf("آ", "س", "پ")

    Surface(
        modifier = modifier
            .then(if (isCarousel) Modifier.width(288.dp) else Modifier.fillMaxWidth()),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = if (colors.isDark) 0.dp else 3.dp,
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isCarousel) 136.dp else 152.dp)
                    .background(colors.surfaceSubtle),
            ) {
                Image(
                    painter = painterResource(imgRes),
                    contentDescription = activity.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.55f),
                                ),
                            ),
                        ),
                )

                // Top-start badges
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xCC0B0C0E),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    ) {
                        Text(
                            text = activity.sport,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    if (activity.levelLabel.isNotBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xAA0B0C0E),
                        ) {
                            Text(
                                text = activity.levelLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFE2E8F0),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                // Floating White Price Pill (matching Layout.png)
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 6.dp,
                ) {
                    Text(
                        text = HealmoRustBridge.toPersian(activity.priceLabel),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0B0C0E),
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = activity.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = "${HealmoRustBridge.toPersian(activity.dateLabel)} • ${HealmoRustBridge.toPersian(activity.timeLabel)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = activity.venueName,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                HorizontalDivider(color = colors.border, thickness = 1.dp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(modifier = Modifier.width((20 + (dotCount - 1) * 14).dp)) {
                            for (i in 0 until dotCount) {
                                val (bg, fg) = avatarColors[i % avatarColors.size]
                                Box(
                                    modifier = Modifier
                                        .offset(x = (i * 14).dp)
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(bg)
                                        .border(1.5.dp, colors.surface, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = avatarInitials[i],
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = fg,
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.People,
                                contentDescription = null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "${HealmoRustBridge.toPersian(activity.participantsCount)} از ${HealmoRustBridge.toPersian(activity.maxParticipants)} نفر",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(enabled = !joining && !isFull, onClick = onToggleJoin),
                        shape = CircleShape,
                        color = when {
                            activity.isJoined -> colors.limeSoftBg
                            isFull -> colors.surfaceSubtle
                            else -> colors.lime
                        },
                        border = if (activity.isJoined) BorderStroke(1.dp, colors.limeSoftBorder) else null,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (joining) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.onLime,
                                )
                            } else if (activity.isJoined) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = colors.limeAccentText,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "ثبت‌نام شده",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.limeAccentText,
                                )
                            } else if (isFull) {
                                Text(
                                    text = "تکمیل ظرفیت",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textMuted,
                                )
                            } else {
                                Text(
                                    text = "پیوستن",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onLime,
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
fun CustomizedOfferCard(
    offer: CustomizedOffer,
    onActionClick: () -> Unit,
    onCopyPromo: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HealmoTheme.colors
    val imgRes = resolveDrawableRes(offer.imageUrl, AssetKind.VENUE, offer.sport)
    val matchPct = offer.effectiveMatchPercent.coerceIn(60, 99)

    Surface(
        modifier = modifier
            .width(296.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onActionClick),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.limeSoftBorder.copy(alpha = if (colors.isDark) 0.45f else 0.9f)),
        shadowElevation = if (colors.isDark) 0.dp else 3.dp,
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(114.dp),
            ) {
                Image(
                    painter = painterResource(imgRes),
                    contentDescription = offer.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Black.copy(alpha = 0.65f),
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
                    Surface(shape = CircleShape, color = colors.lime) {
                        Text(
                            text = "${HealmoRustBridge.toPersian(matchPct)}٪ تطابق",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.onLime,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                    if (offer.discountPercent > 0) {
                        Surface(shape = CircleShape, color = colors.cobalt) {
                            Text(
                                text = "${HealmoRustBridge.toPersian(offer.discountPercent)}٪ تخفیف",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                if (offer.effectiveBadge.isNotBlank()) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp),
                        shape = CircleShape,
                        color = Color(0xCC0B0C0E),
                    ) {
                        Text(
                            text = offer.effectiveBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(13.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Text(
                    text = HealmoRustBridge.toPersian(offer.title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = HealmoRustBridge.toPersian(offer.effectiveSubtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        if (offer.originalPriceToman > offer.discountedPriceToman && offer.originalPriceToman > 0) {
                            Text(
                                text = HealmoRustBridge.formatTomanLabel(offer.originalPriceToman),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted,
                                textDecoration = TextDecoration.LineThrough,
                            )
                        }
                        Text(
                            text = offer.effectivePriceLabel.ifBlank {
                                HealmoRustBridge.formatTomanLabel(offer.discountedPriceToman)
                            }.let { HealmoRustBridge.toPersian(it) },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (colors.isDark) colors.lime else colors.cobalt,
                        )
                    }

                    if (offer.promoCode.isNotBlank()) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onCopyPromo(offer.promoCode) },
                            shape = RoundedCornerShape(12.dp),
                            color = colors.limeSoftBg,
                            border = BorderStroke(1.dp, colors.limeSoftBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "کپی کد تخفیف",
                                    tint = colors.limeAccentText,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = offer.promoCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.limeAccentText,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CityPickerBottomSheet(
    activeCity: String,
    onSelectCity: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = HealmoTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val options = listOf("همه شهرها") + HealmoConstants.CITY_OPTIONS

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.textPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "انتخاب شهر و محله",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary,
            )
            Text(
                text = "رویدادها و مجموعه‌های ورزشی بر اساس محدوده شما نمایش داده می‌شوند.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
            )
            Spacer(modifier = Modifier.height(6.dp))

            options.forEach { city ->
                val selected = activeCity == city
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectCity(city) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) colors.limeSoftBg else colors.surfaceInput,
                    border = BorderStroke(1.dp, if (selected) colors.limeSoftBorder else colors.border),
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = if (selected) colors.limeAccentText else colors.textMuted,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = city,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) colors.limeAccentText else colors.textPrimary,
                            )
                        }
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(colors.lime),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = colors.onLime,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HostActivityBottomSheet(
    defaultCity: String,
    submitting: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onSubmit: (
        title: String,
        sport: String,
        dateLabel: String,
        timeLabel: String,
        venueName: String,
        city: String,
        priceToman: Int,
        maxParticipants: Int,
        levelLabel: String,
        description: String,
    ) -> Unit,
) {
    val colors = HealmoTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sports = HealmoConstants.SPORT_FILTER_OPTIONS.filter { it != "همه" }

    var title by remember { mutableStateOf("") }
    var sport by remember { mutableStateOf("پدل") }
    var dateLabel by remember { mutableStateOf("پنج‌شنبه ۱۵ آذر") }
    var timeLabel by remember { mutableStateOf("۱۹:۰۰ تا ۲۰:۳۰") }
    var venueName by remember { mutableStateOf("مجموعه پدل و تنیس سعادت‌آباد") }
    var city by remember(defaultCity) {
        mutableStateOf(
            if (defaultCity.isNotBlank() && defaultCity != "همه شهرها") defaultCity else HealmoConstants.CITY_OPTIONS.first(),
        )
    }
    var priceInput by remember { mutableStateOf("250000") }
    var maxInput by remember { mutableStateOf("4") }
    var levelLabel by remember { mutableStateOf("سطح متوسط") }
    var description by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.textPrimary,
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.limeSoftBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = colors.limeAccentText,
                        )
                    }
                    Column {
                        Text(
                            text = "میزبانی فعالیت جدید",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "دورهمی یا مسابقه بسازید تا دیگران بپیوندند",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "بستن", tint = colors.textMuted)
                }
            }

            if (!error.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.dangerBg,
                    border = BorderStroke(1.dp, colors.dangerBorder),
                ) {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.dangerText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("عنوان رویداد") },
                placeholder = { Text("مثلاً: بازی پدل شبانه سعادت‌آباد") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.cobalt,
                    unfocusedBorderColor = colors.border,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary,
                ),
            )

            Text(
                text = "رشته ورزشی",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textSecondary,
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                sports.forEach { item ->
                    val selected = sport == item
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { sport = item },
                        shape = CircleShape,
                        color = if (selected) colors.lime else colors.surfaceInput,
                        border = BorderStroke(1.dp, if (selected) colors.lime else colors.border),
                    ) {
                        Text(
                            text = item,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) colors.onLime else colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = dateLabel,
                    onValueChange = { dateLabel = it },
                    label = { Text("تاریخ") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                )
                OutlinedTextField(
                    value = timeLabel,
                    onValueChange = { timeLabel = it },
                    label = { Text("ساعت") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                )
            }

            OutlinedTextField(
                value = venueName,
                onValueChange = { venueName = it },
                label = { Text("نام مجموعه یا محل برگزاری") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )

            Text(
                text = "شهر و محدوده",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textSecondary,
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HealmoConstants.CITY_OPTIONS.forEach { item ->
                    val selected = city == item
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { city = item },
                        shape = CircleShape,
                        color = if (selected) colors.limeSoftBg else colors.surfaceInput,
                        border = BorderStroke(1.dp, if (selected) colors.limeSoftBorder else colors.border),
                    ) {
                        Text(
                            text = item,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) colors.limeAccentText else colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = priceInput,
                        onValueChange = { priceInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("هزینه هر نفر (تومان)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    )
                    val parsedPrice = priceInput.toIntOrNull() ?: 0
                    Text(
                        text = HealmoRustBridge.formatTomanLabel(parsedPrice),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = maxInput,
                        onValueChange = { maxInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("حداکثر ظرفیت") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    )
                    Text(
                        text = "${HealmoRustBridge.toPersian(maxInput.ifBlank { "4" })} نفر",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp),
                    )
                }
            }

            Text(
                text = "سطح بازی",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textSecondary,
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HealmoConstants.HOST_LEVEL_OPTIONS.forEach { lvl ->
                    val selected = levelLabel == lvl
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { levelLabel = lvl },
                        shape = CircleShape,
                        color = if (selected) colors.lime else colors.surfaceInput,
                        border = BorderStroke(1.dp, if (selected) colors.lime else colors.border),
                    ) {
                        Text(
                            text = lvl,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) colors.onLime else colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("توضیحات تکمیلی (اختیاری)") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )

            Button(
                onClick = {
                    onSubmit(
                        title,
                        sport,
                        dateLabel,
                        timeLabel,
                        venueName,
                        city,
                        priceInput.toIntOrNull() ?: 0,
                        maxInput.toIntOrNull() ?: 4,
                        levelLabel,
                        description,
                    )
                },
                enabled = !submitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.lime,
                    contentColor = colors.onLime,
                ),
            ) {
                Text(
                    text = if (submitting) "در حال ثبت رویداد..." else "ثبت و انتشار رویداد",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VenueBookingBottomSheet(
    venue: Venue,
    selectedDate: String,
    bookedSlots: List<String>,
    selectedSlot: String,
    notes: String,
    loadingSlots: Boolean,
    submitting: Boolean,
    error: String?,
    confirmedMsg: String?,
    onSelectDate: (String) -> Unit,
    onSelectSlot: (String) -> Unit,
    onNotesChanged: (String) -> Unit,
    onSubmitBooking: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = HealmoTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val imgRes = resolveDrawableRes(venue.imageUrl, AssetKind.VENUE)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.textPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 28.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(186.dp),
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
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Black.copy(alpha = 0.72f),
                                ),
                            ),
                        ),
                )

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .clip(CircleShape)
                        .background(Color(0xAA0B0C0E)),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "بستن", tint = Color.White)
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = venue.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = colors.lime,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "${venue.city} • ${HealmoRustBridge.toPersian(venue.distanceLabel)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFE2E8F0),
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color(0xCC0B0C0E),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = colors.starGold,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = HealmoRustBridge.toPersianDecimal(venue.rating),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surfaceInput,
                    border = BorderStroke(1.dp, colors.border),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = venue.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                        HorizontalDivider(color = colors.border)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.LocationOn, null, tint = colors.cobalt, modifier = Modifier.size(15.dp))
                            Text(
                                text = HealmoRustBridge.toPersian(venue.address),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.Schedule, null, tint = colors.cobalt, modifier = Modifier.size(15.dp))
                            Text(
                                text = "ساعات کاری: ${HealmoRustBridge.toPersian(venue.openHours)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                            )
                        }
                    }
                }

                // Sports & facilities chips
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    venue.sports.forEach { sport ->
                        Surface(
                            shape = CircleShape,
                            color = colors.surfaceSubtle,
                            border = BorderStroke(1.dp, colors.border),
                        ) {
                            SportBadgeInline(
                                sport = sport,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                textColor = colors.textPrimary,
                            )
                        }
                    }
                    venue.facilities.forEach { fac ->
                        Surface(
                            shape = CircleShape,
                            color = colors.limeSoftBg,
                            border = BorderStroke(1.dp, colors.limeSoftBorder),
                        ) {
                            Text(
                                text = fac,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.limeAccentText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                // Date Selector
                Text(
                    text = "انتخاب تاریخ رزرو",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HealmoConstants.BOOKING_DATE_OPTIONS.forEach { opt ->
                        val active = selectedDate == opt.value
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectDate(opt.value) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (active) colors.lime else colors.surfaceInput,
                            border = BorderStroke(1.dp, if (active) colors.lime else colors.border),
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = opt.dayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) colors.onLime else colors.textMuted,
                                )
                                Text(
                                    text = opt.shortLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) colors.onLime else colors.textPrimary,
                                )
                            }
                        }
                    }
                }

                // Time Slots
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "سانس‌های موجود (${HealmoRustBridge.toPersian(selectedDate)})",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                    )
                    if (loadingSlots) {
                        Text(
                            text = "در حال بررسی...",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    venue.availableSlots.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            pair.forEach { slot ->
                                val isBooked = bookedSlots.contains(slot)
                                val isSelected = selectedSlot == slot
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(enabled = !isBooked && !loadingSlots) {
                                            onSelectSlot(slot)
                                        },
                                    shape = RoundedCornerShape(14.dp),
                                    color = when {
                                        isBooked -> colors.surfaceSubtle
                                        isSelected -> colors.limeSoftBg
                                        else -> colors.surfaceInput
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            isBooked -> colors.border
                                            isSelected -> colors.limeAccentText
                                            else -> colors.border
                                        },
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = HealmoRustBridge.toPersian(slot),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = when {
                                                isBooked -> colors.textMuted
                                                isSelected -> colors.limeAccentText
                                                else -> colors.textPrimary
                                            },
                                            textDecoration = if (isBooked) TextDecoration.LineThrough else null,
                                        )
                                        Text(
                                            text = when {
                                                isBooked -> "رزرو شده"
                                                isSelected -> "انتخاب شد"
                                                else -> "آزاد"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = when {
                                                isBooked -> colors.textMuted
                                                isSelected -> colors.limeAccentText
                                                else -> colors.textMuted
                                            },
                                        )
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = onNotesChanged,
                    label = { Text("یادداشت رزرو (اختیاری)") },
                    placeholder = { Text("مثلاً: نیاز به اجاره دو عدد راکت") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )

                if (!error.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.dangerBg,
                        border = BorderStroke(1.dp, colors.dangerBorder),
                    ) {
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.dangerText,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                        )
                    }
                }

                if (!confirmedMsg.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.limeSoftBg,
                        border = BorderStroke(1.dp, colors.limeSoftBorder),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = colors.limeAccentText, modifier = Modifier.size(18.dp))
                            Text(
                                text = confirmedMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.limeAccentText,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "هزینه رزرو هر سانس",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                        )
                        Text(
                            text = HealmoRustBridge.formatTomanLabel(venue.priceFromToman),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (colors.isDark) colors.lime else colors.cobalt,
                        )
                    }

                    Button(
                        onClick = onSubmitBooking,
                        enabled = selectedSlot.isNotBlank() && !submitting,
                        modifier = Modifier
                            .width(190.dp)
                            .height(48.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.lime,
                            contentColor = colors.onLime,
                        ),
                    ) {
                        Text(
                            text = if (submitting) "در حال ثبت..." else "ثبت رزرو",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun EmailPreviewDialog(
    email: String,
    html: String,
    devOtp: String?,
    onQuickFill: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = HealmoTheme.colors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(28.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
            shadowElevation = 16.dp,
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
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
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.limeSoftBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.MailOutline, null, tint = colors.limeAccentText, modifier = Modifier.size(18.dp))
                        }
                        Column {
                            Text(
                                text = "پیش‌نمایش ایمیل ارسالی هیلمو",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "گیرنده: $email",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "بستن", tint = colors.textMuted)
                    }
                }

                HorizontalDivider(color = colors.border)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 280.dp, max = 380.dp)
                        .background(colors.surfaceSubtle)
                        .padding(12.dp),
                ) {
                    AndroidView(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(16.dp)),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = false
                                settings.loadsImagesAutomatically = true
                                loadDataWithBaseURL(null, html, "text/html", "utf-8", null)
                            }
                        },
                        update = { webView ->
                            webView.loadDataWithBaseURL(null, html, "text/html", "utf-8", null)
                        },
                    )
                }

                HorizontalDivider(color = colors.border)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!devOtp.isNullOrBlank()) {
                        Button(
                            onClick = onQuickFill,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.lime,
                                contentColor = colors.onLime,
                            ),
                        ) {
                            Text(
                                text = "درج خودکار کد (${HealmoRustBridge.toPersian(devOtp)}) و تایید",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.height(42.dp),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, colors.border),
                    ) {
                        Text(
                            text = "بستن",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary,
                        )
                    }
                }
            }
        }
    }
}

enum class BottomNavRoute(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    HOME("home", "خانه", Icons.Rounded.Home),
    EXPLORE("explore", "کاوش", Icons.Rounded.Explore),
    PERFORMANCE("performance", "تمرین و تحلیل", Icons.Rounded.Insights),
    CARE("care", "پزشک و خرید", Icons.Rounded.MedicalServices),
    PROFILE("profile", "پروفایل", Icons.Rounded.Person),
}

@Composable
fun HealmoBottomBar(
    currentRoute: String?,
    unreadCount: Int,
    cartCount: Int = 0,
    onNavigate: (BottomNavRoute) -> Unit,
) {
    val colors = HealmoTheme.colors
    Surface(
        color = colors.navBarBg,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = if (colors.isDark) 0.dp else 10.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BottomNavRoute.entries.forEach { tab ->
                val selected = currentRoute == tab.route
                val activeTint = if (colors.isDark) colors.lime else colors.cobalt
                val tint = if (selected) activeTint else colors.textMuted

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onNavigate(tab) }
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Box {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = tint,
                            modifier = Modifier.size(23.dp),
                        )
                        val badgeCount = when (tab) {
                            BottomNavRoute.CARE -> cartCount
                            BottomNavRoute.HOME -> unreadCount
                            else -> 0
                        }
                        if (badgeCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 6.dp, y = (-4).dp)
                                    .clip(CircleShape)
                                    .background(colors.lime)
                                    .border(1.5.dp, colors.surface, CircleShape)
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = HealmoRustBridge.toPersian(badgeCount),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    color = colors.onLime,
                                )
                            }
                        }
                    }
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                        color = tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun HealmoToastOverlay(
    toast: ToastBanner?,
    modifier: Modifier = Modifier,
) {
    val colors = HealmoTheme.colors
    AnimatedVisibility(
        visible = toast != null,
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut() + slideOutVertically { -it / 2 },
        modifier = modifier,
    ) {
        if (toast != null) {
            val (bg, fg, border) = when (toast.tone) {
                ToastTone.SUCCESS -> Triple(colors.lime, colors.onLime, colors.lime)
                ToastTone.ERROR -> Triple(colors.dangerBg, colors.dangerText, colors.dangerBorder)
                ToastTone.INFO -> Triple(colors.surfaceElevated, colors.textPrimary, colors.border)
            }
            Surface(
                shape = CircleShape,
                color = bg,
                border = BorderStroke(1.dp, border),
                shadowElevation = 8.dp,
            ) {
                Text(
                    text = HealmoRustBridge.toPersian(toast.message),
                    style = MaterialTheme.typography.labelMedium,
                    color = fg,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

fun copyTextToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
}
