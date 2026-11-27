package com.healmo.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.healmo.app.ui.components.BottomNavRoute
import com.healmo.app.ui.components.CityPickerBottomSheet
import com.healmo.app.ui.components.HealmoBottomBar
import com.healmo.app.ui.components.HealmoLogoHeader
import com.healmo.app.ui.components.HealmoToastOverlay
import com.healmo.app.ui.components.HostActivityBottomSheet
import com.healmo.app.ui.components.VenueBookingBottomSheet
import com.healmo.app.ui.screens.AuthAndSurveyScreen
import com.healmo.app.ui.screens.CareAndGearScreen
import com.healmo.app.ui.screens.ClubsScreen
import com.healmo.app.ui.screens.ExploreScreen
import com.healmo.app.ui.screens.HomeScreen
import com.healmo.app.ui.screens.NotificationsScreen
import com.healmo.app.ui.screens.PerformanceScreen
import com.healmo.app.ui.screens.ProfileScreen
import com.healmo.app.ui.screens.StandingsScreen
import com.healmo.app.ui.theme.HealmoTheme

@Composable
fun HealmoApp(
    state: HealmoUiState,
    viewModel: HealmoViewModel,
) {
    val colors = HealmoTheme.colors

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        when {
            state.authGate == AuthGateState.CHECKING -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        HealmoLogoHeader(compact = false)
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            color = colors.cobalt,
                            strokeWidth = 3.dp,
                        )
                        Text(
                            text = "در حال آماده‌سازی هیلمو...",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                        )
                    }
                }
            }

            state.authGate == AuthGateState.UNAUTHENTICATED ||
                state.authGate == AuthGateState.NEEDS_SURVEY ||
                state.resurveyMode -> {
                AuthAndSurveyScreen(
                    state = state,
                    viewModel = viewModel,
                    forceSurveyOnly = state.resurveyMode,
                )
            }

            else -> {
                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route

                Scaffold(
                    containerColor = colors.background,
                    bottomBar = {
                        HealmoBottomBar(
                            currentRoute = currentRoute,
                            unreadCount = state.unreadCount,
                            cartCount = state.gearCart.sumOf { it.quantity },
                            onNavigate = { tab ->
                                navController.navigate(tab.route) {
                                    popUpTo(BottomNavRoute.HOME.route) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                        )
                    },
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = innerPadding.calculateBottomPadding()),
                    ) {
                        if (state.isOffline && !state.offlineBannerDismissed) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                shape = CircleShape,
                                color = colors.surfaceElevated,
                                border = BorderStroke(1.dp, colors.border),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CloudOff,
                                            contentDescription = null,
                                            tint = colors.limeAccentText,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "حالت پیش‌نمایش آفلاین (سرور در دسترس نیست)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "بستن",
                                        tint = colors.textMuted,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .clickable { viewModel.dismissOfflineBanner() },
                                    )
                                }
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = BottomNavRoute.HOME.route,
                            modifier = Modifier.weight(1f),
                        ) {
                            composable(BottomNavRoute.HOME.route) {
                                HomeScreen(
                                    state = state,
                                    viewModel = viewModel,
                                    onNavigateExplore = { mode, query ->
                                        viewModel.openExploreWith(mode, query)
                                        navController.navigate(BottomNavRoute.EXPLORE.route) {
                                            popUpTo(BottomNavRoute.HOME.route) { saveState = true }
                                            launchSingleTop = true
                                        }
                                    },
                                    onNavigateStandings = {
                                        navController.navigate("standings")
                                    },
                                    onNavigateClubs = {
                                        navController.navigate("clubs")
                                    },
                                    onNavigatePerformance = {
                                        navController.navigate(BottomNavRoute.PERFORMANCE.route) {
                                            popUpTo(BottomNavRoute.HOME.route) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    onNavigateNotifications = {
                                        navController.navigate("notifications")
                                    },
                                )
                            }

                            composable(BottomNavRoute.EXPLORE.route) {
                                ExploreScreen(
                                    state = state,
                                    viewModel = viewModel,
                                    onBackHome = {
                                        navController.navigate(BottomNavRoute.HOME.route) {
                                            popUpTo(BottomNavRoute.HOME.route) { inclusive = false }
                                            launchSingleTop = true
                                        }
                                    },
                                )
                            }

                            composable(BottomNavRoute.PERFORMANCE.route) {
                                PerformanceScreen(
                                    state = state,
                                    viewModel = viewModel,
                                )
                            }

                            composable(BottomNavRoute.CARE.route) {
                                CareAndGearScreen(
                                    state = state,
                                    viewModel = viewModel,
                                    onNavigateToRehabTracker = {
                                        navController.navigate(BottomNavRoute.PERFORMANCE.route) {
                                            popUpTo(BottomNavRoute.HOME.route) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                )
                            }

                            composable("notifications") {
                                NotificationsScreen(
                                    state = state,
                                    viewModel = viewModel,
                                    onBackHome = {
                                        navController.popBackStack()
                                    },
                                )
                            }

                            composable(BottomNavRoute.PROFILE.route) {
                                ProfileScreen(
                                    state = state,
                                    viewModel = viewModel,
                                )
                            }

                            composable("standings") {
                                StandingsScreen(
                                    state = state,
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                )
                            }

                            composable("clubs") {
                                ClubsScreen(
                                    state = state,
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                )
                            }
                        }
                    }
                }

                if (state.cityPickerOpen) {
                    CityPickerBottomSheet(
                        activeCity = state.activeCity,
                        onSelectCity = { viewModel.selectCity(it) },
                        onDismiss = { viewModel.setCityPickerOpen(false) },
                    )
                }

                if (state.hostSheetOpen) {
                    HostActivityBottomSheet(
                        defaultCity = state.activeCity,
                        submitting = state.hostSubmitting,
                        error = state.hostError,
                        onDismiss = { viewModel.setHostSheetOpen(false) },
                        onSubmit = { title, sport, date, time, venue, city, price, max, lvl, desc ->
                            viewModel.createActivity(title, sport, date, time, venue, city, price, max, lvl, desc)
                        },
                    )
                }

                val selectedVenue = state.selectedVenue
                if (selectedVenue != null) {
                    VenueBookingBottomSheet(
                        venue = selectedVenue,
                        selectedDate = state.bookingDate,
                        bookedSlots = state.bookedSlots,
                        selectedSlot = state.selectedSlot,
                        notes = state.bookingNotes,
                        loadingSlots = state.loadingVenueSlots,
                        submitting = state.bookingSubmitting,
                        error = state.bookingError,
                        confirmedMsg = state.bookingConfirmedMsg,
                        onSelectDate = { viewModel.selectBookingDate(it) },
                        onSelectSlot = { viewModel.selectBookingSlot(it) },
                        onNotesChanged = { viewModel.updateBookingNotes(it) },
                        onSubmitBooking = { viewModel.submitBooking() },
                        onDismiss = { viewModel.closeVenueBooking() },
                    )
                }
            }
        }

        HealmoToastOverlay(
            toast = state.toast,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 12.dp, start = 16.dp, end = 16.dp),
        )
    }
}
