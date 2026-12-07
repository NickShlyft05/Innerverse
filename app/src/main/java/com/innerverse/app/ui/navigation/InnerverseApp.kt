package com.innerverse.app.ui.navigation

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.innerverse.app.domain.model.AiEngineMode
import com.innerverse.app.ui.InnerverseViewModel
import com.innerverse.app.ui.components.CosmicBackdrop
import com.innerverse.app.ui.screens.CompanionScreen
import com.innerverse.app.ui.screens.CosmosScreen
import com.innerverse.app.ui.screens.DiscoverScreen
import com.innerverse.app.ui.screens.HomeScreen
import com.innerverse.app.ui.screens.MemoryManagerScreen
import com.innerverse.app.ui.screens.OnboardingScreen
import com.innerverse.app.ui.screens.ProfileScreen
import com.innerverse.app.ui.screens.SplashScreen
import com.innerverse.app.ui.theme.InnerverseTheme
import com.innerverse.app.ui.theme.LocalInnerverseColors

const val ROUTE_MEMORY_MANAGER = "memory_manager"

enum class InnerverseDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    DISCOVER("discover", "Discover", Icons.Filled.Explore, Icons.Outlined.Explore),
    COMPANION("companion", "Companion", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    COSMOS("cosmos", "Cosmos", Icons.Filled.NightsStay, Icons.Outlined.NightsStay),
    PROFILE("profile", "Profile", Icons.Filled.Person, Icons.Outlined.Person)
}

private enum class AppStage {
    SPLASH,
    ONBOARDING,
    MAIN
}

