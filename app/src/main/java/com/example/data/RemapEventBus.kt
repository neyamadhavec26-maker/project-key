package com.example.data

import com.example.model.CapturedScreenshot
import com.example.model.EdgeToastEvent
import com.example.model.TriggerLogEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicLong

object RemapEventBus {
    private val idCounter = AtomicLong(1L)

    private val _isServiceConnected = MutableStateFlow(false)
    val isServiceConnected: StateFlow<Boolean> = _isServiceConnected.asStateFlow()

    private val _recentLogs = MutableStateFlow<List<TriggerLogEntry>>(emptyList())
    val recentLogs: StateFlow<List<TriggerLogEntry>> = _recentLogs.asStateFlow()

    private val _recentScreenshots = MutableStateFlow<List<CapturedScreenshot>>(emptyList())
    val recentScreenshots: StateFlow<List<CapturedScreenshot>> = _recentScreenshots.asStateFlow()

    private val _activeEdgeToast = MutableStateFlow<EdgeToastEvent?>(null)
    val activeEdgeToast: StateFlow<EdgeToastEvent?> = _activeEdgeToast.asStateFlow()

    private val _appColumnVisible = MutableStateFlow(false)
    val appColumnVisible: StateFlow<Boolean> = _appColumnVisible.asStateFlow()

    private val _isCapturingScanCode = MutableStateFlow(false)
    val isCapturingScanCode: StateFlow<Boolean> = _isCapturingScanCode.asStateFlow()

    private val _lastCapturedScanCode = MutableStateFlow<Int?>(null)
    val lastCapturedScanCode: StateFlow<Int?> = _lastCapturedScanCode.asStateFlow()

    fun nextId(): Long = idCounter.getAndIncrement()

    fun setServiceConnected(connected: Boolean) {
        _isServiceConnected.value = connected
    }

    fun recordTrigger(entry: TriggerLogEntry) {
        _recentLogs.update { existing ->
            (listOf(entry) + existing).take(25)
        }
    }

    fun clearLogs() {
        _recentLogs.value = emptyList()
    }

    fun recordScreenshot(screenshot: CapturedScreenshot) {
        _recentScreenshots.update { existing ->
            (listOf(screenshot) + existing).take(12)
        }
    }

    fun clearScreenshots() {
        _recentScreenshots.value = emptyList()
    }

    fun showEdgeToast(event: EdgeToastEvent) {
        _activeEdgeToast.value = event
    }

    fun clearEdgeToast(eventId: Long) {
        _activeEdgeToast.update { current ->
            if (current?.id == eventId) null else current
        }
    }

    fun hideAllEdgeToastsImmediately() {
        _activeEdgeToast.value = null
    }

    fun setAppColumnVisible(visible: Boolean) {
        _appColumnVisible.value = visible
    }

    fun setCapturingScanCode(capturing: Boolean) {
        _isCapturingScanCode.value = capturing
        if (capturing) {
            _lastCapturedScanCode.value = null
        }
    }

    fun reportCapturedScanCode(scanCode: Int) {
        _lastCapturedScanCode.value = scanCode
        _isCapturingScanCode.value = false
    }
}
