package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.BackButtonBehavior
import com.example.model.CursorStyle
import com.example.model.TerminalColorScheme
import com.example.model.TerminalSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.terminalDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "jackterm_preferences"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val FONT_SIZE = floatPreferencesKey("font_size_sp")
        val COLOR_SCHEME = stringPreferencesKey("color_scheme_id")
        val CURSOR_STYLE = stringPreferencesKey("cursor_style_id")
        val CURSOR_BLINK = booleanPreferencesKey("cursor_blink")
        val LINE_WRAP = booleanPreferencesKey("line_wrap")
        val COMPACT_LINES = booleanPreferencesKey("compact_lines")
        val SCROLLBACK_LIMIT = intPreferencesKey("scrollback_limit")
        val SHELL_PATH = stringPreferencesKey("shell_path")
        val INITIAL_COMMAND = stringPreferencesKey("initial_command")
        val TERM_TYPE = stringPreferencesKey("term_type")
        val SHOW_WELCOME_BANNER = booleanPreferencesKey("show_welcome_banner")
        val SHOW_EXTRA_KEYS = booleanPreferencesKey("show_extra_keys")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val BACK_BEHAVIOR = stringPreferencesKey("back_button_behavior_id")
        val CLOSE_ON_EXIT = booleanPreferencesKey("close_on_exit")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val FULLSCREEN = booleanPreferencesKey("fullscreen")
        val COMMAND_HISTORY = stringPreferencesKey("command_history_raw")
    }

    val settingsFlow: Flow<TerminalSettings> = context.terminalDataStore.data
        .catch { e ->
            if (e is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw e
            }
        }
        .map { prefs ->
            TerminalSettings(
                fontSizeSp = (prefs[Keys.FONT_SIZE] ?: 13f).coerceIn(8f, 24f),
                colorSchemeId = prefs[Keys.COLOR_SCHEME] ?: TerminalColorScheme.WHITE_ON_BLACK.id,
                cursorStyleId = prefs[Keys.CURSOR_STYLE] ?: CursorStyle.BLOCK.id,
                cursorBlink = prefs[Keys.CURSOR_BLINK] ?: true,
                lineWrap = prefs[Keys.LINE_WRAP] ?: true,
                compactLines = prefs[Keys.COMPACT_LINES] ?: false,
                scrollbackLimit = (prefs[Keys.SCROLLBACK_LIMIT] ?: 2000).coerceIn(500, 5000),
                shellPath = prefs[Keys.SHELL_PATH] ?: "/system/bin/sh",
                initialCommand = prefs[Keys.INITIAL_COMMAND] ?: "",
                termType = prefs[Keys.TERM_TYPE] ?: "xterm-256color",
                showWelcomeBanner = prefs[Keys.SHOW_WELCOME_BANNER] ?: true,
                showExtraKeys = prefs[Keys.SHOW_EXTRA_KEYS] ?: true,
                hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
                backButtonBehaviorId = prefs[Keys.BACK_BEHAVIOR] ?: BackButtonBehavior.HIDE_KEYBOARD.id,
                closeOnExit = prefs[Keys.CLOSE_ON_EXIT] ?: false,
                keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: false,
                fullscreen = prefs[Keys.FULLSCREEN] ?: false,
            )
        }

    suspend fun updateSettings(transform: (TerminalSettings) -> TerminalSettings) {
        context.terminalDataStore.edit { prefs ->
            val current = TerminalSettings(
                fontSizeSp = (prefs[Keys.FONT_SIZE] ?: 13f).coerceIn(8f, 24f),
                colorSchemeId = prefs[Keys.COLOR_SCHEME] ?: TerminalColorScheme.WHITE_ON_BLACK.id,
                cursorStyleId = prefs[Keys.CURSOR_STYLE] ?: CursorStyle.BLOCK.id,
                cursorBlink = prefs[Keys.CURSOR_BLINK] ?: true,
                lineWrap = prefs[Keys.LINE_WRAP] ?: true,
                compactLines = prefs[Keys.COMPACT_LINES] ?: false,
                scrollbackLimit = (prefs[Keys.SCROLLBACK_LIMIT] ?: 2000).coerceIn(500, 5000),
                shellPath = prefs[Keys.SHELL_PATH] ?: "/system/bin/sh",
                initialCommand = prefs[Keys.INITIAL_COMMAND] ?: "",
                termType = prefs[Keys.TERM_TYPE] ?: "xterm-256color",
                showWelcomeBanner = prefs[Keys.SHOW_WELCOME_BANNER] ?: true,
                showExtraKeys = prefs[Keys.SHOW_EXTRA_KEYS] ?: true,
                hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
                backButtonBehaviorId = prefs[Keys.BACK_BEHAVIOR] ?: BackButtonBehavior.HIDE_KEYBOARD.id,
                closeOnExit = prefs[Keys.CLOSE_ON_EXIT] ?: false,
                keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: false,
                fullscreen = prefs[Keys.FULLSCREEN] ?: false,
            )
            val updated = transform(current)
            prefs[Keys.FONT_SIZE] = updated.fontSizeSp.coerceIn(8f, 24f)
            prefs[Keys.COLOR_SCHEME] = updated.colorSchemeId
            prefs[Keys.CURSOR_STYLE] = updated.cursorStyleId
            prefs[Keys.CURSOR_BLINK] = updated.cursorBlink
            prefs[Keys.LINE_WRAP] = updated.lineWrap
            prefs[Keys.COMPACT_LINES] = updated.compactLines
            prefs[Keys.SCROLLBACK_LIMIT] = updated.scrollbackLimit.coerceIn(500, 5000)
            prefs[Keys.SHELL_PATH] = updated.shellPath.ifBlank { "/system/bin/sh" }
            prefs[Keys.INITIAL_COMMAND] = updated.initialCommand
            prefs[Keys.TERM_TYPE] = updated.termType.ifBlank { "xterm-256color" }
            prefs[Keys.SHOW_WELCOME_BANNER] = updated.showWelcomeBanner
            prefs[Keys.SHOW_EXTRA_KEYS] = updated.showExtraKeys
            prefs[Keys.HAPTIC_FEEDBACK] = updated.hapticFeedback
            prefs[Keys.BACK_BEHAVIOR] = updated.backButtonBehaviorId
            prefs[Keys.CLOSE_ON_EXIT] = updated.closeOnExit
            prefs[Keys.KEEP_SCREEN_ON] = updated.keepScreenOn
            prefs[Keys.FULLSCREEN] = updated.fullscreen
        }
    }

    suspend fun resetDefaults() {
        context.terminalDataStore.edit { prefs ->
            val history = prefs[Keys.COMMAND_HISTORY]
            prefs.clear()
            if (history != null) {
                prefs[Keys.COMMAND_HISTORY] = history
            }
        }
    }

    suspend fun loadHistory(): List<String> {
        val raw = context.terminalDataStore.data
            .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
            .first()[Keys.COMMAND_HISTORY]
            .orEmpty()
        if (raw.isEmpty()) return emptyList()
        return raw.split('\u001E').filter { it.isNotBlank() }.takeLast(MAX_HISTORY)
    }

    suspend fun saveHistory(entries: List<String>) {
        context.terminalDataStore.edit { prefs ->
            prefs[Keys.COMMAND_HISTORY] = entries.takeLast(MAX_HISTORY).joinToString("\u001E")
        }
    }

    companion object {
        private const val MAX_HISTORY = 150
    }
}
