package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.service.ActiveWindowHolder
import com.example.ui.ButtonooViewModel
import com.example.ui.components.AppColumnEdgeOverlay
import com.example.ui.components.EdgeConfirmationOverlay
import com.example.ui.screens.RemapScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.UnlockSinglePressScreen
import com.example.ui.theme.ButtonooTheme
import com.example.ui.theme.StatusEmerald
import kotlinx.serialization.Serializable

@Serializable
data object RemapRoute

@Serializable
data object UnlockRoute

@Serializable
data object SettingsRoute

private data class NavTab(
    val route: Any,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {

    private val viewModel: ButtonooViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ButtonooTheme {
                ButtonooApp(
                    viewModel = viewModel,
                    onOpenAccessibilitySettings = ::openAccessibilitySettings,
                    onOpenOverlaySettings = ::openOverlaySettings,
                    onOpenWriteSettings = ::openWriteSettings,
                    onOpenDndSettings = ::openDndSettings,
                    onOpenAppInfo = ::openAppInfo,
                    onOpenDeveloperOptions = ::openDeveloperOptions,
                    onOpenShizuku = ::openShizuku,
                    onOpenImageUri = ::openImageUri,
                    onShareImageUri = ::shareImageUri,
                    onShareText = ::shareText
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        ActiveWindowHolder.attach(this)
    }

    override fun onPause() {
        ActiveWindowHolder.detach(this)
        super.onPause()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            if (viewModel.handleHardwareScanCodeInActivity(event.scanCode)) {
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun openAccessibilitySettings() {
        runCatching { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
    }

    private fun openOverlaySettings() {
        runCatching {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        }
    }

    private fun openWriteSettings() {
        runCatching {
            val intent = Intent(
                Settings.ACTION_MANAGE_WRITE_SETTINGS,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        }
    }

    private fun openDndSettings() {
        runCatching { startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }
    }

    private fun openAppInfo(targetPackage: String) {
        runCatching {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:$targetPackage")
            )
            startActivity(intent)
        }
    }

    private fun openDeveloperOptions() {
        runCatching {
            startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
        }.onFailure {
            runCatching { startActivity(Intent(Settings.ACTION_SETTINGS)) }
        }
    }

    private fun openShizuku() {
        runCatching {
            packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")?.let {
                startActivity(it)
            }
        }
    }

    private fun openImageUri(uriString: String) {
        runCatching {
            val uri = Uri.parse(uriString)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "image/png")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(intent)
        }
    }

    private fun shareImageUri(uriString: String) {
        runCatching {
            val uri = Uri.parse(uriString)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Share screenshot"))
        }
    }

    private fun shareText(text: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "buttonoo ADB commands")
                putExtra(Intent.EXTRA_TEXT, text)
            }
            startActivity(Intent.createChooser(intent, "Share ADB commands"))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ButtonooApp(
    viewModel: ButtonooViewModel,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenWriteSettings: () -> Unit,
    onOpenDndSettings: () -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onOpenDeveloperOptions: () -> Unit,
    onOpenShizuku: () -> Unit,
    onOpenImageUri: (String) -> Unit,
    onShareImageUri: (String) -> Unit,
    onShareText: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val tabs = listOf(
        NavTab(
            route = RemapRoute,
            labelRes = R.string.nav_remap,
            selectedIcon = Icons.Filled.TouchApp,
            unselectedIcon = Icons.Outlined.TouchApp,
            testTag = "nav_remap_tab"
        ),
        NavTab(
            route = UnlockRoute,
            labelRes = R.string.nav_unlock,
            selectedIcon = Icons.Filled.Key,
            unselectedIcon = Icons.Outlined.Key,
            testTag = "nav_unlock_tab"
        ),
        NavTab(
            route = SettingsRoute,
            labelRes = R.string.nav_settings,
            selectedIcon = Icons.Filled.Settings,
            unselectedIcon = Icons.Outlined.Settings,
            testTag = "nav_settings_tab"
        )
    )

    fun navigateToTab(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Box(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentDestination?.hasRoute(tab.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    containerColor = MaterialTheme.colorScheme.background,
                    topBar = {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background,
                                titleContentColor = MaterialTheme.colorScheme.onBackground
                            ),
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "buttonoo",
                                        style = MaterialTheme.typography.displaySmall
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (state.isServiceConnected) StatusEmerald
                                                else MaterialTheme.colorScheme.primary
                                            )
                                    )
                                }
                            },
                            actions = {
                                Text(
                                    text = "SC:${state.config.targetScanCode}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                            }
                        )
                    },
                    bottomBar = {
                        if (!useNavRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                tabs.forEach { tab ->
                                    val selected = currentDestination?.hasRoute(tab.route::class) == true
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes)) },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = RemapRoute,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        composable<RemapRoute> {
                            RemapScreen(
                                state = state,
                                loadActivities = viewModel::loadExportedActivities,
                                onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                                onOpenOverlaySettings = onOpenOverlaySettings,
                                onSimulatorPressDown = viewModel::onSimulatorPressDown,
                                onSimulatorPressUp = viewModel::onSimulatorPressUp,
                                onTriggerPatternDirect = viewModel::triggerPatternDirect,
                                onCaptureScreenshotNow = viewModel::captureScreenshotNow,
                                onSetScreenshotMode = viewModel::setScreenshotSettings,
                                onOpenScreenshot = onOpenImageUri,
                                onShareScreenshot = onShareImageUri,
                                onClearScreenshots = viewModel::clearScreenshots,
                                onSelectMapping = viewModel::setMapping,
                                onSaveAppColumn = viewModel::setAppColumnPackages,
                                onClearLogs = viewModel::clearLogs
                            )
                        }
                        composable<UnlockRoute> {
                            UnlockSinglePressScreen(
                                state = state,
                                onOpenAppInfo = onOpenAppInfo,
                                onOpenDeveloperOptions = onOpenDeveloperOptions,
                                onOpenShizuku = onOpenShizuku,
                                onShareCommands = onShareText
                            )
                        }
                        composable<SettingsRoute> {
                            SettingsScreen(
                                state = state,
                                onSetScanCode = viewModel::setTargetScanCode,
                                onToggleCaptureScanCode = viewModel::toggleScanCodeCapture,
                                onSetTiming = viewModel::setTiming,
                                onSetOverlay = viewModel::setOverlaySettings,
                                onSetScreenshotSettings = viewModel::setScreenshotSettings,
                                onPreviewEdgeOverlay = viewModel::previewEdgeOverlay,
                                onSetHaptics = viewModel::setHapticsEnabled,
                                onOpenWriteSettings = onOpenWriteSettings,
                                onOpenDndSettings = onOpenDndSettings,
                                onResetDefaults = viewModel::resetToDefaults
                            )
                        }
                    }
                }
            }

            // Live NothingGlowView Edge Confirmation Overlay
            EdgeConfirmationOverlay(event = state.activeEdgeToast)

            // Quick App Column Edge Overlay
            AppColumnEdgeOverlay(
                visible = state.appColumnVisible,
                side = state.config.overlaySide,
                apps = state.appColumnItems(),
                onAppClick = viewModel::launchAppFromColumn,
                onDismiss = viewModel::dismissAppColumn
            )
        }
    }
}
