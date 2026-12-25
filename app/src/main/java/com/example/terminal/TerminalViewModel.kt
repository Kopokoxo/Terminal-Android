package com.example.terminal

import android.app.Application
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SettingsRepository
import com.example.model.AppDestination
import com.example.model.QuickCommand
import com.example.model.TerminalSessionUiState
import com.example.model.TerminalSettings
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TerminalMainUiState(
    val sessions: List<TerminalSessionUiState> = emptyList(),
    val activeSessionId: Int = 0,
    val settings: TerminalSettings = TerminalSettings(),
    val destination: AppDestination = AppDestination.Terminal,
    val inputValue: TextFieldValue = TextFieldValue(""),
    val ctrlArmed: Boolean = false,
    val altArmed: Boolean = false,
    val isSelectionMode: Boolean = false,
    val isSearchOpen: Boolean = false,
    val searchQuery: String = "",
    val searchMatchLineIndices: List<Int> = emptyList(),
    val searchCurrentMatchIndex: Int = 0,
    val isWindowListVisible: Boolean = false,
    val isQuickCommandsVisible: Boolean = false,
) {
    val activeSession: TerminalSessionUiState?
        get() = sessions.find { it.id == activeSessionId } ?: sessions.firstOrNull()
}

sealed interface TerminalEvent {
    data class Toast(val message: String) : TerminalEvent
    data class CopyToClipboard(val text: String) : TerminalEvent
    data class ShareText(val text: String) : TerminalEvent
    data object RequestKeyboardShow : TerminalEvent
    data object RequestKeyboardHide : TerminalEvent
    data class ScrollToLine(val index: Int) : TerminalEvent
}

class TerminalViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepo = SettingsRepository(application.applicationContext)
    private val sessionsMap = linkedMapOf<Int, ShellSession>()
    private var nextSessionId = 1
    private var nextWindowNumber = 1

    private val commandHistory = mutableListOf<String>()
    private var historyIndex = -1
    private var savedDraft = ""

    private val _uiState = MutableStateFlow(TerminalMainUiState())
    val uiState: StateFlow<TerminalMainUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<TerminalEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<TerminalEvent> = _events.asSharedFlow()

    val quickCommands: List<QuickCommand> = listOf(
        QuickCommand("Daftar File", "ls -la", "Tampilkan semua file beserta izin dan ukuran"),
        QuickCommand("Info Sistem", "uname -a", "Tampilkan kernel Linux dan arsitektur CPU"),
        QuickCommand("Identitas User", "id", "Lihat UID, GID, dan grup shell saat ini"),
        QuickCommand("Versi Android", "getprop ro.build.version.release", "Baca versi rilis Android perangkat"),
        QuickCommand("Penyimpanan", "df -h", "Ringkasan kapasitas dan sisa disk"),
        QuickCommand("Proses Aktif", "ps", "Daftar proses yang berjalan di lingkungan ini"),
        QuickCommand("Variabel Env", "env | sort", "Tampilkan seluruh environment variable"),
        QuickCommand("Tanggal & Waktu", "date", "Tampilkan waktu sistem saat ini"),
        QuickCommand("Direktori Kerja", "pwd", "Cetak path direktori aktif"),
        QuickCommand("Bersihkan Layar", "clear", "Kosongkan tampilan terminal aktif"),
    )

    init {
        viewModelScope.launch {
            val initialSettings = settingsRepo.settingsFlow.first()
            commandHistory.addAll(settingsRepo.loadHistory())
            _uiState.update { it.copy(settings = initialSettings) }
            createNewWindow()

            settingsRepo.settingsFlow.collect { latest ->
                _uiState.update { it.copy(settings = latest) }
            }
        }
    }

    private fun attachSessionCollector(session: ShellSession) {
        viewModelScope.launch {
            session.uiState.collect { sessionState ->
                _uiState.update { current ->
                    val updatedList = current.sessions.toMutableList()
                    val existingIdx = updatedList.indexOfFirst { it.id == sessionState.id }
                    if (existingIdx >= 0) {
                        updatedList[existingIdx] = sessionState
                    } else {
                        updatedList.add(sessionState)
                    }
                    val searchMatches = if (current.isSearchOpen && sessionState.id == current.activeSessionId) {
                        computeSearchMatches(sessionState, current.searchQuery)
                    } else {
                        current.searchMatchLineIndices
                    }
                    current.copy(
                        sessions = updatedList,
                        searchMatchLineIndices = searchMatches,
                    )
                }
            }
        }
    }

    fun createNewWindow() {
        val id = nextSessionId++
        val winNum = nextWindowNumber++
        val session = ShellSession(
            id = id,
            windowNumber = winNum,
            context = getApplication<Application>().applicationContext,
            settingsProvider = { _uiState.value.settings },
            scope = viewModelScope,
            onSessionExited = { exitedId, _ ->
                if (_uiState.value.settings.closeOnExit && sessionsMap.size > 1) {
                    closeWindow(exitedId)
                }
            },
        )
        sessionsMap[id] = session
        attachSessionCollector(session)
        _uiState.update {
            it.copy(
                activeSessionId = id,
                inputValue = TextFieldValue(""),
                isWindowListVisible = false,
                isSelectionMode = false,
                ctrlArmed = false,
                altArmed = false,
            )
        }
        historyIndex = -1
    }

    fun selectWindow(sessionId: Int) {
        if (!sessionsMap.containsKey(sessionId)) return
        _uiState.update {
            val selected = it.sessions.find { s -> s.id == sessionId }
            val matches = if (it.isSearchOpen && selected != null) {
                computeSearchMatches(selected, it.searchQuery)
            } else {
                emptyList()
            }
            it.copy(
                activeSessionId = sessionId,
                isWindowListVisible = false,
                isSelectionMode = false,
                ctrlArmed = false,
                altArmed = false,
                inputValue = TextFieldValue(""),
                searchMatchLineIndices = matches,
                searchCurrentMatchIndex = 0,
            )
        }
        historyIndex = -1
    }

    fun closeWindow(sessionId: Int): Boolean {
        if (sessionsMap.size <= 1) {
            emitToast("Minimal satu jendela harus tetap terbuka")
            return false
        }
        val removed = sessionsMap.remove(sessionId) ?: return false
        removed.dispose()
        val remainingIds = sessionsMap.keys.toList()
        _uiState.update { current ->
            val newSessions = current.sessions.filterNot { it.id == sessionId }
            val newActive = if (current.activeSessionId == sessionId) {
                remainingIds.lastOrNull() ?: 0
            } else {
                current.activeSessionId
            }
            current.copy(
                sessions = newSessions,
                activeSessionId = newActive,
                isSelectionMode = false,
                ctrlArmed = false,
                altArmed = false,
            )
        }
        return true
    }

    fun onInputChange(newValue: TextFieldValue) {
        val state = _uiState.value
        val oldText = state.inputValue.text
        val newText = newValue.text

        // Intercept Ctrl/Alt combos when armed via special keys bar
        if ((state.ctrlArmed || state.altArmed) && newText.length == oldText.length + 1) {
            val cursorPos = (newValue.selection.start - 1).coerceIn(0, newText.lastIndex)
            val typedChar = newText[cursorPos]
            if (state.ctrlArmed) {
                _uiState.update { it.copy(ctrlArmed = false) }
                handleCtrlShortcut(typedChar)
                return
            }
            if (state.altArmed) {
                _uiState.update { it.copy(altArmed = false) }
                // Alt+b / Alt+f word jump or Alt+c clear
                when (typedChar.lowercaseChar()) {
                    'c' -> {
                        _uiState.update { it.copy(inputValue = TextFieldValue("")) }
                        return
                    }
                    else -> { /* pass through char normally */ }
                }
            }
        }

        // Handle Enter typed from soft keyboard / hardware keyboard
        if (newText.contains('\n')) {
            val clean = newText.replace("\r", "").replace("\n", "")
            submitCommand(clean)
            return
        }

        _uiState.update { it.copy(inputValue = newValue) }
    }

    fun submitCurrentInput() {
        submitCommand(_uiState.value.inputValue.text)
    }

    fun submitCommand(command: String) {
        val session = activeSession() ?: return
        val trimmed = command.trim()
        if (trimmed.isNotEmpty() && !session.uiState.value.isCommandRunning) {
            if (commandHistory.lastOrNull() != trimmed) {
                commandHistory.add(trimmed)
                if (commandHistory.size > 150) commandHistory.removeAt(0)
                viewModelScope.launch { settingsRepo.saveHistory(commandHistory) }
            }
        }
        historyIndex = -1
        savedDraft = ""
        _uiState.update { it.copy(inputValue = TextFieldValue(""), ctrlArmed = false, altArmed = false) }
        session.executeCommand(command)
    }

    fun handleCtrlShortcut(key: Char) {
        val session = activeSession() ?: return
        when (key.lowercaseChar()) {
            'c' -> {
                val pending = _uiState.value.inputValue.text
                _uiState.update { it.copy(inputValue = TextFieldValue(""), ctrlArmed = false) }
                session.sendCtrlC(pending)
            }
            'd' -> {
                _uiState.update { it.copy(ctrlArmed = false) }
                session.sendCtrlD()
            }
            'l' -> {
                _uiState.update { it.copy(ctrlArmed = false) }
                session.clearScreen()
            }
            'u' -> {
                // Erase line before cursor
                val cur = _uiState.value.inputValue
                val after = cur.text.substring(cur.selection.start.coerceIn(0, cur.text.length))
                _uiState.update { it.copy(inputValue = TextFieldValue(after, TextRange(0)), ctrlArmed = false) }
            }
            'k' -> {
                // Erase line after cursor
                val cur = _uiState.value.inputValue
                val before = cur.text.substring(0, cur.selection.start.coerceIn(0, cur.text.length))
                _uiState.update { it.copy(inputValue = TextFieldValue(before, TextRange(before.length)), ctrlArmed = false) }
            }
            'w' -> {
                // Erase previous word
                val cur = _uiState.value.inputValue
                val pos = cur.selection.start.coerceIn(0, cur.text.length)
                val before = cur.text.substring(0, pos).trimEnd()
                val lastSpace = before.lastIndexOf(' ')
                val kept = if (lastSpace >= 0) before.substring(0, lastSpace + 1) else ""
                val after = cur.text.substring(pos)
                val updated = kept + after
                _uiState.update { it.copy(inputValue = TextFieldValue(updated, TextRange(kept.length)), ctrlArmed = false) }
            }
            'a' -> moveCursorHome()
            'e' -> moveCursorEnd()
            else -> _uiState.update { it.copy(ctrlArmed = false) }
        }
    }

    fun toggleCtrlArmed() {
        _uiState.update { it.copy(ctrlArmed = !it.ctrlArmed, altArmed = false) }
    }

    fun toggleAltArmed() {
        _uiState.update { it.copy(altArmed = !it.altArmed, ctrlArmed = false) }
    }

    fun insertSpecialText(text: String) {
        val state = _uiState.value
        if (state.ctrlArmed && text.length == 1) {
            handleCtrlShortcut(text[0])
            return
        }
        val cur = state.inputValue
        val start = cur.selection.start.coerceIn(0, cur.text.length)
        val end = cur.selection.end.coerceIn(0, cur.text.length)
        val minIdx = minOf(start, end)
        val maxIdx = maxOf(start, end)
        val updated = cur.text.substring(0, minIdx) + text + cur.text.substring(maxIdx)
        val newCursor = minIdx + text.length
        _uiState.update {
            it.copy(
                inputValue = TextFieldValue(updated, TextRange(newCursor)),
                ctrlArmed = false,
                altArmed = false,
            )
        }
    }

    fun onEscapePressed() {
        _uiState.update { it.copy(ctrlArmed = false, altArmed = false) }
        if (_uiState.value.isSearchOpen) {
            closeSearch()
        } else if (_uiState.value.isSelectionMode) {
            _uiState.update { it.copy(isSelectionMode = false) }
        }
    }

    fun onTabPressed() {
        val session = activeSession() ?: return
        val current = _uiState.value.inputValue.text
        viewModelScope.launch {
            val completed = session.completeTab(current)
            _uiState.update {
                it.copy(
                    inputValue = TextFieldValue(completed, TextRange(completed.length)),
                    ctrlArmed = false,
                    altArmed = false,
                )
            }
        }
    }

    fun historyUp() {
        if (commandHistory.isEmpty()) return
        if (historyIndex == -1) {
            savedDraft = _uiState.value.inputValue.text
            historyIndex = commandHistory.lastIndex
        } else if (historyIndex > 0) {
            historyIndex--
        }
        val cmd = commandHistory[historyIndex]
        _uiState.update { it.copy(inputValue = TextFieldValue(cmd, TextRange(cmd.length))) }
    }

    fun historyDown() {
        if (historyIndex == -1) return
        if (historyIndex < commandHistory.lastIndex) {
            historyIndex++
            val cmd = commandHistory[historyIndex]
            _uiState.update { it.copy(inputValue = TextFieldValue(cmd, TextRange(cmd.length))) }
        } else {
            historyIndex = -1
            _uiState.update { it.copy(inputValue = TextFieldValue(savedDraft, TextRange(savedDraft.length))) }
        }
    }

    fun moveCursorLeft() {
        val cur = _uiState.value.inputValue
        val pos = (cur.selection.start - 1).coerceAtLeast(0)
        _uiState.update { it.copy(inputValue = cur.copy(selection = TextRange(pos))) }
    }

    fun moveCursorRight() {
        val cur = _uiState.value.inputValue
        val pos = (cur.selection.end + 1).coerceAtMost(cur.text.length)
        _uiState.update { it.copy(inputValue = cur.copy(selection = TextRange(pos))) }
    }

    fun moveCursorHome() {
        val cur = _uiState.value.inputValue
        _uiState.update { it.copy(inputValue = cur.copy(selection = TextRange(0)), ctrlArmed = false) }
    }

    fun moveCursorEnd() {
        val cur = _uiState.value.inputValue
        _uiState.update { it.copy(inputValue = cur.copy(selection = TextRange(cur.text.length)), ctrlArmed = false) }
    }

    fun resetActiveTerminal() {
        activeSession()?.resetTerminal()
        emitToast("Terminal diatur ulang")
    }

    fun restartExitedActiveShell() {
        activeSession()?.startShell(showBanner = false, preserveBuffer = true)
    }

    fun copyAllOutput() {
        val transcript = activeSession()?.getPlainTranscript().orEmpty()
        _events.tryEmit(TerminalEvent.CopyToClipboard(transcript))
    }

    fun shareOutput() {
        val transcript = activeSession()?.getPlainTranscript().orEmpty()
        _events.tryEmit(TerminalEvent.ShareText(transcript))
    }

    fun toggleSelectionMode() {
        _uiState.update { it.copy(isSelectionMode = !it.isSelectionMode) }
    }

    fun toggleExtraKeysBar() {
        updateSettings { it.copy(showExtraKeys = !it.showExtraKeys) }
    }

    fun setWindowListVisible(visible: Boolean) {
        _uiState.update { it.copy(isWindowListVisible = visible) }
    }

    fun setQuickCommandsVisible(visible: Boolean) {
        _uiState.update { it.copy(isQuickCommandsVisible = visible) }
    }

    fun openPreferences() {
        _uiState.update { it.copy(destination = AppDestination.Preferences) }
    }

    fun closePreferences() {
        _uiState.update { it.copy(destination = AppDestination.Terminal) }
    }

    fun openSearch() {
        _uiState.update { it.copy(isSearchOpen = true) }
    }

    fun closeSearch() {
        _uiState.update {
            it.copy(
                isSearchOpen = false,
                searchQuery = "",
                searchMatchLineIndices = emptyList(),
                searchCurrentMatchIndex = 0,
            )
        }
    }

    fun onSearchQueryChange(query: String) {
        val sessionState = _uiState.value.activeSession
        val matches = if (sessionState != null) computeSearchMatches(sessionState, query) else emptyList()
        val lastMatch = (matches.size - 1).coerceAtLeast(0)
        _uiState.update {
            it.copy(
                searchQuery = query,
                searchMatchLineIndices = matches,
                searchCurrentMatchIndex = lastMatch,
            )
        }
        matches.getOrNull(lastMatch)?.let { lineIdx ->
            _events.tryEmit(TerminalEvent.ScrollToLine(lineIdx))
        }
    }

    fun searchPrev() {
        val state = _uiState.value
        if (state.searchMatchLineIndices.isEmpty()) return
        val nextIdx = if (state.searchCurrentMatchIndex > 0) {
            state.searchCurrentMatchIndex - 1
        } else {
            state.searchMatchLineIndices.lastIndex
        }
        _uiState.update { it.copy(searchCurrentMatchIndex = nextIdx) }
        _events.tryEmit(TerminalEvent.ScrollToLine(state.searchMatchLineIndices[nextIdx]))
    }

    fun searchNext() {
        val state = _uiState.value
        if (state.searchMatchLineIndices.isEmpty()) return
        val nextIdx = (state.searchCurrentMatchIndex + 1) % state.searchMatchLineIndices.size
        _uiState.update { it.copy(searchCurrentMatchIndex = nextIdx) }
        _events.tryEmit(TerminalEvent.ScrollToLine(state.searchMatchLineIndices[nextIdx]))
    }

    private fun computeSearchMatches(session: TerminalSessionUiState, query: String): List<Int> {
        if (query.isBlank()) return emptyList()
        return session.lines.mapIndexedNotNull { idx, line ->
            if (line.plainText.contains(query, ignoreCase = true)) idx else null
        }
    }

    fun adjustFontSize(scaleFactor: Float) {
        val target = (_uiState.value.settings.fontSizeSp * scaleFactor).coerceIn(8f, 24f)
        _uiState.update { it.copy(settings = it.settings.copy(fontSizeSp = target)) }
    }

    fun commitFontSize(sizeSp: Float) {
        updateSettings { it.copy(fontSizeSp = sizeSp.coerceIn(8f, 24f)) }
    }

    fun updateSettings(transform: (TerminalSettings) -> TerminalSettings) {
        viewModelScope.launch {
            settingsRepo.updateSettings(transform)
        }
    }

    fun resetSettingsToDefaults() {
        viewModelScope.launch {
            settingsRepo.resetDefaults()
            emitToast("Preferensi dikembalikan ke default")
        }
    }

    fun emitToast(message: String) {
        _events.tryEmit(TerminalEvent.Toast(message))
    }

    fun requestKeyboardShow() {
        _events.tryEmit(TerminalEvent.RequestKeyboardShow)
    }

    fun requestKeyboardHide() {
        _events.tryEmit(TerminalEvent.RequestKeyboardHide)
    }

    private fun activeSession(): ShellSession? =
        sessionsMap[_uiState.value.activeSessionId] ?: sessionsMap.values.firstOrNull()

    override fun onCleared() {
        super.onCleared()
        sessionsMap.values.forEach { it.dispose() }
        sessionsMap.clear()
    }
}
