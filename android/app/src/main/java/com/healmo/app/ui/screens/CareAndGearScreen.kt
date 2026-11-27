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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Warning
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.healmo.app.data.AssetKind
import com.healmo.app.data.DoctorProfile
import com.healmo.app.data.GearOrderDto
import com.healmo.app.data.HealmoConstants
import com.healmo.app.data.InjuryReportDto
import com.healmo.app.data.WorkoutGearItemDto
import com.healmo.app.data.resolveDrawableRes
import com.healmo.app.rust.HealmoRustBridge
import com.healmo.app.ui.HealmoUiState
import com.healmo.app.ui.HealmoViewModel
import com.healmo.app.ui.components.ThemeTogglePill
import com.healmo.app.ui.theme.HealmoTheme
import kotlin.math.roundToInt

private enum class CareAndGearTab(
    val label: String,
    val icon: ImageVector,
) {
    INJURY_CARE("پرونده آسیب و پزشک", Icons.Rounded.MedicalServices),
    GEAR_STORE("فروشگاه تجهیزات", Icons.Rounded.ShoppingBag),
    DOCTOR_PORTAL("پنل پزشک", Icons.Rounded.LocalHospital),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CareAndGearScreen(
    state: HealmoUiState,
    viewModel: HealmoViewModel,
    onNavigateToRehabTracker: () -> Unit,
) {
    val colors = HealmoTheme.colors
    var activeTab by remember { mutableStateOf(CareAndGearTab.INJURY_CARE) }
    var checkoutSheetOpen by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (state.doctors.isEmpty() || state.gearCatalog.isEmpty()) {
            viewModel.loadCareAndGearData()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "پزشک ورزشی و تجهیزات",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "اعزام تله‌متری آسیب، نسخه بازتوانی ایمن و خرید تجهیزات تخصصی",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                ThemeTogglePill(
                    isDark = state.isDarkMode,
                    onToggle = { viewModel.toggleDarkMode() },
                )
            }

            // 3 Top Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CareAndGearTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { activeTab = tab },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) colors.lime else colors.surface,
                        border = BorderStroke(1.dp, if (selected) colors.lime else colors.border),
                        shadowElevation = if (selected && !colors.isDark) 3.dp else 0.dp,
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (selected) colors.onLime else colors.textMuted,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (selected) colors.onLime else colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            when (activeTab) {
                CareAndGearTab.INJURY_CARE -> InjuryAndDoctorTab(
                    state = state,
                    viewModel = viewModel,
                    onStartRehab = { injury ->
                        viewModel.startRehabModeFromPrescription(injury)
                        onNavigateToRehabTracker()
                    },
                    onOpenGearStore = { activeTab = CareAndGearTab.GEAR_STORE },
                )

                CareAndGearTab.GEAR_STORE -> GearStoreTab(
                    state = state,
                    viewModel = viewModel,
                    onOpenCheckout = { checkoutSheetOpen = true },
                )

                CareAndGearTab.DOCTOR_PORTAL -> DoctorPortalTab(
                    state = state,
                    viewModel = viewModel,
                )
            }
        }

        // Sticky Cart Bar on Gear Store tab
        if (activeTab == CareAndGearTab.GEAR_STORE && state.gearCart.isNotEmpty()) {
            val totalQty = state.gearCart.sumOf { it.quantity }
            val totalToman = state.gearCart.sumOf { it.gear.priceToman * it.quantity }
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                shape = RoundedCornerShape(22.dp),
                color = colors.surfaceElevated,
                border = BorderStroke(1.5.dp, colors.limeSoftBorder),
                shadowElevation = 12.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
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
                            Icon(Icons.Rounded.ShoppingCart, null, tint = colors.limeAccentText, modifier = Modifier.size(18.dp))
                        }
                        Column {
                            Text(
                                text = "${HealmoRustBridge.toPersian(totalQty)} کالا در سبد",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted,
                            )
                            Text(
                                text = HealmoRustBridge.formatTomanLabel(totalToman),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (colors.isDark) colors.lime else colors.cobalt,
                            )
                        }
                    }

                    Button(
                        onClick = { checkoutSheetOpen = true },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.lime, contentColor = colors.onLime),
                    ) {
                        Text("تکمیل سفارش", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }

    if (checkoutSheetOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var city by remember(state.activeCity) { mutableStateOf(state.activeCity) }
        var address by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        val totalToman = state.gearCart.sumOf { it.gear.priceToman * it.quantity }

        ModalBottomSheet(
            onDismissRequest = { checkoutSheetOpen = false },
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
                    Text("تکمیل سفارش تجهیزات", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    IconButton(onClick = { checkoutSheetOpen = false }) {
                        Icon(Icons.Rounded.Close, "بستن", tint = colors.textMuted)
                    }
                }

                state.gearCart.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.surfaceInput,
                        border = BorderStroke(1.dp, colors.border),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.gear.name, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "${HealmoRustBridge.toPersian(item.quantity)} عدد × ${HealmoRustBridge.formatTomanLabel(item.gear.priceToman)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                )
                            }
                            Text(
                                text = HealmoRustBridge.formatTomanLabel(item.gear.priceToman * item.quantity),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.cobalt,
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("شهر و محله تحویل") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("نشانی دقیق پستی") },
                    placeholder = { Text("مثلاً: سعادت‌آباد، بلوار دریا، پلاک ۱۴، واحد ۳") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("توضیحات ارسال (اختیاری)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )

                HorizontalDivider(color = colors.border)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text("مبلغ قابل پرداخت", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        Text(
                            text = HealmoRustBridge.formatTomanLabel(totalToman),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = if (colors.isDark) colors.lime else colors.cobalt,
                        )
                    }

                    Button(
                        onClick = {
                            viewModel.checkoutGearOrder(
                                city = city,
                                shippingAddress = address,
                                notes = notes,
                                onSuccess = { checkoutSheetOpen = false },
                            )
                        },
                        enabled = !state.checkingOutGear,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.lime, contentColor = colors.onLime),
                    ) {
                        if (state.checkingOutGear) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.onLime)
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text("ثبت نهایی سفارش", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

// ============================================================================
// TAB 1: پرونده آسیب و پزشک
// ============================================================================
@Composable
private fun InjuryAndDoctorTab(
    state: HealmoUiState,
    viewModel: HealmoViewModel,
    onStartRehab: (InjuryReportDto) -> Unit,
    onOpenGearStore: () -> Unit,
) {
    val colors = HealmoTheme.colors
    val doctors = state.doctors
    var selectedDoctorId by remember(doctors.size) {
        mutableStateOf(doctors.firstOrNull()?.userId ?: 102L)
    }
    var injuredArea by remember { mutableStateOf(HealmoConstants.INJURED_AREA_OPTIONS.first()) }
    var severity by remember { mutableStateOf("moderate") }
    var painLevel by remember { mutableIntStateOf(5) }
    var description by remember { mutableStateOf("") }

    val latestSession = state.localTelemetrySessions.firstOrNull()?.session
    val prefillPeakG = if (state.isSensorSessionRunning) {
        state.liveSensorReading.peakGForce
    } else {
        latestSession?.peakGForce ?: state.liveSensorReading.peakGForce
    }
    val prefillHr = if (state.isSensorSessionRunning) {
        state.liveTelemetryAnalysis.smoothedHr
    } else {
        latestSession?.maxHr ?: (state.healthProfile.restingHr + 48)
    }
    val prefillModeId = latestSession?.trainingMode ?: state.selectedTrainingMode
    val prefillModeSpec = HealmoConstants.TRAINING_MODES.firstOrNull { it.id == prefillModeId } ?: HealmoConstants.TRAINING_MODES.first()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Registered Doctors Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "پزشکان ورزشی تاییدشده هیلمو",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                if (state.careLoading && doctors.isEmpty()) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = colors.cobalt)
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        doctors.forEach { doc ->
                            DoctorCard(
                                doctor = doc,
                                selected = selectedDoctorId == doc.userId,
                                onSelect = { selectedDoctorId = doc.userId },
                            )
                        }
                    }
                }
            }
        }

        // 2. Injury Dispatch Form (Pre-filled with latest sensor telemetry)
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border),
                shadowElevation = if (colors.isDark) 0.dp else 2.dp,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "ارسال گزارش آسیب به پزشک",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                        Surface(shape = CircleShape, color = colors.limeSoftBg) {
                            Text(
                                text = "پیوست خودکار سنسور",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.limeAccentText,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            )
                        }
                    }

                    // Attached Telemetry Summary Banner
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.surfaceInput,
                        border = BorderStroke(1.dp, colors.limeSoftBorder),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "داده تله‌متری پیوست: ${prefillModeSpec.title}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = "اوج شتاب ${HealmoRustBridge.toPersianDecimal(prefillPeakG, 2)}G • ضربان ${HealmoRustBridge.toPersian(prefillHr)} bpm",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                )
                            }
                            Icon(Icons.Rounded.MonitorHeart, null, tint = colors.cobalt, modifier = Modifier.size(20.dp))
                        }
                    }

                    // Injured area chips
                    Text("ناحیه آسیب‌دیده", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        HealmoConstants.INJURED_AREA_OPTIONS.forEach { area ->
                            val active = injuredArea == area
                            Surface(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { injuredArea = area },
                                shape = CircleShape,
                                color = if (active) colors.lime else colors.surfaceInput,
                                border = BorderStroke(1.dp, if (active) colors.lime else colors.border),
                            ) {
                                Text(
                                    text = area,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) colors.onLime else colors.textSecondary,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }

                    // Severity selector
                    Text("شدت آسیب", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("mild" to "خفیف", "moderate" to "متوسط", "severe" to "شدید").forEach { (key, lbl) ->
                            val active = severity == key
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { severity = key },
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) (if (key == "severe") colors.dangerBg else colors.cobalt) else colors.surfaceInput,
                                border = BorderStroke(1.dp, if (active) (if (key == "severe") colors.dangerBorder else colors.cobalt) else colors.border),
                            ) {
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) (if (key == "severe") colors.dangerText else Color.White) else colors.textSecondary,
                                    modifier = Modifier.padding(vertical = 9.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                )
                            }
                        }
                    }

                    // Pain Level Slider 1..10
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("شدت درد (۱ تا ۱۰)", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                            Text(
                                text = "${HealmoRustBridge.toPersian(painLevel)} از ۱۰",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.cobalt,
                            )
                        }
                        Slider(
                            value = painLevel.toFloat(),
                            onValueChange = { painLevel = it.roundToInt().coerceIn(1, 10) },
                            valueRange = 1f..10f,
                            steps = 8,
                            colors = SliderDefaults.colors(thumbColor = colors.lime, activeTrackColor = colors.cobalt),
                        )
                    }

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("شرح وضعیت و لحظه آسیب") },
                        placeholder = { Text("مثلاً: هنگام تغییر جهت ناگهانی در زانو احساس کشیدگی داشتم") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    )

                    Button(
                        onClick = {
                            viewModel.submitInjuryReport(
                                doctorUserId = selectedDoctorId,
                                trainingMode = prefillModeSpec.id,
                                sport = prefillModeSpec.defaultSport,
                                injuredArea = injuredArea,
                                severity = severity,
                                painLevel = painLevel,
                                triggerType = if (prefillPeakG >= 2.5) "sensor_impact" else "manual",
                                description = description,
                                peakGForceOverride = prefillPeakG,
                                hrOverride = prefillHr,
                                onSuccess = { description = "" },
                            )
                        },
                        enabled = !state.submittingInjury,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.lime, contentColor = colors.onLime),
                    ) {
                        if (state.submittingInjury) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.onLime)
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text("ارسال پرونده آسیب به پزشک", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // 3. Athlete Injury Timeline
        item {
            Text(
                text = "پرونده‌های آسیب و نسخه‌های بازتوانی شما",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
        }

        if (state.athleteInjuries.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                ) {
                    Text(
                        text = "هنوز پرونده آسیبی ثبت نشده است. با پایش ایمن تمرین کنید!",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
        } else {
            items(state.athleteInjuries, key = { "${it.id}-${it.clientLocalId}" }) { report ->
                AthleteInjuryCard(
                    report = report,
                    onStartRehab = { onStartRehab(report) },
                    onAddRecommendedGear = {
                        viewModel.addRecommendedGearListToCart(report.recommendedGear)
                        onOpenGearStore()
                    },
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun DoctorCard(
    doctor: DoctorProfile,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val colors = HealmoTheme.colors
    Surface(
        modifier = Modifier
            .width(268.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.limeAccentText else colors.border),
        shadowElevation = if (colors.isDark) 0.dp else 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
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
                    Image(
                        painter = painterResource(resolveDrawableRes(doctor.avatarUrl, AssetKind.AVATAR)),
                        contentDescription = doctor.fullName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape),
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = doctor.fullName,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (doctor.isVerified) {
                                Icon(Icons.Rounded.Verified, null, tint = colors.cobalt, modifier = Modifier.size(14.dp))
                            }
                        }
                        Text(
                            text = HealmoRustBridge.toPersian(doctor.medicalCouncilCode),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Icon(Icons.Rounded.Star, null, tint = colors.starGold, modifier = Modifier.size(14.dp))
                    Text(
                        text = HealmoRustBridge.toPersianDecimal(doctor.rating, 1),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textPrimary,
                    )
                }
            }

            Text(
                text = doctor.specialty,
                style = MaterialTheme.typography.labelMedium,
                color = colors.cobalt,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(Icons.Rounded.LocationOn, null, tint = colors.textMuted, modifier = Modifier.size(14.dp))
                Text(
                    text = "${doctor.clinicName} (${doctor.city})",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = doctor.consultationFeeLabel.ifBlank { HealmoRustBridge.formatTomanLabel(doctor.consultationFeeToman) },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.limeAccentText,
                )
                Surface(
                    shape = CircleShape,
                    color = if (selected) colors.lime else colors.surfaceInput,
                ) {
                    Text(
                        text = if (selected) "انتخاب‌شده" else "انتخاب پزشک",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) colors.onLime else colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AthleteInjuryCard(
    report: InjuryReportDto,
    onStartRehab: () -> Unit,
    onAddRecommendedGear: () -> Unit,
) {
    val colors = HealmoTheme.colors
    val (statusLabel, statusBg, statusFg) = when (report.status) {
        "in_rehab" -> Triple("در حال بازتوانی", colors.limeSoftBg, colors.limeAccentText)
        "urgent_visit" -> Triple("مراجعه فوری", colors.dangerBg, colors.dangerText)
        "resolved" -> Triple("بهبود یافته", Color(0x2210B981), Color(0xFF047857))
        else -> Triple("در انتظار بررسی پزشک", colors.surfaceSubtle, colors.textSecondary)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, if (report.status == "in_rehab") colors.limeSoftBorder else colors.border),
        shadowElevation = if (colors.isDark) 0.dp else 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${report.injuredArea} • ${report.sport}",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "${report.doctorName} (${report.clinicName})",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                    )
                }
                Surface(shape = CircleShape, color = statusBg) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MetricTagChip("درد ${HealmoRustBridge.toPersian(report.painLevel)}/۱۰")
                MetricTagChip("شتاب ${HealmoRustBridge.toPersianDecimal(report.peakGForce, 2)}G")
                MetricTagChip("ضربان ${HealmoRustBridge.toPersian(report.hrAtIncident)}")
            }

            if (report.description.isNotBlank()) {
                Text(
                    text = HealmoRustBridge.toPersian(report.description),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }

            if (report.doctorDiagnosis.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceInput,
                    border = BorderStroke(1.dp, colors.limeSoftBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "تشخیص پزشک: ${HealmoRustBridge.toPersian(report.doctorDiagnosis)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textPrimary,
                        )
                        if (report.doctorRehabPlan.isNotBlank()) {
                            Text(
                                text = "برنامه بازتوانی: ${HealmoRustBridge.toPersian(report.doctorRehabPlan)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (report.restDays > 0) {
                                MetricTagChip("${HealmoRustBridge.toPersian(report.restDays)} روز استراحت")
                            }
                            if (report.safeMaxHr > 0) {
                                MetricTagChip("سقف ضربان ${HealmoRustBridge.toPersian(report.safeMaxHr)}")
                            }
                            if (report.safeMaxGForce > 0.0) {
                                MetricTagChip("سقف شتاب ${HealmoRustBridge.toPersianDecimal(report.safeMaxGForce, 1)}G")
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = onStartRehab,
                                modifier = Modifier.weight(1f),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = colors.lime, contentColor = colors.onLime),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("شروع تمرین بازتوانی ایمن", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                            if (report.recommendedGear.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = onAddRecommendedGear,
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, colors.cobalt),
                                ) {
                                    Text("افزودن تجهیزات (${HealmoRustBridge.toPersian(report.recommendedGear.size)})", style = MaterialTheme.typography.labelSmall, color = colors.cobalt)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// TAB 2: فروشگاه تجهیزات
// ============================================================================
@Composable
private fun GearStoreTab(
    state: HealmoUiState,
    viewModel: HealmoViewModel,
    onOpenCheckout: () -> Unit,
) {
    val colors = HealmoTheme.colors
    val modeOptions = listOf("همه" to "همه حالت‌ها") + HealmoConstants.TRAINING_MODES.map { it.id to it.title }
    val injuryFilters = listOf("همه", "زانو", "مچ پا", "شانه و آرنج", "کمر", "پایش ضربان")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            OutlinedTextField(
                value = state.gearSearchQuery,
                onValueChange = { viewModel.setGearFilters(query = it) },
                placeholder = { Text("جست‌وجوی زانوبند، سنسور ضربان، فوم رولر...") },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = colors.textMuted) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape,
            )
        }

        // Mode Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                modeOptions.forEach { (id, title) ->
                    val active = state.gearModeFilter == id
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { viewModel.setGearFilters(trainingMode = id) },
                        shape = CircleShape,
                        color = if (active) colors.cobalt else colors.surface,
                        border = BorderStroke(1.dp, if (active) colors.cobalt else colors.border),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) Color.White else colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        // Injury Tag Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                injuryFilters.forEach { tag ->
                    val active = state.gearInjuryFilter == tag
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { viewModel.setGearFilters(injuryTag = tag) },
                        shape = CircleShape,
                        color = if (active) colors.limeSoftBg else colors.surfaceInput,
                        border = BorderStroke(1.dp, if (active) colors.limeAccentText else colors.border),
                    ) {
                        Text(
                            text = if (tag == "همه") "همه نواحی" else tag,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) colors.limeAccentText else colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }

        if (state.gearCatalog.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                ) {
                    Text(
                        text = "تجهیزی با این فیلتر یافت نشد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
        } else {
            items(state.gearCatalog, key = { it.id }) { gear ->
                val cartEntry = state.gearCart.firstOrNull { it.gear.id == gear.id }
                GearCatalogCard(
                    gear = gear,
                    cartQty = cartEntry?.quantity ?: 0,
                    onAdd = { viewModel.addGearToCart(gear) },
                    onDeltaQty = { delta -> viewModel.updateCartItemQuantity(gear.id, delta) },
                )
            }
        }

        if (state.gearOrders.isNotEmpty()) {
            item {
                Text(
                    text = "سفارش‌های ثبت‌شده شما",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            items(state.gearOrders, key = { it.id }) { order ->
                GearOrderCard(order = order)
            }
        }
    }
}

@Composable
private fun GearCatalogCard(
    gear: WorkoutGearItemDto,
    cartQty: Int,
    onAdd: () -> Unit,
    onDeltaQty: (Int) -> Unit,
) {
    val colors = HealmoTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, if (cartQty > 0) colors.limeSoftBorder else colors.border),
        shadowElevation = if (colors.isDark) 0.dp else 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Image(
                    painter = painterResource(resolveDrawableRes(gear.imageUrl, AssetKind.ACTIVITY, gear.sport)),
                    contentDescription = gear.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(16.dp)),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (gear.badgeLabel.isNotBlank()) {
                            Surface(shape = CircleShape, color = colors.limeSoftBg) {
                                Text(
                                    text = gear.badgeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.limeAccentText,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(Icons.Rounded.Star, null, tint = colors.starGold, modifier = Modifier.size(13.dp))
                            Text(HealmoRustBridge.toPersianDecimal(gear.rating, 1), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        }
                    }
                    Text(
                        text = HealmoRustBridge.toPersian(gear.name),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "${gear.brand} • ${gear.category}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                    )
                }
            }

            if (gear.whyNeeded.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceInput,
                ) {
                    Text(
                        text = "چرا ضروری است: ${HealmoRustBridge.toPersian(gear.whyNeeded)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    if (gear.originalPriceToman > gear.priceToman && gear.originalPriceToman > 0) {
                        Text(
                            text = HealmoRustBridge.formatTomanLabel(gear.originalPriceToman),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                            textDecoration = TextDecoration.LineThrough,
                        )
                    }
                    Text(
                        text = gear.priceLabel.ifBlank { HealmoRustBridge.formatTomanLabel(gear.priceToman) }.let { HealmoRustBridge.toPersian(it) },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (colors.isDark) colors.lime else colors.cobalt,
                    )
                }

                if (cartQty > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable { onDeltaQty(-1) },
                            shape = CircleShape,
                            color = colors.surfaceInput,
                            border = BorderStroke(1.dp, colors.border),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Remove, null, tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                        Text(
                            text = HealmoRustBridge.toPersian(cartQty),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                        )
                        Surface(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable { onDeltaQty(1) },
                            shape = CircleShape,
                            color = colors.lime,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Add, null, tint = colors.onLime, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                } else {
                    Button(
                        onClick = onAdd,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.lime, contentColor = colors.onLime),
                    ) {
                        Icon(Icons.Rounded.ShoppingCart, null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("افزودن به سبد", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun GearOrderCard(order: GearOrderDto) {
    val colors = HealmoTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.LocalShipping, null, tint = colors.cobalt, modifier = Modifier.size(18.dp))
                    Text("سفارش #${HealmoRustBridge.toPersian(order.id)}", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                }
                Surface(shape = CircleShape, color = colors.limeSoftBg) {
                    Text(
                        text = if (order.status == "confirmed") "تایید شده" else order.status,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.limeAccentText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Text(
                text = "${order.city} • ${order.shippingAddress}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
            Text(
                text = "جمع کل: ${order.totalLabel.ifBlank { HealmoRustBridge.formatTomanLabel(order.totalToman) }}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = colors.cobalt,
            )
        }
    }
}

// ============================================================================
// TAB 3: پنل پزشک (ثبت‌نام پزشک ورزشی OR مدیریت پرونده‌های ارجاعی)
// ============================================================================
@Composable
private fun DoctorPortalTab(
    state: HealmoUiState,
    viewModel: HealmoViewModel,
) {
    val colors = HealmoTheme.colors

    if (!state.isDoctorAccount) {
        var fullName by remember(state.user?.fullName) { mutableStateOf(state.user?.fullName ?: "") }
        var councilCode by remember { mutableStateOf("") }
        var specialty by remember { mutableStateOf(HealmoConstants.DOCTOR_SPECIALTY_OPTIONS.first()) }
        var clinicName by remember { mutableStateOf("") }
        var city by remember(state.activeCity) { mutableStateOf(state.activeCity) }
        var bio by remember { mutableStateOf("") }
        var yearsText by remember { mutableStateOf("8") }
        var feeText by remember { mutableStateOf("480000") }
        var acceptsEmergency by remember { mutableStateOf(true) }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.limeSoftBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.limeSoftBg),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.LocalHospital, null, tint = colors.limeAccentText)
                            }
                            Column {
                                Text("ثبت‌نام به‌عنوان پزشک ورزشی", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text("دریافت پرونده‌های آسیب ورزشکاران همراه با تله‌متری سنسور و صدور نسخه بازتوانی", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            }
                        }

                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = { Text("نام و نام خانوادگی پزشک") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                        )
                        OutlinedTextField(
                            value = councilCode,
                            onValueChange = { councilCode = it },
                            label = { Text("کد نظام پزشکی") },
                            placeholder = { Text("IRMC-۱۸۴۲۰") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                        )
                        OutlinedTextField(
                            value = specialty,
                            onValueChange = { specialty = it },
                            label = { Text("تخصص") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                        )
                        OutlinedTextField(
                            value = clinicName,
                            onValueChange = { clinicName = it },
                            label = { Text("نام کلینیک یا مطب") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = yearsText,
                                onValueChange = { yearsText = it },
                                label = { Text("سابقه (سال)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                            )
                            OutlinedTextField(
                                value = feeText,
                                onValueChange = { feeText = it },
                                label = { Text("تعرفه ویزیت (تومان)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                            )
                        }
                        OutlinedTextField(
                            value = bio,
                            onValueChange = { bio = it },
                            label = { Text("معرفی و سوابق بالینی") },
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("پذیرش پرونده‌های اضطراری سنسور", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                            Switch(checked = acceptsEmergency, onCheckedChange = { acceptsEmergency = it })
                        }

                        Button(
                            onClick = {
                                viewModel.registerAsDoctor(
                                    fullName = fullName,
                                    medicalCouncilCode = councilCode,
                                    specialty = specialty,
                                    clinicName = clinicName,
                                    city = city,
                                    bio = bio,
                                    supportedSports = state.survey?.effectiveSports ?: listOf("پدل", "دویدن"),
                                    yearsExperience = yearsText.toIntOrNull() ?: 5,
                                    consultationFeeToman = feeText.toIntOrNull() ?: 480000,
                                    acceptsEmergency = acceptsEmergency,
                                )
                            },
                            enabled = !state.registeringDoctor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.lime, contentColor = colors.onLime),
                        ) {
                            if (state.registeringDoctor) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.onLime)
                            } else {
                                Text("فعال‌سازی پنل پزشک ورزشی", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = colors.limeSoftBg,
                    border = BorderStroke(1.dp, colors.limeSoftBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "پنل پزشک ورزشی فعال است",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.limeAccentText,
                            )
                            Text(
                                text = "${HealmoRustBridge.toPersian(state.doctorCases.size)} پرونده ارجاعی ورزشکاران",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                            )
                        }
                        Icon(Icons.Rounded.Verified, null, tint = colors.cobalt)
                    }
                }
            }

            if (state.doctorCases.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.border),
                    ) {
                        Text(
                            text = "هنوز پرونده‌ای برای بررسی شما ثبت نشده است.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            modifier = Modifier.padding(20.dp),
                        )
                    }
                }
            } else {
                items(state.doctorCases, key = { it.id }) { caseItem ->
                    DoctorIncomingCaseCard(
                        caseItem = caseItem,
                        gearCatalog = state.gearCatalog,
                        responding = state.respondingCaseId == caseItem.id,
                        onRespond = { status, diagnosis, plan, restDays, safeHr, safeG, gearIds ->
                            viewModel.respondToDoctorCase(
                                caseId = caseItem.id,
                                status = status,
                                diagnosis = diagnosis,
                                rehabPlan = plan,
                                restDays = restDays,
                                safeMaxHr = safeHr,
                                safeMaxGForce = safeG,
                                recommendedGearIds = gearIds,
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DoctorIncomingCaseCard(
    caseItem: InjuryReportDto,
    gearCatalog: List<WorkoutGearItemDto>,
    responding: Boolean,
    onRespond: (
        status: String,
        diagnosis: String,
        rehabPlan: String,
        restDays: Int,
        safeMaxHr: Int,
        safeMaxGForce: Double,
        recommendedGearIds: List<Long>,
    ) -> Unit,
) {
    val colors = HealmoTheme.colors
    var expanded by remember { mutableStateOf(caseItem.status == "pending_review") }
    var status by remember(caseItem.status) { mutableStateOf(if (caseItem.status == "pending_review") "in_rehab" else caseItem.status) }
    var diagnosis by remember(caseItem.doctorDiagnosis) { mutableStateOf(caseItem.doctorDiagnosis) }
    var rehabPlan by remember(caseItem.doctorRehabPlan) { mutableStateOf(caseItem.doctorRehabPlan) }
    var restDaysText by remember(caseItem.restDays) { mutableStateOf((caseItem.restDays.takeIf { it > 0 } ?: 5).toString()) }
    var safeHrText by remember(caseItem.safeMaxHr) { mutableStateOf((caseItem.safeMaxHr.takeIf { it > 0 } ?: 135).toString()) }
    var safeGText by remember(caseItem.safeMaxGForce) { mutableStateOf((caseItem.safeMaxGForce.takeIf { it > 0.5 } ?: 1.8).toString()) }
    var selectedGearIds by remember(caseItem.recommendedGearIds) { mutableStateOf(caseItem.recommendedGearIds) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, if (caseItem.status == "pending_review") colors.dangerBorder else colors.border),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${caseItem.athleteName.ifBlank { "ورزشکار" }} • ${caseItem.injuredArea}",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "${caseItem.sport} • درد ${HealmoRustBridge.toPersian(caseItem.painLevel)}/۱۰ • ${caseItem.athleteCity}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = if (caseItem.status == "pending_review") colors.dangerBg else colors.limeSoftBg,
                ) {
                    Text(
                        text = if (caseItem.status == "pending_review") "نیاز به بررسی" else "پاسخ ثبت‌شده",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (caseItem.status == "pending_review") colors.dangerText else colors.limeAccentText,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }

            // Attached sensor telemetry strip
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MetricTagChip("اوج شتاب ${HealmoRustBridge.toPersianDecimal(caseItem.peakGForce, 2)}G")
                MetricTagChip("ضربان حادثه ${HealmoRustBridge.toPersian(caseItem.hrAtIncident)}")
                MetricTagChip(if (caseItem.triggerType == "sensor_impact") "تشخیص سنسور" else "گزارش دستی")
            }

            if (caseItem.description.isNotBlank()) {
                Text(
                    text = HealmoRustBridge.toPersian(caseItem.description),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }

            if (expanded) {
                HorizontalDivider(color = colors.border)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("in_rehab" to "بازتوانی", "urgent_visit" to "مراجعه فوری", "resolved" to "بهبود").forEach { (st, lbl) ->
                        val active = status == st
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { status = st },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) colors.cobalt else colors.surfaceInput,
                            border = BorderStroke(1.dp, if (active) colors.cobalt else colors.border),
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) Color.White else colors.textSecondary,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = diagnosis,
                    onValueChange = { diagnosis = it },
                    label = { Text("تشخیص پزشک") },
                    singleLine = false,
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )
                OutlinedTextField(
                    value = rehabPlan,
                    onValueChange = { rehabPlan = it },
                    label = { Text("برنامه بازتوانی و توصیه‌ها") },
                    singleLine = false,
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = restDaysText,
                        onValueChange = { restDaysText = it },
                        label = { Text("استراحت (روز)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                    )
                    OutlinedTextField(
                        value = safeHrText,
                        onValueChange = { safeHrText = it },
                        label = { Text("سقف ضربان") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                    )
                    OutlinedTextField(
                        value = safeGText,
                        onValueChange = { safeGText = it },
                        label = { Text("سقف شتاب G") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                    )
                }

                if (gearCatalog.isNotEmpty()) {
                    Text("تجهیزات کمکی پیشنهادی", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        gearCatalog.take(6).forEach { g ->
                            val picked = selectedGearIds.contains(g.id)
                            Surface(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        selectedGearIds = if (picked) {
                                            selectedGearIds - g.id
                                        } else {
                                            selectedGearIds + g.id
                                        }
                                    },
                                shape = CircleShape,
                                color = if (picked) colors.limeSoftBg else colors.surfaceInput,
                                border = BorderStroke(1.dp, if (picked) colors.limeAccentText else colors.border),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (picked) {
                                        Icon(Icons.Rounded.Check, null, tint = colors.limeAccentText, modifier = Modifier.size(13.dp))
                                    }
                                    Text(
                                        text = g.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (picked) colors.limeAccentText else colors.textSecondary,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        onRespond(
                            status,
                            diagnosis,
                            rehabPlan,
                            restDaysText.toIntOrNull() ?: 5,
                            safeHrText.toIntOrNull() ?: 135,
                            safeGText.toDoubleOrNull() ?: 1.8,
                            selectedGearIds,
                        )
                    },
                    enabled = !responding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.lime, contentColor = colors.onLime),
                ) {
                    if (responding) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.onLime)
                    } else {
                        Text("ثبت تشخیص و برنامه بازتوانی", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTagChip(text: String) {
    val colors = HealmoTheme.colors
    Surface(
        shape = CircleShape,
        color = colors.surfaceSubtle,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Text(
            text = HealmoRustBridge.toPersian(text),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}
