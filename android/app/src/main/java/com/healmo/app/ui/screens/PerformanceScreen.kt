package com.healmo.app.ui.screens

import android.Manifest
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.SportsTennis
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.healmo.app.data.AssetKind
import com.healmo.app.data.DailyMetricPoint
import com.healmo.app.data.GpsTrackPoint
import com.healmo.app.data.HealmoConstants
import com.healmo.app.data.HealthSnapshot
import com.healmo.app.data.HrZone
import com.healmo.app.data.SportMixSlice
import com.healmo.app.data.TabataPreset
import com.healmo.app.data.WorkoutSession
import com.healmo.app.data.resolveDrawableRes
import com.healmo.app.rust.HealmoRustBridge
import com.healmo.app.ui.HealmoUiState
import com.healmo.app.ui.HealmoViewModel
import com.healmo.app.ui.ToastTone
import com.healmo.app.ui.components.ThemeTogglePill
import com.healmo.app.ui.components.sportIconVector
import com.healmo.app.ui.theme.HealmoTheme
import kotlinx.coroutines.delay
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class PerformanceTab(
    val label: String,
    val icon: ImageVector,
) {
    LIVE_SENSORS("پایش زنده", Icons.Rounded.Sensors),
    ANALYTICS("تحلیل", Icons.Rounded.Insights),
    MAP_3D("نقشه ۳D", Icons.Rounded.Terrain),
    TABATA("تاباتا", Icons.Rounded.Timer),
    HEALTH("سلامت", Icons.Rounded.MonitorHeart),
}

private enum class AnalyticsMetric(val label: String, val unit: String) {
    MINUTES("دقیقه تمرین", "دقیقه"),
    CALORIES("کالری", "کیلوکالری"),
    TRIMP("بار تمرینی", "TRIMP"),
}

private enum class TabataPhase(val label: String) {
    IDLE("آماده شروع"),
    PREPARE("آماده‌باش"),
    WORK("تمرین پرفشار"),
    REST("استراحت"),
    SET_REST("استراحت بین ست"),
    FINISHED("پایان تمرین"),
}

@Composable
fun PerformanceScreen(
    state: HealmoUiState,
    viewModel: HealmoViewModel,
) {
    val colors = HealmoTheme.colors
    var selectedTab by remember { mutableStateOf(PerformanceTab.LIVE_SENSORS) }

    LaunchedEffect(Unit) {
        if (state.performanceData == null && !state.performanceLoading) {
            viewModel.loadPerformanceDashboard()
        }
        if (state.gearCatalog.isEmpty() || state.doctors.isEmpty()) {
            viewModel.loadCareAndGearData()
        }
    }

    LaunchedEffect(state.performanceRequestedTabIndex) {
        val reqIdx = state.performanceRequestedTabIndex ?: return@LaunchedEffect
        PerformanceTab.entries.getOrNull(reqIdx)?.let { selectedTab = it }
        viewModel.consumePerformanceRequestedTab()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
    ) {
        // Header + Readiness Pill + Theme Switch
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
                    text = "تمرین، نقشه و تحلیل",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.limeSoftBg,
                        border = BorderStroke(1.dp, colors.limeSoftBorder),
                    ) {
                        Text(
                            text = "آمادگی: ${HealmoRustBridge.toPersian(state.healthSnapshot.readinessScore)}٪ • ${state.healthSnapshot.readinessLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.limeAccentText,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            ThemeTogglePill(
                isDark = state.isDarkMode,
                onToggle = { viewModel.toggleDarkMode() },
            )
        }

        // 5 Clean Interactive Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            PerformanceTab.entries.forEach { tab ->
                val active = selectedTab == tab
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { selectedTab = tab },
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) colors.lime else colors.surface,
                    border = BorderStroke(1.dp, if (active) colors.lime else colors.border),
                    shadowElevation = if (active && !colors.isDark) 3.dp else 0.dp,
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (active) colors.onLime else colors.textMuted,
                            modifier = Modifier.size(17.dp),
                        )
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (active) colors.onLime else colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            PerformanceTab.LIVE_SENSORS -> LiveSensorsTabContent(
                state = state,
                viewModel = viewModel,
            )

            PerformanceTab.ANALYTICS -> AnalyticsTabContent(
                state = state,
                viewModel = viewModel,
                onGoHealth = { selectedTab = PerformanceTab.HEALTH },
                onGoMap = { selectedTab = PerformanceTab.MAP_3D },
            )

            PerformanceTab.MAP_3D -> Map3DAndWorkoutTabContent(
                state = state,
                viewModel = viewModel,
            )

            PerformanceTab.TABATA -> TabataStudioTabContent(
                state = state,
                viewModel = viewModel,
            )

            PerformanceTab.HEALTH -> HealthAndBodyTabContent(
                state = state,
                viewModel = viewModel,
            )
        }
    }

    if (state.sosInjuryDialogOpen) {
        SosInjuryDispatchDialog(
            state = state,
            viewModel = viewModel,
            onDismiss = { viewModel.dismissSosInjuryDialog() },
        )
    }
}

