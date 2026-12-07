package com.example.ui

import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.InstalledAppsProvider
import com.example.data.RemapEventBus
import com.example.data.RemapRepository
import com.example.model.CapturedScreenshot
import com.example.model.EdgeToastEvent
import com.example.model.EssentialPackageInfo
import com.example.model.ExportedActivityInfo
import com.example.model.GlowColorScheme
import com.example.model.InstalledAppInfo
import com.example.model.MappedAction
import com.example.model.OverlaySide
import com.example.model.PressPattern
import com.example.model.RemapConfig
import com.example.model.ScreenshotMode
import com.example.model.TriggerLogEntry
import com.example.service.ActionExecutor
import com.example.service.KeyGestureClassifier
import com.example.service.KeyRemapService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ButtonooUiState(
    val config: RemapConfig = RemapConfig(),
    val isServiceConnected: Boolean = false,
    val canDrawOverlays: Boolean = false,
    val canWriteSettings: Boolean = false,
    val hasDndPolicyAccess: Boolean = false,
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val essentialPackages: List<EssentialPackageInfo> = emptyList(),
    val isShizukuInstalled: Boolean = false,
    val recentLogs: List<TriggerLogEntry> = emptyList(),
    val recentScreenshots: List<CapturedScreenshot> = emptyList(),
    val activeEdgeToast: EdgeToastEvent? = null,
    val appColumnVisible: Boolean = false,
    val isCapturingScanCode: Boolean = false,
    val lastCapturedScanCode: Int? = null,
    val isSimulatorPressed: Boolean = false
) {
    fun appColumnItems(): List<InstalledAppInfo> {
        val byPkg = installedApps.associateBy { it.packageName }
        val configured = config.appColumnPackages.mapNotNull { byPkg[it] }
        return if (configured.isNotEmpty()) configured else installedApps.take(5)
    }
}

class ButtonooViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val repository = RemapRepository(appContext)
    private val appsProvider = InstalledAppsProvider(appContext)
    private val executor = ActionExecutor(appContext) { KeyRemapService.instance }

    private val _uiState = MutableStateFlow(ButtonooUiState())
    val uiState: StateFlow<ButtonooUiState> = _uiState.asStateFlow()

    private var edgeToastDismissJob: Job? = null

    private val simulatorClassifier = KeyGestureClassifier(
        scope = viewModelScope,
        multiPressWindowProvider = { _uiState.value.config.multiPressWindowMs },
        longPressThresholdProvider = { _uiState.value.config.longPressThresholdMs },
        shouldShortCircuitProvider = { tapCount ->
            val cfg = _uiState.value.config
            cfg.shortCircuitEnabled && !cfg.hasHigherTapMapping(tapCount)
        },
        onPatternDetected = { pattern ->
            val current = _uiState.value.config
            executor.executePattern(
                pattern = pattern,
                config = current,
                scanCode = current.targetScanCode,
                source = "Simulator",
                showSystemOverlay = false
            )
        }
    )

    init {
        refreshSystemState()
        loadInstalledApps()

        viewModelScope.launch {
            repository.configFlow.collect { cfg ->
                _uiState.update { it.copy(config = cfg) }
            }
        }
        viewModelScope.launch {
            RemapEventBus.isServiceConnected.collect { connected ->
                _uiState.update { it.copy(isServiceConnected = connected) }
            }
        }
        viewModelScope.launch {
            RemapEventBus.recentLogs.collect { logs ->
                _uiState.update { it.copy(recentLogs = logs) }
            }
        }
        viewModelScope.launch {
            RemapEventBus.recentScreenshots.collect { shots ->
                _uiState.update { it.copy(recentScreenshots = shots) }
            }
        }
        viewModelScope.launch {
            RemapEventBus.activeEdgeToast.collect { toast ->
                _uiState.update { it.copy(activeEdgeToast = toast) }
                edgeToastDismissJob?.cancel()
                if (toast != null) {
                    edgeToastDismissJob = viewModelScope.launch {
                        delay(toast.durationMs.toLong())
                        RemapEventBus.clearEdgeToast(toast.id)
                    }
                }
            }
        }
        viewModelScope.launch {
            RemapEventBus.appColumnVisible.collect { visible ->
                _uiState.update { it.copy(appColumnVisible = visible) }
            }
        }
        viewModelScope.launch {
            RemapEventBus.isCapturingScanCode.collect { capturing ->
                _uiState.update { it.copy(isCapturingScanCode = capturing) }
            }
        }
        viewModelScope.launch {
            RemapEventBus.lastCapturedScanCode.collect { code ->
                _uiState.update { it.copy(lastCapturedScanCode = code) }
                if (code != null && code > 0) {
                    repository.setTargetScanCode(code)
                }
            }
        }
    }

    fun refreshSystemState() {
        val canOverlay = Settings.canDrawOverlays(appContext)
        val canWrite = Settings.System.canWrite(appContext)
        val notifManager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val hasDnd = notifManager.isNotificationPolicyAccessGranted
        val essential = appsProvider.inspectEssentialPackages()
        val shizuku = appsProvider.isPackageInstalled("moe.shizuku.privileged.api")
        val serviceLive = KeyRemapService.instance != null || RemapEventBus.isServiceConnected.value

        _uiState.update {
            it.copy(
                isServiceConnected = serviceLive,
                canDrawOverlays = canOverlay,
                canWriteSettings = canWrite,
                hasDndPolicyAccess = hasDnd,
                essentialPackages = essential,
                isShizukuInstalled = shizuku
            )
        }
    }

    private fun loadInstalledApps() {
        viewModelScope.launch {
            val apps = appsProvider.loadLaunchableApps()
            _uiState.update { it.copy(installedApps = apps) }
        }
    }

    suspend fun loadExportedActivities(packageName: String): List<ExportedActivityInfo> =
        appsProvider.loadExportedActivities(packageName)

    fun onSimulatorPressDown() {
        _uiState.update { it.copy(isSimulatorPressed = true) }
        simulatorClassifier.onKeyDown()
    }

    fun onSimulatorPressUp() {
        _uiState.update { it.copy(isSimulatorPressed = false) }
        simulatorClassifier.onKeyUp()
    }

    fun triggerPatternDirect(pattern: PressPattern) {
        val current = _uiState.value.config
        executor.executePattern(
            pattern = pattern,
            config = current,
            scanCode = current.targetScanCode,
            source = "Quick Test",
            showSystemOverlay = false
        )
    }

    fun captureScreenshotNow() {
        executor.captureScreenshotNow(_uiState.value.config, source = "Screenshot Button")
    }

    fun setMapping(pattern: PressPattern, action: MappedAction) {
        viewModelScope.launch {
            repository.setMapping(pattern, action)
        }
    }

    fun setAppColumnPackages(packages: List<String>) {
        viewModelScope.launch {
            repository.setAppColumnPackages(packages)
        }
    }

    fun launchAppFromColumn(app: InstalledAppInfo) {
        RemapEventBus.setAppColumnVisible(false)
        executor.launchPackage(app.packageName)
    }

    fun dismissAppColumn() {
        RemapEventBus.setAppColumnVisible(false)
    }

    fun setTargetScanCode(scanCode: Int) {
        viewModelScope.launch {
            repository.setTargetScanCode(scanCode)
        }
    }

    fun toggleScanCodeCapture() {
        val next = !RemapEventBus.isCapturingScanCode.value
        RemapEventBus.setCapturingScanCode(next)
    }

    fun handleHardwareScanCodeInActivity(scanCode: Int): Boolean {
        if (!RemapEventBus.isCapturingScanCode.value || scanCode <= 0) return false
        RemapEventBus.reportCapturedScanCode(scanCode)
        return true
    }

    fun setTiming(
        multiPressWindowMs: Int,
        longPressThresholdMs: Int,
        shortCircuitEnabled: Boolean
    ) {
        viewModelScope.launch {
            repository.setTiming(multiPressWindowMs, longPressThresholdMs, shortCircuitEnabled)
        }
    }

    fun setOverlaySettings(
        enabled: Boolean,
        side: OverlaySide,
        durationMs: Int,
        glowColor: GlowColorScheme
    ) {
        viewModelScope.launch {
            repository.setOverlaySettings(enabled, side, durationMs, glowColor)
        }
    }

    fun setScreenshotSettings(mode: ScreenshotMode, delayMs: Int) {
        viewModelScope.launch {
            repository.setScreenshotSettings(mode, delayMs)
        }
    }

    fun previewEdgeOverlay() {
        val current = _uiState.value.config
        val event = EdgeToastEvent(
            id = RemapEventBus.nextId(),
            pattern = PressPattern.SINGLE,
            actionLabel = current.actionFor(PressPattern.SINGLE).summary(),
            statusDetail = "NothingGlowView (${current.glowColor.displayName})",
            side = current.overlaySide,
            glowColorHex = current.glowColor.hexColor,
            durationMs = current.overlayDurationMs
        )
        RemapEventBus.showEdgeToast(event)
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setHapticsEnabled(enabled)
        }
    }

    fun clearLogs() {
        RemapEventBus.clearLogs()
    }

    fun clearScreenshots() {
        RemapEventBus.clearScreenshots()
    }

    fun resetToDefaults() {
        viewModelScope.launch {
            repository.resetToDefaults()
        }
    }

    override fun onCleared() {
        simulatorClassifier.reset()
        super.onCleared()
    }
}