@Composable
fun InnerverseApp(
    viewModel: InnerverseViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var splashCompleted by rememberSaveable { mutableStateOf(false) }
    var pendingCompanionPrompt by remember { mutableStateOf<String?>(null) }

    val stage = when {
        !splashCompleted || !state.isLoaded -> AppStage.SPLASH
        !state.preferences.onboardingCompleted -> AppStage.ONBOARDING
        else -> AppStage.MAIN
    }

    InnerverseTheme(themeMode = state.preferences.themeMode) {
        CosmicBackdrop {
            Crossfade(targetState = stage, label = "innerverse_root_stage") { activeStage ->
                when (activeStage) {
                    AppStage.SPLASH -> {
                        SplashScreen(
                            onFinished = { splashCompleted = true }
                        )
                    }

                    AppStage.ONBOARDING -> {
                        OnboardingScreen(
                            initialForm = state.toOnboardingFormData(),
                            onComplete = { form -> viewModel.saveOnboardingAndComplete(form) },
                            onSkip = { viewModel.skipOnboarding() }
                        )
                    }

                    AppStage.MAIN -> {
                        val navController = rememberNavController()
                        val backStackEntry by navController.currentBackStackEntryAsState()
                        val currentRoute = backStackEntry?.destination?.route ?: InnerverseDestination.HOME.route
                        val snackbarHostState = remember { SnackbarHostState() }
                        val ext = LocalInnerverseColors.current

                        LaunchedEffect(state.statusBanner) {
                            state.statusBanner?.let { message ->
                                snackbarHostState.showSnackbar(message)
                                viewModel.dismissBanner()
                            }
                        }

                        fun navigateToTab(dest: InnerverseDestination) {
                            navController.navigate(dest.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }

                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val useRail = maxWidth >= 600.dp
                            val isSubScreen = currentRoute == ROUTE_MEMORY_MANAGER

                            Scaffold(
                                containerColor = Color.Transparent,
                                contentWindowInsets = WindowInsets.safeDrawing,
                                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                                bottomBar = {
                                    if (!useRail && !isSubScreen) {
                                        NavigationBar(
                                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                            tonalElevation = 4.dp,
                                            modifier = Modifier.testTag("innerverse_bottom_nav")
                                        ) {
                                            InnerverseDestination.entries.forEach { dest ->
                                                val selected = currentRoute == dest.route
                                                NavigationBarItem(
                                                    selected = selected,
                                                    onClick = { navigateToTab(dest) },
                                                    icon = {
                                                        Icon(
                                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                            contentDescription = dest.label
                                                        )
                                                    },
                                                    label = {
                                                        Text(
                                                            text = dest.label,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            maxLines = 1
                                                        )
                                                    },
                                                    colors = NavigationBarItemDefaults.colors(
                                                        selectedIconColor = ext.highContrastVioletText,
                                                        selectedTextColor = ext.highContrastVioletText,
                                                        indicatorColor = ext.violetFill.copy(alpha = if (ext.isDark) 0.28f else 0.14f),
                                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                                    ),
                                                    modifier = Modifier.testTag("nav_item_${dest.route}")
                                                )
                                            }
                                        }
                                    }
                                }
                            ) { innerPadding ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding)
                                ) {
                                    if (useRail && !isSubScreen) {
                                        NavigationRail(
                                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                                            modifier = Modifier
                                                .statusBarsPadding()
                                                .testTag("innerverse_nav_rail")
                                        ) {
                                            InnerverseDestination.entries.forEach { dest ->
                                                val selected = currentRoute == dest.route
                                                NavigationRailItem(
                                                    selected = selected,
                                                    onClick = { navigateToTab(dest) },
                                                    icon = {
                                                        Icon(
                                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                            contentDescription = dest.label
                                                        )
                                                    },
                                                    label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                                    colors = NavigationRailItemDefaults.colors(
                                                        selectedIconColor = ext.highContrastVioletText,
                                                        selectedTextColor = ext.highContrastVioletText,
                                                        indicatorColor = ext.violetFill.copy(alpha = if (ext.isDark) 0.28f else 0.14f)
                                                    ),
                                                    modifier = Modifier.testTag("nav_rail_item_${dest.route}")
                                                )
                                            }
                                        }
                                    }

                                    Box(modifier = Modifier.weight(1f)) {
                                        NavHost(
                                            navController = navController,
                                            startDestination = InnerverseDestination.HOME.route
                                        ) {
                                            composable(InnerverseDestination.HOME.route) {
                                                HomeScreen(
                                                    state = state,
                                                    onNavigateToDiscover = { navigateToTab(InnerverseDestination.DISCOVER) },
                                                    onNavigateToCompanion = { prompt ->
                                                        pendingCompanionPrompt = prompt
                                                        navigateToTab(InnerverseDestination.COMPANION)
                                                    },
                                                    onNavigateToCosmos = { navigateToTab(InnerverseDestination.COSMOS) },
                                                    onNavigateToProfile = { navigateToTab(InnerverseDestination.PROFILE) }
                                                )
                                            }
                                            composable(InnerverseDestination.DISCOVER.route) {
                                                DiscoverScreen(
                                                    state = state,
                                                    onSubmitAnswer = { q, ans, score ->
                                                        viewModel.submitDiscoveryAnswer(q, ans, score)
                                                    },
                                                    onSkipQuestion = { qId -> viewModel.skipCurrentQuestion(qId) },
                                                    onSelectDimensionFocus = { dim -> viewModel.setPreferredDiscoveryDimension(dim) },
                                                    onActivateSuggestedFollowUp = { viewModel.activateSuggestedFollowUp() },
                                                    onDismissSuggestedFollowUp = { viewModel.dismissSuggestedFollowUp() },
                                                    onSwitchToOfflineEngine = { viewModel.setAiEngineMode(AiEngineMode.OFFLINE_DEMO) },
                                                    onDismissAiError = { viewModel.dismissAiError() }
                                                )
                                            }
                                            composable(InnerverseDestination.COMPANION.route) {
                                                CompanionScreen(
                                                    state = state,
                                                    prefillPrompt = pendingCompanionPrompt,
                                                    onConsumePrefill = { pendingCompanionPrompt = null },
                                                    onSendMessage = { viewModel.sendCompanionMessage(it) },
                                                    onRegenerateMessage = { viewModel.regenerateCompanionMessage(it) },
                                                    onSaveMemoryFromMessage = { msg, cat, content, priv, confirm ->
                                                        viewModel.saveMemoryFromMessage(msg, cat, content, priv, confirm)
                                                    },
                                                    onOpenMemoryManager = { navController.navigate(ROUTE_MEMORY_MANAGER) },
                                                    onSwitchToOfflineEngine = { viewModel.setAiEngineMode(AiEngineMode.OFFLINE_DEMO) },
                                                    onDismissAiError = { viewModel.dismissAiError() },
                                                    onClearChat = { viewModel.clearCompanionChat() }
                                                )
                                            }
                                            composable(InnerverseDestination.COSMOS.route) {
                                                CosmosScreen(
                                                    state = state,
                                                    onUpdateBirthDate = { form -> viewModel.updateProfileFacts(form) },
                                                    onReflectInCompanion = { prompt ->
                                                        pendingCompanionPrompt = prompt
                                                        navigateToTab(InnerverseDestination.COMPANION)
                                                    }
                                                )
                                            }
                                            composable(InnerverseDestination.PROFILE.route) {
                                                ProfileScreen(
                                                    state = state,
                                                    onUpdateFacts = { form -> viewModel.updateProfileFacts(form) },
                                                    onOpenMemoryManager = { navController.navigate(ROUTE_MEMORY_MANAGER) },
                                                    onAddManualMemory = { cat, content, priv ->
                                                        viewModel.addManualMemory(cat, content, priv)
                                                    },
                                                    onToggleMemoryConfirmed = { viewModel.toggleMemoryConfirmed(it) },
                                                    onCycleMemoryPrivacy = { viewModel.cycleMemoryPrivacy(it) },
                                                    onDeleteMemory = { viewModel.deleteMemory(it) },
                                                    onSetThemeMode = { viewModel.setThemeMode(it) },
                                                    onSetAiEngineMode = { viewModel.setAiEngineMode(it) },
                                                    onSetCompanionContextEnabled = { viewModel.setCompanionContextEnabled(it) },
                                                    onSetSymbolicCosmosEnabled = { viewModel.setSymbolicCosmosEnabled(it) },
                                                    onToggleDemoProfile = { viewModel.toggleDemoProfile(it) },
                                                    onSignInWithGoogle = { ctx -> viewModel.signInWithGoogle(ctx) },
                                                    onSignOut = { ctx -> viewModel.signOut(ctx) },
                                                    onSetCloudSyncEnabled = { viewModel.setCloudSyncEnabled(it) },
                                                    onSyncNow = { viewModel.syncNow() },
                                                    onPullFromCloud = { viewModel.pullFromCloud() },
                                                    onRequestJsonExport = { viewModel.generateJsonExport() },
                                                    onDismissJsonExport = { viewModel.dismissJsonExport() },
                                                    onResetAllData = { reopen -> viewModel.resetAllLocalData(reopen) }
                                                )
                                            }
                                            composable(ROUTE_MEMORY_MANAGER) {
                                                MemoryManagerScreen(
                                                    state = state,
                                                    onNavigateBack = { navController.popBackStack() },
                                                    onAddManualMemory = { cat, content, priv ->
                                                        viewModel.addManualMemory(cat, content, priv)
                                                    },
                                                    onConfirmMemory = { viewModel.confirmMemory(it) },
                                                    onToggleMemoryConfirmed = { viewModel.toggleMemoryConfirmed(it) },
                                                    onEditMemory = { id, cat, content, priv ->
                                                        viewModel.editMemory(id, cat, content, priv)
                                                    },
                                                    onRejectMemory = { viewModel.rejectMemory(it) },
                                                    onCycleMemoryPrivacy = { viewModel.cycleMemoryPrivacy(it) },
                                                    onDeleteMemory = { viewModel.deleteMemory(it) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