// ============================================================================
// TAB 0: پایش زنده (Sensor-Gated 6-Mode Live Health Tracker + Dual Vault)
// ============================================================================
@Composable
private fun LiveSensorsTabContent(
    state: HealmoUiState,
    viewModel: HealmoViewModel,
) {
    val colors = HealmoTheme.colors
    val perms = state.sensorPermissions
    val reading = state.liveSensorReading
    val analysis = state.liveTelemetryAnalysis
    val activeModeSpec = HealmoConstants.TRAINING_MODES.firstOrNull { it.id == state.selectedTrainingMode }
        ?: HealmoConstants.TRAINING_MODES.first()

    val requiredPermissions = remember {
        buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(Manifest.permission.ACTIVITY_RECOGNITION)
            }
            add(Manifest.permission.BODY_SENSORS)
        }.toTypedArray()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        viewModel.updatePermissionsFromSystemResult(results)
    }

    val contextualGear = remember(state.gearCatalog, state.selectedTrainingMode) {
        state.gearCatalog.filter { it.trainingModes.contains(state.selectedTrainingMode) }
            .ifEmpty { state.gearCatalog.take(4) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Phone Sensor Permission Gate Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.surface,
            border = BorderStroke(
                1.5.dp,
                if (perms.hasAnyPermission) colors.limeSoftBorder else colors.dangerBorder,
            ),
            shadowElevation = if (colors.isDark) 0.dp else 3.dp,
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (perms.hasAnyPermission) colors.limeSoftBg else colors.dangerBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = null,
                                tint = if (perms.hasAnyPermission) colors.limeAccentText else colors.dangerText,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "دروازه دسترسی سنسورهای گوشی",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = if (perms.hasAnyPermission) {
                                    "سنسورهای حرکت، موقعیت و پایش آماده ثبت زنده هستند."
                                } else {
                                    "تا زمان تایید مجوز سنسورها، ثبت زنده مسدود است."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (perms.hasAnyPermission) colors.limeAccentText else colors.dangerText,
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = if (perms.hasAnyPermission) colors.limeSoftBg else colors.dangerBg,
                    ) {
                        Text(
                            text = if (perms.hasAnyPermission) "مجاز" else "مسدود",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (perms.hasAnyPermission) colors.limeAccentText else colors.dangerText,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PermissionBadgeChip("GPS موقعیت", perms.location, Modifier.weight(1f))
                    PermissionBadgeChip("شتاب و گام", perms.activity || perms.motion, Modifier.weight(1f))
                    PermissionBadgeChip("ضربان قلب", perms.heartRate, Modifier.weight(1f))
                }

                if (!perms.hasAnyPermission) {
                    Button(
                        onClick = { permissionLauncher.launch(requiredPermissions) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.lime, contentColor = colors.onLime),
                    ) {
                        Icon(Icons.Rounded.Sensors, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("فعال‌سازی دسترسی سنسورهای گوشی", style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    OutlinedButton(
                        onClick = { permissionLauncher.launch(requiredPermissions) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, colors.border),
                    ) {
                        Text("به‌روزرسانی مجوز سنسورها", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    }
                }
            }
        }

        // 2. Dual Local + Cloud Storage Pill
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = if (state.pendingTelemetrySyncCount == 0) Icons.Rounded.CloudDone else Icons.Rounded.CloudUpload,
                        contentDescription = null,
                        tint = if (state.pendingTelemetrySyncCount == 0) Color(0xFF10B981) else Color(0xFFF59E0B),
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = "حافظه دوگانه گوشی + ابر: ${HealmoRustBridge.toPersian(state.localTelemetrySessions.size)} جلسه",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = if (state.pendingTelemetrySyncCount > 0) {
                                "${HealmoRustBridge.toPersian(state.pendingTelemetrySyncCount)} جلسه در صف همگام‌سازی ابری"
                            } else {
                                "ذخیره محلی و همگام‌سازی ابری کامل است"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                        )
                    }
                }
                if (state.pendingTelemetrySyncCount > 0) {
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(enabled = !state.syncingTelemetry) { viewModel.flushPendingTelemetrySync() },
                        shape = CircleShape,
                        color = colors.cobalt,
                    ) {
                        Text(
                            text = if (state.syncingTelemetry) "در حال همگام‌سازی..." else "همگام‌سازی",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        // 3. 6 Canonical Training Modes Selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "حالت تمرینی و پروفایل سنسور (۶ حالت)",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            HealmoConstants.TRAINING_MODES.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pair.forEach { mode ->
                        val active = state.selectedTrainingMode == mode.id
                        val isRehab = mode.id == "rehab_physio"
                        val modeIcon = when (mode.iconKey) {
                            "run" -> Icons.AutoMirrored.Rounded.DirectionsRun
                            "bolt" -> Icons.Rounded.Bolt
                            "racket" -> Icons.Rounded.SportsTennis
                            "strength" -> Icons.Rounded.FitnessCenter
                            "mobility" -> Icons.Rounded.SelfImprovement
                            else -> Icons.Rounded.LocalHospital
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { viewModel.selectTrainingMode(mode.id) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (active) colors.limeSoftBg else colors.surface,
                            border = BorderStroke(
                                if (active) 1.5.dp else 1.dp,
                                when {
                                    active -> colors.limeAccentText
                                    isRehab -> colors.cobalt.copy(alpha = 0.45f)
                                    else -> colors.border
                                },
                            ),
                        ) {
                            Column(
                                modifier = Modifier.padding(11.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = modeIcon,
                                        contentDescription = null,
                                        tint = if (active) colors.limeAccentText else colors.cobalt,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = mode.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (active) colors.limeAccentText else colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = mode.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Rehab Safety Ceiling Banner when in rehab_physio
        if (state.selectedTrainingMode == "rehab_physio") {
            val safeHr = state.activeSafeMaxHr.takeIf { it > 0 } ?: 135
            val safeG = state.activeSafeMaxGForce.takeIf { it > 0.5 } ?: 1.8
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.cobalt.copy(alpha = if (colors.isDark) 0.18f else 0.08f),
                border = BorderStroke(1.dp, colors.cobalt.copy(alpha = 0.4f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.LocalHospital, null, tint = colors.cobalt)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "حالت بازتوانی ایمن پزشک فعال است",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.cobalt,
                        )
                        Text(
                            text = "سقف ضربان قلب: ${HealmoRustBridge.toPersian(safeHr)} bpm • سقف شتاب مجاز: ${HealmoRustBridge.toPersianDecimal(safeG, 1)}G",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                        )
                    }
                }
            }
        }

        // 4. Live Health Sensor Tracker Dashboard (Rust JNI Engine)
        val hasAlert = analysis.impactDetected || analysis.hrAlert
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            border = BorderStroke(
                1.5.dp,
                when {
                    hasAlert -> colors.dangerBorder
                    state.isSensorSessionRunning -> colors.limeSoftBorder
                    else -> colors.border
                },
            ),
            shadowElevation = if (colors.isDark) 0.dp else 4.dp,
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
                    Column {
                        Text(
                            text = "پایش زنده بیومتریک (${activeModeSpec.title})",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = if (state.isSensorSessionRunning) {
                                if (state.isSensorSessionPaused) "مکث‌شده" else "در حال دریافت زنده از SensorManager + Rust"
                            } else {
                                "آماده شروع پایش با موتور بومی Rust"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (state.isSensorSessionRunning) colors.lime else colors.surfaceSubtle,
                    ) {
                        Text(
                            text = formatSecondsPersian(state.liveSessionElapsedSec),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = if (state.isSensorSessionRunning) colors.onLime else colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }

                // Safety Banner
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (hasAlert) colors.dangerBg else colors.surfaceInput,
                    border = BorderStroke(1.dp, if (hasAlert) colors.dangerBorder else colors.border),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (hasAlert) Icons.Rounded.Warning else Icons.Rounded.MonitorHeart,
                            contentDescription = null,
                            tint = if (hasAlert) colors.dangerText else colors.limeAccentText,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = analysis.safetyMessage.ifBlank {
                                "پایش سنسورها آماده است؛ برای شروع دکمه پایین را لمس کنید."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (hasAlert) colors.dangerText else colors.textSecondary,
                        )
                    }
                }

                // Live Telemetry Metric Tiles (2x3)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AnalyticsPulseChip(
                        label = "ضربان (${analysis.hrZone})",
                        value = "${HealmoRustBridge.toPersian(analysis.smoothedHr)} bpm",
                        modifier = Modifier.weight(1f),
                    )
                    AnalyticsPulseChip(
                        label = "شتاب (G-Force)",
                        value = "${HealmoRustBridge.toPersianDecimal(analysis.gForce, 2)} G",
                        modifier = Modifier.weight(1f),
                    )
                    AnalyticsPulseChip(
                        label = "اکسیژن (SpO2)",
                        value = "${HealmoRustBridge.toPersianDecimal(reading.estSpo2, 1)}٪",
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AnalyticsPulseChip(
                        label = "کدنس (گام/د)",
                        value = HealmoRustBridge.toPersian(analysis.cadenceSpm),
                        modifier = Modifier.weight(1f),
                    )
                    AnalyticsPulseChip(
                        label = "فشار (Strain)",
                        value = "${HealmoRustBridge.toPersian(analysis.strainScore)}/۱۰۰",
                        modifier = Modifier.weight(1f),
                    )
                    AnalyticsPulseChip(
                        label = "کالری (Rust)",
                        value = "${HealmoRustBridge.toPersian(analysis.caloriesKcal)} ک‌کال",
                        modifier = Modifier.weight(1f),
                    )
                }

                // Start / Pause / Stop & Save Controls (Gated by Sensor Permission!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            if (!state.isSensorSessionRunning) {
                                viewModel.startLiveSensorSession()
                            } else {
                                viewModel.pauseOrResumeLiveSensorSession()
                            }
                        },
                        enabled = perms.hasAnyPermission,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.isSensorSessionRunning && !state.isSensorSessionPaused) colors.cobalt else colors.lime,
                            contentColor = if (state.isSensorSessionRunning && !state.isSensorSessionPaused) Color.White else colors.onLime,
                        ),
                    ) {
                        Icon(
                            imageVector = if (state.isSensorSessionRunning && !state.isSensorSessionPaused) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = when {
                                !state.isSensorSessionRunning -> "شروع پایش زنده"
                                state.isSensorSessionPaused -> "ادامه پایش"
                                else -> "توقف موقت"
                            },
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }

                    if (state.isSensorSessionRunning || state.liveSessionElapsedSec > 0) {
                        Button(
                            onClick = { viewModel.stopAndSaveLiveSensorSession() },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.surfaceElevated,
                                contentColor = colors.textPrimary,
                            ),
                            border = BorderStroke(1.dp, colors.border),
                        ) {
                            Icon(Icons.Rounded.Save, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("توقف و ذخیره دوگانه", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                // Test Impact Spike + Instant SOS Doctor Dispatch Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { viewModel.simulateSensorImpactSpike() },
                        enabled = perms.hasAnyPermission,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, if (perms.hasAnyPermission) colors.cobalt else colors.border),
                    ) {
                        Text(
                            text = "تست ضربه حین تمرین",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (perms.hasAnyPermission) colors.cobalt else colors.textMuted,
                            maxLines = 1,
                        )
                    }

                    Button(
                        onClick = { viewModel.openSosInjuryDialog() },
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.dangerBg,
                            contentColor = colors.dangerText,
                        ),
                        border = BorderStroke(1.dp, colors.dangerBorder),
                    ) {
                        Icon(Icons.Rounded.Warning, null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "ارسال فوری آسیب‌دیدگی به پزشک",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // 5. Contextual Workout Gear Shelf for Active Training Mode
        if (contextualGear.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "تجهیزات ضروری این حالت تمرینی",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    contextualGear.forEach { gear ->
                        Surface(
                            modifier = Modifier.width(246.dp),
                            shape = RoundedCornerShape(20.dp),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border),
                            shadowElevation = if (colors.isDark) 0.dp else 2.dp,
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Image(
                                        painter = painterResource(resolveDrawableRes(gear.imageUrl, AssetKind.ACTIVITY, gear.sport)),
                                        contentDescription = gear.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(14.dp)),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = HealmoRustBridge.toPersian(gear.name),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.textPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = gear.priceLabel.ifBlank { HealmoRustBridge.formatTomanLabel(gear.priceToman) }
                                                .let { HealmoRustBridge.toPersian(it) },
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (colors.isDark) colors.lime else colors.cobalt,
                                        )
                                    }
                                }
                                Text(
                                    text = HealmoRustBridge.toPersian(gear.whyNeeded),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Button(
                                    onClick = { viewModel.addGearToCart(gear) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(38.dp),
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.lime, contentColor = colors.onLime),
                                ) {
                                    Icon(Icons.Rounded.ShoppingCart, null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("افزودن به سبد خرید", style = MaterialTheme.typography.labelSmall)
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
private fun PermissionBadgeChip(
    label: String,
    granted: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = HealmoTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = if (granted) colors.limeSoftBg else colors.surfaceInput,
        border = BorderStroke(1.dp, if (granted) colors.limeSoftBorder else colors.border),
    ) {
        Text(
            text = if (granted) "✓ $label" else "• $label",
            style = MaterialTheme.typography.labelSmall,
            color = if (granted) colors.limeAccentText else colors.textMuted,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun SosInjuryDispatchDialog(
    state: HealmoUiState,
    viewModel: HealmoViewModel,
    onDismiss: () -> Unit,
) {
    val colors = HealmoTheme.colors
    val doctors = state.doctors
    var selectedDoctorId by remember(doctors.size) {
        mutableStateOf(doctors.firstOrNull()?.userId ?: 102L)
    }
    var injuredArea by remember { mutableStateOf(HealmoConstants.INJURED_AREA_OPTIONS.first()) }
    var severity by remember(state.liveTelemetryAnalysis.impactDetected) {
        mutableStateOf(if (state.liveTelemetryAnalysis.impactDetected) "severe" else "moderate")
    }
    var painLevel by remember { mutableIntStateOf(if (state.liveTelemetryAnalysis.impactDetected) 7 else 5) }
    var description by remember(state.liveTelemetryAnalysis.safetyMessage) {
        mutableStateOf(state.liveTelemetryAnalysis.safetyMessage)
    }
    val modeSpec = HealmoConstants.TRAINING_MODES.firstOrNull { it.id == state.selectedTrainingMode }
        ?: HealmoConstants.TRAINING_MODES.first()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(26.dp),
            color = colors.surface,
            border = BorderStroke(1.5.dp, colors.dangerBorder),
            shadowElevation = 14.dp,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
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
                        Icon(Icons.Rounded.Warning, null, tint = colors.dangerText)
                        Text(
                            text = "ارسال فوری آسیب‌دیدگی به پزشک",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, "بستن", tint = colors.textMuted)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.dangerBg,
                    border = BorderStroke(1.dp, colors.dangerBorder),
                ) {
                    Text(
                        text = "پیوست زنده: اوج شتاب ${HealmoRustBridge.toPersianDecimal(state.liveSensorReading.peakGForce, 2)}G • ضربان ${HealmoRustBridge.toPersian(state.liveTelemetryAnalysis.smoothedHr)} bpm • حالت ${modeSpec.title}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.dangerText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                    )
                }

                if (doctors.isNotEmpty()) {
                    Text("انتخاب پزشک ورزشی", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        doctors.forEach { doc ->
                            val active = selectedDoctorId == doc.userId
                            Surface(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { selectedDoctorId = doc.userId },
                                shape = CircleShape,
                                color = if (active) colors.cobalt else colors.surfaceInput,
                                border = BorderStroke(1.dp, if (active) colors.cobalt else colors.border),
                            ) {
                                Text(
                                    text = doc.fullName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) Color.White else colors.textSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }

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
                        ) {
                            Text(
                                text = area,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) colors.onLime else colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("شدت درد: ${HealmoRustBridge.toPersian(painLevel)} از ۱۰", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                    Text(
                        text = when (severity) {
                            "severe" -> "شدید"
                            "mild" -> "خفیف"
                            else -> "متوسط"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.dangerText,
                    )
                }
                Slider(
                    value = painLevel.toFloat(),
                    onValueChange = { painLevel = it.roundToInt().coerceIn(1, 10) },
                    valueRange = 1f..10f,
                    steps = 8,
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("توضیحات وضعیت برای پزشک") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )

                Button(
                    onClick = {
                        viewModel.submitInjuryReport(
                            doctorUserId = selectedDoctorId,
                            trainingMode = modeSpec.id,
                            sport = modeSpec.defaultSport,
                            injuredArea = injuredArea,
                            severity = severity,
                            painLevel = painLevel,
                            triggerType = if (state.liveTelemetryAnalysis.impactDetected) "sensor_impact" else if (state.liveTelemetryAnalysis.hrAlert) "hr_anomaly" else "manual",
                            description = description,
                        )
                    },
                    enabled = !state.submittingInjury,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.lime, contentColor = colors.onLime),
                ) {
                    Text(
                        text = if (state.submittingInjury) "در حال ارسال..." else "اعزام فوری به پزشک",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

// ============================================================================
// TAB 1: تحلیل (Animated Compose Canvas Charts)
// ============================================================================
@Composable
private fun AnalyticsTabContent(
    state: HealmoUiState,
    viewModel: HealmoViewModel,
    onGoHealth: () -> Unit,
    onGoMap: () -> Unit,
) {
    val colors = HealmoTheme.colors
    val dash = state.performanceData
    val snap = state.healthSnapshot
    val daily = state.dailyHealth
    val profile = state.healthProfile

    var selectedMetric by remember { mutableStateOf(AnalyticsMetric.MINUTES) }
    var inspectedIndex by remember(state.performanceRange, selectedMetric) { mutableIntStateOf(-1) }

    val activeSeries = remember(dash, state.performanceRange) {
        when (state.performanceRange) {
            "30d" -> dash?.series30d.orEmpty()
            "90d" -> dash?.series90d.orEmpty()
            else -> dash?.series7d.orEmpty()
        }.ifEmpty {
            listOf(
                DailyMetricPoint("شنبه", "۰۹/۰۶", 45, 390, 62, 7.2, 6800, 58, 79),
                DailyMetricPoint("یک‌شنبه", "۰۹/۰۷", 65, 540, 88, 7.6, 8400, 57, 83),
                DailyMetricPoint("دوشنبه", "۰۹/۰۸", 35, 310, 48, 6.8, 5900, 58, 75),
                DailyMetricPoint("سه‌شنبه", "۰۹/۰۹", 80, 680, 114, 8.1, 10200, 56, 88),
                DailyMetricPoint("چهارشنبه", "۰۹/۱۰", 25, 220, 44, 7.9, 6300, 56, 85),
                DailyMetricPoint("پنج‌شنبه", "۰۹/۱۱", 90, 740, 121, 7.4, 9400, 57, 82),
                DailyMetricPoint("امروز", "۰۹/۱۲", 55, 452, 78, daily.sleepHours, daily.steps, profile.restingHr, snap.readinessScore),
            )
        }
    }

    val readinessAnim = remember { Animatable(0f) }
    LaunchedEffect(snap.readinessScore) {
        readinessAnim.animateTo(
            targetValue = (snap.readinessScore.coerceIn(0, 100) / 100f),
            animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing),
        )
    }

    val chartAnim = remember { Animatable(0f) }
    LaunchedEffect(state.performanceRange, selectedMetric, activeSeries.size) {
        chartAnim.snapTo(0f)
        chartAnim.animateTo(1f, animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Readiness Circular Gauge + Sleep/Water/Steps Mini Rings
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
            shadowElevation = if (colors.isDark) 0.dp else 3.dp,
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Box(
                        modifier = Modifier.size(118.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        val gaugeColor = when {
                            snap.readinessScore >= 85 -> Color(0xFF10B981)
                            snap.readinessScore >= 70 -> colors.cobalt
                            snap.readinessScore >= 50 -> Color(0xFFF59E0B)
                            else -> colors.dangerText
                        }
                        val trackColor = colors.surfaceSubtle
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 11.dp.toPx()
                            drawArc(
                                color = trackColor,
                                startAngle = 135f,
                                sweepAngle = 270f,
                                useCenter = false,
                                style = Stroke(width = stroke, cap = StrokeCap.Round),
                            )
                            drawArc(
                                brush = Brush.sweepGradient(
                                    listOf(colors.cobalt, gaugeColor, colors.lime),
                                ),
                                startAngle = 135f,
                                sweepAngle = 270f * readinessAnim.value,
                                useCenter = false,
                                style = Stroke(width = stroke, cap = StrokeCap.Round),
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = HealmoRustBridge.toPersian((readinessAnim.value * 100).roundToInt()),
                                style = MaterialTheme.typography.displayLarge,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "از ۱۰۰",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted,
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.limeSoftBg,
                            border = BorderStroke(1.dp, colors.limeSoftBorder),
                        ) {
                            Text(
                                text = snap.readinessLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.limeAccentText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            )
                        }
                        Text(
                            text = "شاخص آمادگی بدنی (موتور Rust)",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = snap.readinessAdvice,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                }

                // 3 Mini Rings: Sleep, Water, Steps
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MiniMetricRingCard(
                        title = "خواب",
                        valueText = "${HealmoRustBridge.toPersianDecimal(daily.sleepHours, 1)} س",
                        progress = (daily.sleepHours / 8.0).toFloat().coerceIn(0f, 1f),
                        ringColor = Color(0xFF8B5CF6),
                        onClick = onGoHealth,
                        modifier = Modifier.weight(1f),
                    )
                    MiniMetricRingCard(
                        title = "آبرسانی",
                        valueText = "${HealmoRustBridge.toPersian(daily.waterMl)} م‌ل",
                        progress = (daily.waterMl.toFloat() / profile.waterGoalMl.coerceAtLeast(500)).coerceIn(0f, 1f),
                        ringColor = Color(0xFF0EA5E9),
                        onClick = onGoHealth,
                        modifier = Modifier.weight(1f),
                    )
                    MiniMetricRingCard(
                        title = "گام روزانه",
                        valueText = HealmoRustBridge.toPersian(daily.steps),
                        progress = (daily.steps.toFloat() / profile.stepsGoal.coerceAtLeast(1000)).coerceIn(0f, 1f),
                        ringColor = Color(0xFF10B981),
                        onClick = onGoHealth,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Weekly Pulse Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AnalyticsPulseChip(
                        label = "زمان هفته",
                        value = "${HealmoRustBridge.toPersian(dash?.weeklyMinutes ?: 245)} د",
                        modifier = Modifier.weight(1f),
                    )
                    AnalyticsPulseChip(
                        label = "کالری هفته",
                        value = "${HealmoRustBridge.toPersian(dash?.weeklyCalories ?: 2140)} ک‌کال",
                        modifier = Modifier.weight(1f),
                    )
                    AnalyticsPulseChip(
                        label = "زنجیره فعال",
                        value = "${HealmoRustBridge.toPersian(dash?.activeStreakDays ?: 6)} روز",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // 2. Animated Multi-Metric Bar + Cubic-Bezier Trend Canvas
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
            shadowElevation = if (colors.isDark) 0.dp else 3.dp,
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
                        text = "روند بار و فعالیت ورزشی",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("7d" to "۷ روز", "30d" to "۳۰ روز", "90d" to "۹۰ روز").forEach { (key, label) ->
                            val active = state.performanceRange == key
                            Surface(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { viewModel.setPerformanceRange(key) },
                                shape = CircleShape,
                                color = if (active) colors.cobalt else colors.surfaceInput,
                                border = BorderStroke(1.dp, if (active) colors.cobalt else colors.border),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) Color.White else colors.textSecondary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }

                // Metric Switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AnalyticsMetric.entries.forEach { m ->
                        val active = selectedMetric == m
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedMetric = m },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) colors.limeSoftBg else colors.surfaceInput,
                            border = BorderStroke(1.dp, if (active) colors.limeSoftBorder else colors.border),
                        ) {
                            Text(
                                text = m.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) colors.limeAccentText else colors.textSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                            )
                        }
                    }
                }

                val values = activeSeries.map { pt ->
                    when (selectedMetric) {
                        AnalyticsMetric.MINUTES -> pt.minutes.toFloat()
                        AnalyticsMetric.CALORIES -> pt.calories.toFloat()
                        AnalyticsMetric.TRIMP -> pt.trimp.toFloat()
                    }
                }
                val maxVal = (values.maxOrNull() ?: 1f).coerceAtLeast(10f)

                // Tooltip Pill when tapped
                val selectedIdx = inspectedIndex.takeIf { it in activeSeries.indices }
                if (selectedIdx != null) {
                    val pt = activeSeries[selectedIdx]
                    val v = values[selectedIdx].roundToInt()
                    Surface(
                        shape = CircleShape,
                        color = colors.limeSoftBg,
                        border = BorderStroke(1.dp, colors.limeSoftBorder),
                    ) {
                        Text(
                            text = "${pt.label} (${HealmoRustBridge.toPersian(pt.date)}): ${HealmoRustBridge.toPersian(v)} ${selectedMetric.unit}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.limeAccentText,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                } else {
                    Text(
                        text = "برای مشاهده جزئیات هر بازه، روی ستون‌ها لمس کنید.",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                    )
                }

                // Bar + Cubic-Bezier Overlay Canvas
                val barColor = if (colors.isDark) colors.lime.copy(alpha = 0.28f) else colors.cobalt.copy(alpha = 0.16f)
                val barActiveColor = if (colors.isDark) colors.lime else colors.cobalt
                val gridColor = colors.border
                val lineColor = if (colors.isDark) colors.lime else colors.cobalt

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                        .pointerInput(activeSeries.size) {
                            detectTapGestures { offset ->
                                if (activeSeries.isNotEmpty()) {
                                    val slotW = size.width.toFloat() / activeSeries.size
                                    val idx = (offset.x / slotW).toInt().coerceIn(0, activeSeries.lastIndex)
                                    inspectedIndex = if (inspectedIndex == idx) -1 else idx
                                }
                            }
                        },
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val padTop = 14.dp.toPx()
                        val padBottom = 10.dp.toPx()
                        val chartH = (h - padTop - padBottom).coerceAtLeast(10f)

                        for (g in 0..3) {
                            val y = padTop + chartH * (g / 3f)
                            drawLine(
                                color = gridColor,
                                start = Offset(0f, y),
                                end = Offset(w, y),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }

                        if (values.isNotEmpty()) {
                            val slotW = w / values.size
                            val barW = (slotW * 0.44f).coerceIn(10.dp.toPx(), 34.dp.toPx())
                            val points = mutableListOf<Offset>()

                            values.forEachIndexed { i, rawV ->
                                val frac = (rawV / maxVal) * chartAnim.value
                                val barH = (chartH * frac).coerceAtLeast(4.dp.toPx())
                                val cx = slotW * i + slotW / 2f
                                val topY = padTop + chartH - barH
                                val isSel = i == inspectedIndex
                                drawRoundRect(
                                    color = if (isSel) barActiveColor else barColor,
                                    topLeft = Offset(cx - barW / 2f, topY),
                                    size = Size(barW, barH),
                                    cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                                )
                                points.add(Offset(cx, topY))
                            }

                            if (points.size >= 2) {
                                val linePath = Path().apply {
                                    moveTo(points.first().x, points.first().y)
                                    for (i in 0 until points.lastIndex) {
                                        val p0 = points[i]
                                        val p1 = points[i + 1]
                                        val midX = (p0.x + p1.x) / 2f
                                        cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                                    }
                                }
                                drawPath(
                                    path = linePath,
                                    color = lineColor,
                                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
                                )
                            }

                            points.forEachIndexed { i, pt ->
                                val isSel = i == inspectedIndex
                                drawCircle(
                                    color = if (isSel) colors.lime else lineColor,
                                    radius = if (isSel) 5.5.dp.toPx() else 3.5.dp.toPx(),
                                    center = pt,
                                )
                            }
                        }
                    }
                }

                // X-axis Labels
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround,
                ) {
                    activeSeries.forEachIndexed { idx, pt ->
                        Text(
                            text = pt.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (idx == inspectedIndex) FontWeight.ExtraBold else FontWeight.Normal,
                            color = if (idx == inspectedIndex) colors.cobalt else colors.textMuted,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // 3. Animated Karvonen Z1-Z5 HR Zones
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
            shadowElevation = if (colors.isDark) 0.dp else 3.dp,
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
                    Text(
                        text = "ناحیه‌های ضربان قلب (کاروونن)",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "استراحت ${HealmoRustBridge.toPersian(profile.restingHr)} • بیشینه ${HealmoRustBridge.toPersian(snap.maxHr)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                    )
                }

                snap.hrZones.forEachIndexed { idx, zone ->
                    HrZoneAnimatedBar(
                        zone = zone,
                        fillRatio = ((idx + 2) / 6f) * chartAnim.value,
                    )
                }
            }
        }

        // 4. Biometric Trend Lines (Resting HR, Sleep, Readiness)
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
            shadowElevation = if (colors.isDark) 0.dp else 3.dp,
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "روند زیست‌سنجی و ریکاوری",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LegendDot("آمادگی (٪)", colors.cobalt)
                    LegendDot("خواب (ساعت)", Color(0xFF8B5CF6))
                    LegendDot("ضربان استراحت", Color(0xFF10B981))
                }

                val gridColor = colors.border
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                ) {
                    val w = size.width
                    val h = size.height
                    val pad = 10.dp.toPx()
                    val usableH = (h - pad * 2).coerceAtLeast(10f)
                    for (i in 0..2) {
                        val y = pad + usableH * (i / 2f)
                        drawLine(gridColor, Offset(0f, y), Offset(w, y), 1.dp.toPx())
                    }
                    if (activeSeries.size >= 2) {
                        val stepX = w / (activeSeries.size - 1).coerceAtLeast(1)
                        val drawNormalizedCurve = { values: List<Float>, minV: Float, maxV: Float, strokeColor: Color ->
                            val span = (maxV - minV).coerceAtLeast(1f)
                            val pts = values.mapIndexed { idx, v ->
                                val norm = ((v - minV) / span).coerceIn(0f, 1f) * chartAnim.value
                                Offset(idx * stepX, pad + usableH * (1f - norm))
                            }
                            val path = Path().apply {
                                moveTo(pts.first().x, pts.first().y)
                                for (i in 0 until pts.lastIndex) {
                                    val p0 = pts[i]
                                    val p1 = pts[i + 1]
                                    val mx = (p0.x + p1.x) / 2f
                                    cubicTo(mx, p0.y, mx, p1.y, p1.x, p1.y)
                                }
                            }
                            drawPath(path, strokeColor, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))
                            pts.forEach { p -> drawCircle(strokeColor, radius = 3.dp.toPx(), center = p) }
                        }

                        drawNormalizedCurve(activeSeries.map { it.readinessScore.toFloat() }, 40f, 100f, colors.cobalt)
                        drawNormalizedCurve(activeSeries.map { it.sleepHours.toFloat() }, 4f, 10f, Color(0xFF8B5CF6))
                        drawNormalizedCurve(activeSeries.map { it.restingHr.toFloat() }, 45f, 85f, Color(0xFF10B981))
                    }
                }
            }
        }

        // 5. Sport Mix Donut Chart + CTA to Map
        val mixSlices = dash?.sportMix.orEmpty().ifEmpty {
            listOf(
                SportMixSlice("پدل", 90, 46, "#0066FF"),
                SportMixSlice("دویدن", 65, 34, "#10B981"),
                SportMixSlice("تاباتا", 40, 20, "#F59E0B"),
            )
        }
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
            shadowElevation = if (colors.isDark) 0.dp else 3.dp,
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
                        text = "ترکیب رشته‌های ورزشی",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "ثبت تمرین در نقشه ←",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (colors.isDark) colors.lime else colors.cobalt,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onGoMap)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    val totalMin = mixSlices.sumOf { it.minutes }.coerceAtLeast(1)
                    Box(
                        modifier = Modifier.size(110.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 14.dp.toPx()
                            var startAngle = -90f
                            mixSlices.forEach { slice ->
                                val sweep = (slice.minutes.toFloat() / totalMin) * 360f * chartAnim.value
                                drawArc(
                                    color = parseHexColor(slice.colorHex, colors.cobalt),
                                    startAngle = startAngle,
                                    sweepAngle = (sweep - 3f).coerceAtLeast(2f),
                                    useCenter = false,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                                )
                                startAngle += sweep
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = HealmoRustBridge.toPersian(totalMin),
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "دقیقه",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted,
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        mixSlices.forEach { slice ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(parseHexColor(slice.colorHex, colors.cobalt)),
                                    )
                                    Text(
                                        text = slice.sport,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textPrimary,
                                    )
                                }
                                Text(
                                    text = "${HealmoRustBridge.toPersian(slice.minutes)} د (${HealmoRustBridge.toPersian(slice.percent)}٪)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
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
private fun MiniMetricRingCard(
    title: String,
    valueText: String,
    progress: Float,
    ringColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HealmoTheme.colors
    val animated by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "miniRing",
    )
    val trackColor = colors.surfaceSubtle

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceInput,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier.size(46.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 5.dp.toPx()
                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = 360f * animated,
                        useCenter = false,
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
                Text(
                    text = "${HealmoRustBridge.toPersian((animated * 100).roundToInt())}٪",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.5.sp,
                    color = colors.textPrimary,
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textPrimary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun AnalyticsPulseChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val colors = HealmoTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceSubtle,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text = value, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary, maxLines = 1)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = colors.textMuted, maxLines = 1)
        }
    }
}

@Composable
private fun HrZoneAnimatedBar(
    zone: HrZone,
    fillRatio: Float,
) {
    val colors = HealmoTheme.colors
    val zColor = parseHexColor(zone.colorHex, colors.cobalt)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(shape = CircleShape, color = zColor.copy(alpha = 0.2f)) {
                    Text(
                        text = zone.zone,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                        color = if (zone.zone == "Z3" && !colors.isDark) colors.limeAccentText else zColor,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
                Text(
                    text = zone.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textPrimary,
                )
            }
            Text(
                text = "${HealmoRustBridge.toPersian(zone.minBpm)}–${HealmoRustBridge.toPersian(zone.maxBpm)} bpm",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(colors.surfaceSubtle),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fillRatio.coerceIn(0.12f, 1f))
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(zColor),
            )
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    val colors = HealmoTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
    }
}

// ============================================================================
// TAB 2: نقشه سه‌بعدی (MapLibre 3D OpenMapTiles + Isometric Fallback + Recorder)
// ============================================================================
@Composable
private fun Map3DAndWorkoutTabContent(
    state: HealmoUiState,
    viewModel: HealmoViewModel,
) {
    val colors = HealmoTheme.colors
    val context = LocalContext.current
    val workouts = state.workouts
    var selectedWorkoutId by remember(workouts.size) {
        mutableStateOf(workouts.firstOrNull()?.id ?: 1L)
    }
    val selectedWorkout = workouts.firstOrNull { it.id == selectedWorkoutId } ?: workouts.firstOrNull()

    // Live Recorder State
    var isRecording by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var liveSport by remember { mutableStateOf("دویدن") }
    var liveTitle by remember { mutableStateOf("") }
    var liveRpe by remember { mutableIntStateOf(7) }
    var livePoints by remember { mutableStateOf<List<GpsTrackPoint>>(emptyList()) }

    LaunchedEffect(isRecording) {
        while (isRecording) {
            delay(1000)
            elapsedSec += 1
            if (elapsedSec == 1 || elapsedSec % 5 == 0) {
                val stepIdx = livePoints.size
                val baseLat = 35.7782
                val baseLng = 51.3742
                val angle = stepIdx * 0.35
                val nextPt = GpsTrackPoint(
                    lat = baseLat + 0.0028 * sin(angle) + stepIdx * 0.00025,
                    lng = baseLng + 0.0028 * cos(angle) + stepIdx * 0.00025,
                    elevationM = 1480.0 + 18.0 * sin(angle * 0.7) + stepIdx * 1.4,
                    paceMinPerKm = (4.6 + 0.5 * cos(angle)).coerceIn(4.0, 6.5),
                    heartRate = (138 + liveRpe * 3 + (sin(angle) * 6).roundToInt()).coerceIn(115, 190),
                    elapsedSec = elapsedSec,
                )
                livePoints = livePoints + nextPt
            }
        }
    }

    val liveDistanceKm = remember(livePoints.size, elapsedSec) {
        if (elapsedSec == 0) 0.0 else (elapsedSec * 0.0031).coerceAtLeast(0.05)
    }
    val liveEstimate = remember(liveSport, elapsedSec, liveRpe, state.healthProfile.weightKg) {
        HealmoRustBridge.estimateWorkoutLoadModel(
            sport = liveSport,
            durationSec = elapsedSec,
            weightKg = state.healthProfile.weightKg,
            rpe = liveRpe,
        )
    }

    val activeRoute = remember(selectedWorkout, livePoints, isRecording) {
        val raw = if (isRecording && livePoints.size >= 2) {
            livePoints
        } else {
            selectedWorkout?.routePoints.orEmpty()
        }
        raw.ifEmpty {
            listOf(
                GpsTrackPoint(35.7782, 51.3742, 1482.0, 5.4, 132, 0),
                GpsTrackPoint(35.7798, 51.3758, 1488.0, 5.1, 141, 180),
                GpsTrackPoint(35.7819, 51.3774, 1497.0, 4.9, 149, 360),
                GpsTrackPoint(35.7841, 51.3792, 1510.0, 4.8, 156, 540),
                GpsTrackPoint(35.7859, 51.3816, 1524.0, 5.0, 161, 720),
                GpsTrackPoint(35.7848, 51.3843, 1516.0, 4.7, 158, 900),
                GpsTrackPoint(35.7824, 51.3831, 1502.0, 4.6, 153, 1080),
                GpsTrackPoint(35.7801, 51.3802, 1491.0, 4.8, 148, 1260),
                GpsTrackPoint(35.7785, 51.3771, 1484.0, 5.0, 142, 1440),
            )
        }
    }

    var scrubFraction by remember(activeRoute.size) { mutableFloatStateOf(0.5f) }
    val scrubIndex = (scrubFraction * (activeRoute.size - 1)).roundToInt().coerceIn(0, activeRoute.lastIndex)
    val scrubbedPoint = activeRoute[scrubIndex]

    var useIsometricMode by remember(state.isOffline) { mutableStateOf(state.isOffline) }
    var mapLibreRef by remember { mutableStateOf<MapLibreMap?>(null) }
    var flyoverPhase by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Route Selector & Map Mode Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "مسیر سه‌بعدی تمرین",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            Surface(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { useIsometricMode = !useIsometricMode },
                shape = CircleShape,
                color = colors.limeSoftBg,
                border = BorderStroke(1.dp, colors.limeSoftBorder),
            ) {
                Text(
                    text = if (useIsometricMode) "نمایش MapLibre 3D" else "نمای ایزومتریک آفلاین",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.limeAccentText,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }

        if (workouts.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                workouts.filter { it.routePoints.isNotEmpty() }.forEach { w ->
                    val active = w.id == selectedWorkout?.id
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { selectedWorkoutId = w.id },
                        shape = CircleShape,
                        color = if (active) colors.cobalt else colors.surface,
                        border = BorderStroke(1.dp, if (active) colors.cobalt else colors.border),
                    ) {
                        Text(
                            text = "${w.sport} • ${HealmoRustBridge.toPersianDecimal(w.distanceKm, 1)} ک‌م",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) Color.White else colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        // MapLibre 3D OpenMapTiles OR Compose 3D Isometric Route Canvas
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
            shadowElevation = if (colors.isDark) 0.dp else 4.dp,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp)
                    .clip(RoundedCornerShape(24.dp)),
            ) {
                if (!useIsometricMode) {
                    MapLibre3DRouteView(
                        route = activeRoute,
                        scrubbedPoint = scrubbedPoint,
                        isDarkMode = colors.isDark,
                        onMapReady = { map -> mapLibreRef = map },
                        onStyleErrorFallback = { useIsometricMode = true },
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Isometric3DRouteCanvas(
                        route = activeRoute,
                        scrubIndex = scrubIndex,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Top-start route pill
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    shape = CircleShape,
                    color = Color(0xCC0B0C0E),
                ) {
                    Text(
                        text = if (useIsometricMode) "شبیه‌ساز سه‌بعدی ایزومتریک" else "OpenMapTiles 3D • زاویه ۵۸°",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }

                // 3D Flyover Camera Button
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .clip(CircleShape)
                        .clickable {
                            if (useIsometricMode) {
                                flyoverPhase = (flyoverPhase + 1) % activeRoute.size
                                scrubFraction = flyoverPhase.toFloat() / (activeRoute.size - 1).coerceAtLeast(1)
                            } else {
                                val map = mapLibreRef
                                if (map != null) {
                                    flyoverPhase = (flyoverPhase + 1) % 3
                                    val targetPt = activeRoute[(activeRoute.size * (flyoverPhase + 1) / 4).coerceIn(0, activeRoute.lastIndex)]
                                    val pos = CameraPosition.Builder()
                                        .target(LatLng(targetPt.lat, targetPt.lng))
                                        .zoom(16.1 + flyoverPhase * 0.25)
                                        .tilt(58.0 + flyoverPhase * 2.0)
                                        .bearing((flyoverPhase * 115.0) % 360.0)
                                        .build()
                                    map.animateCamera(CameraUpdateFactory.newCameraPosition(pos), 2200)
                                }
                            }
                        },
                    shape = CircleShape,
                    color = colors.lime,
                    shadowElevation = 6.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FlightTakeoff,
                            contentDescription = null,
                            tint = colors.onLime,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "پرواز سه‌بعدی",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.onLime,
                        )
                    }
                }
            }
        }

        // Synchronized Elevation & Pace Scrub Chart
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "پروفایل ارتفاع و گام (اسکراب هم‌زمان)",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "ارتفاع ${HealmoRustBridge.toPersian(scrubbedPoint.elevationM.roundToInt())} م",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.cobalt,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AnalyticsPulseChip(
                        label = "گام (د/کم)",
                        value = HealmoRustBridge.toPersianDecimal(scrubbedPoint.paceMinPerKm, 1),
                        modifier = Modifier.weight(1f),
                    )
                    AnalyticsPulseChip(
                        label = "ضربان قلب",
                        value = "${HealmoRustBridge.toPersian(scrubbedPoint.heartRate)} bpm",
                        modifier = Modifier.weight(1f),
                    )
                    AnalyticsPulseChip(
                        label = "زمان مسیر",
                        value = formatSecondsPersian(scrubbedPoint.elapsedSec),
                        modifier = Modifier.weight(1f),
                    )
                }

                val elevColor = colors.cobalt
                val paceColor = Color(0xFF10B981)
                val gridColor = colors.border
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .pointerInput(activeRoute.size) {
                            detectTapGestures { offset ->
                                scrubFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            }
                        }
                        .pointerInput(activeRoute.size) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                scrubFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                            }
                        },
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val pad = 8.dp.toPx()
                        val usableH = (h - pad * 2).coerceAtLeast(10f)
                        drawLine(gridColor, Offset(0f, h - pad), Offset(w, h - pad), 1.dp.toPx())

                        val minElev = (activeRoute.minOfOrNull { it.elevationM } ?: 1450.0) - 5.0
                        val maxElev = (activeRoute.maxOfOrNull { it.elevationM } ?: 1520.0) + 5.0
                        val spanElev = (maxElev - minElev).coerceAtLeast(5.0)
                        val stepX = w / (activeRoute.size - 1).coerceAtLeast(1)

                        val elevPts = activeRoute.mapIndexed { idx, pt ->
                            val norm = ((pt.elevationM - minElev) / spanElev).toFloat().coerceIn(0f, 1f)
                            Offset(idx * stepX, pad + usableH * (1f - norm))
                        }

                        if (elevPts.size >= 2) {
                            val areaPath = Path().apply {
                                moveTo(elevPts.first().x, h - pad)
                                elevPts.forEach { lineTo(it.x, it.y) }
                                lineTo(elevPts.last().x, h - pad)
                                close()
                            }
                            drawPath(
                                path = areaPath,
                                brush = Brush.verticalGradient(
                                    listOf(elevColor.copy(alpha = 0.32f), Color.Transparent),
                                ),
                            )
                            val linePath = Path().apply {
                                moveTo(elevPts.first().x, elevPts.first().y)
                                for (i in 0 until elevPts.lastIndex) {
                                    val p0 = elevPts[i]
                                    val p1 = elevPts[i + 1]
                                    val mx = (p0.x + p1.x) / 2f
                                    cubicTo(mx, p0.y, mx, p1.y, p1.x, p1.y)
                                }
                            }
                            drawPath(linePath, elevColor, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))

                            val pacePts = activeRoute.mapIndexed { idx, pt ->
                                val norm = ((7.0 - pt.paceMinPerKm) / 3.5).toFloat().coerceIn(0.05f, 0.95f)
                                Offset(idx * stepX, pad + usableH * (1f - norm))
                            }
                            val pacePath = Path().apply {
                                moveTo(pacePts.first().x, pacePts.first().y)
                                for (i in 0 until pacePts.lastIndex) {
                                    val p0 = pacePts[i]
                                    val p1 = pacePts[i + 1]
                                    val mx = (p0.x + p1.x) / 2f
                                    cubicTo(mx, p0.y, mx, p1.y, p1.x, p1.y)
                                }
                            }
                            drawPath(pacePath, paceColor, style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round))
                        }

                        // Scrub cursor
                        val sx = scrubFraction * w
                        drawLine(
                            color = colors.lime,
                            start = Offset(sx, 0f),
                            end = Offset(sx, h),
                            strokeWidth = 2.dp.toPx(),
                        )
                        val activeY = elevPts.getOrNull(scrubIndex)?.y ?: (h / 2f)
                        drawCircle(colors.lime, radius = 6.dp.toPx(), center = Offset(sx, activeY))
                        drawCircle(colors.onLime, radius = 2.5.dp.toPx(), center = Offset(sx, activeY))
                    }
                }
            }
        }

        // Live Stopwatch Recorder + RPE 1–10 + Submit Workout
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, if (isRecording) colors.limeSoftBorder else colors.border),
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
                        text = "ثبت زنده تمرین و فشار درک‌شده (RPE)",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                    )
                    Surface(
                        shape = CircleShape,
                        color = if (isRecording) colors.limeSoftBg else colors.surfaceSubtle,
                    ) {
                        Text(
                            text = formatSecondsPersian(elapsedSec),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = if (isRecording) colors.limeAccentText else colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }

                // Sport Selector Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("دویدن", "پدل", "تنیس", "فوتسال", "یوگا و تندرستی").forEach { sp ->
                        val active = liveSport == sp
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { liveSport = sp },
                            shape = CircleShape,
                            color = if (active) colors.lime else colors.surfaceInput,
                            border = BorderStroke(1.dp, if (active) colors.lime else colors.border),
                        ) {
                            Text(
                                text = sp,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) colors.onLime else colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = liveTitle,
                    onValueChange = { liveTitle = it },
                    label = { Text("عنوان جلسه تمرین (اختیاری)") },
                    placeholder = { Text("مثلاً: دوی عصرگاهی پارک ملت") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )

                // Live Rust Metrics
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AnalyticsPulseChip(
                        label = "مسافت",
                        value = "${HealmoRustBridge.toPersianDecimal(liveDistanceKm, 2)} ک‌م",
                        modifier = Modifier.weight(1f),
                    )
                    AnalyticsPulseChip(
                        label = "کالری (Rust)",
                        value = "${HealmoRustBridge.toPersian(liveEstimate.caloriesKcal)} ک‌کال",
                        modifier = Modifier.weight(1f),
                    )
                    AnalyticsPulseChip(
                        label = "TRIMP",
                        value = HealmoRustBridge.toPersian(liveEstimate.trimpScore),
                        modifier = Modifier.weight(1f),
                    )
                }

                // RPE 1-10 Slider
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("شدت درک‌شده (RPE ۱–۱۰)", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                        Text(
                            text = "${HealmoRustBridge.toPersian(liveRpe)} از ۱۰",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.cobalt,
                        )
                    }
                    Slider(
                        value = liveRpe.toFloat(),
                        onValueChange = { liveRpe = it.roundToInt().coerceIn(1, 10) },
                        valueRange = 1f..10f,
                        steps = 8,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.lime,
                            activeTrackColor = colors.cobalt,
                        ),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { isRecording = !isRecording },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRecording) colors.cobalt else colors.lime,
                            contentColor = if (isRecording) Color.White else colors.onLime,
                        ),
                    ) {
                        Icon(
                            imageVector = if (isRecording) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isRecording) "توقف موقت" else if (elapsedSec > 0) "ادامه ضبط" else "شروع ضبط",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }

                    Button(
                        onClick = {
                            isRecording = false
                            val dur = elapsedSec.coerceAtLeast(300)
                            val dist = liveDistanceKm.takeIf { it > 0.05 } ?: 2.4
                            viewModel.createWorkout(
                                title = liveTitle.ifBlank { "تمرین $liveSport" },
                                sport = liveSport,
                                durationSec = dur,
                                distanceKm = dist,
                                rpe = liveRpe,
                                avgHr = (132 + liveRpe * 4).coerceIn(110, 192),
                                elevationGainM = (dist * 11).roundToInt(),
                                notes = "ثبت‌شده با کرنومتر زنده هیلمو",
                                routePoints = livePoints,
                                onSuccess = {
                                    elapsedSec = 0
                                    livePoints = emptyList()
                                    liveTitle = ""
                                },
                            )
                        },
                        enabled = !state.savingWorkout,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.surfaceElevated,
                            contentColor = colors.textPrimary,
                        ),
                        border = BorderStroke(1.dp, colors.border),
                    ) {
                        Icon(Icons.Rounded.Save, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (state.savingWorkout) "در حال ثبت..." else "ذخیره تمرین",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }

        // Logged Workouts List with Kudos Toggle
        Text(
            text = "کارنامه تمرین‌های اخیر",
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
        )

        workouts.forEach { w ->
            WorkoutLogCard(
                workout = w,
                selected = w.id == selectedWorkout?.id,
                togglingKudos = state.togglingKudosWorkoutId == w.id,
                onSelectRoute = { selectedWorkoutId = w.id },
                onToggleKudos = { viewModel.toggleWorkoutKudos(w.id) },
            )
        }
    }
}

