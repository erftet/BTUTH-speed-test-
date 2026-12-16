package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.i18n.LocalStrings
import com.example.sensors.rememberTiltOffset
import com.example.ui.components.LiquidBackground
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NetworkInfoScreen
import com.example.ui.screens.ResultsScreen
import com.example.ui.screens.ServersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.SpeedTestLiquidGlassTheme
import com.example.viewmodel.SpeedTestViewModel

object Routes {
    const val HOME = "home"
    const val RESULTS = "results"
    const val SERVERS = "servers"
    const val NETWORK = "network"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
}

private fun routeOrder(route: String?): Int = when (route) {
    Routes.HOME -> 0
    Routes.RESULTS -> 1
    Routes.SERVERS -> 2
    Routes.NETWORK -> 3
    Routes.SETTINGS -> 4
    Routes.ABOUT -> 5
    else -> 0
}

private data class NavDestinationItem(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val labelProvider: @Composable () -> String
)

@Composable
fun SpeedTestApp(viewModel: SpeedTestViewModel = viewModel()) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val liveState by viewModel.liveTestState.collectAsStateWithLifecycle()
    val servers by viewModel.servers.collectAsStateWithLifecycle()
    val activeServer by viewModel.activeServer.collectAsStateWithLifecycle()
    val isVerifyingServers by viewModel.isVerifyingServers.collectAsStateWithLifecycle()
    val results by viewModel.testResults.collectAsStateWithLifecycle()
    val telemetry by viewModel.networkTelemetry.collectAsStateWithLifecycle()
    val dnsBenchmark by viewModel.dnsBenchmark.collectAsStateWithLifecycle()
    val qualityEval by viewModel.qualityEvaluation.collectAsStateWithLifecycle()

    SpeedTestLiquidGlassTheme(
        themeMode = preferences.themeMode,
        accentPalette = preferences.accentPalette,
        language = preferences.language,
        glassEffectsEnabled = preferences.glassEffectsEnabled,
        animationsEnabled = preferences.animationsEnabled,
        tiltReflectionEnabled = preferences.tiltReflectionEnabled
    ) {
        val strings = LocalStrings.current
        val extras = LocalLiquidGlass.current
        val context = LocalContext.current
        val haptic = LocalHapticFeedback.current
        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route ?: Routes.HOME

        val tiltOffset by rememberTiltOffset(
            enabled = preferences.tiltReflectionEnabled && preferences.animationsEnabled
        )

        val destinations = listOf(
            NavDestinationItem(Routes.HOME, Icons.Rounded.Speed, Icons.Outlined.Speed) { strings.navHome },
            NavDestinationItem(Routes.RESULTS, Icons.Rounded.History, Icons.Outlined.History) { strings.navResults },
            NavDestinationItem(Routes.SERVERS, Icons.Rounded.Dns, Icons.Outlined.Dns) { strings.navServers },
            NavDestinationItem(Routes.NETWORK, Icons.Rounded.Wifi, Icons.Outlined.Wifi) { strings.navNetwork },
            NavDestinationItem(Routes.SETTINGS, Icons.Rounded.Settings, Icons.Outlined.Settings) { strings.navSettings },
            NavDestinationItem(Routes.ABOUT, Icons.Rounded.Info, Icons.Outlined.Info) { strings.navAbout }
        )

        fun navigateTo(route: String) {
            if (currentRoute == route) return
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        LiquidBackground(tiltOffset = tiltOffset) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWideScreen = maxWidth >= 600.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    if (isWideScreen) {
                        NavigationRail(
                            containerColor = if (extras.isDark) Color(0xFF0A162B).copy(alpha = 0.72f)
                            else Color.White.copy(alpha = 0.75f),
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            destinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.labelProvider()
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.labelProvider(),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag("nav_${dest.route}")
                                )
                            }
                        }
                    }

                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        modifier = Modifier.weight(1f)
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    top = innerPadding.calculateTopPadding(),
                                    start = 0.dp,
                                    end = 0.dp,
                                    bottom = 0.dp
                                )
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = Routes.HOME,
                                enterTransition = {
                                    if (!preferences.animationsEnabled) {
                                        fadeIn(tween(0))
                                    } else {
                                        val forward = routeOrder(targetState.destination.route) >=
                                            routeOrder(initialState.destination.route)
                                        slideInHorizontally(
                                            animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f),
                                            initialOffsetX = { fullWidth -> if (forward) fullWidth / 5 else -fullWidth / 5 }
                                        ) + fadeIn(tween(220)) + scaleIn(
                                            initialScale = 0.96f,
                                            animationSpec = tween(220)
                                        )
                                    }
                                },
                                exitTransition = {
                                    if (!preferences.animationsEnabled) {
                                        fadeOut(tween(0))
                                    } else {
                                        val forward = routeOrder(targetState.destination.route) >=
                                            routeOrder(initialState.destination.route)
                                        slideOutHorizontally(
                                            animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f),
                                            targetOffsetX = { fullWidth -> if (forward) -fullWidth / 6 else fullWidth / 6 }
                                        ) + fadeOut(tween(180)) + scaleOut(
                                            targetScale = 0.97f,
                                            animationSpec = tween(180)
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            ) {
                                composable(Routes.HOME) {
                                    HomeScreen(
                                        liveState = liveState,
                                        activeServer = activeServer,
                                        telemetry = telemetry,
                                        qualityEvaluation = qualityEval,
                                        preferences = preferences,
                                        tiltOffset = tiltOffset,
                                        onStartOrStopTest = viewModel::startOrStopTest,
                                        onOpenServers = { navigateTo(Routes.SERVERS) },
                                        onVerifyServers = { viewModel.verifyAllServers(discoverRemote = true) }
                                    )
                                }
                                composable(Routes.RESULTS) {
                                    ResultsScreen(
                                        results = results,
                                        speedUnit = preferences.speedUnit,
                                        tiltOffset = tiltOffset,
                                        onDeleteResult = viewModel::deleteTestResult,
                                        onClearAll = viewModel::clearAllResults,
                                        onExportCsv = { viewModel.exportCsv(context) },
                                        onExportJson = { viewModel.exportJson(context) },
                                        onShareImage = { res -> viewModel.shareResultCard(context, res) }
                                    )
                                }
                                composable(Routes.SERVERS) {
                                    ServersScreen(
                                        servers = servers,
                                        activeServer = activeServer,
                                        autoSelectBest = preferences.autoSelectBestServer,
                                        isVerifying = isVerifyingServers,
                                        tiltOffset = tiltOffset,
                                        onToggleAutoBest = viewModel::setAutoSelectServer,
                                        onVerifyAll = { viewModel.verifyAllServers(discoverRemote = true) },
                                        onSelectServer = { srv ->
                                            viewModel.selectServer(srv)
                                            navigateTo(Routes.HOME)
                                        },
                                        onDeleteCustomServer = viewModel::deleteCustomServer,
                                        onAddCustomServer = viewModel::addAndVerifyCustomServer
                                    )
                                }
                                composable(Routes.NETWORK) {
                                    NetworkInfoScreen(
                                        telemetry = telemetry,
                                        dnsBenchmark = dnsBenchmark,
                                        allowPublicIpLookup = preferences.allowPublicIpLookup,
                                        tiltOffset = tiltOffset,
                                        onRefreshNetwork = viewModel::refreshNetworkInfo,
                                        onRunDnsBenchmark = viewModel::runIndependentDnsBenchmark
                                    )
                                }
                                composable(Routes.SETTINGS) {
                                    SettingsScreen(
                                        preferences = preferences,
                                        tiltOffset = tiltOffset,
                                        onLanguageChange = viewModel::setLanguage,
                                        onSpeedUnitChange = viewModel::setSpeedUnit,
                                        onThemeModeChange = viewModel::setThemeMode,
                                        onAccentPaletteChange = viewModel::setAccentPalette,
                                        onGaugeStyleChange = viewModel::setGaugeStyle,
                                        onGlassEffectsChange = viewModel::setGlassEffects,
                                        onAnimationsChange = viewModel::setAnimations,
                                        onTiltReflectionChange = viewModel::setTiltReflection,
                                        onAutoSelectServerChange = viewModel::setAutoSelectServer,
                                        onAutoSaveChange = viewModel::setAutoSaveResults,
                                        onAllowIpLookupChange = viewModel::setAllowPublicIpLookup,
                                        onStoreIpInHistoryChange = viewModel::setStoreIpInHistory,
                                        onClearHistory = viewModel::clearAllResults
                                    )
                                }
                                composable(Routes.ABOUT) {
                                    AboutScreen(tiltOffset = tiltOffset)
                                }
                            }

                            if (!isWideScreen) {
                                LiquidGlassFloatingNavBar(
                                    destinations = destinations,
                                    currentRoute = currentRoute,
                                    animationsEnabled = preferences.animationsEnabled,
                                    onNavigate = ::navigateTo,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .navigationBarsPadding()
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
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
private fun LiquidGlassFloatingNavBar(
    destinations: List<NavDestinationItem>,
    currentRoute: String,
    animationsEnabled: Boolean,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = LocalLiquidGlass.current
    val isDark = extras.isDark
    val selectedIndex = destinations.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)

    val containerColor = if (isDark) {
        Color(0xFF09152B).copy(alpha = if (extras.glassEffectsEnabled) 0.84f else 0.97f)
    } else {
        Color.White.copy(alpha = if (extras.glassEffectsEnabled) 0.88f else 0.98f)
    }

    val borderBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (isDark) 0.42f else 0.94f),
            extras.palette.primary.copy(alpha = 0.34f),
            Color.White.copy(alpha = if (isDark) 0.14f else 0.35f)
        )
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 18.dp,
                shape = RoundedCornerShape(30.dp),
                ambientColor = extras.palette.primary.copy(alpha = 0.25f),
                spotColor = Color.Black.copy(alpha = 0.45f)
            )
            .clip(RoundedCornerShape(30.dp))
            .background(containerColor)
            .border(1.1.dp, borderBrush, RoundedCornerShape(30.dp))
            .padding(horizontal = 4.dp, vertical = 4.dp)
    ) {
        val tabWidth = maxWidth / destinations.size.coerceAtLeast(1)
        val indicatorOffset by animateDpAsState(
            targetValue = tabWidth * selectedIndex,
            animationSpec = if (animationsEnabled) {
                spring(dampingRatio = 0.72f, stiffness = 360f)
            } else {
                tween(0)
            },
            label = "nav_pill_offset"
        )

        // Sliding Liquid Glass Pill Indicator
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(tabWidth)
                .height(52.dp)
                .padding(2.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            extras.palette.primary.copy(alpha = 0.28f),
                            extras.palette.secondary.copy(alpha = 0.18f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    color = extras.palette.primary.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(24.dp)
                )
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            destinations.forEach { dest ->
                val selected = currentRoute == dest.route
                val label = dest.labelProvider()
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()

                val iconScale by animateFloatAsState(
                    targetValue = when {
                        isPressed && animationsEnabled -> 0.85f
                        selected && animationsEnabled -> 1.14f
                        else -> 1f
                    },
                    animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
                    label = "nav_icon_scale"
                )

                val contentColor by animateColorAsState(
                    targetValue = if (selected) extras.palette.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(220),
                    label = "nav_item_color"
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onNavigate(dest.route) }
                        )
                        .padding(vertical = 4.dp, horizontal = 2.dp)
                        .testTag("nav_${dest.route}")
                ) {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = label,
                        tint = contentColor,
                        modifier = Modifier
                            .size(20.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            }
                    )
                    Text(
                        text = label,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = contentColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
