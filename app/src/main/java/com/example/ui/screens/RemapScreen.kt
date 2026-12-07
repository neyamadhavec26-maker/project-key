package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Screenshot
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ActionType
import com.example.model.CapturedScreenshot
import com.example.model.ExportedActivityInfo
import com.example.model.MappedAction
import com.example.model.PressPattern
import com.example.model.ScreenshotMode
import com.example.model.TriggerLogEntry
import com.example.ui.ButtonooUiState
import com.example.ui.components.ActionPickerBottomSheet
import com.example.ui.components.AppColumnPickerBottomSheet
import com.example.ui.components.DotMatrixBackdrop
import com.example.ui.components.PatternDotsIndicator
import com.example.ui.components.actionIconFor
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemapScreen(
    state: ButtonooUiState,
    loadActivities: suspend (String) -> List<ExportedActivityInfo>,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onSimulatorPressDown: () -> Unit,
    onSimulatorPressUp: () -> Unit,
    onTriggerPatternDirect: (PressPattern) -> Unit,
    onCaptureScreenshotNow: () -> Unit,
    onSetScreenshotMode: (ScreenshotMode, Int) -> Unit,
    onOpenScreenshot: (String) -> Unit,
    onShareScreenshot: (String) -> Unit,
    onClearScreenshots: () -> Unit,
    onSelectMapping: (PressPattern, MappedAction) -> Unit,
    onSaveAppColumn: (List<String>) -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    var editingPattern by remember { mutableStateOf<PressPattern?>(null) }
    var showAppColumnEditor by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "service_status_card") {
                ServiceStatusCard(
                    isServiceConnected = state.isServiceConnected,
                    canDrawOverlays = state.canDrawOverlays,
                    scanCode = state.config.targetScanCode,
                    onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                    onOpenOverlaySettings = onOpenOverlaySettings
                )
            }

            item(key = "simulator_hero_card") {
                EssentialKeySimulatorCard(
                    isPressed = state.isSimulatorPressed,
                    scanCode = state.config.targetScanCode,
                    glowColor = Color(state.config.glowColor.hexColor),
                    multiPressWindowMs = state.config.multiPressWindowMs,
                    longPressMs = state.config.longPressThresholdMs,
                    onPressDown = onSimulatorPressDown,
                    onPressUp = onSimulatorPressUp
                )
            }

            item(key = "patterns_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.section_press_patterns),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "TAP TO REMAP",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(PressPattern.entries, key = { it.name }) { pattern ->
                val mapped = state.config.actionFor(pattern)
                PatternMappingCard(
                    pattern = pattern,
                    action = mapped,
                    firesInstantly = state.config.firesInstantly(pattern) && mapped.type != ActionType.NONE,
                    onClick = { editingPattern = pattern },
                    onQuickTest = { onTriggerPatternDirect(pattern) }
                )
            }

            item(key = "screenshot_hub_card") {
                ScreenshotControlCard(
                    mode = state.config.screenshotMode,
                    delayMs = state.config.screenshotDelayMs,
                    recentScreenshots = state.recentScreenshots,
                    onCaptureNow = onCaptureScreenshotNow,
                    onSelectMode = { mode -> onSetScreenshotMode(mode, state.config.screenshotDelayMs) },
                    onOpenScreenshot = onOpenScreenshot,
                    onShareScreenshot = onShareScreenshot,
                    onClearScreenshots = onClearScreenshots
                )
            }

            item(key = "app_column_card") {
                AppColumnSummaryCard(
                    selectedApps = state.appColumnItems().map { it.label },
                    isCustomSelection = state.config.appColumnPackages.isNotEmpty(),
                    onEditClick = { showAppColumnEditor = true },
                    onPreviewClick = { onTriggerPatternDirect(PressPattern.TRIPLE) }
                )
            }

            item(key = "log_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.section_activity_log),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (state.recentLogs.isNotEmpty()) {
                        TextButton(
                            onClick = onClearLogs,
                            modifier = Modifier.testTag("clear_logs_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.clear_log))
                        }
                    }
                }
            }

            if (state.recentLogs.isEmpty()) {
                item(key = "empty_log") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.TouchApp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(R.string.empty_log_message),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(state.recentLogs.take(8), key = { it.id }) { entry ->
                    TriggerLogRow(entry = entry)
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    editingPattern?.let { pattern ->
        ActionPickerBottomSheet(
            pattern = pattern,
            currentAction = state.config.actionFor(pattern),
            installedApps = state.installedApps,
            loadActivities = loadActivities,
            onSelect = { action ->
                onSelectMapping(pattern, action)
                editingPattern = null
            },
            onDismiss = { editingPattern = null }
        )
    }

    if (showAppColumnEditor) {
        AppColumnPickerBottomSheet(
            installedApps = state.installedApps,
            selectedPackages = state.config.appColumnPackages,
            onSave = { pkgs ->
                onSaveAppColumn(pkgs)
                showAppColumnEditor = false
            },
            onDismiss = { showAppColumnEditor = false }
        )
    }
}

@Composable
private fun ScreenshotControlCard(
    mode: ScreenshotMode,
    delayMs: Int,
    recentScreenshots: List<CapturedScreenshot>,
    onCaptureNow: () -> Unit,
    onSelectMode: (ScreenshotMode) -> Unit,
    onOpenScreenshot: (String) -> Unit,
    onShareScreenshot: (String) -> Unit,
    onClearScreenshots: () -> Unit
) {
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Screenshot,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "SCREENSHOT ENGINE",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${mode.displayName} · Delay ${delayMs}ms",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Button(
                    onClick = onCaptureNow,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("capture_screenshot_now_button")
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Capture")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ScreenshotMode.entries.forEach { option ->
                    FilterChip(
                        selected = mode == option,
                        onClick = { onSelectMode(option) },
                        label = {
                            Text(
                                text = option.displayName,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_screenshot_mode_${option.name.lowercase()}")
                    )
                }
            }

            Text(
                text = mode.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (recentScreenshots.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "RECENT CAPTURES (${recentScreenshots.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = onClearScreenshots,
                        modifier = Modifier.testTag("clear_screenshots_button")
                    ) {
                        Text("Clear")
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    recentScreenshots.take(4).forEach { shot ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Image,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = shot.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${shot.width}×${shot.height} · ${shot.modeLabel} · ${
                                            timeFormat.format(Date(shot.timestampMs))
                                        }",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onOpenScreenshot(shot.uriString) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("open_screenshot_${shot.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.OpenInNew,
                                        contentDescription = "Open screenshot"
                                    )
                                }
                                IconButton(
                                    onClick = { onShareScreenshot(shot.uriString) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("share_screenshot_${shot.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = "Share screenshot"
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

@Composable
private fun ServiceStatusCard(
    isServiceConnected: Boolean,
    canDrawOverlays: Boolean,
    scanCode: Int,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit
) {
    val statusDotColor = if (isServiceConnected) StatusEmerald else MaterialTheme.colorScheme.primary
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(statusDotColor)
                    )
                    Column {
                        Text(
                            text = if (isServiceConnected) {
                                stringResource(R.string.service_active)
                            } else {
                                stringResource(R.string.service_inactive)
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "KeyRemapService · Essential Key SC:$scanCode",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (isServiceConnected) {
                    OutlinedButton(
                        onClick = onOpenAccessibilitySettings,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("manage_accessibility_button")
                    ) {
                        Text(stringResource(R.string.service_manage_cta))
                    }
                } else {
                    Button(
                        onClick = onOpenAccessibilitySettings,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("enable_accessibility_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccessibilityNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Enable")
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = null,
                            tint = if (canDrawOverlays) StatusEmerald else StatusAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.overlay_permission_title),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (canDrawOverlays) {
                                    "NothingGlowView edge overlay active system-wide"
                                } else {
                                    "Optional · enables edge glow outside buttonoo"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    TextButton(
                        onClick = onOpenOverlaySettings,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("overlay_permission_button")
                    ) {
                        Text(
                            text = if (canDrawOverlays) {
                                stringResource(R.string.overlay_permission_granted)
                            } else {
                                stringResource(R.string.overlay_permission_grant)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EssentialKeySimulatorCard(
    isPressed: Boolean,
    scanCode: Int,
    glowColor: Color,
    multiPressWindowMs: Int,
    longPressMs: Int,
    onPressDown: () -> Unit,
    onPressUp: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(stiffness = 700f),
        label = "key_scale"
    )
    val buttonBg by animateColorAsState(
        targetValue = if (isPressed) glowColor else MaterialTheme.colorScheme.surfaceVariant,
        label = "key_color"
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            DotMatrixBackdrop(
                modifier = Modifier.matchParentSize(),
                dotColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                glowColor.copy(alpha = if (isPressed) 0.22f else 0.06f)
                            )
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.test_pad_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.test_pad_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "SC:$scanCode · TAP:${multiPressWindowMs}ms · HOLD:${longPressMs}ms",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = buttonBg,
                    border = BorderStroke(
                        width = if (isPressed) 2.dp else 1.5.dp,
                        color = if (isPressed) glowColor else MaterialTheme.colorScheme.outline
                    ),
                    shadowElevation = if (isPressed) 2.dp else 8.dp,
                    modifier = Modifier
                        .width(86.dp)
                        .height(104.dp)
                        .scale(scale)
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                onPressDown()
                                waitForUpOrCancellation()
                                onPressUp()
                            }
                        }
                        .testTag("essential_key_simulator_button")
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (isPressed) Color(0xFF0D0D0F) else glowColor)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (isPressed) {
                                stringResource(R.string.test_pad_holding)
                            } else {
                                stringResource(R.string.test_pad_button_label)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isPressed) Color(0xFF0D0D0F) else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PatternMappingCard(
    pattern: PressPattern,
    action: MappedAction,
    firesInstantly: Boolean,
    onClick: () -> Unit,
    onQuickTest: () -> Unit
) {
    val isAssigned = action.type != ActionType.NONE
    val hint = when (pattern) {
        PressPattern.SINGLE -> stringResource(R.string.pattern_single_hint)
        PressPattern.DOUBLE -> stringResource(R.string.pattern_double_hint)
        PressPattern.TRIPLE -> stringResource(R.string.pattern_triple_hint)
        PressPattern.QUADRUPLE -> stringResource(R.string.pattern_quadruple_hint)
        PressPattern.LONG_PRESS -> stringResource(R.string.pattern_long_hint)
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isAssigned) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pattern_card_${pattern.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isAssigned) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = actionIconFor(action.type),
                        contentDescription = null,
                        tint = if (isAssigned) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = pattern.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    PatternDotsIndicator(
                        pattern = pattern,
                        activeColor = if (isAssigned) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        }
                    )
                    if (firesInstantly) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = "Instant short-circuit",
                            tint = StatusEmerald,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Text(
                    text = action.summary(),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isAssigned) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (firesInstantly) "Zero-latency short-circuit · $hint" else hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onQuickTest,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("test_pattern_${pattern.name.lowercase()}")
            ) {
                Icon(
                    imageVector = Icons.Default.PlayCircleOutline,
                    contentDescription = "Test ${pattern.displayName}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Edit mapping",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 6.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppColumnSummaryCard(
    selectedApps: List<String>,
    isCustomSelection: Boolean,
    onEditClick: () -> Unit,
    onPreviewClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text(
                    text = stringResource(R.string.section_app_column),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (isCustomSelection) {
                        "${selectedApps.size} pinned apps for quick edge launcher"
                    } else {
                        "Auto-filled from installed apps · tap Configure to pin up to 6"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (selectedApps.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    selectedApps.forEach { label ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(
                    onClick = onEditClick,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("edit_app_column_button")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Configure Apps")
                }
                OutlinedButton(
                    onClick = onPreviewClick,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("preview_app_column_button")
                ) {
                    Text("Preview Column")
                }
            }
        }
    }
}

@Composable
private fun TriggerLogRow(entry: TriggerLogEntry) {
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (entry.succeeded) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = if (entry.succeeded) StatusEmerald else StatusAmber,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = entry.pattern.shortBadge,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = entry.actionSummary,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "${entry.detail} · ${entry.source} (SC:${entry.scanCode})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = timeFormat.format(Date(entry.timestampMs)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
