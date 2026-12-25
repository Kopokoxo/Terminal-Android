package com.example.terminal

import android.content.Context
import android.os.Build
import com.example.model.TerminalSettings
import com.example.model.TerminalSessionUiState
import com.example.model.TerminalSpan
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedWriter
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.UUID

/**
 * Manages a live Android /system/bin/sh subprocess session with streaming ANSI output,
 * real working directory tracking, Ctrl+C interrupt/restart, Ctrl+D EOF, Tab completion,
 * and clean scrollback buffering.
 */
class ShellSession(
    val id: Int,
    val windowNumber: Int,
    private val context: Context,
    private val settingsProvider: () -> TerminalSettings,
    private val scope: CoroutineScope,
    private val onSessionExited: (sessionId: Int, exitCode: Int) -> Unit,
) {
    private val homeDir: File = File(context.filesDir, "home").apply { mkdirs() }
    private val userLabel: String = resolveUserLabel()
    private val markerPrefix = "__JACKTERM_${UUID.randomUUID().toString().take(8)}__"

    private var process: Process? = null
    private var writer: BufferedWriter? = null
    private var readerJob: Job? = null
    private var flushJob: Job? = null
    private var currentDir: String = homeDir.absolutePath
    private var lastExitCode: Int = 0
    private var isDirty: Boolean = false

    private val buffer = AnsiBuffer(
        schemeProvider = { settingsProvider().colorScheme },
        maxScrollback = { settingsProvider().scrollbackLimit },
    )

    private val _uiState = MutableStateFlow(
        TerminalSessionUiState(
            id = id,
            windowNumber = windowNumber,
            title = "Jendela $windowNumber",
            currentDirectory = currentDir,
            displayPrompt = formatPrompt(currentDir),
            userLabel = userLabel,
            lines = emptyList(),
        )
    )
    val uiState: StateFlow<TerminalSessionUiState> = _uiState.asStateFlow()

    init {
        startShell(showBanner = settingsProvider().showWelcomeBanner, runInitialCommand = true)
    }

    private fun resolveUserLabel(): String {
        val uid = android.os.Process.myUid()
        val appId = uid % 100000
        return if (appId >= 10000) "u0_a${appId - 10000}" else "shell"
    }

    private fun formatPrompt(path: String): String {
        val shortPath = when {
            path == homeDir.absolutePath -> "~"
            path.startsWith(homeDir.absolutePath + "/") -> "~" + path.removePrefix(homeDir.absolutePath)
            else -> path
        }
        return "$shortPath $"
    }

    private fun formatTitle(path: String): String {
        return when {
            path == homeDir.absolutePath -> "~ ($windowNumber)"
            path == "/" -> "/ ($windowNumber)"
            else -> "${File(path).name.ifBlank { path }} ($windowNumber)"
        }
    }

    fun startShell(
        showBanner: Boolean = false,
        runInitialCommand: Boolean = false,
        preserveBuffer: Boolean = false,
    ) {
        stopProcessOnly()
        val settings = settingsProvider()

        if (!preserveBuffer) {
            buffer.clear()
        }

        if (showBanner) {
            val scheme = settings.colorScheme
            buffer.appendStyledLine(
                listOf(
                    TerminalSpan(
                        text = "JackTerm — Android Terminal Emulator",
                        fgColor = scheme.promptUser,
                        isBold = true,
                    )
                )
            )
            buffer.appendStyledLine(
                listOf(
                    TerminalSpan(
                        text = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) • ${Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"} • $userLabel",
                        fgColor = scheme.ansiColors.getOrElse(8) { scheme.foreground },
                    )
                )
            )
            buffer.appendStyledLine(
                listOf(
                    TerminalSpan(
                        text = "Shell: ${settings.shellPath}  |  HOME: ${homeDir.absolutePath}",
                        fgColor = scheme.ansiColors.getOrElse(8) { scheme.foreground },
                    )
                )
            )
            buffer.appendPlainLine("")
        }

        val shellBin = resolveShellExecutable(settings.shellPath)
        val envWorkDir = File(currentDir).takeIf { it.exists() && it.isDirectory } ?: homeDir
        currentDir = envWorkDir.absolutePath

        val pb = ProcessBuilder(shellBin)
            .directory(envWorkDir)
            .redirectErrorStream(true)

        val env = pb.environment()
        env["HOME"] = homeDir.absolutePath
        env["TERM"] = settings.termType.ifBlank { "xterm-256color" }
        env["TMPDIR"] = context.cacheDir.absolutePath
        env["PWD"] = currentDir
        env["USER"] = userLabel
        env["LANG"] = "en_US.UTF-8"
        val defaultPath = "/system/bin:/system/xbin:/vendor/bin:/product/bin:/apex/com.android.runtime/bin"
        val existingPath = env["PATH"]
        env["PATH"] = if (existingPath.isNullOrBlank()) defaultPath else "$existingPath:$defaultPath"

        runCatching {
            val proc = pb.start()
            process = proc
            writer = BufferedWriter(OutputStreamWriter(proc.outputStream, Charsets.UTF_8))
            _uiState.update {
                it.copy(
                    isExited = false,
                    exitCode = null,
                    isCommandRunning = false,
                    currentDirectory = currentDir,
                    displayPrompt = formatPrompt(currentDir),
                    title = formatTitle(currentDir),
                )
            }
            pushBufferSnapshot()
            startReaderLoop(proc)
            startFlushLoop()

            if (runInitialCommand && settings.initialCommand.isNotBlank()) {
                executeCommand(settings.initialCommand.trim())
            }
        }.onFailure { err ->
            val scheme = settings.colorScheme
            buffer.appendPlainLine(
                text = "jackterm: gagal memulai shell '$shellBin': ${err.message}",
                color = scheme.ansiColors.getOrElse(1) { scheme.foreground },
                bold = true,
            )
            _uiState.update {
                it.copy(isExited = true, exitCode = 127, isCommandRunning = false)
            }
            pushBufferSnapshot()
        }
    }

    private fun resolveShellExecutable(requested: String): String {
        val clean = requested.trim()
        val candidates = listOf(clean, "/system/bin/sh", "sh").filter { it.isNotBlank() }
        for (candidate in candidates) {
            if (candidate.startsWith("/")) {
                val f = File(candidate)
                if (f.exists() && f.canExecute()) return candidate
            } else {
                return candidate
            }
        }
        return "/system/bin/sh"
    }

    private fun startFlushLoop() {
        flushJob?.cancel()
        flushJob = scope.launch(Dispatchers.Default) {
            while (isActive) {
                delay(40)
                if (isDirty) {
                    isDirty = false
                    pushBufferSnapshot()
                }
            }
        }
    }

    private fun startReaderLoop(proc: Process) {
        readerJob?.cancel()
        readerJob = scope.launch(Dispatchers.IO) {
            val reader = InputStreamReader(proc.inputStream, Charsets.UTF_8)
            val charBuf = CharArray(4096)
            val carry = StringBuilder()

            try {
                while (isActive) {
                    val readCount = reader.read(charBuf)
                    if (readCount == -1) break
                    carry.append(charBuf, 0, readCount)
                    processIncomingChunk(carry)
                }
                // Flush remaining non-marker text
                if (carry.isNotEmpty()) {
                    buffer.appendRaw(carry.toString())
                    carry.setLength(0)
                    isDirty = true
                }
            } catch (_: Exception) {
                // Process stream closed during interrupt/reset
            } finally {
                val exit = runCatching { proc.waitFor() }.getOrDefault(-1)
                if (process === proc) {
                    val scheme = settingsProvider().colorScheme
                    buffer.appendPlainLine("")
                    buffer.appendStyledLine(
                        listOf(
                            TerminalSpan(
                                text = "[Proses selesai - kode $exit]",
                                fgColor = scheme.ansiColors.getOrElse(3) { scheme.foreground },
                                isBold = true,
                            )
                        )
                    )
                    _uiState.update {
                        it.copy(
                            isCommandRunning = false,
                            isExited = true,
                            exitCode = exit,
                        )
                    }
                    pushBufferSnapshot()
                    onSessionExited(id, exit)
                }
            }
        }
    }

    /**
     * Parses incoming chunks and strips our invisible sentinel marker lines to update
     * live PWD and command exit status without polluting the terminal screen.
     */
    private fun processIncomingChunk(carry: StringBuilder) {
        while (true) {
            val markerIdx = carry.indexOf(markerPrefix)
            if (markerIdx >= 0) {
                val newlineAfter = carry.indexOf('\n', markerIdx)
                if (newlineAfter < 0) {
                    // Wait for the rest of the marker line
                    if (markerIdx > 0) {
                        buffer.appendRaw(carry.substring(0, markerIdx))
                        carry.delete(0, markerIdx)
                        isDirty = true
                    }
                    return
                }
                if (markerIdx > 0) {
                    buffer.appendRaw(carry.substring(0, markerIdx))
                }
                val markerLine = carry.substring(markerIdx, newlineAfter).trimEnd('\r')
                carry.delete(0, newlineAfter + 1)

                val payload = markerLine.removePrefix(markerPrefix)
                val firstColon = payload.indexOf(':')
                if (firstColon >= 0) {
                    val codeStr = payload.substring(0, firstColon)
                    val newPath = payload.substring(firstColon + 1).trim()
                    lastExitCode = codeStr.toIntOrNull() ?: 0
                    if (newPath.isNotEmpty()) {
                        currentDir = newPath
                    }
                }
                _uiState.update {
                    it.copy(
                        isCommandRunning = false,
                        lastExitCode = lastExitCode,
                        currentDirectory = currentDir,
                        displayPrompt = formatPrompt(currentDir),
                        title = formatTitle(currentDir),
                    )
                }
                isDirty = true
            } else {
                // Keep a tiny tail in case the marker prefix spans across read chunks
                val keepLen = (markerPrefix.length - 1).coerceAtMost(carry.length)
                val safeEnd = carry.length - keepLen
                if (safeEnd > 0) {
                    buffer.appendRaw(carry.substring(0, safeEnd))
                    carry.delete(0, safeEnd)
                    isDirty = true
                }
                return
            }
        }
    }

    fun executeCommand(rawCommand: String) {
        val state = _uiState.value
        val scheme = settingsProvider().colorScheme

        if (state.isExited) {
            startShell(showBanner = false, preserveBuffer = true)
            if (rawCommand.isBlank()) return
        }

        // If a foreground command is already running, treat Enter as interactive stdin line
        if (state.isCommandRunning) {
            buffer.appendPlainLine(rawCommand, color = scheme.foreground)
            pushBufferSnapshot()
            scope.launch(Dispatchers.IO) {
                runCatching {
                    writer?.write(rawCommand)
                    writer?.newLine()
                    writer?.flush()
                }
            }
            return
        }

        // Echo prompt + command in Jackpal style
        val promptPrefix = "${formatPrompt(currentDir)} "
        buffer.appendStyledLine(
            listOf(
                TerminalSpan(text = userLabel, fgColor = scheme.promptUser, isBold = true),
                TerminalSpan(text = ":", fgColor = scheme.foreground),
                TerminalSpan(text = promptPrefix, fgColor = scheme.promptPath, isBold = true),
                TerminalSpan(text = rawCommand, fgColor = scheme.foreground),
            )
        )

        val trimmed = rawCommand.trim()
        if (trimmed.isEmpty()) {
            pushBufferSnapshot()
            return
        }

        if (trimmed == "clear") {
            buffer.clear()
            pushBufferSnapshot()
            return
        }

        if (trimmed == "exit") {
            pushBufferSnapshot()
            scope.launch(Dispatchers.IO) {
                runCatching {
                    writer?.write("exit\n")
                    writer?.flush()
                }
            }
            return
        }

        _uiState.update { it.copy(isCommandRunning = true) }
        pushBufferSnapshot()

        scope.launch(Dispatchers.IO) {
            runCatching {
                val w = writer ?: throw IllegalStateException("Shell not started")
                w.write(rawCommand)
                w.newLine()
                // Hidden marker emitted right after command returns
                w.write("printf '%s%d:%s\\n' '$markerPrefix' \$? \"\$PWD\"")
                w.newLine()
                w.flush()
            }.onFailure { err ->
                buffer.appendPlainLine(
                    text = "jackterm: error menulis ke shell: ${err.message}",
                    color = scheme.ansiColors.getOrElse(1) { scheme.foreground },
                )
                _uiState.update { it.copy(isCommandRunning = false) }
                pushBufferSnapshot()
            }
        }
    }

    /**
     * Sends Ctrl+C: interrupts any hanging foreground command cleanly by cycling the shell
     * process while staying in the exact same working directory.
     */
    fun sendCtrlC(pendingInput: String) {
        val scheme = settingsProvider().colorScheme
        val wasRunning = _uiState.value.isCommandRunning
        if (wasRunning) {
            buffer.appendStyledLine(
                listOf(TerminalSpan(text = "^C", fgColor = scheme.ansiColors.getOrElse(1) { scheme.foreground }, isBold = true))
            )
            startShell(showBanner = false, runInitialCommand = false, preserveBuffer = true)
        } else {
            val promptPrefix = "${formatPrompt(currentDir)} "
            buffer.appendStyledLine(
                listOf(
                    TerminalSpan(text = userLabel, fgColor = scheme.promptUser, isBold = true),
                    TerminalSpan(text = ":", fgColor = scheme.foreground),
                    TerminalSpan(text = promptPrefix, fgColor = scheme.promptPath, isBold = true),
                    TerminalSpan(text = pendingInput, fgColor = scheme.foreground),
                    TerminalSpan(text = "^C", fgColor = scheme.ansiColors.getOrElse(1) { scheme.foreground }, isBold = true),
                )
            )
            pushBufferSnapshot()
        }
    }

    /**
     * Sends Ctrl+D: EOF to running process stdin, or exits idle shell.
     */
    fun sendCtrlD() {
        val state = _uiState.value
        val scheme = settingsProvider().colorScheme
        if (state.isCommandRunning) {
            buffer.appendStyledLine(
                listOf(TerminalSpan(text = "^D", fgColor = scheme.ansiColors.getOrElse(3) { scheme.foreground }))
            )
            pushBufferSnapshot()
            scope.launch(Dispatchers.IO) {
                runCatching {
                    writer?.close()
                }
            }
        } else if (!state.isExited) {
            buffer.appendStyledLine(
                listOf(
                    TerminalSpan(text = userLabel, fgColor = scheme.promptUser, isBold = true),
                    TerminalSpan(text = ":${formatPrompt(currentDir)} exit", fgColor = scheme.foreground),
                )
            )
            pushBufferSnapshot()
            scope.launch(Dispatchers.IO) {
                runCatching {
                    writer?.write("exit\n")
                    writer?.flush()
                }
            }
        }
    }

    fun clearScreen() {
        buffer.clear()
        pushBufferSnapshot()
    }

    fun resetTerminal() {
        startShell(showBanner = settingsProvider().showWelcomeBanner, runInitialCommand = false, preserveBuffer = false)
    }

    /**
     * Tab autocompletion against real device files in currentDir (and common shell builtins/PATH).
     */
    suspend fun completeTab(currentInput: String): String = withContext(Dispatchers.IO) {
        val tokens = currentInput.split(Regex("\\s+"))
        val token = if (currentInput.endsWith(" ")) "" else tokens.lastOrNull().orEmpty()
        val prefixBeforeToken = currentInput.dropLast(token.length)

        val candidates: List<String> = if (tokens.size <= 1 && !currentInput.endsWith(" ") && !token.contains("/")) {
            val builtins = listOf(
                "cd", "ls", "pwd", "cat", "echo", "mkdir", "touch", "rm", "cp", "mv",
                "grep", "find", "head", "tail", "wc", "du", "df", "ps", "id", "whoami",
                "uname", "date", "env", "export", "getprop", "chmod", "which", "clear", "exit",
                "tar", "gzip", "sort", "uniq", "cut", "sed", "awk", "stat", "ping", "ip",
            ).filter { it.startsWith(token) }

            val pathDirs = listOf("/system/bin", "/system/xbin", "/vendor/bin")
            val binMatches = pathDirs.flatMap { dirPath ->
                File(dirPath).listFiles()
                    ?.filter { it.name.startsWith(token) }
                    ?.map { it.name }
                    .orEmpty()
            }
            (builtins + binMatches).distinct().sorted()
        } else {
            val slashIdx = token.lastIndexOf('/')
            val dirPart = if (slashIdx >= 0) token.substring(0, slashIdx + 1) else ""
            val namePrefix = if (slashIdx >= 0) token.substring(slashIdx + 1) else token
            val searchDir = when {
                dirPart.startsWith("/") -> File(dirPart)
                dirPart.startsWith("~/") -> File(homeDir, dirPart.removePrefix("~/"))
                dirPart == "~" -> homeDir
                dirPart.isEmpty() -> File(currentDir)
                else -> File(currentDir, dirPart)
            }
            searchDir.listFiles()
                ?.filter { it.name.startsWith(namePrefix) }
                ?.sortedBy { it.name.lowercase() }
                ?.map { file ->
                    val suffix = if (file.isDirectory) "/" else ""
                    dirPart + file.name + suffix
                }
                .orEmpty()
        }

        when {
            candidates.isEmpty() -> currentInput
            candidates.size == 1 -> {
                val match = candidates.first()
                prefixBeforeToken + if (match.endsWith("/")) match else "$match "
            }
            else -> {
                val common = longestCommonPrefix(candidates)
                if (common.length > token.length) {
                    prefixBeforeToken + common
                } else {
                    val scheme = settingsProvider().colorScheme
                    buffer.appendStyledLine(
                        listOf(
                            TerminalSpan(
                                text = "${formatPrompt(currentDir)} $currentInput",
                                fgColor = scheme.promptPath,
                            )
                        )
                    )
                    buffer.appendPlainLine(
                        candidates.take(40).joinToString("  "),
                        color = scheme.ansiColors.getOrElse(6) { scheme.foreground },
                    )
                    pushBufferSnapshot()
                    currentInput
                }
            }
        }
    }

    private fun longestCommonPrefix(list: List<String>): String {
        if (list.isEmpty()) return ""
        var prefix = list[0]
        for (i in 1 until list.size) {
            while (!list[i].startsWith(prefix)) {
                prefix = prefix.dropLast(1)
                if (prefix.isEmpty()) return ""
            }
        }
        return prefix
    }

    fun getPlainTranscript(): String =
        _uiState.value.lines.joinToString("\n") { it.plainText }

    private fun pushBufferSnapshot() {
        val snap = buffer.snapshotWithStableIds()
        val preview = snap.lastOrNull { it.plainText.isNotBlank() }?.plainText?.trim().orEmpty()
        _uiState.update {
            it.copy(
                lines = snap,
                lastLinePreview = preview.take(64),
            )
        }
    }

    private fun stopProcessOnly() {
        readerJob?.cancel()
        readerJob = null
        flushJob?.cancel()
        flushJob = null
        val old = process
        process = null
        runCatching { writer?.close() }
        writer = null
        runCatching { old?.destroy() }
    }

    fun dispose() {
        stopProcessOnly()
    }
}
