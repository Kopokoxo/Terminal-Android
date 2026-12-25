package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.TerminalSessionUiState
import com.example.terminal.TerminalMainUiState
import com.example.terminal.toAnnotatedString
import com.example.ui.components.ExtraKeysBar
import com.example.ui.components.QuickCommandsDialog
import com.example.ui.components.TerminalTopBar
import com.example.ui.components.WindowListSheet
import com.example.ui.theme.AmberArmed
import com.example.ui.theme.AmberArmedContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay

@Composable
fun TerminalScreen(
    uiState: TerminalMainUiState,
    listState: LazyListState,
    focusRequester: FocusRequester,
    quickCommands: List<com.example.model.QuickCommand>,
    onWindowSwitcherClick: () -> Unit,
    onNewWindowClick: () -> Unit,
    onSelectWindow: (Int) -> Unit,
    onCloseWindow: (Int) -> Unit,
    onDismissWindowList: () -> Unit,
    onToggleKeyboardClick: () -> Unit,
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
    onDismissQuickCommands: () -> Unit,
    onOpenPreferences: () -> Unit,
    onResetTerminal: () -> Unit,
    onRestartExitedShell: () -> Unit,
    onInputChange: (TextFieldValue) -> Unit,
    onSubmitInput: () -> Unit,
    onRunQuickCommand: (String) -> Unit,
    onEsc: () -> Unit,
    onTab: () -> Unit,
    onToggleCtrl: () -> Unit,
    onToggleAlt: () -> Unit,
    onCtrlShortcut: (Char) -> Unit,
    onHistoryUp: () -> Unit,
    onHistoryDown: () -> Unit,
    onCursorLeft: () -> Unit,
    onCursorRight: () -> Unit,
    onCursorHome: () -> Unit,
    onCursorEnd: () -> Unit,
    onInsertSpecialText: (String) -> Unit,
    onZoomFontSize: (Float) -> Unit,
    onCommitFontSize: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings = uiState.settings
    val scheme = settings.colorScheme
    val activeSession = uiState.activeSession
    val keyboardController = LocalSoftwareKeyboardController.current

    val fontSize = settings.fontSizeSp.sp
    val lineHeight = (settings.fontSizeSp * if (settings.compactLines) 1.24f else 1.42f).sp

    // Blinking cursor tick for visual authenticity
    var cursorVisible by remember { mutableStateOf(true) }
    LaunchedEffect(settings.cursorBlink) {
        if (!settings.cursorBlink) {
            cursorVisible = true
            return@LaunchedEffect
        }
        while (true) {
            delay(540)
            cursorVisible = !cursorVisible
        }
    }

    // Floating zoom level pill when pinching font size
    var showZoomBadge by remember { mutableStateOf(false) }
    var didZoom by remember { mutableStateOf(false) }
    LaunchedEffect(showZoomBadge, settings.fontSizeSp) {
        if (showZoomBadge) {
            delay(1100)
            showZoomBadge = false
            if (didZoom) {
                didZoom = false
                onCommitFontSize(settings.fontSizeSp)
            }
        }
    }

    // Keep scrolled near latest output when lines grow
    val lineCount = activeSession?.lines?.size ?: 0
    LaunchedEffect(lineCount, activeSession?.id) {
        if (lineCount > 0 && !uiState.isSearchOpen) {
            listState.scrollToItem((lineCount).coerceAtLeast(0))
        }
    }

    val activeMatchLineIdx = uiState.searchMatchLineIndices.getOrNull(uiState.searchCurrentMatchIndex)

    val selectionColors = remember(scheme) {
        TextSelectionColors(
            handleColor = scheme.cursorColor,
            backgroundColor = scheme.selectionBackground,
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(scheme.background)
            .imePadding()
            .navigationBarsPadding(),
    ) {
        TerminalTopBar(
            activeTitle = activeSession?.title ?: stringResource(R.string.window_title_format, 1),
            windowCount = uiState.sessions.size,
            isCommandRunning = activeSession?.isCommandRunning == true,
            isSelectionMode = uiState.isSelectionMode,
            isExtraKeysVisible = settings.showExtraKeys,
            isSearchOpen = uiState.isSearchOpen,
            searchQuery = uiState.searchQuery,
            searchMatchCount = uiState.searchMatchLineIndices.size,
            searchCurrentIndex = uiState.searchCurrentMatchIndex,
            scheme = scheme,
            onWindowSwitcherClick = onWindowSwitcherClick,
            onNewWindowClick = onNewWindowClick,
            onToggleKeyboardClick = onToggleKeyboardClick,
            onCloseWindowClick = { activeSession?.let { onCloseWindow(it.id) } },
            onToggleSelectionMode = onToggleSelectionMode,
            onCopyAll = onCopyAll,
            onPaste = onPaste,
            onShareOutput = onShareOutput,
            onToggleExtraKeys = onToggleExtraKeys,
            onOpenSearch = onOpenSearch,
            onCloseSearch = onCloseSearch,
            onSearchQueryChange = onSearchQueryChange,
            onSearchPrev = onSearchPrev,
            onSearchNext = onSearchNext,
            onOpenQuickCommands = onOpenQuickCommands,
            onOpenPreferences = onOpenPreferences,
            onResetTerminal = onResetTerminal,
        )

        // Main Terminal Viewport
        val currentOnZoom by rememberUpdatedState(onZoomFontSize)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(scheme.background)
                .pointerInput(Unit) {
                    detectTransformGestures { _, _, zoom, _ ->
                        if (zoom != 1f) {
                            currentOnZoom(zoom)
                            didZoom = true
                            showZoomBadge = true
                        }
                    }
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = !uiState.isSelectionMode,
                ) {
                    focusRequester.requestFocus()
                    keyboardController?.show()
                },
        ) {
            CompositionLocalProvider(LocalTextSelectionColors provides selectionColors) {
                val viewportContent: @Composable () -> Unit = {
                    val hScrollModifier = if (!settings.lineWrap) {
                        Modifier.horizontalScroll(rememberScrollState())
                    } else {
                        Modifier
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(hScrollModifier)
                            .testTag("terminal_output_list"),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        val lines = activeSession?.lines.orEmpty()
                        itemsIndexed(
                            items = lines,
                            key = { _, line -> line.id },
                        ) { index, line ->
                            val annotated = remember(line, scheme, uiState.searchQuery, activeMatchLineIdx == index) {
                                line.toAnnotatedString(
                                    scheme = scheme,
                                    searchQuery = if (uiState.isSearchOpen) uiState.searchQuery else "",
                                    isActiveMatchLine = activeMatchLineIdx == index,
                                )
                            }
                            Text(
                                text = annotated,
                                style = TextStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = fontSize,
                                    lineHeight = lineHeight,
                                    color = scheme.foreground,
                                ),
                                softWrap = settings.lineWrap,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        // Active prompt line / Exited shell restart card rendered seamlessly at stream tail
                        item(key = "active_prompt_footer") {
                            if (activeSession?.isExited == true) {
                                ExitedSessionBanner(
                                    exitCode = activeSession.exitCode ?: 0,
                                    scheme = scheme,
                                    onRestart = onRestartExitedShell,
                                )
                            } else if (activeSession != null) {
                                InlinePromptLine(
                                    session = activeSession,
                                    inputValue = uiState.inputValue,
                                    ctrlArmed = uiState.ctrlArmed,
                                    altArmed = uiState.altArmed,
                                    cursorGlyph = settings.cursorStyle.glyph,
                                    cursorVisible = cursorVisible,
                                    fontSizeSp = settings.fontSizeSp,
                                    lineHeightSp = settings.fontSizeSp * if (settings.compactLines) 1.24f else 1.42f,
                                    softWrap = settings.lineWrap,
                                    scheme = scheme,
                                    focusRequester = focusRequester,
                                    onInputChange = onInputChange,
                                    onSubmit = onSubmitInput,
                                    onCtrlShortcut = onCtrlShortcut,
                                    onTab = onTab,
                                    onHistoryUp = onHistoryUp,
                                    onHistoryDown = onHistoryDown,
                                    onEsc = onEsc,
                                )
                            }
                        }
                    }
                }

                if (uiState.isSelectionMode) {
                    SelectionContainer {
                        viewportContent()
                    }
                } else {
                    viewportContent()
                }
            }

            // Live pinch-to-zoom indicator pill
            androidx.compose.animation.AnimatedVisibility(
                visible = showZoomBadge,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(scheme.chromeSurface.copy(alpha = 0.94f))
                        .border(1.dp, scheme.promptUser.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .clickable {
                            didZoom = false
                            onCommitFontSize(settings.fontSizeSp)
                            showZoomBadge = false
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "${settings.fontSizeSp.toInt()} sp",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = scheme.promptUser,
                    )
                }
            }
        }

        // Jackpal-style Special Keys Bar
        AnimatedVisibility(visible = settings.showExtraKeys) {
            ExtraKeysBar(
                scheme = scheme,
                ctrlArmed = uiState.ctrlArmed,
                altArmed = uiState.altArmed,
                hapticEnabled = settings.hapticFeedback,
                onEsc = onEsc,
                onTab = onTab,
                onToggleCtrl = onToggleCtrl,
                onToggleAlt = onToggleAlt,
                onHistoryUp = onHistoryUp,
                onHistoryDown = onHistoryDown,
                onCursorLeft = onCursorLeft,
                onCursorRight = onCursorRight,
                onCursorHome = onCursorHome,
                onCursorEnd = onCursorEnd,
                onCtrlC = { onCtrlShortcut('c') },
                onCtrlD = { onCtrlShortcut('d') },
                onCtrlL = { onCtrlShortcut('l') },
                onInsertText = onInsertSpecialText,
            )
        }
    }

    if (uiState.isWindowListVisible) {
        WindowListSheet(
            sessions = uiState.sessions,
            activeSessionId = uiState.activeSessionId,
            onSelectWindow = onSelectWindow,
            onCloseWindow = onCloseWindow,
            onNewWindow = onNewWindowClick,
            onDismiss = onDismissWindowList,
        )
    }

    if (uiState.isQuickCommandsVisible) {
        QuickCommandsDialog(
            commands = quickCommands,
            onRunCommand = onRunQuickCommand,
            onDismiss = onDismissQuickCommands,
        )
    }
}

@Composable
private fun InlinePromptLine(
    session: TerminalSessionUiState,
    inputValue: TextFieldValue,
    ctrlArmed: Boolean,
    altArmed: Boolean,
    cursorGlyph: String,
    cursorVisible: Boolean,
    fontSizeSp: Float,
    lineHeightSp: Float,
    softWrap: Boolean,
    scheme: com.example.model.TerminalColorScheme,
    focusRequester: FocusRequester,
    onInputChange: (TextFieldValue) -> Unit,
    onSubmit: () -> Unit,
    onCtrlShortcut: (Char) -> Unit,
    onTab: () -> Unit,
    onHistoryUp: () -> Unit,
    onHistoryDown: () -> Unit,
    onEsc: () -> Unit,
) {
    val promptAnnotated = remember(session.userLabel, session.displayPrompt, session.isCommandRunning, scheme) {
        buildAnnotatedString {
            if (!session.isCommandRunning) {
                withStyle(SpanStyle(color = scheme.promptUser, fontWeight = FontWeight.Bold)) {
                    append(session.userLabel)
                }
                withStyle(SpanStyle(color = scheme.foreground)) {
                    append(":")
                }
                withStyle(SpanStyle(color = scheme.promptPath, fontWeight = FontWeight.Bold)) {
                    append(session.displayPrompt)
                }
                append(" ")
            } else {
                withStyle(SpanStyle(color = scheme.ansiColors.getOrElse(3) { scheme.promptUser }, fontWeight = FontWeight.Bold)) {
                    append("> ")
                }
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = promptAnnotated,
            style = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = fontSizeSp.sp,
                lineHeight = lineHeightSp.sp,
            ),
        )

        if (ctrlArmed || altArmed) {
            Box(
                modifier = Modifier
                    .padding(end = 5.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(AmberArmedContainer)
                    .border(1.dp, AmberArmed, RoundedCornerShape(4.dp))
                    .padding(horizontal = 4.dp, vertical = 1.dp),
            ) {
                Text(
                    text = if (ctrlArmed) "CTRL" else "ALT",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = AmberArmed,
                )
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            if (inputValue.text.isEmpty() && session.isCommandRunning) {
                Text(
                    text = stringResource(R.string.hint_stdin_running),
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = fontSizeSp.sp,
                        lineHeight = lineHeightSp.sp,
                        color = scheme.foreground.copy(alpha = 0.4f),
                    ),
                )
            }
            BasicTextField(
                value = inputValue,
                onValueChange = onInputChange,
                singleLine = !softWrap,
                textStyle = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = fontSizeSp.sp,
                    lineHeight = lineHeightSp.sp,
                    color = scheme.foreground,
                ),
                cursorBrush = SolidColor(if (cursorVisible) scheme.cursorColor else scheme.background.copy(alpha = 0f)),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Send,
                ),
                keyboardActions = KeyboardActions(
                    onSend = { onSubmit() },
                    onDone = { onSubmit() },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown) {
                            when {
                                event.isCtrlPressed && event.key == Key.C -> {
                                    onCtrlShortcut('c'); true
                                }
                                event.isCtrlPressed && event.key == Key.D -> {
                                    onCtrlShortcut('d'); true
                                }
                                event.isCtrlPressed && event.key == Key.L -> {
                                    onCtrlShortcut('l'); true
                                }
                                event.isCtrlPressed && event.key == Key.U -> {
                                    onCtrlShortcut('u'); true
                                }
                                event.isCtrlPressed && event.key == Key.K -> {
                                    onCtrlShortcut('k'); true
                                }
                                event.isCtrlPressed && event.key == Key.W -> {
                                    onCtrlShortcut('w'); true
                                }
                                event.key == Key.Tab -> {
                                    onTab(); true
                                }
                                event.key == Key.DirectionUp -> {
                                    onHistoryUp(); true
                                }
                                event.key == Key.DirectionDown -> {
                                    onHistoryDown(); true
                                }
                                event.key == Key.Escape -> {
                                    onEsc(); true
                                }
                                else -> false
                            }
                        } else {
                            false
                        }
                    }
                    .testTag("terminal_command_input"),
            )

            // Trailing phosphor cursor glyph when input is empty for classic Jackpal feel
            if (inputValue.text.isEmpty() && cursorVisible && !session.isCommandRunning) {
                Text(
                    text = cursorGlyph,
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = fontSizeSp.sp,
                        lineHeight = lineHeightSp.sp,
                        color = scheme.cursorColor,
                    ),
                )
            }
        }

        if (inputValue.text.isNotEmpty() || session.isCommandRunning) {
            IconButton(
                onClick = onSubmit,
                modifier = Modifier.testTag("send_command_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = stringResource(R.string.cd_send_command),
                    tint = scheme.promptUser,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun ExitedSessionBanner(
    exitCode: Int,
    scheme: com.example.model.TerminalColorScheme,
    onRestart: () -> Unit,
) {
    Spacer(modifier = Modifier.height(10.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(scheme.chromeSurface)
            .border(1.dp, scheme.ansiColors.getOrElse(3) { scheme.chromeBorder }.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(R.string.process_exited_title, exitCode),
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Medium,
            ),
            color = scheme.foreground,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Button(
            onClick = onRestart,
            colors = ButtonDefaults.buttonColors(
                containerColor = scheme.promptUser,
                contentColor = scheme.background,
            ),
            modifier = Modifier.testTag("restart_shell_button"),
        ) {
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.action_restart_shell))
        }
    }
}
