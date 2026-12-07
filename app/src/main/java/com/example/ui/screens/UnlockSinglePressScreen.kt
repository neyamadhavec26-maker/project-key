package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.EssentialPackageInfo
import com.example.ui.ButtonooUiState
import com.example.ui.components.DotMatrixBackdrop
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald

private const val ADB_DISABLE_COMMANDS = """# Free single press (reversible, no uninstall)
adb shell pm disable-user --user 0 com.nothing.ntessentialspace
adb shell pm disable-user --user 0 com.nothing.ntessentialrecorder

# Re-enable Essential Space anytime
adb shell pm enable com.nothing.ntessentialspace
adb shell pm enable com.nothing.ntessentialrecorder"""

@Composable
fun UnlockSinglePressScreen(
    state: ButtonooUiState,
    onOpenAppInfo: (String) -> Unit,
    onOpenDeveloperOptions: () -> Unit,
    onOpenShizuku: () -> Unit,
    onShareCommands: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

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
            item(key = "unlock_intro") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        DotMatrixBackdrop(
                            modifier = Modifier.matchParentSize(),
                            dotColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                        )
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Key,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = stringResource(R.string.unlock_header_title),
                                    style = MaterialTheme.typography.headlineSmall
                                )
                            }
                            Text(
                                text = stringResource(R.string.unlock_header_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Route 1: App Info Deep Links
            item(key = "route_1_app_info") {
                RouteCard(
                    title = stringResource(R.string.unlock_route_1_title),
                    description = stringResource(R.string.unlock_route_1_desc),
                    badge = "EASIEST"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        state.essentialPackages.forEach { pkg ->
                            EssentialPackageRow(
                                pkg = pkg,
                                onOpenAppInfo = { onOpenAppInfo(pkg.packageName) }
                            )
                        }
                    }
                }
            }

            // Route 2: Built-in Wi-Fi ADB
            item(key = "route_2_wifi_adb") {
                RouteCard(
                    title = stringResource(R.string.unlock_route_2_title),
                    description = stringResource(R.string.unlock_route_2_desc),
                    badge = "NO PC"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "1. Open Developer Options and enable Wireless Debugging.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "2. Tap 'Pair device with pairing code' and note the local port + 6-digit code.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "3. Connect over 127.0.0.1 loopback and run the disable-user command below.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        FilledTonalButton(
                            onClick = onOpenDeveloperOptions,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("open_developer_options_button")
                        ) {
                            Icon(Icons.Default.Wifi, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.btn_developer_options))
                        }
                    }
                }
            }

            // Route 3: Shizuku
            item(key = "route_3_shizuku") {
                RouteCard(
                    title = stringResource(R.string.unlock_route_3_title),
                    description = stringResource(R.string.unlock_route_3_desc),
                    badge = if (state.isShizukuInstalled) "INSTALLED" else "OPTIONAL"
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (state.isShizukuInstalled) {
                                "Shizuku detected on this device."
                            } else {
                                "Shizuku is not installed on this device."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        OutlinedButton(
                            onClick = onOpenShizuku,
                            enabled = state.isShizukuInstalled,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("open_shizuku_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeveloperMode,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.btn_open_shizuku))
                        }
                    }
                }
            }

            // Route 4: Manual ADB
            item(key = "route_4_manual_adb") {
                RouteCard(
                    title = stringResource(R.string.unlock_route_4_title),
                    description = stringResource(R.string.unlock_route_4_desc),
                    badge = "DESKTOP"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Terminal,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "SHELL",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = ADB_DISABLE_COMMANDS,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    copyToClipboard(context, ADB_DISABLE_COMMANDS)
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("copy_adb_commands_button")
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.btn_copy_commands))
                            }
                            OutlinedButton(
                                onClick = { onShareCommands(ADB_DISABLE_COMMANDS) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("share_adb_commands_button")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.btn_share_commands))
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun RouteCard(
    title: String,
    description: String,
    badge: String,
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            content()
        }
    }
}

@Composable
private fun EssentialPackageRow(
    pkg: EssentialPackageInfo,
    onOpenAppInfo: () -> Unit
) {
    val statusText = when {
        !pkg.isInstalled -> "Not installed"
        pkg.isEnabled -> "Active (claims key)"
        else -> "Disabled (freed)"
    }
    val statusColor = when {
        !pkg.isInstalled -> MaterialTheme.colorScheme.onSurfaceVariant
        pkg.isEnabled -> StatusAmber
        else -> StatusEmerald
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(text = pkg.displayName, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = pkg.packageName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = statusColor
                )
            }
            OutlinedButton(
                onClick = onOpenAppInfo,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("open_app_info_${pkg.packageName}")
            ) {
                Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.btn_open_app_info))
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("buttonoo ADB commands", text))
    Toast.makeText(context, context.getString(R.string.copied_to_clipboard), Toast.LENGTH_SHORT).show()
}
