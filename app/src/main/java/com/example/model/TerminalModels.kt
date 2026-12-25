package com.example.model

import androidx.compose.ui.graphics.Color

/**
 * Classic Jackpal Android Terminal Emulator color schemes plus beloved developer palettes.
 */
enum class TerminalColorScheme(
    val id: String,
    val displayName: String,
    val isDark: Boolean,
    val background: Color,
    val foreground: Color,
    val cursorColor: Color,
    val promptUser: Color,
    val promptPath: Color,
    val chromeBackground: Color,
    val chromeSurface: Color,
    val chromeBorder: Color,
    val selectionBackground: Color,
    val ansiColors: List<Color>, // 16 colors: 0..7 normal, 8..15 bright
) {
    CLASSIC_GREEN(
        id = "green_on_black",
        displayName = "Hijau di Hitam (Klasik)",
        isDark = true,
        background = Color(0xFF000000),
        foreground = Color(0xFF33FF66),
        cursorColor = Color(0xFF33FF66),
        promptUser = Color(0xFF00E676),
        promptPath = Color(0xFF69F0AE),
        chromeBackground = Color(0xFF0A0F0C),
        chromeSurface = Color(0xFF111A14),
        chromeBorder = Color(0xFF1E3325),
        selectionBackground = Color(0xFF1B5E20),
        ansiColors = listOf(
            Color(0xFF000000), Color(0xFFFF5555), Color(0xFF33FF66), Color(0xFFFFFF55),
            Color(0xFF5599FF), Color(0xFFFF55FF), Color(0xFF55FFFF), Color(0xFFCCCCCC),
            Color(0xFF555555), Color(0xFFFF7777), Color(0xFF66FF88), Color(0xFFFFFF88),
            Color(0xFF77BBFF), Color(0xFFFF88FF), Color(0xFF88FFFF), Color(0xFFFFFFFF),
        ),
    ),
    WHITE_ON_BLACK(
        id = "white_on_black",
        displayName = "Putih di Hitam (Jackpal)",
        isDark = true,
        background = Color(0xFF000000),
        foreground = Color(0xFFE6EDF3),
        cursorColor = Color(0xFF2EE59D),
        promptUser = Color(0xFF2EE59D),
        promptPath = Color(0xFF58A6FF),
        chromeBackground = Color(0xFF0D1117),
        chromeSurface = Color(0xFF131820),
        chromeBorder = Color(0xFF26303D),
        selectionBackground = Color(0xFF264F78),
        ansiColors = listOf(
            Color(0xFF1C2128), Color(0xFFFF6B6B), Color(0xFF3FB950), Color(0xFFD29922),
            Color(0xFF58A6FF), Color(0xFFBC8CFF), Color(0xFF39C5CF), Color(0xFFB1BAC4),
            Color(0xFF6E7681), Color(0xFFFF8E8E), Color(0xFF56D364), Color(0xFFE3B341),
            Color(0xFF79C0FF), Color(0xFFD2A8FF), Color(0xFF56D4DD), Color(0xFFFFFFFF),
        ),
    ),
    BLACK_ON_WHITE(
        id = "black_on_white",
        displayName = "Hitam di Putih",
        isDark = false,
        background = Color(0xFFFFFFFF),
        foreground = Color(0xFF1B1F24),
        cursorColor = Color(0xFF0969DA),
        promptUser = Color(0xFF1A7F37),
        promptPath = Color(0xFF0969DA),
        chromeBackground = Color(0xFFF0F3F6),
        chromeSurface = Color(0xFFFFFFFF),
        chromeBorder = Color(0xFFD0D7DE),
        selectionBackground = Color(0xFFCCE5FF),
        ansiColors = listOf(
            Color(0xFF24292F), Color(0xFFCF222E), Color(0xFF116329), Color(0xFF9A6700),
            Color(0xFF0969DA), Color(0xFF8250DF), Color(0xFF1B7C83), Color(0xFF6E7781),
            Color(0xFF57606A), Color(0xFFA40E26), Color(0xFF1A7F37), Color(0xFFBF8700),
            Color(0xFF218BFF), Color(0xFFA475F9), Color(0xFF3192AA), Color(0xFF8C959F),
        ),
    ),
    AMBER_ON_BLACK(
        id = "amber_on_black",
        displayName = "Amber di Hitam (CRT)",
        isDark = true,
        background = Color(0xFF090600),
        foreground = Color(0xFFFFB000),
        cursorColor = Color(0xFFFFC947),
        promptUser = Color(0xFFFFC947),
        promptPath = Color(0xFFFF8C00),
        chromeBackground = Color(0xFF120C04),
        chromeSurface = Color(0xFF1B1308),
        chromeBorder = Color(0xFF382710),
        selectionBackground = Color(0xFF5E3F00),
        ansiColors = listOf(
            Color(0xFF1A1200), Color(0xFFFF5533), Color(0xFFAADD33), Color(0xFFFFB000),
            Color(0xFF55AADD), Color(0xFFFF8844), Color(0xFF88DDAA), Color(0xFFDDAA66),
            Color(0xFF664B22), Color(0xFFFF7755), Color(0xFFCCFF55), Color(0xFFFFD055),
            Color(0xFF77CCFF), Color(0xFFFFAA66), Color(0xFFAAFFCC), Color(0xFFFFEECC),
        ),
    ),
    SOLARIZED_DARK(
        id = "solarized_dark",
        displayName = "Solarized Dark",
        isDark = true,
        background = Color(0xFF002B36),
        foreground = Color(0xFF93A1A1),
        cursorColor = Color(0xFF2AA198),
        promptUser = Color(0xFF859900),
        promptPath = Color(0xFF268BD2),
        chromeBackground = Color(0xFF001F27),
        chromeSurface = Color(0xFF073642),
        chromeBorder = Color(0xFF164A57),
        selectionBackground = Color(0xFF0E4D5C),
        ansiColors = listOf(
            Color(0xFF073642), Color(0xFFDC322F), Color(0xFF859900), Color(0xFFB58900),
            Color(0xFF268BD2), Color(0xFFD33682), Color(0xFF2AA198), Color(0xFFEEE8D5),
            Color(0xFF586E75), Color(0xFFCB4B16), Color(0xFF586E75), Color(0xFF657B83),
            Color(0xFF839496), Color(0xFF6C71C4), Color(0xFF93A1A1), Color(0xFFFDF6E3),
        ),
    ),
    SOLARIZED_LIGHT(
        id = "solarized_light",
        displayName = "Solarized Light",
        isDark = false,
        background = Color(0xFFFDF6E3),
        foreground = Color(0xFF586E75),
        cursorColor = Color(0xFF268BD2),
        promptUser = Color(0xFF859900),
        promptPath = Color(0xFF268BD2),
        chromeBackground = Color(0xFFEEE8D5),
        chromeSurface = Color(0xFFFDF6E3),
        chromeBorder = Color(0xFFD5CEB9),
        selectionBackground = Color(0xFFDFD8C0),
        ansiColors = listOf(
            Color(0xFF073642), Color(0xFFDC322F), Color(0xFF859900), Color(0xFFB58900),
            Color(0xFF268BD2), Color(0xFFD33682), Color(0xFF2AA198), Color(0xFFEEE8D5),
            Color(0xFF002B36), Color(0xFFCB4B16), Color(0xFF586E75), Color(0xFF657B83),
            Color(0xFF839496), Color(0xFF6C71C4), Color(0xFF93A1A1), Color(0xFF002B36),
        ),
    ),
    LINUX_CONSOLE(
        id = "linux_console",
        displayName = "Linux Console",
        isDark = true,
        background = Color(0xFF000000),
        foreground = Color(0xFFAAAAAA),
        cursorColor = Color(0xFFFFFFFF),
        promptUser = Color(0xFF00AA00),
        promptPath = Color(0xFF5555FF),
        chromeBackground = Color(0xFF101010),
        chromeSurface = Color(0xFF1A1A1A),
        chromeBorder = Color(0xFF333333),
        selectionBackground = Color(0xFF335577),
        ansiColors = listOf(
            Color(0xFF000000), Color(0xFFAA0000), Color(0xFF00AA00), Color(0xFFAA5500),
            Color(0xFF0000AA), Color(0xFFAA00AA), Color(0xFF00AAAA), Color(0xFFAAAAAA),
            Color(0xFF555555), Color(0xFFFF5555), Color(0xFF55FF55), Color(0xFFFFFF55),
            Color(0xFF5555FF), Color(0xFFFF55FF), Color(0xFF55FFFF), Color(0xFFFFFFFF),
        ),
    ),
    DRACULA(
        id = "dracula",
        displayName = "Dracula",
        isDark = true,
        background = Color(0xFF1E1F29),
        foreground = Color(0xFFF8F8F2),
        cursorColor = Color(0xFFFF79C6),
        promptUser = Color(0xFF50FA7B),
        promptPath = Color(0xFFBD93F9),
        chromeBackground = Color(0xFF171821),
        chromeSurface = Color(0xFF21222C),
        chromeBorder = Color(0xFF343746),
        selectionBackground = Color(0xFF44475A),
        ansiColors = listOf(
            Color(0xFF21222C), Color(0xFFFF5555), Color(0xFF50FA7B), Color(0xFFF1FA8C),
            Color(0xFFBD93F9), Color(0xFFFF79C6), Color(0xFF8BE9FD), Color(0xFFF8F8F2),
            Color(0xFF6272A4), Color(0xFFFF6E6E), Color(0xFF69FF94), Color(0xFFFFFFA5),
            Color(0xFFD6ACFF), Color(0xFFFF92DF), Color(0xFFA4FFFF), Color(0xFFFFFFFF),
        ),
    );

    companion object {
        fun fromId(id: String): TerminalColorScheme =
            entries.find { it.id == id } ?: WHITE_ON_BLACK
    }
}

