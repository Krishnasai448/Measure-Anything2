package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.model.MeasurementMode
import com.example.core.model.ThemeMode
import com.example.ui.navigation.MeasureRoutes
import com.example.ui.screens.ArMeasureScreen
import com.example.ui.screens.CompatibilityScreen
import com.example.ui.screens.HelpTutorialScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.MeasurementDetailsScreen
import com.example.ui.screens.MeasurementHistoryScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.UnitConverterScreen
import com.example.ui.theme.MeasureAnythingTheme
import com.example.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val mainVm: MainViewModel = viewModel()
            val prefs by mainVm.preferences.collectAsStateWithLifecycle()
            val capabilities by mainVm.capabilities.collectAsStateWithLifecycle()
            val recentMeasurements by mainVm.recentMeasurements.collectAsStateWithLifecycle()
            val filteredHistory by mainVm.filteredHistory.collectAsStateWithLifecycle()
            val searchQuery by mainVm.searchQuery.collectAsStateWithLifecycle()
            val typeFilter by mainVm.typeFilter.collectAsStateWithLifecycle()

            val useDarkTheme = when (prefs.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            MeasureAnythingTheme(darkTheme = useDarkTheme) {
                val navController = rememberNavController()

                NavHost(
                    navController = navController,
                    startDestination = MeasureRoutes.SPLASH
                ) {
                    // 1. Splash
                    composable(MeasureRoutes.SPLASH) {
                        SplashScreen(
                            onFinish = {
                                val next = if (prefs.onboardingCompleted) {
                                    MeasureRoutes.HOME
                                } else {
                                    MeasureRoutes.ONBOARDING
                                }
                                navController.navigate(next) {
                                    popUpTo(MeasureRoutes.SPLASH) { inclusive = true }
                                }
                            }
                        )
                    }

                    // 2. Onboarding
                    composable(MeasureRoutes.ONBOARDING) {
                        OnboardingScreen(
                            onFinished = {
                                mainVm.completeOnboarding()
                                mainVm.refreshCapabilities()
                                navController.navigate(MeasureRoutes.COMPATIBILITY) {
                                    popUpTo(MeasureRoutes.ONBOARDING) { inclusive = true }
                                }
                            }
                        )
                    }

                    // 3. ARCore Compatibility Check
                    composable(MeasureRoutes.COMPATIBILITY) {
                        val hasPrevious = navController.previousBackStackEntry != null
                        CompatibilityScreen(
                            capabilities = capabilities,
                            onRefresh = { mainVm.refreshCapabilities(forceRefresh = true) },
                            onBack = { navController.popBackStack() },
                            onContinueToHome = {
                                if (hasPrevious) {
                                    navController.popBackStack()
                                } else {
                                    navController.navigate(MeasureRoutes.HOME) {
                                        popUpTo(MeasureRoutes.COMPATIBILITY) { inclusive = true }
                                    }
                                }
                            },
                            showBackButton = hasPrevious
                        )
                    }

                    // 4. Home Dashboard
                    composable(MeasureRoutes.HOME) {
                        HomeDashboardScreen(
                            capabilities = capabilities,
                            recentMeasurements = recentMeasurements,
                            defaultLinearUnit = prefs.defaultLinearUnit,
                            defaultAreaUnit = prefs.defaultAreaUnit,
                            onOpenMode = { mode ->
                                mainVm.refreshCapabilities()
                                navController.navigate(MeasureRoutes.measureForMode(mode.id))
                            },
                            onOpenConverter = { navController.navigate(MeasureRoutes.CONVERTER) },
                            onOpenHistory = { navController.navigate(MeasureRoutes.HISTORY) },
                            onOpenDetails = { id -> navController.navigate(MeasureRoutes.details(id)) },
                            onOpenCompatibility = {
                                mainVm.refreshCapabilities()
                                navController.navigate(MeasureRoutes.COMPATIBILITY)
                            },
                            onOpenSettings = { navController.navigate(MeasureRoutes.SETTINGS) },
                            onOpenHelp = { navController.navigate(MeasureRoutes.HELP) }
                        )
                    }

                    // 5-9. Quick, Object, Height, Room, Area Measure Screens
                    listOf(
                        MeasureRoutes.QUICK_MEASURE to MeasurementMode.QUICK,
                        MeasureRoutes.OBJECT_MEASURE to MeasurementMode.OBJECT,
                        MeasureRoutes.HEIGHT_MEASURE to MeasurementMode.HEIGHT,
                        MeasureRoutes.ROOM_MEASURE to MeasurementMode.ROOM,
                        MeasureRoutes.AREA_MEASURE to MeasurementMode.AREA
                    ).forEach { (route, mode) ->
                        composable(route) {
                            ArMeasureScreen(
                                mode = mode,
                                capabilities = capabilities,
                                defaultLinearUnit = prefs.defaultLinearUnit,
                                defaultAreaUnit = prefs.defaultAreaUnit,
                                showPlaneGrid = prefs.showPlaneGrid,
                                showConfidenceWarnings = prefs.showConfidenceWarnings,
                                hapticFeedback = prefs.hapticFeedback,
                                onRefreshCapabilities = { mainVm.refreshCapabilities() },
                                onBack = { navController.popBackStack() },
                                onOpenHelp = { navController.navigate(MeasureRoutes.HELP) },
                                onOpenCompatibility = { navController.navigate(MeasureRoutes.COMPATIBILITY) },
                                onSavedToDetails = { savedId ->
                                    navController.navigate(MeasureRoutes.details(savedId))
                                }
                            )
                        }
                    }

                    // 10. Unit Converter
                    composable(MeasureRoutes.CONVERTER) {
                        UnitConverterScreen(onBack = { navController.popBackStack() })
                    }

                    // 11. Measurement History
                    composable(MeasureRoutes.HISTORY) {
                        MeasurementHistoryScreen(
                            measurements = filteredHistory,
                            searchQuery = searchQuery,
                            typeFilter = typeFilter,
                            onSearchChange = { mainVm.updateSearchQuery(it) },
                            onFilterChange = { mainVm.updateTypeFilter(it) },
                            onOpenDetails = { id -> navController.navigate(MeasureRoutes.details(id)) },
                            onDelete = { id -> mainVm.deleteMeasurement(id) },
                            onStartQuickMeasure = {
                                navController.navigate(MeasureRoutes.QUICK_MEASURE)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    // 12. Measurement Details
                    composable(
                        route = MeasureRoutes.DETAILS,
                        arguments = listOf(navArgument("measurementId") { type = NavType.LongType })
                    ) { backStackEntry ->
                        val id = backStackEntry.arguments?.getLong("measurementId") ?: -1L
                        val entity by mainVm.observeMeasurementById(id)
                            .collectAsStateWithLifecycle(initialValue = null)
                        MeasurementDetailsScreen(
                            entity = entity,
                            onUpdateMeta = { mId, name, notes -> mainVm.updateMeasurementMeta(mId, name, notes) },
                            onDelete = { mId -> mainVm.deleteMeasurement(mId) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    // 13. Settings
                    composable(MeasureRoutes.SETTINGS) {
                        SettingsScreen(
                            preferences = prefs,
                            onSetLinearUnit = { mainVm.setDefaultLinearUnit(it) },
                            onSetAreaUnit = { mainVm.setDefaultAreaUnit(it) },
                            onSetThemeMode = { mainVm.setThemeMode(it) },
                            onSetShowPlaneGrid = { mainVm.setShowPlaneGrid(it) },
                            onSetShowConfidenceWarnings = { mainVm.setShowConfidenceWarnings(it) },
                            onSetHapticFeedback = { mainVm.setHapticFeedback(it) },
                            onOpenCompatibility = {
                                mainVm.refreshCapabilities()
                                navController.navigate(MeasureRoutes.COMPATIBILITY)
                            },
                            onClearHistory = { mainVm.clearAllHistory() },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    // 14. Help & Tutorial
                    composable(MeasureRoutes.HELP) {
                        HelpTutorialScreen(onBack = { navController.popBackStack() })
                    }
                }
            }
        }
    }
}
