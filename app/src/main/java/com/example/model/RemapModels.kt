package com.example.model

import kotlinx.serialization.Serializable

@Serializable
enum class PressPattern(
    val shortBadge: String,
    val displayName: String,
    val dotCount: Int,
    val isHold: Boolean = false
) {
    SINGLE("1×", "Single Press", 1),
    DOUBLE("2×", "Double Press", 2),
    TRIPLE("3×", "Triple Press", 3),
    QUADRUPLE("4×", "Quadruple Press", 4),
    LONG_PRESS("HOLD", "Long Press", 1, isHold = true)
}

@Serializable
enum class ActionType(
    val displayName: String,
    val category: ActionCategory
) {
    NONE("Unassigned", ActionCategory.UTILITY),
    TAKE_SCREENSHOT("Take Screenshot", ActionCategory.CAPTURE),
    LAUNCH_APP("Launch App", ActionCategory.APPS),
    LAUNCH_ACTIVITY("Launch Activity", ActionCategory.APPS),
    APP_COLUMN("Show App Column", ActionCategory.APPS),
    OPEN_SHORTCUT("System Shortcut", ActionCategory.APPS),
    TOGGLE_TORCH("Toggle Torch", ActionCategory.HARDWARE),
    CYCLE_RINGER("Cycle Ringer Mode", ActionCategory.HARDWARE),
    VOLUME_UP("Volume Up", ActionCategory.HARDWARE),
    VOLUME_DOWN("Volume Down", ActionCategory.HARDWARE),
    MUTE_TOGGLE("Toggle Mute", ActionCategory.HARDWARE),
    BRIGHTNESS_UP("Brightness Up", ActionCategory.HARDWARE),
    BRIGHTNESS_DOWN("Brightness Down", ActionCategory.HARDWARE),
    VOICE_ASSISTANT("Fire Voice Assistant", ActionCategory.SYSTEM),
    MEDIA_PLAY_PAUSE("Media Play / Pause", ActionCategory.SYSTEM),
    MEDIA_NEXT("Media Next Track", ActionCategory.SYSTEM)
}

enum class ActionCategory(val label: String) {
    CAPTURE("Capture & Screenshot"),
    APPS("Apps, Activities & Shortcuts"),
    HARDWARE("Hardware & Audio"),
    SYSTEM("System & Media"),
    UTILITY("Other")
}

@Serializable
enum class ScreenshotMode(
    val displayName: String,
    val description: String
) {
    SYSTEM_NATIVE(
        "System Native",
        "Uses Android system screenshot with built-in preview & markup toolbar"
    ),
    DIRECT_SAVE(
        "Direct Save + Glow",
        "Silently saves PNG to Pictures/buttonoo and flashes edge glow"
    )
}

@Serializable
enum class GlowColorScheme(
    val displayName: String,
    val hexColor: Long
) {
    YELLOW("Nothing Yellow", 0xFFFFD600),
    RED("Nothing Red", 0xFFD71921),
    WHITE("Glyph White", 0xFFF5F5F7),
    CYAN("Pulse Cyan", 0xFF00E5FF),
    EMERALD("Signal Green", 0xFF22C55E),
    PURPLE("Glyph Violet", 0xFFA855F7)
}

@Serializable
enum class SystemShortcut(
    val id: String,
    val displayName: String,
    val subtitle: String
) {
    WIFI_SETTINGS("wifi", "Wi-Fi Settings", "Open wireless network controls"),
    BLUETOOTH_SETTINGS("bluetooth", "Bluetooth Settings", "Manage paired devices"),
    SOUND_SETTINGS("sound", "Sound & Vibration", "Volume and ringtone settings"),
    DISPLAY_SETTINGS("display", "Display Settings", "Brightness and refresh rate"),
    CAMERA("camera", "Quick Camera", "Open default camera capture"),
    BATTERY_SETTINGS("battery", "Battery Overview", "Inspect power usage"),
    NOTIFICATIONS("notifications", "Pull Notification Shade", "Expand top notifications"),
    QUICK_SETTINGS("quick_settings", "Open Quick Settings", "Expand quick control tiles");

    companion object {
        fun fromId(id: String?): SystemShortcut =
            entries.firstOrNull { it.id == id } ?: WIFI_SETTINGS
    }
}

@Serializable
enum class OverlaySide(val displayName: String) {
    RIGHT("Right Edge"),
    LEFT("Left Edge")
}

