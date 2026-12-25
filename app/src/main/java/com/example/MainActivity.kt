package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppDestination
import com.example.model.BackButtonBehavior
import com.example.terminal.TerminalEvent
import com.example.terminal.TerminalViewModel
import com.example.ui.screens.PreferencesScreen
import com.example.ui.screens.TerminalScreen
import com.example.ui.theme.JackTermTheme

class MainActivity : ComponentActivity() {

    private val viewModel: TerminalViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val scheme = uiState.settings.colorScheme
            val keyboardController = LocalSoftwareKeyboardController.current
            val focusRequester = remember { FocusRequester() }
            val listState = rememberLazyListState()
            var isKeyboardRequested by remember { mutableStateOf(true) }

            // Sync keep screen on flag
            LaunchedEffect(uiState.settings.keepScreenOn) {
                if (uiState.settings.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            // Sync status bar icon contrast and optional fullscreen mode
            LaunchedEffect(scheme.isDark, uiState.settings.fullscreen) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !scheme.isDark
                controller.isAppearanceLightNavigationBars = !scheme.isDark
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                if (uiState.settings.fullscreen) {
                    controller.hide(WindowInsetsCompat.Type.statusBars())
                } else {
                    controller.show(WindowInsetsCompat.Type.statusBars())
                }
            }

            // Collect one-shot UI events
            LaunchedEffect(Unit) {
                viewModel.events.collect { event ->
                    when (event) {
                        is TerminalEvent.Toast -> {
                            Toast.makeText(this@MainActivity, event.message, Toast.LENGTH_SHORT).show()
                        }
                        is TerminalEvent.CopyToClipboard -> {
                            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("JackTerm Output", event.text))
                            Toast.makeText(
                                this@MainActivity,
                                getString(R.string.toast_copied),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                        is TerminalEvent.ShareText -> {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, getString(R.string.share_subject))
                                putExtra(Intent.EXTRA_TEXT, event.text)
                            }
                            runCatching {
                                startActivity(
                                    Intent.createChooser(
                                        sendIntent,
                                        getString(R.string.share_chooser_title),
                                    )
                                )
                            }.onFailure {
                                Toast.makeText(
                                    this@MainActivity,
                                    getString(R.string.toast_no_email_app),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                        TerminalEvent.RequestKeyboardShow -> {
                            isKeyboardRequested = true
                            focusRequester.requestFocus()
                            keyboardController?.show()
                        }
                        TerminalEvent.RequestKeyboardHide -> {
                            isKeyboardRequested = false
                            keyboardController?.hide()
                        }
                        is TerminalEvent.ScrollToLine -> {
                            listState.animateScrollToItem(event.index)
                        }
                    }
                }
            }

            // Respect Jackpal back button preference on main terminal screen
            BackHandler(enabled = uiState.destination == AppDestination.Terminal) {
                when {
                    uiState.isSearchOpen -> viewModel.closeSearch()
                    uiState.isSelectionMode -> viewModel.toggleSelectionMode()
                    uiState.settings.backButtonBehavior == BackButtonBehavior.SEND_ESC -> {
                        viewModel.onEscapePressed()
                    }
                    uiState.settings.backButtonBehavior == BackButtonBehavior.HIDE_KEYBOARD -> {
                        isKeyboardRequested = false
                        keyboardController?.hide()
                    }
                    uiState.settings.backButtonBehavior == BackButtonBehavior.CLOSE_WINDOW -> {
                        if (uiState.sessions.size > 1) {
                            uiState.activeSession?.let { viewModel.closeWindow(it.id) }
                        } else {
                            finish()
                        }
                    }
                }
            }

            JackTermTheme(darkTheme = scheme.isDark) {
                Crossfade(targetState = uiState.destination, label = "destination_crossfade") { dest ->
                    when (dest) {
                        AppDestination.Terminal -> {
                            TerminalScreen(
                                uiState = uiState,
                                listState = listState,
                                focusRequester = focusRequester,
                                quickCommands = viewModel.quickCommands,
                                onWindowSwitcherClick = { viewModel.setWindowListVisible(true) },
                                onNewWindowClick = viewModel::createNewWindow,
                                onSelectWindow = viewModel::selectWindow,
                                onCloseWindow = viewModel::closeWindow,
                                onDismissWindowList = { viewModel.setWindowListVisible(false) },
                                onToggleKeyboardClick = {
                                    if (isKeyboardRequested) {
                                        viewModel.requestKeyboardHide()
                                    } else {
                                        viewModel.requestKeyboardShow()
                                    }
                                },
                                onToggleSelectionMode = viewModel::toggleSelectionMode,
                                onCopyAll = viewModel::copyAllOutput,
                                onPaste = { pasteFromClipboard() },
                                onShareOutput = viewModel::shareOutput,
                                onToggleExtraKeys = viewModel::toggleExtraKeysBar,
                                onOpenSearch = viewModel::openSearch,
                                onCloseSearch = viewModel::closeSearch,
                                onSearchQueryChange = viewModel::onSearchQueryChange,
                                onSearchPrev = viewModel::searchPrev,
                                onSearchNext = viewModel::searchNext,
                                onOpenQuickCommands = { viewModel.setQuickCommandsVisible(true) },
                                onDismissQuickCommands = { viewModel.setQuickCommandsVisible(false) },
                                onOpenPreferences = viewModel::openPreferences,
                                onResetTerminal = viewModel::resetActiveTerminal,
                                onRestartExitedShell = viewModel::restartExitedActiveShell,
                                onInputChange = viewModel::onInputChange,
                                onSubmitInput = viewModel::submitCurrentInput,
                                onRunQuickCommand = viewModel::submitCommand,
                                onEsc = viewModel::onEscapePressed,
                                onTab = viewModel::onTabPressed,
                                onToggleCtrl = viewModel::toggleCtrlArmed,
                                onToggleAlt = viewModel::toggleAltArmed,
                                onCtrlShortcut = viewModel::handleCtrlShortcut,
                                onHistoryUp = viewModel::historyUp,
                                onHistoryDown = viewModel::historyDown,
                                onCursorLeft = viewModel::moveCursorLeft,
                                onCursorRight = viewModel::moveCursorRight,
                                onCursorHome = viewModel::moveCursorHome,
                                onCursorEnd = viewModel::moveCursorEnd,
                                onInsertSpecialText = viewModel::insertSpecialText,
                                onZoomFontSize = viewModel::adjustFontSize,
                                onCommitFontSize = viewModel::commitFontSize,
                            )
                        }
                        AppDestination.Preferences -> {
                            PreferencesScreen(
                                settings = uiState.settings,
                                onUpdateSettings = viewModel::updateSettings,
                                onResetDefaults = viewModel::resetSettingsToDefaults,
                                onBack = viewModel::closePreferences,
                            )
                        }
                    }
                }
            }
        }
    }

    private fun pasteFromClipboard() {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = clipboard.primaryClip
        val text = clip?.getItemAt(0)?.coerceToText(this)?.toString().orEmpty()
        if (text.isEmpty()) {
            viewModel.emitToast(getString(R.string.toast_clipboard_empty))
        } else {
            val singleLine = text.replace("\r\n", "\n")
            if (singleLine.contains('\n')) {
                val lines = singleLine.split('\n')
                lines.dropLast(1).forEach { line ->
                    if (line.isNotEmpty()) viewModel.submitCommand(line)
                }
                val last = lines.last()
                if (last.isNotEmpty()) viewModel.insertSpecialText(last)
            } else {
                viewModel.insertSpecialText(singleLine)
            }
            viewModel.emitToast(getString(R.string.toast_pasted))
        }
    }
}
