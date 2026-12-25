package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.TerminalColorScheme
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun TerminalTopBar(
    activeTitle: String,
    windowCount: Int,
    isCommandRunning: Boolean,
    isSelectionMode: Boolean,
    isExtraKeysVisible: Boolean,
    isSearchOpen: Boolean,
    searchQuery: String,
    searchMatchCount: Int,
    searchCurrentIndex: Int,
    scheme: TerminalColorScheme,
    onWindowSwitcherClick: () -> Unit,
    onNewWindowClick: () -> Unit,
    onToggleKeyboardClick: () -> Unit,
    onCloseWindowClick: () -> Unit,
    onToggleSelectionMode: () -> Unit,
    onCopyAll: () -> Unit,
    onPaste: () -> Unit,
    onShareOutput: () -> Unit,
    onToggleExtraKeys: () -> Unit,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchPrev: () -> Unit,
    onSearchNext: () -> Unit,
    onOpenQuickCommands: () -> Unit,
    onOpenPreferences: () -> Unit,
    onResetTerminal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val chromeFg = if (scheme.isDark) scheme.foreground.copy(alpha = 0.92f) else scheme.foreground
    val chromeMuted = chromeFg.copy(alpha = 0.62f)
    val accent = scheme.promptUser

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(scheme.chromeBackground)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Classic Jackpal Window Selector Pill
            Row(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onWindowSwitcherClick)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("window_switcher_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(accent.copy(alpha = 0.16f))
                        .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(7.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Terminal,
                        contentDescription = stringResource(R.string.cd_window_switcher),
                        tint = accent,
                        modifier = Modifier.size(16.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = activeTitle,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = chromeFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (windowCount > 1) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(chromeFg.copy(alpha = 0.12f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                            ) {
                                Text(
                                    text = "$windowCount",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = chromeFg,
                                )
                            }
                        }
                        if (isCommandRunning) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(scheme.ansiColors.getOrElse(3) { accent }),
                            )
                        }
                    }
                    Text(
                        text = if (isCommandRunning) "menjalankan proses…" else "jackterm • /system/bin/sh",
                        style = MaterialTheme.typography.labelSmall,
                        color = chromeMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            IconButton(
                onClick = onNewWindowClick,
                modifier = Modifier.testTag("new_window_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.cd_new_window),
                    tint = chromeFg,
                )
            }

            IconButton(
                onClick = onToggleKeyboardClick,
                modifier = Modifier.testTag("toggle_keyboard_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Keyboard,
                    contentDescription = stringResource(R.string.cd_toggle_keyboard),
                    tint = chromeFg,
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("more_menu_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = stringResource(R.string.cd_more_options),
                        tint = chromeFg,
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_window_list)) },
                        leadingIcon = { Icon(Icons.Outlined.Layers, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onWindowSwitcherClick()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_quick_commands)) },
                        leadingIcon = { Icon(Icons.Outlined.Bolt, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onOpenQuickCommands()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_find)) },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onOpenSearch()
                        },
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = {
                            Text(
                                stringResource(
                                    if (isSelectionMode) R.string.menu_exit_copy_mode
                                    else R.string.menu_copy_mode
                                )
                            )
                        },
                        leadingIcon = { Icon(Icons.Outlined.SelectAll, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onToggleSelectionMode()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_copy_all)) },
                        leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onCopyAll()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_paste)) },
                        leadingIcon = { Icon(Icons.Outlined.ContentPaste, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onPaste()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_send_output)) },
                        leadingIcon = {
                            Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null)
                        },
                        onClick = {
                            menuExpanded = false
                            onShareOutput()
                        },
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = {
                            Text(
                                "${stringResource(R.string.menu_toggle_keys)} (${if (isExtraKeysVisible) "Aktif" else "Mati"})"
                            )
                        },
                        leadingIcon = { Icon(Icons.Outlined.Tune, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onToggleExtraKeys()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_preferences)) },
                        leadingIcon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onOpenPreferences()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_reset_term)) },
                        leadingIcon = { Icon(Icons.Outlined.Refresh, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onResetTerminal()
                        },
                    )
                    if (windowCount > 1) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    stringResource(R.string.menu_close_window),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onCloseWindowClick()
                            },
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isSearchOpen,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(scheme.chromeSurface)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = chromeMuted,
                    modifier = Modifier.size(18.dp),
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(scheme.background)
                        .border(1.dp, scheme.chromeBorder, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = stringResource(R.string.search_placeholder),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                            ),
                            color = chromeMuted,
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = chromeFg,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 13.sp,
                        ),
                        cursorBrush = SolidColor(accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_input"),
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Text(
                        text = if (searchMatchCount == 0) "0/0"
                        else "${searchCurrentIndex + 1}/$searchMatchCount",
                        style = MaterialTheme.typography.labelSmall,
                        color = chromeMuted,
                    )
                }
                IconButton(onClick = onSearchPrev, enabled = searchMatchCount > 0) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowUp,
                        contentDescription = stringResource(R.string.cd_search_prev),
                        tint = if (searchMatchCount > 0) chromeFg else chromeMuted.copy(alpha = 0.4f),
                    )
                }
                IconButton(onClick = onSearchNext, enabled = searchMatchCount > 0) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.cd_search_next),
                        tint = if (searchMatchCount > 0) chromeFg else chromeMuted.copy(alpha = 0.4f),
                    )
                }
                IconButton(onClick = onCloseSearch) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.cd_close_search),
                        tint = chromeFg,
                    )
                }
            }
        }

        AnimatedVisibility(visible = isSelectionMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(accent.copy(alpha = 0.14f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.selection_banner),
                    style = MaterialTheme.typography.bodySmall,
                    color = chromeFg,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onToggleSelectionMode)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.action_close),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = accent,
                    )
                }
            }
        }

        HorizontalDivider(thickness = 1.dp, color = scheme.chromeBorder)
    }
}