@Serializable
data class MappedAction(
    val type: ActionType = ActionType.NONE,
    val packageName: String? = null,
    val activityName: String? = null,
    val label: String? = null,
    val shortcutId: String? = null
) {
    fun summary(): String = when (type) {
        ActionType.NONE -> "Unassigned"
        ActionType.LAUNCH_APP -> label?.takeIf { it.isNotBlank() } ?: packageName ?: "Launch App"
        ActionType.LAUNCH_ACTIVITY -> label?.takeIf { it.isNotBlank() }
            ?: activityName?.substringAfterLast('.')
            ?: "Launch Activity"
        ActionType.OPEN_SHORTCUT -> SystemShortcut.fromId(shortcutId).displayName
        else -> type.displayName
    }
}

@Serializable
data class RemapConfig(
    val mappings: Map<PressPattern, MappedAction> = defaultMappings(),
    val appColumnPackages: List<String> = emptyList(),
    val targetScanCode: Int = DEFAULT_ESSENTIAL_SCAN_CODE,
    val multiPressWindowMs: Int = 300,
    val longPressThresholdMs: Int = 500,
    val shortCircuitEnabled: Boolean = true,
    val overlayEnabled: Boolean = true,
    val overlaySide: OverlaySide = OverlaySide.RIGHT,
    val overlayDurationMs: Int = 1400,
    val glowColor: GlowColorScheme = GlowColorScheme.YELLOW,
    val hapticsEnabled: Boolean = true,
    val screenshotMode: ScreenshotMode = ScreenshotMode.SYSTEM_NATIVE,
    val screenshotDelayMs: Int = 0
) {
    fun actionFor(pattern: PressPattern): MappedAction =
        mappings[pattern] ?: MappedAction(ActionType.NONE)

    fun hasHigherTapMapping(currentTapCount: Int): Boolean {
        val higherPatterns = when (currentTapCount) {
            1 -> listOf(PressPattern.DOUBLE, PressPattern.TRIPLE, PressPattern.QUADRUPLE)
            2 -> listOf(PressPattern.TRIPLE, PressPattern.QUADRUPLE)
            3 -> listOf(PressPattern.QUADRUPLE)
            else -> emptyList()
        }
        return higherPatterns.any { actionFor(it).type != ActionType.NONE }
    }

    fun firesInstantly(pattern: PressPattern): Boolean {
        if (!shortCircuitEnabled || pattern.isHold) return false
        return when (pattern) {
            PressPattern.SINGLE -> !hasHigherTapMapping(1)
            PressPattern.DOUBLE -> !hasHigherTapMapping(2)
            PressPattern.TRIPLE -> !hasHigherTapMapping(3)
            PressPattern.QUADRUPLE -> true
            PressPattern.LONG_PRESS -> false
        }
    }

    companion object {
        // Real Linux hardware scan code for Nothing / CMF Essential Key (bractstudio/buttonoo)
        const val DEFAULT_ESSENTIAL_SCAN_CODE = 766

        fun defaultMappings(): Map<PressPattern, MappedAction> = mapOf(
            PressPattern.SINGLE to MappedAction(ActionType.TAKE_SCREENSHOT),
            PressPattern.DOUBLE to MappedAction(ActionType.TOGGLE_TORCH),
            PressPattern.TRIPLE to MappedAction(ActionType.APP_COLUMN),
            PressPattern.QUADRUPLE to MappedAction(ActionType.NONE),
            PressPattern.LONG_PRESS to MappedAction(ActionType.VOICE_ASSISTANT)
        )
    }
}

data class InstalledAppInfo(
    val packageName: String,
    val label: String
)

data class ExportedActivityInfo(
    val packageName: String,
    val className: String,
    val displayLabel: String
)

data class CapturedScreenshot(
    val id: Long,
    val uriString: String,
    val displayName: String,
    val timestampMs: Long,
    val width: Int,
    val height: Int,
    val modeLabel: String
)

data class TriggerLogEntry(
    val id: Long,
    val timestampMs: Long,
    val pattern: PressPattern,
    val actionSummary: String,
    val scanCode: Int,
    val source: String,
    val succeeded: Boolean,
    val detail: String
)

data class EdgeToastEvent(
    val id: Long,
    val pattern: PressPattern,
    val actionLabel: String,
    val statusDetail: String,
    val side: OverlaySide,
    val glowColorHex: Long,
    val durationMs: Int
)

data class EssentialPackageInfo(
    val packageName: String,
    val displayName: String,
    val role: String,
    val isInstalled: Boolean,
    val isEnabled: Boolean
)