enum class CursorStyle(val id: String, val label: String, val glyph: String) {
    BLOCK("block", "Blok", "█"),
    UNDERLINE("underline", "Garis Bawah", "_"),
    BAR("bar", "Batang", "▏");

    companion object {
        fun fromId(id: String): CursorStyle = entries.find { it.id == id } ?: BLOCK
    }
}

enum class BackButtonBehavior(val id: String, val label: String) {
    CLOSE_WINDOW("close_window", "Tutup jendela / keluar aplikasi"),
    HIDE_KEYBOARD("hide_keyboard", "Sembunyikan keyboard"),
    SEND_ESC("send_esc", "Kirim tombol ESC");

    companion object {
        fun fromId(id: String): BackButtonBehavior =
            entries.find { it.id == id } ?: HIDE_KEYBOARD
    }
}

data class TerminalSettings(
    val fontSizeSp: Float = 13f,
    val colorSchemeId: String = TerminalColorScheme.WHITE_ON_BLACK.id,
    val cursorStyleId: String = CursorStyle.BLOCK.id,
    val cursorBlink: Boolean = true,
    val lineWrap: Boolean = true,
    val compactLines: Boolean = false,
    val scrollbackLimit: Int = 2000,
    val shellPath: String = "/system/bin/sh",
    val initialCommand: String = "",
    val termType: String = "xterm-256color",
    val showWelcomeBanner: Boolean = true,
    val showExtraKeys: Boolean = true,
    val hapticFeedback: Boolean = true,
    val backButtonBehaviorId: String = BackButtonBehavior.HIDE_KEYBOARD.id,
    val closeOnExit: Boolean = false,
    val keepScreenOn: Boolean = false,
    val fullscreen: Boolean = false,
) {
    val colorScheme: TerminalColorScheme get() = TerminalColorScheme.fromId(colorSchemeId)
    val cursorStyle: CursorStyle get() = CursorStyle.fromId(cursorStyleId)
    val backButtonBehavior: BackButtonBehavior
        get() = BackButtonBehavior.fromId(backButtonBehaviorId)
}

data class TerminalSpan(
    val text: String,
    val fgColor: Color? = null,
    val bgColor: Color? = null,
    val isBold: Boolean = false,
    val isDim: Boolean = false,
    val isItalic: Boolean = false,
    val isUnderline: Boolean = false,
    val isInverse: Boolean = false,
)

data class TerminalLine(
    val id: Long,
    val spans: List<TerminalSpan>,
) {
    val plainText: String get() = spans.joinToString(separator = "") { it.text }
}

data class TerminalSessionUiState(
    val id: Int,
    val windowNumber: Int,
    val title: String,
    val currentDirectory: String,
    val displayPrompt: String,
    val userLabel: String,
    val lines: List<TerminalLine>,
    val isCommandRunning: Boolean = false,
    val isExited: Boolean = false,
    val exitCode: Int? = null,
    val lastExitCode: Int = 0,
    val lastLinePreview: String = "",
)

data class QuickCommand(
    val label: String,
    val command: String,
    val description: String,
)

sealed interface AppDestination {
    data object Terminal : AppDestination
    data object Preferences : AppDestination
}
