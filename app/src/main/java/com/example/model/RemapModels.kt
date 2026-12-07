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
    LAUNCH_APP("Launch App", ActionCategory.APPS),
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
    MEDIA_NEXT("Media Next Track", ActionCategory.SYSTEM),
    TAKE_SCREENSHOT("Take Screenshot", ActionCategory.SYSTEM)
}

enum class ActionCategory(val label: String) {
    APPS("Apps & Launchers"),
    HARDWARE("Hardware & Audio"),
    SYSTEM("System & Media"),
    UTILITY("Other")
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
    val label: String? = null,
    val shortcutId: String? = null
) {
    fun summary(): String = when (type) {
        ActionType.NONE -> "Unassigned"
        ActionType.LAUNCH_APP -> label?.takeIf { it.isNotBlank() } ?: packageName ?: "Launch App"
        ActionType.OPEN_SHORTCUT -> SystemShortcut.fromId(shortcutId).displayName
        else -> type.displayName
    }
}

@Serializable
data class RemapConfig(
    val mappings: Map<PressPattern, MappedAction> = defaultMappings(),
    val appColumnPackages: List<String> = emptyList(),
    val targetScanCode: Int = DEFAULT_ESSENTIAL_SCAN_CODE,
    val multiPressWindowMs: Int = 320,
    val longPressThresholdMs: Int = 520,
    val overlayEnabled: Boolean = true,
    val overlaySide: OverlaySide = OverlaySide.RIGHT,
    val overlayDurationMs: Int = 1500,
    val hapticsEnabled: Boolean = true
) {
    fun actionFor(pattern: PressPattern): MappedAction =
        mappings[pattern] ?: MappedAction(ActionType.NONE)

    companion object {
        const val DEFAULT_ESSENTIAL_SCAN_CODE = 555

        fun defaultMappings(): Map<PressPattern, MappedAction> = mapOf(
            PressPattern.SINGLE to MappedAction(ActionType.TOGGLE_TORCH),
            PressPattern.DOUBLE to MappedAction(ActionType.APP_COLUMN),
            PressPattern.TRIPLE to MappedAction(ActionType.CYCLE_RINGER),
            PressPattern.QUADRUPLE to MappedAction(ActionType.TAKE_SCREENSHOT),
            PressPattern.LONG_PRESS to MappedAction(ActionType.VOICE_ASSISTANT)
        )
    }
}

data class InstalledAppInfo(
    val packageName: String,
    val label: String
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
    val durationMs: Int
)

data class EssentialPackageInfo(
    val packageName: String,
    val displayName: String,
    val role: String,
    val isInstalled: Boolean,
    val isEnabled: Boolean
)
