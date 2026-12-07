package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GlowColorScheme
import com.example.model.OverlaySide
import com.example.model.ScreenshotMode
import com.example.ui.ButtonooUiState
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: ButtonooUiState,
    onSetScanCode: (Int) -> Unit,
    onToggleCaptureScanCode: () -> Unit,
    onSetTiming: (Int, Int, Boolean) -> Unit,
    onSetOverlay: (Boolean, OverlaySide, Int, GlowColorScheme) -> Unit,
    onSetScreenshotSettings: (ScreenshotMode, Int) -> Unit,
    onPreviewEdgeOverlay: () -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onOpenWriteSettings: () -> Unit,
    onOpenDndSettings: () -> Unit,
    onResetDefaults: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showResetDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    val config = state.config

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
            // Section 1: Hardware Scan Code (Default 766 matching bractstudio/buttonoo)
            item(key = "hardware_section") {
                SettingsSectionCard(title = stringResource(R.string.settings_hardware_section)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SC:${config.targetScanCode}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (state.isCapturingScanCode) {
                                    stringResource(R.string.settings_capturing_key)
                                } else {
                                    "Nothing / CMF Essential Key default scan code is 766"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onSetScanCode((config.targetScanCode - 1).coerceAtLeast(1)) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("scancode_decrement_button")
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Decrease scan code")
                            }
                            IconButton(
                                onClick = { onSetScanCode(config.targetScanCode + 1) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("scancode_increment_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Increase scan code")
                            }
                        }
                    }

                    Button(
                        onClick = onToggleCaptureScanCode,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.isCapturingScanCode) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.secondary
                            },
                            contentColor = if (state.isCapturingScanCode) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSecondary
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("capture_hardware_key_button")
                    ) {
                        Icon(Icons.Default.Hearing, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (state.isCapturingScanCode) {
                                stringResource(R.string.settings_capturing_key)
                            } else {
                                stringResource(R.string.settings_capture_key)
                            }
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val presets = listOf(
                            766 to "Nothing Essential (766)",
                            248 to "Side Key Alt (248)",
                            115 to "Vol Up (115)",
                            114 to "Vol Down (114)"
                        )
                        presets.forEach { (code, label) ->
                            FilterChip(
                                selected = config.targetScanCode == code,
                                onClick = { onSetScanCode(code) },
                                label = { Text(label, style = MaterialTheme.typography.bodySmall) },
                                modifier = Modifier.testTag("preset_scancode_$code")
                            )
                        }
                    }
                }
            }

            // Section 2: Screenshot Capture Options
            item(key = "screenshot_section") {
                SettingsSectionCard(title = "SCREENSHOT CAPTURE") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ScreenshotMode.entries.forEach { mode ->
                            FilterChip(
                                selected = config.screenshotMode == mode,
                                onClick = { onSetScreenshotSettings(mode, config.screenshotDelayMs) },
                                label = { Text(mode.displayName, style = MaterialTheme.typography.bodySmall) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_screenshot_mode_${mode.name.lowercase()}")
                            )
                        }
                    }
                    Text(
                        text = config.screenshotMode.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Capture delay", style = MaterialTheme.typography.titleSmall)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(0 to "Instant", 300 to "300ms", 1000 to "1s", 3000 to "3s").forEach { (ms, label) ->
                                FilterChip(
                                    selected = config.screenshotDelayMs == ms,
                                    onClick = { onSetScreenshotSettings(config.screenshotMode, ms) },
                                    label = { Text(label, style = MaterialTheme.typography.bodySmall) },
                                    modifier = Modifier.testTag("screenshot_delay_$ms")
                                )
                            }
                        }
                    }
                }
            }

            // Section 3: Classifier Timing + Short-Circuit
            item(key = "timing_section") {
                SettingsSectionCard(title = stringResource(R.string.settings_timing_section)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Short-circuit multi-tap", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Fire immediately with 0ms delay when no higher tap count is mapped",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = config.shortCircuitEnabled,
                            onCheckedChange = { enabled ->
                                onSetTiming(
                                    config.multiPressWindowMs,
                                    config.longPressThresholdMs,
                                    enabled
                                )
                            },
                            modifier = Modifier.testTag("short_circuit_switch")
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Multi-press window", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${config.multiPressWindowMs} ms",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = config.multiPressWindowMs.toFloat(),
                            onValueChange = { value ->
                                onSetTiming(
                                    value.roundToInt(),
                                    config.longPressThresholdMs,
                                    config.shortCircuitEnabled
                                )
                            },
                            valueRange = 180f..550f,
                            modifier = Modifier.testTag("multipress_window_slider")
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Long-press hold duration", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${config.longPressThresholdMs} ms",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = config.longPressThresholdMs.toFloat(),
                            onValueChange = { value ->
                                onSetTiming(
                                    config.multiPressWindowMs,
                                    value.roundToInt(),
                                    config.shortCircuitEnabled
                                )
                            },
                            valueRange = 300f..1000f,
                            modifier = Modifier.testTag("longpress_threshold_slider")
                        )
                    }
                }
            }

            // Section 4: NothingGlowView Edge Overlay & Feedback
            item(key = "overlay_section") {
                SettingsSectionCard(title = stringResource(R.string.settings_overlay_section)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("NothingGlowView edge overlay", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Illuminates the key edge and confirms which action fired",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = config.overlayEnabled,
                            onCheckedChange = { enabled ->
                                onSetOverlay(
                                    enabled,
                                    config.overlaySide,
                                    config.overlayDurationMs,
                                    config.glowColor
                                )
                            },
                            modifier = Modifier.testTag("overlay_enabled_switch")
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Glow color · ${config.glowColor.displayName}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GlowColorScheme.entries.forEach { scheme ->
                                val selected = config.glowColor == scheme
                                val swatchColor = Color(scheme.hexColor)
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                MaterialTheme.colorScheme.outline
                                            },
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            onSetOverlay(
                                                config.overlayEnabled,
                                                config.overlaySide,
                                                config.overlayDurationMs,
                                                scheme
                                            )
                                        }
                                        .testTag("glow_color_${scheme.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "${scheme.displayName} selected",
                                            tint = if (scheme == GlowColorScheme.YELLOW ||
                                                scheme == GlowColorScheme.WHITE ||
                                                scheme == GlowColorScheme.CYAN
                                            ) Color(0xFF0D0D0F) else Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OverlaySide.entries.forEach { side ->
                            FilterChip(
                                selected = config.overlaySide == side,
                                onClick = {
                                    onSetOverlay(
                                        config.overlayEnabled,
                                        side,
                                        config.overlayDurationMs,
                                        config.glowColor
                                    )
                                },
                                label = { Text(side.displayName) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("overlay_side_${side.name.lowercase()}")
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Overlay duration", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${config.overlayDurationMs} ms",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = config.overlayDurationMs.toFloat(),
                            onValueChange = { value ->
                                onSetOverlay(
                                    config.overlayEnabled,
                                    config.overlaySide,
                                    value.roundToInt(),
                                    config.glowColor
                                )
                            },
                            valueRange = 700f..3000f,
                            modifier = Modifier.testTag("overlay_duration_slider")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Haptic feedback", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Tactile pulse when a gesture commits",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = config.hapticsEnabled,
                            onCheckedChange = onSetHaptics,
                            modifier = Modifier.testTag("haptics_enabled_switch")
                        )
                    }

                    OutlinedButton(
                        onClick = onPreviewEdgeOverlay,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("preview_edge_overlay_button")
                    ) {
                        Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Preview NothingGlowView")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenWriteSettings,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("write_settings_permission_button")
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (state.canWriteSettings) "Brightness OK" else "Brightness")
                        }
                        OutlinedButton(
                            onClick = onOpenDndSettings,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("dnd_policy_permission_button")
                        ) {
                            Icon(Icons.Default.NotificationsOff, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (state.hasDndPolicyAccess) "Silent OK" else "DND Access")
                        }
                    }
                }
            }

            // Section 5: Privacy, About & Reset
            item(key = "privacy_section") {
                SettingsSectionCard(title = stringResource(R.string.settings_privacy_section)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.settings_privacy_statement),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showAboutDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("about_buttonoo_button")
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("About & Licenses")
                        }
                        OutlinedButton(
                            onClick = { showResetDialog = true },
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("reset_defaults_button")
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reset")
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset all mappings?") },
            text = {
                Text("Restores default press mappings (Single Press = Screenshot), scan code 766, Nothing Yellow glow, and clears pinned App Column apps.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetDefaults()
                        showResetDialog = false
                    },
                    modifier = Modifier.testTag("confirm_reset_button")
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("buttonoo v1.0.1") },
            text = {
                Text(
                    "Inspired by bractstudio/buttonoo (GPL-3.0-or-later) with native Android Screenshot capture.\n\n" +
                        "• Scan code 766 Essential Key filter\n" +
                        "• Zero-latency short-circuit classifier\n" +
                        "• NothingGlowView edge illumination\n" +
                        "• Doto & Geist Mono typefaces (SIL OFL 1.1)\n\n" +
                        "Not affiliated with Nothing Technology Limited."
                )
            },
            confirmButton = {
                Button(onClick = { showAboutDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}
