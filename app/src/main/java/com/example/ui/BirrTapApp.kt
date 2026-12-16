package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.localization.LocalStrings
import com.example.network.InternetConnectionMonitor
import com.example.notifications.GoatNotificationHelper
import com.example.notifications.GoatWorkScheduler
import com.example.ui.components.InternetRequiredOverlay
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.TelegramSupportFloatingButton
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FabPosition
import com.example.ui.screens.AdminConsoleScreen
import com.example.ui.screens.AppUpdatePromptDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GamesScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.RunningGoatSplashScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TapArenaScreen
import com.example.ui.screens.TasksLevelsScreen
import com.example.ui.audio.LocalTapSoundEngine
import com.example.ui.audio.rememberTapSoundEngine
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.LocalBirrTapColors
import com.example.update.AppUpdateStatus
import com.example.update.InAppUpdateDownloadState
import com.example.update.InAppUpdateInstaller
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object BirrTapRoutes {
    const val TAP = "tap_arena"
    const val GAMES = "games"
    const val TASKS = "tasks_levels"
    const val WALLET = "wallet"
    const val LEADERBOARD = "leaderboard"
    const val SETTINGS = "settings"
    const val ADMIN = "admin_console"
}

private data class NavDestinationItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

@Composable
fun BirrTapApp(
    uiState: BirrTapUiState,
    viewModel: BirrTapViewModel,
    pendingNavRoute: String? = null,
    onConsumedNavRoute: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var isInternetConnected by remember {
        mutableStateOf(InternetConnectionMonitor.hasInternetTransport(context))
    }
    var isCheckingInternet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        InternetConnectionMonitor.observeConnectivity(context).collect { connected ->
            isInternetConnected = connected
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch {
                    isInternetConnected = InternetConnectionMonitor.verifyInternetReachable(context)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var minSplashElapsed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(1_900L)
        minSplashElapsed = true
    }

    // Animated running-goat loading screen during initial startup
    if (!uiState.isLoaded || !minSplashElapsed) {
        RunningGoatSplashScreen(
            language = uiState.preferences.language,
            modifier = modifier,
        )
        return
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (!uiState.isAuthenticated) {
            AuthScreen(
                hasRegisteredAccount = uiState.preferences.hasRegisteredAccount,
                savedPhone = uiState.preferences.registeredPhone,
                activeCountryIso = uiState.activeCountry.isoCode,
                rememberMeEnabled = uiState.preferences.rememberMeEnabled,
                rememberedPassword = uiState.rememberedPassword,
                language = uiState.preferences.language,
                onSelectLanguage = viewModel::setLanguage,
                onRegister = viewModel::registerWithPhone,
                onLogin = viewModel::loginWithPhone,
                onCheckRecoveryEligibility = viewModel::checkPasskeyRecoveryEligibility,
                onIssueRecoveryPassword = viewModel::issueShortTimeRecoveryPassword,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            AuthenticatedBirrTapShell(
                uiState = uiState,
                viewModel = viewModel,
                pendingNavRoute = pendingNavRoute,
                onConsumedNavRoute = onConsumedNavRoute,
                modifier = Modifier.fillMaxSize(),
            )
        }

        AnimatedVisibility(
            visible = !isInternetConnected,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            InternetRequiredOverlay(
                language = uiState.preferences.language,
                isChecking = isCheckingInternet,
                onRetry = {
                    if (isCheckingInternet) return@InternetRequiredOverlay
                    scope.launch {
                        isCheckingInternet = true
                        val reachable = InternetConnectionMonitor.verifyInternetReachable(context)
                        delay(350L)
                        isInternetConnected = reachable
                        isCheckingInternet = false
                    }
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedBirrTapShell(
    uiState: BirrTapUiState,
    viewModel: BirrTapViewModel,
    pendingNavRoute: String? = null,
    onConsumedNavRoute: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    val sharedSoundEngine = rememberTapSoundEngine()

    var hasNotificationPermission by remember {
        mutableStateOf(GoatNotificationHelper.hasNotificationPermission(context))
    }
    var hasAutoRequestedPermission by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val nowGranted = granted || GoatNotificationHelper.hasNotificationPermission(context)
        hasNotificationPermission = nowGranted
        if (nowGranted) {
            GoatNotificationHelper.showNotificationsEnabledWelcome(
                context = context,
                language = uiState.preferences.language,
            )
        }
    }

    val unknownSourcesPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        if (InAppUpdateInstaller.canRequestPackageInstalls(context)) {
            viewModel.installDownloadedUpdate()
        }
    }

    val openInstallPermissionSettings: () -> Unit = {
        runCatching {
            unknownSourcesPermissionLauncher.launch(
                InAppUpdateInstaller.createUnknownSourcesSettingsIntent(context),
            )
        }
    }

    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            val enabledNow = GoatNotificationHelper.hasNotificationPermission(context)
            hasNotificationPermission = enabledNow
            if (enabledNow) {
                GoatNotificationHelper.showNotificationsEnabledWelcome(
                    context = context,
                    language = uiState.preferences.language,
                )
            }
        }
    }

    // Request POST_NOTIFICATIONS runtime permission once on Android 13+ after authentication
    LaunchedEffect(Unit) {
        if (!hasAutoRequestedPermission) {
            hasAutoRequestedPermission = true
            hasNotificationPermission = GoatNotificationHelper.hasNotificationPermission(context)
            if (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !hasNotificationPermission &&
                (uiState.preferences.dailyRemindersEnabled || uiState.preferences.transactionAlertsEnabled)
            ) {
                runCatching {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }

    // Keep WorkManager periodic daily task reminder synchronized with saved user preferences
    LaunchedEffect(
        uiState.preferences.dailyRemindersEnabled,
        uiState.preferences.reminderHour,
    ) {
        GoatWorkScheduler.syncDailyTaskReminder(
            context = context,
            enabled = uiState.preferences.dailyRemindersEnabled,
            reminderHour = uiState.preferences.reminderHour,
        )
    }

    // Remind registered users every 20 minutes to add a passkey until they enable it
    LaunchedEffect(
        uiState.preferences.hasRegisteredAccount,
        uiState.preferences.passkeyRecoveryEnabled,
        uiState.isAdmin,
    ) {
        GoatWorkScheduler.syncPasskeySecurityReminder(
            context = context,
            shouldRemind = uiState.preferences.hasRegisteredAccount &&
                !uiState.preferences.passkeyRecoveryEnabled &&
                !uiState.isAdmin,
        )
    }

    // Automatically check for a newer GOAT update after sign-in and keep periodic background checks synced
    var hasAutoCheckedUpdates by remember { mutableStateOf(false) }
    LaunchedEffect(uiState.preferences.autoCheckUpdates) {
        GoatWorkScheduler.syncPeriodicUpdateCheck(
            context = context,
            enabled = uiState.preferences.autoCheckUpdates,
        )
        if (!hasAutoCheckedUpdates && uiState.preferences.autoCheckUpdates) {
            hasAutoCheckedUpdates = true
            viewModel.checkForAppUpdate(isAutoCheck = true)
        }
    }

    val navItems = listOf(
        NavDestinationItem(
            route = BirrTapRoutes.TAP,
            label = strings.navTap,
            selectedIcon = Icons.Rounded.TouchApp,
            unselectedIcon = Icons.Outlined.TouchApp,
            testTag = "nav_tab_tap",
        ),
        NavDestinationItem(
            route = BirrTapRoutes.GAMES,
            label = strings.navGames,
            selectedIcon = Icons.Rounded.SportsEsports,
            unselectedIcon = Icons.Outlined.SportsEsports,
            testTag = "nav_tab_games",
        ),
        NavDestinationItem(
            route = BirrTapRoutes.TASKS,
            label = strings.navTasks,
            selectedIcon = Icons.Rounded.TaskAlt,
            unselectedIcon = Icons.Outlined.TaskAlt,
            testTag = "nav_tab_tasks",
        ),
        NavDestinationItem(
            route = BirrTapRoutes.WALLET,
            label = strings.navWallet,
            selectedIcon = Icons.Rounded.AccountBalanceWallet,
            unselectedIcon = Icons.Outlined.AccountBalanceWallet,
            testTag = "nav_tab_wallet",
        ),
        NavDestinationItem(
            route = BirrTapRoutes.LEADERBOARD,
            label = strings.navLeaderboard,
            selectedIcon = Icons.Rounded.EmojiEvents,
            unselectedIcon = Icons.Outlined.EmojiEvents,
            testTag = "nav_tab_leaderboard",
        ),
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isSettingsRoute = currentDestination?.route == BirrTapRoutes.SETTINGS
    val isAdminRoute = currentDestination?.route == BirrTapRoutes.ADMIN
    val isSecondaryRoute = isSettingsRoute || isAdminRoute

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    // Navigate directly to Tasks, Wallet, or Settings after sign-in when the user taps a WorkManager notification
    LaunchedEffect(pendingNavRoute, uiState.isAuthenticated) {
        val target = pendingNavRoute
        if (uiState.isAuthenticated && !target.isNullOrBlank()) {
            if (target == BirrTapRoutes.SETTINGS) {
                navController.navigate(BirrTapRoutes.SETTINGS) {
                    launchSingleTop = true
                }
                if (uiState.updateStatus is AppUpdateStatus.Idle) {
                    viewModel.checkForAppUpdate(isAutoCheck = false)
                }
            } else {
                navigateToTab(target)
            }
            onConsumedNavRoute()
        }
    }

    CompositionLocalProvider(LocalTapSoundEngine provides sharedSoundEngine) {
        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                    navigationIcon = {
                        if (isSecondaryRoute) {
                            IconButton(
                                onClick = { navController.popBackStack() },
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("settings_back_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = strings.backContentDesc,
                                )
                            }
                        }
                    },
                    title = {
                        if (isSettingsRoute) {
                            Text(
                                text = strings.settingsTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        } else if (isAdminRoute) {
                            Text(
                                text = "Admin Console",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_goat_logo),
                                    contentDescription = strings.appName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = if (uiState.profile.currentLevel >= 1) {
                                        "GOAT ${uiState.profile.currentLevel}"
                                    } else {
                                        strings.appName
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (uiState.profile.currentLevel >= 1) {
                                        extended.goldText
                                    } else {
                                        MaterialTheme.colorScheme.onBackground
                                    },
                                )
                            }
                        }
                    },
                    actions = {
                        LanguageTogglePill(
                            currentLanguage = uiState.preferences.language,
                            onSelectLanguage = viewModel::setLanguage,
                            modifier = Modifier.padding(end = 4.dp),
                        )
                        if (!isSecondaryRoute && uiState.isAdmin) {
                            IconButton(
                                onClick = {
                                    navController.navigate(BirrTapRoutes.ADMIN) {
                                        launchSingleTop = true
                                    }
                                },
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("open_admin_console_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = "Admin Console",
                                    tint = extended.gold,
                                )
                            }
                        }
                        if (!isSettingsRoute) {
                            val hasAvailableUpdate = uiState.updateStatus is AppUpdateStatus.UpdateAvailable
                            IconButton(
                                onClick = {
                                    navController.navigate(BirrTapRoutes.SETTINGS) {
                                        launchSingleTop = true
                                    }
                                },
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .padding(end = 4.dp)
                                    .testTag("open_settings_button"),
                            ) {
                                Box(contentAlignment = Alignment.TopEnd) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = strings.navSettings,
                                        tint = if (hasAvailableUpdate) extended.gold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (hasAvailableUpdate) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(extended.gold),
                                        )
                                    }
                                }
                            }
                        }
                    },
                )
            },
            bottomBar = {
                if (!useNavRail && !isSecondaryRoute) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        navItems.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label,
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = extended.onGold,
                                    selectedTextColor = extended.goldText,
                                    indicatorColor = extended.gold,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag(item.testTag),
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (!isAdminRoute) {
                    TelegramSupportFloatingButton()
                }
            },
            floatingActionButtonPosition = FabPosition.End,
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail && !isSecondaryRoute) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        navItems.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label,
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = extended.onGold,
                                    selectedTextColor = extended.goldText,
                                    indicatorColor = extended.gold,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag(item.testTag),
                            )
                        }
                    }
                }

                val bannerUpdate = uiState.updateStatus as? AppUpdateStatus.UpdateAvailable
                Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                    if (!isSecondaryRoute && bannerUpdate != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = extended.gold.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, extended.gold.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .testTag("in_app_update_available_banner"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SystemUpdate,
                                        contentDescription = null,
                                        tint = extended.goldText,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = strings.updateBannerTitle(bannerUpdate.latestVersion),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                val isDownloadingBanner = uiState.updateDownloadState is InAppUpdateDownloadState.Downloading
                                Button(
                                    onClick = {
                                        viewModel.openUpdateDialog()
                                        if (!isDownloadingBanner) {
                                            viewModel.startInAppUpdateDownload(bannerUpdate)
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = extended.gold,
                                        contentColor = extended.onGold,
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("in_app_update_install_button"),
                                ) {
                                    Text(
                                        text = if (isDownloadingBanner) {
                                            val pct = (uiState.updateDownloadState as? InAppUpdateDownloadState.Downloading)?.percent
                                            pct?.let { "$it%" } ?: "..."
                                        } else {
                                            strings.updateBannerInstallCta
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.loggedInWithTempPassword && !isSettingsRoute) {
                        Surface(
                            color = extended.gold.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, extended.gold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .testTag("temp_password_top_banner"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Temporary password used. Set a new password in Settings.",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        navController.navigate(BirrTapRoutes.SETTINGS) {
                                            launchSingleTop = true
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = extended.gold,
                                        contentColor = extended.onGold,
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("temp_password_go_settings_button"),
                                ) {
                                    Text(
                                        text = "Change",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                }
                            }
                        }
                    }

                    val activeTransferNotif = uiState.transferNotification
                    if (activeTransferNotif != null && !isAdminRoute) {
                        val notifAccent = when (activeTransferNotif.type) {
                            "TRANSFER_RECEIVED", "TRANSFER_REFUNDED" -> extended.emerald
                            "TRANSFER_EXPIRED" -> Color(0xFFFFB74D)
                            else -> extended.gold
                        }
                        val notifTitle = when (activeTransferNotif.type) {
                            "TRANSFER_SENT" -> strings.transferNotifGeneratedTitle
                            "TRANSFER_RECEIVED" -> strings.transferNotifReceivedTitle
                            "TRANSFER_EXPIRED" -> strings.transferNotifExpiredTitle
                            "TRANSFER_REFUNDED" -> strings.transferNotifRefundedTitle
                            else -> strings.transferMoneyTitle
                        }
                        val notifBody = when (activeTransferNotif.type) {
                            "TRANSFER_SENT" -> strings.transferNotifGeneratedBody(
                                activeTransferNotif.amountFormatted,
                                activeTransferNotif.counterpartyPhone,
                            )
                            "TRANSFER_RECEIVED" -> strings.transferNotifReceivedBody(
                                activeTransferNotif.amountFormatted,
                                activeTransferNotif.transactionId,
                            )
                            "TRANSFER_EXPIRED" -> strings.transferNotifExpiredBody(
                                activeTransferNotif.amountFormatted,
                                activeTransferNotif.transactionId,
                            )
                            "TRANSFER_REFUNDED" -> strings.transferNotifRefundedBody(
                                activeTransferNotif.amountFormatted,
                                activeTransferNotif.transactionId,
                            )
                            else -> activeTransferNotif.amountFormatted
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = notifAccent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, notifAccent.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .testTag("vip_transfer_in_app_notification"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = notifTitle,
                                    tint = notifAccent,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = notifTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = notifAccent,
                                    )
                                    Text(
                                        text = notifBody,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                IconButton(
                                    onClick = viewModel::dismissTransferNotification,
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("dismiss_transfer_notification_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = strings.cancelCta,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    BirrTapNavHost(
                        navController = navController,
                        uiState = uiState,
                        viewModel = viewModel,
                        hasNotificationPermission = hasNotificationPermission,
                        onRequestNotificationPermission = requestNotificationPermission,
                        onOpenInstallPermissionSettings = openInstallPermissionSettings,
                        onNavigateToTab = navigateToTab,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        val pendingUpdate = uiState.updateStatus as? AppUpdateStatus.UpdateAvailable
        if (uiState.showStartupUpdateDialog && pendingUpdate != null) {
            AppUpdatePromptDialog(
                update = pendingUpdate,
                downloadState = uiState.updateDownloadState,
                onDismissLater = { viewModel.dismissUpdateDialog(pendingUpdate.latestVersion) },
                onStartInAppDownload = { viewModel.startInAppUpdateDownload(pendingUpdate) },
                onCancelDownload = viewModel::cancelInAppUpdateDownload,
                onInstallDownloaded = viewModel::installDownloadedUpdate,
                onOpenInstallPermissionSettings = openInstallPermissionSettings,
            )
        }
        }
    }
}

@Composable
private fun BirrTapNavHost(
    navController: NavHostController,
    uiState: BirrTapUiState,
    viewModel: BirrTapViewModel,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onOpenInstallPermissionSettings: () -> Unit,
    onNavigateToTab: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = BirrTapRoutes.TAP,
        modifier = modifier,
    ) {
        composable(BirrTapRoutes.TAP) {
            TapArenaScreen(
                uiState = uiState,
                onTapCoin = viewModel::onCoinTapped,
                onToggleSound = viewModel::setSoundEnabled,
                onPurchaseTaps = viewModel::purchaseTaps,
                onDismissReceipt = viewModel::dismissTransactionReceipt,
                onNavigateToWallet = { onNavigateToTab(BirrTapRoutes.WALLET) },
                onNavigateToTasksLevels = { onNavigateToTab(BirrTapRoutes.TASKS) },
                onNavigateToLeaderboard = { onNavigateToTab(BirrTapRoutes.LEADERBOARD) },
            )
        }
        composable(BirrTapRoutes.GAMES) {
            GamesScreen(
                uiState = uiState,
                onPlaceGameBet = viewModel::placeGameBet,
                onSettleGameBet = viewModel::settleGameBet,
                onNavigateToWallet = { onNavigateToTab(BirrTapRoutes.WALLET) },
            )
        }
        composable(BirrTapRoutes.TASKS) {
            TasksLevelsScreen(
                uiState = uiState,
                onClaimTask = { key, coins, isCheckIn, title ->
                    viewModel.claimTask(key, coins, isCheckIn, title)
                },
                onPurchaseLevel = viewModel::purchaseLevelWithLocalCurrency,
                onNavigateToWallet = { onNavigateToTab(BirrTapRoutes.WALLET) },
                onDismissReceipt = viewModel::dismissTransactionReceipt,
            )
        }
        composable(BirrTapRoutes.WALLET) {
            WalletScreen(
                uiState = uiState,
                onSelectCountryOverride = viewModel::setCountryOverride,
                onSubmitRecharge = viewModel::submitRecharge,
                onVerifyTransactionWithCode = viewModel::verifyTransactionWithCode,
                onVerifyAnyPendingCode = { code, allowedType, onOk, onErr ->
                    viewModel.verifyAnyPendingTransactionWithCode(
                        enteredCode = code,
                        allowedType = allowedType,
                        onSuccess = onOk,
                        onError = onErr,
                    )
                },
                onApplyInviterCode = viewModel::applyInviterCode,
                onRecordInviterCodeCopy = viewModel::recordInviterCodeCopy,
                onRedeemInviteGiftCode = viewModel::redeemInviteGiftBonusCode,
                onSubmitWithdrawalTaxProof = viewModel::submitWithdrawalTaxProof,
                onSaveRegisteredWithdrawalAccount = viewModel::saveRegisteredWithdrawalAccount,
                onApproveRecharge = viewModel::approveRecharge,
                onRejectRecharge = viewModel::rejectRecharge,
                onExchangeCoinsToCurrency = viewModel::exchangeCoinsToCurrency,
                onExchangeCurrencyToCoins = viewModel::exchangeCurrencyToCoins,
                onPurchaseTaps = viewModel::purchaseTaps,
                onSubmitCurrencyWithdrawal = viewModel::submitCurrencyWithdrawal,
                onGenerateVipTransfer = viewModel::generateVipTransfer,
                onRedeemOrRefundVipTransfer = viewModel::redeemOrRefundVipTransfer,
                onSyncExpiredVipTransfers = viewModel::syncExpiredVipTransfers,
                onNavigateToLevels = { onNavigateToTab(BirrTapRoutes.TASKS) },
                onDismissReceipt = viewModel::dismissTransactionReceipt,
            )
        }
        composable(BirrTapRoutes.LEADERBOARD) {
            LeaderboardScreen(
                uiState = uiState,
                onSelectFilter = viewModel::setLeaderboardFilter,
            )
        }
        composable(BirrTapRoutes.SETTINGS) {
            SettingsScreen(
                uiState = uiState,
                hasNotificationPermission = hasNotificationPermission,
                onRequestNotificationPermission = onRequestNotificationPermission,
                onSelectLanguage = viewModel::setLanguage,
                onSelectCountryOverride = viewModel::setCountryOverride,
                onToggleDarkTheme = viewModel::setDarkTheme,
                onToggleHaptics = viewModel::setHapticsEnabled,
                onToggleSound = viewModel::setSoundEnabled,
                onToggleDailyReminders = { enabled ->
                    viewModel.setDailyRemindersEnabled(enabled)
                    if (enabled && !hasNotificationPermission) {
                        onRequestNotificationPermission()
                    }
                },
                onToggleTransactionAlerts = { enabled ->
                    viewModel.setTransactionAlertsEnabled(enabled)
                    if (enabled && !hasNotificationPermission) {
                        onRequestNotificationPermission()
                    }
                },
                onSelectReminderHour = viewModel::setReminderHour,
                onSendTestReminder = {
                    if (uiState.isAdmin) {
                        if (!hasNotificationPermission) {
                            onRequestNotificationPermission()
                        }
                        viewModel.sendTestDailyReminder()
                    }
                },
                onToggleAutoCheckUpdates = viewModel::setAutoCheckUpdates,
                onCheckForUpdates = { viewModel.checkForAppUpdate(isAutoCheck = false) },
                onStartInAppDownload = viewModel::startInAppUpdateDownload,
                onCancelInAppDownload = viewModel::cancelInAppUpdateDownload,
                onInstallDownloadedUpdate = viewModel::installDownloadedUpdate,
                onOpenInstallPermissionSettings = onOpenInstallPermissionSettings,
                onUpdateProfile = viewModel::updateProfile,
                onDeleteSavedAccount = viewModel::deleteSavedAccount,
                onSetPasskeyRecoveryEnabled = viewModel::setPasskeyRecoveryEnabled,
                onChangePassword = viewModel::changeAccountPassword,
                onOpenAdminConsole = {
                    if (uiState.isAdmin) {
                        navController.navigate(BirrTapRoutes.ADMIN) {
                            launchSingleTop = true
                        }
                    }
                },
                onLogout = viewModel::logout,
            )
        }
        composable(BirrTapRoutes.ADMIN) {
            if (uiState.isAdmin) {
                AdminConsoleScreen(
                    uiState = uiState,
                    onGenerateCode = viewModel::generateAdminCode,
                    onApproveRecharge = viewModel::approveRecharge,
                    onRejectRecharge = viewModel::rejectRecharge,
                    onApproveWithdrawal = viewModel::approveWithdrawal,
                    onRejectWithdrawal = viewModel::rejectWithdrawal,
                    onToggleRequireTaskForWithdraw = viewModel::setRequireTaskForWithdraw,
                )
            } else {
                LaunchedEffect(Unit) {
                    navController.popBackStack()
                }
            }
        }
    }
}