@Composable
private fun MapLibre3DRouteView(
    route: List<GpsTrackPoint>,
    scrubbedPoint: GpsTrackPoint,
    isDarkMode: Boolean,
    onMapReady: (MapLibreMap) -> Unit,
    onStyleErrorFallback: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    remember(context) {
        MapLibre.getInstance(context.applicationContext)
        true
    }

    val mapView = remember {
        MapView(context).apply { onCreate(null) }
    }
    var mapInstance by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleReady by remember { mutableStateOf(false) }

    val styleUrl = if (isDarkMode) {
        "https://tiles.openfreemap.org/styles/dark"
    } else {
        "https://tiles.openfreemap.org/styles/liberty"
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    // Apply style and layers when styleUrl or route changes
    LaunchedEffect(mapInstance, styleUrl) {
        val map = mapInstance ?: return@LaunchedEffect
        styleReady = false
        map.setStyle(Style.Builder().fromUri(styleUrl)) { style ->
            styleReady = true
            try {
                // Enable 3D buildings if OpenMapTiles vector source is available
                if (style.getSource("openmaptiles") != null && style.getLayer("healmo-3d-buildings") == null) {
                    val buildingLayer = FillExtrusionLayer("healmo-3d-buildings", "openmaptiles").apply {
                        setSourceLayer("building")
                        setProperties(
                            PropertyFactory.fillExtrusionColor(if (isDarkMode) "#262B38" else "#DCE4F0"),
                            PropertyFactory.fillExtrusionOpacity(0.75f),
                            PropertyFactory.fillExtrusionHeight(Expression.get("render_height")),
                            PropertyFactory.fillExtrusionBase(Expression.get("render_min_height")),
                        )
                    }
                    style.addLayer(buildingLayer)
                }
            } catch (_: Throwable) {
            }

            syncRouteLayersOnStyle(style, route, scrubbedPoint, isDarkMode)
            val center = route[route.size / 2]
            map.cameraPosition = CameraPosition.Builder()
                .target(LatLng(center.lat, center.lng))
                .zoom(15.5)
                .tilt(58.0)
                .bearing(32.0)
                .build()
        }
    }

    LaunchedEffect(styleReady, route, scrubbedPoint, isDarkMode) {
        if (!styleReady) return@LaunchedEffect
        mapInstance?.getStyle { style ->
            syncRouteLayersOnStyle(style, route, scrubbedPoint, isDarkMode)
        }
    }

    AndroidView(
        modifier = modifier,
        factory = {
            mapView.addOnDidFailLoadingMapListener {
                onStyleErrorFallback()
            }
            mapView.getMapAsync { map ->
                mapInstance = map
                onMapReady(map)
                map.uiSettings.isCompassEnabled = true
                map.uiSettings.isTiltGesturesEnabled = true
                map.uiSettings.isRotateGesturesEnabled = true
            }
            mapView
        },
    )
}

private fun syncRouteLayersOnStyle(
    style: Style,
    route: List<GpsTrackPoint>,
    scrubbedPoint: GpsTrackPoint,
    isDarkMode: Boolean,
) {
    if (route.size < 2) return
    val linePoints = route.map { Point.fromLngLat(it.lng, it.lat) }
    val routeFeature = Feature.fromGeometry(LineString.fromLngLats(linePoints))
    val markerFeature = Feature.fromGeometry(Point.fromLngLat(scrubbedPoint.lng, scrubbedPoint.lat))

    val routeSrcId = "healmo-route-src"
    val markerSrcId = "healmo-scrub-src"

    val existingRouteSrc = style.getSourceAs<GeoJsonSource>(routeSrcId)
    if (existingRouteSrc != null) {
        existingRouteSrc.setGeoJson(routeFeature)
    } else {
        style.addSource(GeoJsonSource(routeSrcId, routeFeature))
        style.addLayer(
            LineLayer("healmo-route-line", routeSrcId).withProperties(
                PropertyFactory.lineColor(if (isDarkMode) "#C7F636" else "#0066FF"),
                PropertyFactory.lineWidth(5.5f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
            ),
        )
    }

    val existingMarkerSrc = style.getSourceAs<GeoJsonSource>(markerSrcId)
    if (existingMarkerSrc != null) {
        existingMarkerSrc.setGeoJson(markerFeature)
    } else {
        style.addSource(GeoJsonSource(markerSrcId, markerFeature))
        style.addLayer(
            CircleLayer("healmo-scrub-marker", markerSrcId).withProperties(
                PropertyFactory.circleColor("#C7F636"),
                PropertyFactory.circleRadius(7.5f),
                PropertyFactory.circleStrokeColor("#0B0C0E"),
                PropertyFactory.circleStrokeWidth(2.5f),
            ),
        )
    }
}

@Composable
private fun Isometric3DRouteCanvas(
    route: List<GpsTrackPoint>,
    scrubIndex: Int,
    modifier: Modifier = Modifier,
) {
    val colors = HealmoTheme.colors
    val bgTop = if (colors.isDark) Color(0xFF0E131F) else Color(0xFFEAF1FB)
    val bgBottom = if (colors.isDark) Color(0xFF151C2B) else Color(0xFFF6F9FF)
    val gridStroke = if (colors.isDark) Color(0x22FFFFFF) else Color(0x220066FF)
    val blockColor = if (colors.isDark) Color(0xFF232C42) else Color(0xFFD0DCF0)
    val blockTop = if (colors.isDark) Color(0xFF2F3B58) else Color(0xFFE3ECFA)
    val routeColor = if (colors.isDark) colors.lime else colors.cobalt

    Canvas(
        modifier = modifier.background(Brush.verticalGradient(listOf(bgTop, bgBottom))),
    ) {
        val w = size.width
        val h = size.height
        val pad = 32.dp.toPx()

        // Isometric grid floor
        for (i in 0..8) {
            val t = i / 8f
            val y = h * 0.25f + t * h * 0.65f
            drawLine(gridStroke, Offset(0f, y), Offset(w, y - h * 0.14f), 1.dp.toPx())
            val x = w * t
            drawLine(gridStroke, Offset(x, h * 0.12f), Offset(x + w * 0.16f, h), 1.dp.toPx())
        }

        // Stylized 3D extruded buildings around route
        val buildings = listOf(
            Triple(0.14f, 0.36f, 34f),
            Triple(0.28f, 0.24f, 48f),
            Triple(0.76f, 0.30f, 42f),
            Triple(0.84f, 0.62f, 28f),
            Triple(0.18f, 0.72f, 36f),
        )
        buildings.forEach { (bxFrac, byFrac, bh) ->
            val bx = w * bxFrac
            val by = h * byFrac
            val bw = 26.dp.toPx()
            drawRect(blockColor, topLeft = Offset(bx, by - bh), size = Size(bw, bh))
            drawRect(blockTop, topLeft = Offset(bx - 4f, by - bh - 8f), size = Size(bw + 4f, 10f))
        }

        if (route.size >= 2) {
            val minLat = route.minOf { it.lat }
            val maxLat = route.maxOf { it.lat }
            val minLng = route.minOf { it.lng }
            val maxLng = route.maxOf { it.lng }
            val minElev = route.minOf { it.elevationM }
            val maxElev = route.maxOf { it.elevationM }
            val latSpan = (maxLat - minLat).coerceAtLeast(0.0005)
            val lngSpan = (maxLng - minLng).coerceAtLeast(0.0005)
            val elevSpan = (maxElev - minElev).coerceAtLeast(5.0)

            val projected = route.map { pt ->
                val nx = ((pt.lng - minLng) / lngSpan).toFloat()
                val ny = ((pt.lat - minLat) / latSpan).toFloat()
                val nz = ((pt.elevationM - minElev) / elevSpan).toFloat()
                val isoX = pad + (nx * 0.72f + (1f - ny) * 0.22f) * (w - pad * 2)
                val isoY = h - pad - (ny * 0.62f + nx * 0.14f) * (h - pad * 2) - nz * 26.dp.toPx()
                Offset(isoX, isoY)
            }

            // Ground shadow path
            val shadowPath = Path().apply {
                moveTo(projected.first().x, projected.first().y + 18.dp.toPx())
                projected.drop(1).forEach { lineTo(it.x, it.y + 18.dp.toPx()) }
            }
            drawPath(shadowPath, Color.Black.copy(alpha = 0.14f), style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))

            // Elevated 3D path
            val mainPath = Path().apply {
                moveTo(projected.first().x, projected.first().y)
                projected.drop(1).forEach { lineTo(it.x, it.y) }
            }
            drawPath(mainPath, routeColor, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))

            val activePt = projected[scrubIndex.coerceIn(0, projected.lastIndex)]
            drawCircle(colors.lime, radius = 9.dp.toPx(), center = activePt)
            drawCircle(colors.onLime, radius = 4.dp.toPx(), center = activePt)
        }
    }
}

