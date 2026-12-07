package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Screenshot
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SettingsSuggest
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ActionCategory
import com.example.model.ActionType
import com.example.model.EdgeToastEvent
import com.example.model.ExportedActivityInfo
import com.example.model.InstalledAppInfo
import com.example.model.MappedAction
import com.example.model.OverlaySide
import com.example.model.PressPattern
import com.example.model.SystemShortcut

@Composable
fun DotMatrixBackdrop(
    modifier: Modifier = Modifier,
    dotColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
) {
    Canvas(modifier = modifier) {
        val spacing = 14.dp.toPx()
        val radius = 1.3.dp.toPx()
        var y = spacing / 2f
        while (y < size.height) {
            var x = spacing / 2f
            while (x < size.width) {
                drawCircle(color = dotColor, radius = radius, center = Offset(x, y))
                x += spacing
            }
            y += spacing
        }
    }
}

@Composable
fun PatternDotsIndicator(
    pattern: PressPattern,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (pattern.isHold) {
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(activeColor)
            )
        } else {
            repeat(pattern.dotCount) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(activeColor)
                )
            }
        }
    }
}

fun actionIconFor(type: ActionType): ImageVector = when (type) {
    ActionType.NONE -> Icons.Default.Block
    ActionType.TAKE_SCREENSHOT -> Icons.Default.Screenshot
    ActionType.LAUNCH_APP -> Icons.Default.Apps
    ActionType.LAUNCH_ACTIVITY -> Icons.AutoMirrored.Filled.Launch
    ActionType.APP_COLUMN -> Icons.Default.GridView
    ActionType.OPEN_SHORTCUT -> Icons.Default.SettingsSuggest
    ActionType.TOGGLE_TORCH -> Icons.Default.FlashlightOn
    ActionType.CYCLE_RINGER -> Icons.Default.NotificationsActive
    ActionType.VOLUME_UP -> Icons.AutoMirrored.Filled.VolumeUp
    ActionType.VOLUME_DOWN -> Icons.AutoMirrored.Filled.VolumeDown
    ActionType.MUTE_TOGGLE -> Icons.AutoMirrored.Filled.VolumeOff
    ActionType.BRIGHTNESS_UP -> Icons.Default.BrightnessHigh
    ActionType.BRIGHTNESS_DOWN -> Icons.Default.BrightnessLow
    ActionType.VOICE_ASSISTANT -> Icons.Default.Mic
    ActionType.MEDIA_PLAY_PAUSE -> Icons.Default.PlayArrow
    ActionType.MEDIA_NEXT -> Icons.Default.SkipNext
}