@Composable
private fun WorkoutLogCard(
    workout: WorkoutSession,
    selected: Boolean,
    togglingKudos: Boolean,
    onSelectRoute: () -> Unit,
    onToggleKudos: () -> Unit,
) {
    val colors = HealmoTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onSelectRoute),
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, if (selected) colors.cobalt else colors.border),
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
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.limeSoftBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = sportIconVector(workout.sport),
                            contentDescription = null,
                            tint = colors.limeAccentText,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column {
                        Text(
                            text = workout.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${workout.sport} • ${HealmoRustBridge.toPersian(workout.dateLabel)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                        )
                    }
                }

                // Kudos Toggle Button
                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(enabled = !togglingKudos, onClick = onToggleKudos),
                    shape = CircleShape,
                    color = if (workout.hasKudos) colors.limeSoftBg else colors.surfaceInput,
                    border = BorderStroke(1.dp, if (workout.hasKudos) colors.limeSoftBorder else colors.border),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (workout.hasKudos) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "تشویق",
                            tint = if (workout.hasKudos) Color(0xFFEF4444) else colors.textMuted,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = HealmoRustBridge.toPersian(workout.kudosCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (workout.hasKudos) colors.limeAccentText else colors.textSecondary,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AnalyticsPulseChip(
                    label = "مدت",
                    value = formatSecondsPersian(workout.durationSec),
                    modifier = Modifier.weight(1f),
                )
                AnalyticsPulseChip(
                    label = "کالری",
                    value = "${HealmoRustBridge.toPersian(workout.caloriesKcal)} ک‌کال",
                    modifier = Modifier.weight(1f),
                )
                AnalyticsPulseChip(
                    label = "TRIMP / RPE",
                    value = "${HealmoRustBridge.toPersian(workout.trimpScore)} / ${HealmoRustBridge.toPersian(workout.rpe)}",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

// ============================================================================
// TAB 3: تاباتا (Tabata & HIIT Studio)
// ============================================================================
@Composable
private fun TabataStudioTabContent(
    state: HealmoUiState,
    viewModel: HealmoViewModel,
) {
    val colors = HealmoTheme.colors
    val presets = state.tabataPresets.ifEmpty {
        listOf(
            TabataPreset(1L, "تاباتا کلاسیک چربی‌سوز", 20, 10, 8, 1, 60, "تاباتا", false),
            TabataPreset(2L, "HIIT قدرتی راکتی", 30, 15, 6, 2, 60, "پدل", false),
            TabataPreset(3L, "چابکی و سرعت (اسپرینت)", 15, 15, 10, 1, 45, "دویدن", false),
        )
    }

    var selectedPresetId by remember { mutableStateOf(presets.first().id) }
    var workSec by remember { mutableIntStateOf(20) }
    var restSec by remember { mutableIntStateOf(10) }
    var rounds by remember { mutableIntStateOf(8) }
    var sets by remember { mutableIntStateOf(1) }
    var setRestSec by remember { mutableIntStateOf(60) }
    var activeSport by remember { mutableStateOf("تاباتا") }
    var customPresetName by remember { mutableStateOf("") }
    var showSavePreset by remember { mutableStateOf(false) }

    var phase by remember { mutableStateOf(TabataPhase.IDLE) }
    var isRunning by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var currentRound by remember { mutableIntStateOf(1) }
    var currentSet by remember { mutableIntStateOf(1) }
    var secondsLeft by remember { mutableIntStateOf(workSec) }
    var totalElapsedSec by remember { mutableIntStateOf(0) }
    var rpe by remember { mutableIntStateOf(8) }

    val toneGen = remember {
        try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 75)
        } catch (_: Throwable) {
            null
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            try {
                toneGen?.release()
            } catch (_: Throwable) {
            }
        }
    }

    fun playPip(tone: Int, durationMs: Int) {
        if (isMuted) return
        try {
            toneGen?.startTone(tone, durationMs)
        } catch (_: Throwable) {
        }
    }

    LaunchedEffect(isRunning, phase, workSec, restSec, rounds, sets, setRestSec) {
        while (isRunning && phase != TabataPhase.IDLE && phase != TabataPhase.FINISHED) {
            delay(1000)
            if (phase == TabataPhase.WORK || phase == TabataPhase.REST || phase == TabataPhase.SET_REST) {
                totalElapsedSec += 1
            }
            if (secondsLeft > 1) {
                secondsLeft -= 1
                if (secondsLeft <= 3) {
                    playPip(ToneGenerator.TONE_PROP_BEEP, 110)
                }
            } else {
                playPip(ToneGenerator.TONE_PROP_ACK, 220)
                when (phase) {
                    TabataPhase.PREPARE -> {
                        phase = TabataPhase.WORK
                        secondsLeft = workSec
                    }
                    TabataPhase.WORK -> {
                        if (currentRound < rounds) {
                            phase = TabataPhase.REST
                            secondsLeft = restSec
                        } else if (currentSet < sets) {
                            phase = TabataPhase.SET_REST
                            secondsLeft = setRestSec
                        } else {
                            phase = TabataPhase.FINISHED
                            isRunning = false
                            secondsLeft = 0
                        }
                    }
                    TabataPhase.REST -> {
                        currentRound += 1
                        phase = TabataPhase.WORK
                        secondsLeft = workSec
                    }
                    TabataPhase.SET_REST -> {
                        currentSet += 1
                        currentRound = 1
                        phase = TabataPhase.WORK
                        secondsLeft = workSec
                    }
                    else -> isRunning = false
                }
            }
        }
    }

    val phaseTotalSec = when (phase) {
        TabataPhase.PREPARE -> 5
        TabataPhase.WORK -> workSec
        TabataPhase.REST -> restSec
        TabataPhase.SET_REST -> setRestSec
        else -> workSec
    }.coerceAtLeast(1)

    val targetRingProgress = when (phase) {
        TabataPhase.IDLE -> 1f
        TabataPhase.FINISHED -> 0f
        else -> (secondsLeft.toFloat() / phaseTotalSec.toFloat()).coerceIn(0f, 1f)
    }
    val ringProgress by animateFloatAsState(
        targetValue = targetRingProgress,
        animationSpec = tween(450, easing = FastOutSlowInEasing),
        label = "tabataRing",
    )
    val ringColor by animateColorAsState(
        targetValue = when (phase) {
            TabataPhase.WORK -> colors.lime
            TabataPhase.REST -> Color(0xFF10B981)
            TabataPhase.SET_REST -> Color(0xFFF59E0B)
            TabataPhase.PREPARE -> colors.cobalt
            TabataPhase.FINISHED -> Color(0xFF10B981)
            TabataPhase.IDLE -> colors.cobalt
        },
        label = "tabataColor",
    )

    val liveLoad = remember(activeSport, totalElapsedSec, rpe, state.healthProfile.weightKg) {
        HealmoRustBridge.estimateWorkoutLoadModel(
            sport = activeSport,
            durationSec = totalElapsedSec,
            weightKg = state.healthProfile.weightKg,
            rpe = rpe,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Preset Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            presets.forEach { p ->
                val active = selectedPresetId == p.id
                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            selectedPresetId = p.id
                            workSec = p.workSec
                            restSec = p.restSec
                            rounds = p.rounds
                            sets = p.sets
                            setRestSec = p.setRestSec
                            activeSport = p.sport
                            isRunning = false
                            phase = TabataPhase.IDLE
                            currentRound = 1
                            currentSet = 1
                            secondsLeft = p.workSec
                            totalElapsedSec = 0
                        },
                    shape = CircleShape,
                    color = if (active) colors.lime else colors.surface,
                    border = BorderStroke(1.dp, if (active) colors.lime else colors.border),
                ) {
                    Text(
                        text = p.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) colors.onLime else colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
            }
        }

        // Animated Circular Phase Ring Card
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
            shadowElevation = if (colors.isDark) 0.dp else 4.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = ringColor.copy(alpha = 0.16f),
                    ) {
                        Text(
                            text = phase.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (phase == TabataPhase.WORK && !colors.isDark) colors.limeAccentText else ringColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }

                    IconButton(onClick = { isMuted = !isMuted }) {
                        Icon(
                            imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = if (isMuted) "بی‌صدا" else "صدا روشن",
                            tint = colors.textSecondary,
                        )
                    }
                }

                Box(
                    modifier = Modifier.size(190.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val trackColor = colors.surfaceSubtle
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 14.dp.toPx()
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(stroke, cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * ringProgress,
                            useCenter = false,
                            style = Stroke(stroke, cap = StrokeCap.Round),
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formatSecondsPersian(secondsLeft),
                            style = MaterialTheme.typography.displayLarge,
                            fontSize = 38.sp,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "راند ${HealmoRustBridge.toPersian(currentRound)} از ${HealmoRustBridge.toPersian(rounds)} • ست ${HealmoRustBridge.toPersian(currentSet)}/${HealmoRustBridge.toPersian(sets)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                        )
                    }
                }

                // Live Rust Calorie & TRIMP counter
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AnalyticsPulseChip(
                        label = "زمان کل",
                        value = formatSecondsPersian(totalElapsedSec),
                        modifier = Modifier.weight(1f),
                    )
                    AnalyticsPulseChip(
                        label = "کالری زنده (Rust)",
                        value = "${HealmoRustBridge.toPersian(liveLoad.caloriesKcal)} ک‌کال",
                        modifier = Modifier.weight(1f),
                    )
                    AnalyticsPulseChip(
                        label = "TRIMP",
                        value = HealmoRustBridge.toPersian(liveLoad.trimpScore),
                        modifier = Modifier.weight(1f),
                    )
                }

                // Timer Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            if (phase == TabataPhase.IDLE || phase == TabataPhase.FINISHED) {
                                phase = TabataPhase.PREPARE
                                currentRound = 1
                                currentSet = 1
                                secondsLeft = 5
                                totalElapsedSec = 0
                                isRunning = true
                                playPip(ToneGenerator.TONE_PROP_BEEP, 120)
                            } else {
                                isRunning = !isRunning
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.lime,
                            contentColor = colors.onLime,
                        ),
                    ) {
                        Icon(
                            imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isRunning) "مکث" else if (phase == TabataPhase.IDLE || phase == TabataPhase.FINISHED) "شروع تاباتا" else "ادامه",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            isRunning = false
                            phase = TabataPhase.IDLE
                            currentRound = 1
                            currentSet = 1
                            secondsLeft = workSec
                            totalElapsedSec = 0
                        },
                        modifier = Modifier.height(48.dp),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, colors.border),
                    ) {
                        Icon(Icons.Rounded.Stop, null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("بازنشانی", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    }
                }

                // 1-Tap Log to Workout History
                val plannedTotalSec = ((workSec + restSec) * rounds * sets).coerceAtLeast(60)
                Button(
                    onClick = {
                        val dur = if (totalElapsedSec >= 20) totalElapsedSec else plannedTotalSec
                        viewModel.createWorkout(
                            title = "تمرین تناوبی $activeSport (${HealmoRustBridge.toPersian(rounds)} راند)",
                            sport = activeSport,
                            durationSec = dur,
                            distanceKm = 0.0,
                            rpe = rpe,
                            avgHr = (148 + rpe * 2).coerceIn(130, 192),
                            notes = "کار ${workSec}ث / استراحت ${restSec}ث × ${rounds} راند × ${sets} ست",
                        )
                    },
                    enabled = !state.savingWorkout,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.cobalt,
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (state.savingWorkout) "در حال ثبت..." else "ثبت در کارنامه تمرینی",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }

        // Custom Interval Steppers + Save Preset
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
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
                    Text(
                        text = "تنظیم دستی بازه‌های تناوبی",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = if (showSavePreset) "بستن" else "+ ذخیره پریست",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.cobalt,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { showSavePreset = !showSavePreset }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }

                IntervalStepperRow("زمان کار (ثانیه)", workSec, 5) {
                    workSec = (workSec + it).coerceIn(5, 180)
                    if (phase == TabataPhase.IDLE) secondsLeft = workSec
                }
                IntervalStepperRow("زمان استراحت (ثانیه)", restSec, 5) {
                    restSec = (restSec + it).coerceIn(5, 120)
                }
                IntervalStepperRow("تعداد راند", rounds, 1) {
                    rounds = (rounds + it).coerceIn(1, 24)
                }
                IntervalStepperRow("تعداد ست", sets, 1) {
                    sets = (sets + it).coerceIn(1, 8)
                }
                IntervalStepperRow("استراحت بین ست (ثانیه)", setRestSec, 15) {
                    setRestSec = (setRestSec + it).coerceIn(15, 240)
                }
                IntervalStepperRow("شدت هدف (RPE)", rpe, 1) {
                    rpe = (rpe + it).coerceIn(1, 10)
                }

                AnimatedVisibility(visible = showSavePreset) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = customPresetName,
                            onValueChange = { customPresetName = it },
                            label = { Text("نام پریست سفارشی") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                        )
                        Button(
                            onClick = {
                                viewModel.createTabataPreset(
                                    name = customPresetName.ifBlank { "تاباتای من (${HealmoRustBridge.toPersian(workSec)}/${HealmoRustBridge.toPersian(restSec)})" },
                                    workSec = workSec,
                                    restSec = restSec,
                                    rounds = rounds,
                                    sets = sets,
                                    setRestSec = setRestSec,
                                    sport = activeSport,
                                )
                                customPresetName = ""
                                showSavePreset = false
                            },
                            enabled = !state.savingTabataPreset,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.lime, contentColor = colors.onLime),
                        ) {
                            Text("ذخیره", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IntervalStepperRow(
    label: String,
    value: Int,
    step: Int,
    onDelta: (Int) -> Unit,
) {
    val colors = HealmoTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable { onDelta(-step) },
                shape = CircleShape,
                color = colors.surfaceInput,
                border = BorderStroke(1.dp, colors.border),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Remove, null, tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                }
            }
            Text(
                text = HealmoRustBridge.toPersian(value),
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
                modifier = Modifier.width(42.dp),
                textAlign = TextAlign.Center,
            )
            Surface(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable { onDelta(step) },
                shape = CircleShape,
                color = colors.limeSoftBg,
                border = BorderStroke(1.dp, colors.limeSoftBorder),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Add, null, tint = colors.limeAccentText, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

// ============================================================================
// TAB 4: سلامت و بدن (Daily Check-in + Baseline Body Profile)
// ============================================================================
@Composable
private fun HealthAndBodyTabContent(
    state: HealmoUiState,
    viewModel: HealmoViewModel,
) {
    val colors = HealmoTheme.colors
    val daily = state.dailyHealth
    val profile = state.healthProfile

    // Daily Check-in Form State
    var sleepHours by remember(daily.sleepHours) { mutableDoubleStateOf(daily.sleepHours) }
    var sleepQuality by remember(daily.sleepQuality) { mutableIntStateOf(daily.sleepQuality) }
    var waterMl by remember(daily.waterMl) { mutableIntStateOf(daily.waterMl) }
    var steps by remember(daily.steps) { mutableIntStateOf(daily.steps) }
    var mood by remember(daily.mood) { mutableStateOf(daily.mood) }
    var soreness by remember(daily.soreness) { mutableIntStateOf(daily.soreness) }
    var stress by remember(daily.stress) { mutableIntStateOf(daily.stress) }

    // Body Profile Form State
    var ageText by remember(profile.age) { mutableStateOf(profile.age.toString()) }
    var gender by remember(profile.gender) { mutableStateOf(profile.gender) }
    var heightText by remember(profile.heightCm) { mutableStateOf(profile.heightCm.roundToInt().toString()) }
    var weightText by remember(profile.weightKg) { mutableStateOf(profile.weightKg.toString()) }
    var rhrText by remember(profile.restingHr) { mutableStateOf(profile.restingHr.toString()) }
    var injuriesText by remember(profile.injuries) { mutableStateOf(profile.injuries) }

    val parsedAge = parseAsciiInt(ageText) ?: profile.age
    val parsedHeight = parseAsciiDouble(heightText) ?: profile.heightCm
    val parsedWeight = parseAsciiDouble(weightText) ?: profile.weightKg
    val parsedRhr = parseAsciiInt(rhrText) ?: profile.restingHr

    val liveSnapshot: HealthSnapshot = remember(
        parsedWeight,
        parsedHeight,
        parsedAge,
        gender,
        parsedRhr,
        sleepHours,
        sleepQuality,
        soreness,
        stress,
        steps,
        waterMl,
        profile.waterGoalMl,
    ) {
        HealmoRustBridge.computeHealthSnapshotModel(
            weightKg = parsedWeight,
            heightCm = parsedHeight,
            age = parsedAge,
            gender = gender,
            restingHr = parsedRhr,
            sleepHours = sleepHours,
            sleepQuality = sleepQuality,
            soreness = soreness,
            stress = stress,
            steps = steps,
            waterMl = waterMl,
            waterGoalMl = profile.waterGoalMl,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. 30-Second Daily Check-in Card
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
            shadowElevation = if (colors.isDark) 0.dp else 3.dp,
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
                        text = "چک‌اپ ۳۰ ثانیه‌ای امروز",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Surface(shape = CircleShape, color = colors.limeSoftBg) {
                        Text(
                            text = "آمادگی زنده: ${HealmoRustBridge.toPersian(liveSnapshot.readinessScore)}٪",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.limeAccentText,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }

                // Sleep Slider
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("مدت خواب دیشب", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                        Text(
                            text = "${HealmoRustBridge.toPersianDecimal(sleepHours, 1)} ساعت",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.cobalt,
                        )
                    }
                    Slider(
                        value = sleepHours.toFloat(),
                        onValueChange = { sleepHours = ((it * 2f).roundToInt() / 2.0) },
                        valueRange = 3f..12f,
                        steps = 17,
                        colors = SliderDefaults.colors(thumbColor = colors.lime, activeTrackColor = colors.cobalt),
                    )
                }

                // Sleep Quality 1..5
                ScaleSelectorRow("کیفیت خواب (۱ تا ۵)", sleepQuality) { sleepQuality = it }

                // Water Tracker (+250 ml)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceInput,
                    border = BorderStroke(1.dp, colors.border),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.WaterDrop, null, tint = Color(0xFF0EA5E9), modifier = Modifier.size(18.dp))
                                Text("آب مصرفی امروز", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                            }
                            Text(
                                text = "${HealmoRustBridge.toPersian(waterMl)} از ${HealmoRustBridge.toPersian(profile.waterGoalMl)} میلی‌لیتر",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (waterMl.toFloat() / profile.waterGoalMl.coerceAtLeast(500)).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape),
                            color = Color(0xFF0EA5E9),
                            trackColor = colors.surfaceSubtle,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = { waterMl = (waterMl + 250).coerceAtMost(6000) },
                                modifier = Modifier.weight(1f),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = colors.lime, contentColor = colors.onLime),
                            ) {
                                Text("+۲۵۰ میلی‌لیتر", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = { waterMl = (waterMl - 250).coerceAtLeast(0) },
                                shape = CircleShape,
                                border = BorderStroke(1.dp, colors.border),
                            ) {
                                Text("-۲۵۰", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                            }
                        }
                    }
                }

                // Steps Quick Stepper
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "تعداد گام: ${HealmoRustBridge.toPersian(steps)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textPrimary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { steps = (steps - 1000).coerceAtLeast(0) },
                            shape = CircleShape,
                            color = colors.surfaceInput,
                            border = BorderStroke(1.dp, colors.border),
                        ) {
                            Text("-۱٬۰۰۰", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
                        }
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { steps = (steps + 1000).coerceAtMost(50000) },
                            shape = CircleShape,
                            color = colors.limeSoftBg,
                            border = BorderStroke(1.dp, colors.limeSoftBorder),
                        ) {
                            Text("+۱٬۰۰۰", style = MaterialTheme.typography.labelSmall, color = colors.limeAccentText, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
                        }
                    }
                }

                // Mood Chips
                Text("حال‌وهوای امروز", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("پرانرژی", "متعادل", "خسته", "پراسترس").forEach { m ->
                        val active = mood == m
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { mood = m },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) colors.lime else colors.surfaceInput,
                            border = BorderStroke(1.dp, if (active) colors.lime else colors.border),
                        ) {
                            Text(
                                text = m,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) colors.onLime else colors.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }
                    }
                }

                ScaleSelectorRow("کوفتگی عضلانی (۱ کم – ۵ زیاد)", soreness) { soreness = it }
                ScaleSelectorRow("سطح استرس (۱ کم – ۵ زیاد)", stress) { stress = it }

                Button(
                    onClick = {
                        viewModel.submitDailyHealth(
                            sleepHours = sleepHours,
                            sleepQuality = sleepQuality,
                            waterMl = waterMl,
                            steps = steps,
                            mood = mood,
                            soreness = soreness,
                            stress = stress,
                        )
                    },
                    enabled = !state.savingDailyHealth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.lime, contentColor = colors.onLime),
                ) {
                    if (state.savingDailyHealth) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.onLime)
                    } else {
                        Text("ثبت وضعیت امروز", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // 2. Baseline Body Profile Form + Live Rust Metrics
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
            shadowElevation = if (colors.isDark) 0.dp else 3.dp,
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "پروفایل پایه بدنی و زیست‌سنجی",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("مرد", "زن").forEach { g ->
                        val active = gender == g
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { gender = g },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) colors.cobalt else colors.surfaceInput,
                            border = BorderStroke(1.dp, if (active) colors.cobalt else colors.border),
                        ) {
                            Text(
                                text = g,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) Color.White else colors.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { ageText = it },
                        label = { Text("سن (سال)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                    )
                    OutlinedTextField(
                        value = rhrText,
                        onValueChange = { rhrText = it },
                        label = { Text("ضربان استراحت") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = heightText,
                        onValueChange = { heightText = it },
                        label = { Text("قد (سانتی‌متر)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                    )
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it },
                        label = { Text("وزن (کیلوگرم)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                    )
                }

                OutlinedTextField(
                    value = injuriesText,
                    onValueChange = { injuriesText = it },
                    label = { Text("محدودیت یا آسیب‌دیدگی (اختیاری)") },
                    placeholder = { Text("مثلاً: حساسیت زانوی چپ") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )

                // Live Rust Computed Results Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surfaceInput,
                    border = BorderStroke(1.dp, colors.limeSoftBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "محاسبه آنی موتور بومی Rust",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.limeAccentText,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AnalyticsPulseChip(
                                label = "BMI (${liveSnapshot.bmiCategory})",
                                value = HealmoRustBridge.toPersianDecimal(liveSnapshot.bmi, 1),
                                modifier = Modifier.weight(1f),
                            )
                            AnalyticsPulseChip(
                                label = "متابولیسم پایه (BMR)",
                                value = "${HealmoRustBridge.toPersian(liveSnapshot.bmrKcal)} ک‌کال",
                                modifier = Modifier.weight(1f),
                            )
                            AnalyticsPulseChip(
                                label = "بیشینه ضربان",
                                value = "${HealmoRustBridge.toPersian(liveSnapshot.maxHr)} bpm",
                                modifier = Modifier.weight(1f),
                            )
                        }

                        HorizontalDivider(color = colors.border)

                        liveSnapshot.hrZones.forEachIndexed { idx, zone ->
                            HrZoneAnimatedBar(zone = zone, fillRatio = (idx + 2) / 6f)
                        }
                    }
                }

                Button(
                    onClick = {
                        viewModel.updateHealthProfile(
                            age = parsedAge,
                            gender = gender,
                            heightCm = parsedHeight,
                            weightKg = parsedWeight,
                            restingHr = parsedRhr,
                            injuries = injuriesText,
                        )
                    },
                    enabled = !state.savingHealthProfile,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.cobalt, contentColor = Color.White),
                ) {
                    if (state.savingHealthProfile) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                    } else {
                        Text("ذخیره پروفایل بدنی", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun ScaleSelectorRow(
    title: String,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    val colors = HealmoTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = title, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            (1..5).forEach { v ->
                val active = selected == v
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelect(v) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) colors.cobalt else colors.surfaceInput,
                    border = BorderStroke(1.dp, if (active) colors.cobalt else colors.border),
                ) {
                    Text(
                        text = HealmoRustBridge.toPersian(v),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active) Color.White else colors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
            }
        }
    }
}

private fun formatSecondsPersian(totalSec: Int): String {
    val safe = totalSec.coerceAtLeast(0)
    val mins = (safe / 60).toString().padStart(2, '0')
    val secs = (safe % 60).toString().padStart(2, '0')
    return HealmoRustBridge.toPersian("$mins:$secs")
}

private fun parseHexColor(hex: String, fallback: Color): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Throwable) {
        fallback
    }
}

private fun parseAsciiInt(raw: String): Int? {
    val sb = StringBuilder(raw.length)
    for (ch in raw) {
        when (ch) {
            in '\u06F0'..'\u06F9' -> sb.append(('0'.code + (ch.code - 0x06F0)).toChar())
            in '\u0660'..'\u0669' -> sb.append(('0'.code + (ch.code - 0x0660)).toChar())
            in '0'..'9' -> sb.append(ch)
        }
    }
    return sb.toString().toIntOrNull()
}

private fun parseAsciiDouble(raw: String): Double? {
    val sb = StringBuilder(raw.length)
    for (ch in raw) {
        when (ch) {
            in '\u06F0'..'\u06F9' -> sb.append(('0'.code + (ch.code - 0x06F0)).toChar())
            in '\u0660'..'\u0669' -> sb.append(('0'.code + (ch.code - 0x0660)).toChar())
            '٫', '/' -> sb.append('.')
            in '0'..'9', '.' -> sb.append(ch)
        }
    }
    return sb.toString().toDoubleOrNull()
}