@Composable
fun EdgeConfirmationOverlay(
    event: EdgeToastEvent?,
    modifier: Modifier = Modifier
) {
    val isRight = (event?.side ?: OverlaySide.RIGHT) == OverlaySide.RIGHT
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = if (isRight) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        AnimatedVisibility(
            visible = event != null,
            enter = fadeIn() + slideInHorizontally { fullWidth ->
                if (isRight) fullWidth else -fullWidth
            },
            exit = fadeOut() + slideOutHorizontally { fullWidth ->
                if (isRight) fullWidth else -fullWidth
            }
        ) {
            event?.let { active ->
                val accent = Color(active.glowColorHex)
                Box(
                    contentAlignment = if (isRight) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    // NothingGlowView Compose mirror: radial aura + vertical edge light bar
                    Canvas(
                        modifier = Modifier
                            .width(52.dp)
                            .height(168.dp)
                    ) {
                        val edgeX = if (isRight) size.width else 0f
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.68f),
                                    accent.copy(alpha = 0.22f),
                                    Color.Transparent
                                ),
                                center = Offset(edgeX, size.height / 2f),
                                radius = size.height * 0.56f
                            )
                        )
                        val barW = 5.dp.toPx()
                        val barLeft = if (isRight) size.width - barW else 0f
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.Transparent, accent, Color.Transparent)
                            ),
                            topLeft = Offset(barLeft, size.height * 0.14f),
                            size = Size(barW, size.height * 0.72f),
                            cornerRadius = CornerRadius(barW, barW)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0xF20D0D0F),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.85f)),
                        shadowElevation = 12.dp,
                        modifier = Modifier
                            .padding(
                                start = if (isRight) 12.dp else 18.dp,
                                end = if (isRight) 18.dp else 12.dp
                            )
                            .testTag("edge_confirmation_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = active.pattern.shortBadge,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = accent
                                    )
                                    Text(
                                        text = active.actionLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color(0xFFF5F5F7),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (active.statusDetail.isNotBlank()) {
                                    Text(
                                        text = active.statusDetail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF9E9EA8)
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
fun AppColumnEdgeOverlay(
    visible: Boolean,
    side: OverlaySide,
    apps: List<InstalledAppInfo>,
    onAppClick: (InstalledAppInfo) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isRight = side == OverlaySide.RIGHT
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(onClick = onDismiss)
                .padding(horizontal = 14.dp, vertical = 72.dp),
            contentAlignment = if (isRight) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shadowElevation = 16.dp,
                modifier = Modifier
                    .widthIn(min = 210.dp, max = 260.dp)
                    .clickable(enabled = false, onClick = {})
                    .testTag("app_column_overlay")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                            Text(
                                text = "APP COLUMN",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("app_column_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close app column",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    if (apps.isEmpty()) {
                        Text(
                            text = "No apps available to launch.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            apps.forEach { app ->
                                Surface(
                                    onClick = { onAppClick(app) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("app_column_item_${app.packageName}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = app.label.take(1).uppercase(),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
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

private enum class PickerMode { ACTION_LIST, APP_LIST, ACTIVITY_APP_LIST, ACTIVITY_LIST, SHORTCUT_LIST }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionPickerBottomSheet(
    pattern: PressPattern,
    currentAction: MappedAction,
    installedApps: List<InstalledAppInfo>,
    loadActivities: suspend (String) -> List<ExportedActivityInfo>,
    onSelect: (MappedAction) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var mode by remember { mutableStateOf(PickerMode.ACTION_LIST) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedAppForActivity by remember { mutableStateOf<InstalledAppInfo?>(null) }
    var activities by remember { mutableStateOf<List<ExportedActivityInfo>>(emptyList()) }
    var loadingActivities by remember { mutableStateOf(false) }

    LaunchedEffect(selectedAppForActivity, mode) {
        val app = selectedAppForActivity
        if (mode == PickerMode.ACTIVITY_LIST && app != null) {
            loadingActivities = true
            activities = loadActivities(app.packageName)
            loadingActivities = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.84f)
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (mode != PickerMode.ACTION_LIST) {
                    IconButton(
                        onClick = {
                            mode = when (mode) {
                                PickerMode.ACTIVITY_LIST -> PickerMode.ACTIVITY_APP_LIST
                                else -> PickerMode.ACTION_LIST
                            }
                            searchQuery = ""
                        },
                        modifier = Modifier.testTag("picker_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (mode) {
                            PickerMode.ACTION_LIST -> "${pattern.shortBadge} · ${stringResource(R.string.picker_title)}"
                            PickerMode.APP_LIST -> stringResource(R.string.picker_choose_app)
                            PickerMode.ACTIVITY_APP_LIST -> "Pick App for Activity"
                            PickerMode.ACTIVITY_LIST -> selectedAppForActivity?.label ?: "Select Activity"
                            PickerMode.SHORTCUT_LIST -> stringResource(R.string.picker_choose_shortcut)
                        },
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = pattern.displayName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            when (mode) {
                PickerMode.ACTION_LIST -> {
                    val grouped = ActionType.entries.groupBy { it.category }
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ActionCategory.entries.forEach { category ->
                            val types = grouped[category].orEmpty()
                            if (types.isNotEmpty()) {
                                item(key = "cat_${category.name}") {
                                    Text(
                                        text = category.label.uppercase(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                                    )
                                }
                                items(types, key = { it.name }) { type ->
                                    val selected = currentAction.type == type
                                    Surface(
                                        onClick = {
                                            when (type) {
                                                ActionType.LAUNCH_APP -> {
                                                    searchQuery = ""
                                                    mode = PickerMode.APP_LIST
                                                }
                                                ActionType.LAUNCH_ACTIVITY -> {
                                                    searchQuery = ""
                                                    mode = PickerMode.ACTIVITY_APP_LIST
                                                }
                                                ActionType.OPEN_SHORTCUT -> mode = PickerMode.SHORTCUT_LIST
                                                else -> onSelect(MappedAction(type = type))
                                            }
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        border = if (selected) {
                                            BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                                        } else null,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .testTag("action_option_${type.name.lowercase()}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Icon(
                                                imageVector = actionIconFor(type),
                                                contentDescription = null,
                                                tint = if (selected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = type.displayName,
                                                style = MaterialTheme.typography.titleSmall,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (type == ActionType.LAUNCH_APP ||
                                                type == ActionType.LAUNCH_ACTIVITY ||
                                                type == ActionType.OPEN_SHORTCUT
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                    contentDescription = "Choose option",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            } else if (selected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Selected",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                PickerMode.APP_LIST, PickerMode.ACTIVITY_APP_LIST -> {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(stringResource(R.string.picker_search_apps)) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_search_input")
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    val filtered = remember(installedApps, searchQuery) {
                        val q = searchQuery.trim().lowercase()
                        if (q.isEmpty()) installedApps
                        else installedApps.filter {
                            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
                        }
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filtered, key = { it.packageName }) { app ->
                            Surface(
                                onClick = {
                                    if (mode == PickerMode.APP_LIST) {
                                        onSelect(
                                            MappedAction(
                                                type = ActionType.LAUNCH_APP,
                                                packageName = app.packageName,
                                                label = app.label
                                            )
                                        )
                                    } else {
                                        selectedAppForActivity = app
                                        mode = PickerMode.ACTIVITY_LIST
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("select_app_${app.packageName}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = app.label.take(1).uppercase(),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = app.packageName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (mode == PickerMode.ACTIVITY_APP_LIST) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = "Inspect activities",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                PickerMode.ACTIVITY_LIST -> {
                    if (loadingActivities) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    } else if (activities.isEmpty()) {
                        Text(
                            text = "No exported activities found for this app.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 32.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(activities, key = { it.className }) { activityInfo ->
                                Surface(
                                    onClick = {
                                        onSelect(
                                            MappedAction(
                                                type = ActionType.LAUNCH_ACTIVITY,
                                                packageName = activityInfo.packageName,
                                                activityName = activityInfo.className,
                                                label = activityInfo.displayLabel
                                            )
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                        .testTag("select_activity_${activityInfo.className}")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = activityInfo.displayLabel,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = activityInfo.className,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                PickerMode.SHORTCUT_LIST -> {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(SystemShortcut.entries, key = { it.id }) { shortcut ->
                            val isSelected = currentAction.type == ActionType.OPEN_SHORTCUT &&
                                currentAction.shortcutId == shortcut.id
                            Surface(
                                onClick = {
                                    onSelect(
                                        MappedAction(
                                            type = ActionType.OPEN_SHORTCUT,
                                            shortcutId = shortcut.id,
                                            label = shortcut.displayName
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .testTag("select_shortcut_${shortcut.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = shortcut.displayName,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = shortcut.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppColumnPickerBottomSheet(
    installedApps: List<InstalledAppInfo>,
    selectedPackages: List<String>,
    onSave: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val chosen = remember(selectedPackages) {
        mutableStateListOf<String>().apply { addAll(selectedPackages) }
    }
    var search by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.82f)
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.picker_column_apps_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${chosen.size}/6 selected",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { onSave(chosen.toList()) },
                    modifier = Modifier.testTag("save_app_column_button")
                ) {
                    Text("Save")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text(stringResource(R.string.picker_search_apps)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("app_column_search_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            val filtered = remember(installedApps, search) {
                val q = search.trim().lowercase()
                if (q.isEmpty()) installedApps
                else installedApps.filter {
                    it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.packageName }) { app ->
                    val isChecked = app.packageName in chosen
                    Surface(
                        onClick = {
                            if (isChecked) {
                                chosen.remove(app.packageName)
                            } else if (chosen.size < 6) {
                                chosen.add(app.packageName)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isChecked) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("column_toggle_${app.packageName}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    if (!checked) chosen.remove(app.packageName)
                                    else if (chosen.size < 6) chosen.add(app.packageName)
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = app.packageName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
