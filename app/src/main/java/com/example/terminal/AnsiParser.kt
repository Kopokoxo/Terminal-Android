package com.example.terminal

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import com.example.model.TerminalColorScheme
import com.example.model.TerminalLine
import com.example.model.TerminalSpan

/**
 * Stateful VT100/xterm ANSI escape sequence parser supporting:
 * - 16 standard + bright ANSI foreground/background colors
 * - 256-color xterm palette (38;5;n / 48;5;n)
 * - 24-bit TrueColor RGB (38;2;r;g;b / 48;2;r;g;b)
 * - Bold, Dim, Italic, Underline, Inverse/Reverse video, Reset
 * - Carriage return (\r), backspace (\b), tab stops (\t), line erase, clear screen
 */
class AnsiBuffer(
    private val schemeProvider: () -> TerminalColorScheme,
    private val maxScrollback: () -> Int,
) {
    private data class SgrState(
        val fgIndex: Int? = null,
        val bgIndex: Int? = null,
        val fgTrue: Color? = null,
        val bgTrue: Color? = null,
        val bold: Boolean = false,
        val dim: Boolean = false,
        val italic: Boolean = false,
        val underline: Boolean = false,
        val inverse: Boolean = false,
    )

    private data class StoredLine(
        val id: Long,
        val spans: MutableList<TerminalSpan>,
    )

    private var nextLineId = 1L
    private val lines = ArrayDeque<StoredLine>()
    private val currentText = StringBuilder()
    private var currentSpans = mutableListOf<TerminalSpan>()
    private var cursorColumn = 0
    private var sgr = SgrState()

    private enum class ParseMode { NORMAL, ESC, CSI, OSC }
    private var mode = ParseMode.NORMAL
    private val escBuf = StringBuilder()

    private val lock = Any()

    fun clear() = synchronized(lock) {
        lines.clear()
        currentText.setLength(0)
        currentSpans.clear()
        cursorColumn = 0
        sgr = SgrState()
        mode = ParseMode.NORMAL
        escBuf.setLength(0)
    }

    fun appendStyledLine(spans: List<TerminalSpan>) = synchronized(lock) {
        flushCurrentSpan()
        if (currentSpans.isNotEmpty()) {
            lines.addLast(StoredLine(id = nextLineId++, spans = currentSpans))
            currentSpans = mutableListOf()
            cursorColumn = 0
        }
        lines.addLast(StoredLine(id = nextLineId++, spans = spans.toMutableList()))
        trimScrollback()
    }

    fun appendPlainLine(text: String, color: Color? = null, bold: Boolean = false) {
        appendStyledLine(listOf(TerminalSpan(text = text, fgColor = color, isBold = bold)))
    }

    fun appendRaw(input: String) = synchronized(lock) {
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            when (mode) {
                ParseMode.NORMAL -> handleNormalChar(ch)
                ParseMode.ESC -> {
                    when (ch) {
                        '[' -> {
                            mode = ParseMode.CSI
                            escBuf.setLength(0)
                        }
                        ']' -> {
                            mode = ParseMode.OSC
                            escBuf.setLength(0)
                        }
                        'c' -> {
                            // RIS: full reset
                            clear()
                        }
                        else -> {
                            mode = ParseMode.NORMAL
                        }
                    }
                }
                ParseMode.CSI -> {
                    if (ch in '\u0040'..'\u007E') {
                        handleCsi(escBuf.toString(), ch)
                        mode = ParseMode.NORMAL
                        escBuf.setLength(0)
                    } else {
                        escBuf.append(ch)
                        if (escBuf.length > 64) {
                            mode = ParseMode.NORMAL
                            escBuf.setLength(0)
                        }
                    }
                }
                ParseMode.OSC -> {
                    if (ch == '\u0007' || (ch == '\\' && escBuf.endsWith('\u001B'))) {
                        mode = ParseMode.NORMAL
                        escBuf.setLength(0)
                    } else {
                        escBuf.append(ch)
                        if (escBuf.length > 256) {
                            mode = ParseMode.NORMAL
                            escBuf.setLength(0)
                        }
                    }
                }
            }
            i++
        }
    }

    private fun handleNormalChar(ch: Char) {
        when (ch) {
            '\u001B' -> mode = ParseMode.ESC
            '\n' -> {
                flushCurrentSpan()
                lines.addLast(StoredLine(id = nextLineId++, spans = currentSpans))
                currentSpans = mutableListOf()
                cursorColumn = 0
                trimScrollback()
            }
            '\r' -> {
                // Reset current line to support progress bars & CRLF
                currentText.setLength(0)
                currentSpans.clear()
                cursorColumn = 0
            }
            '\b' -> {
                if (currentText.isNotEmpty()) {
                    currentText.deleteCharAt(currentText.length - 1)
                    if (cursorColumn > 0) cursorColumn--
                } else if (currentSpans.isNotEmpty()) {
                    val last = currentSpans.removeAt(currentSpans.lastIndex)
                    if (last.text.length > 1) {
                        currentSpans.add(last.copy(text = last.text.dropLast(1)))
                    }
                    if (cursorColumn > 0) cursorColumn--
                }
            }
            '\t' -> {
                val spaces = 8 - (cursorColumn % 8)
                repeat(spaces) {
                    currentText.append(' ')
                    cursorColumn++
                }
            }
            '\u0007' -> { /* BEL ignored silently */ }
            else -> {
                if (ch >= ' ' || ch == '\u00A0') {
                    currentText.append(ch)
                    cursorColumn++
                }
            }
        }
    }

    private fun handleCsi(params: String, finalChar: Char) {
        when (finalChar) {
            'm' -> applySgr(params)
            'J' -> {
                val n = params.trim().toIntOrNull() ?: 0
                if (n == 2 || n == 3) {
                    lines.clear()
                    currentText.setLength(0)
                    currentSpans.clear()
                    cursorColumn = 0
                }
            }
            'K' -> {
                val n = params.trim().toIntOrNull() ?: 0
                if (n == 2) {
                    currentText.setLength(0)
                    currentSpans.clear()
                    cursorColumn = 0
                }
            }
            'H', 'f' -> {
                // If top-left home sequence after clear, keep current buffer clean
            }
            'C' -> {
                val count = params.trim().toIntOrNull()?.coerceIn(1, 40) ?: 1
                repeat(count) {
                    currentText.append(' ')
                    cursorColumn++
                }
            }
            else -> { /* ignore unsupported CSI sequences cleanly */ }
        }
    }

    private fun applySgr(params: String) {
        flushCurrentSpan()
        if (params.isEmpty()) {
            sgr = SgrState()
            return
        }
        val codes = params.split(';').map { it.toIntOrNull() ?: 0 }
        var i = 0
        while (i < codes.size) {
            when (val code = codes[i]) {
                0 -> sgr = SgrState()
                1 -> sgr = sgr.copy(bold = true)
                2 -> sgr = sgr.copy(dim = true)
                3 -> sgr = sgr.copy(italic = true)
                4 -> sgr = sgr.copy(underline = true)
                7 -> sgr = sgr.copy(inverse = true)
                22 -> sgr = sgr.copy(bold = false, dim = false)
                23 -> sgr = sgr.copy(italic = false)
                24 -> sgr = sgr.copy(underline = false)
                27 -> sgr = sgr.copy(inverse = false)
                in 30..37 -> sgr = sgr.copy(fgIndex = code - 30, fgTrue = null)
                39 -> sgr = sgr.copy(fgIndex = null, fgTrue = null)
                in 40..47 -> sgr = sgr.copy(bgIndex = code - 40, bgTrue = null)
                49 -> sgr = sgr.copy(bgIndex = null, bgTrue = null)
                in 90..97 -> sgr = sgr.copy(fgIndex = (code - 90) + 8, fgTrue = null)
                in 100..107 -> sgr = sgr.copy(bgIndex = (code - 100) + 8, bgTrue = null)
                38 -> {
                    if (i + 2 < codes.size && codes[i + 1] == 5) {
                        sgr = sgr.copy(fgTrue = xterm256ToColor(codes[i + 2]), fgIndex = null)
                        i += 2
                    } else if (i + 4 < codes.size && codes[i + 1] == 2) {
                        sgr = sgr.copy(
                            fgTrue = Color(
                                red = codes[i + 2].coerceIn(0, 255),
                                green = codes[i + 3].coerceIn(0, 255),
                                blue = codes[i + 4].coerceIn(0, 255),
                            ),
                            fgIndex = null,
                        )
                        i += 4
                    }
                }
                48 -> {
                    if (i + 2 < codes.size && codes[i + 1] == 5) {
                        sgr = sgr.copy(bgTrue = xterm256ToColor(codes[i + 2]), bgIndex = null)
                        i += 2
                    } else if (i + 4 < codes.size && codes[i + 1] == 2) {
                        sgr = sgr.copy(
                            bgTrue = Color(
                                red = codes[i + 2].coerceIn(0, 255),
                                green = codes[i + 3].coerceIn(0, 255),
                                blue = codes[i + 4].coerceIn(0, 255),
                            ),
                            bgIndex = null,
                        )
                        i += 4
                    }
                }
            }
            i++
        }
    }

    private fun flushCurrentSpan() {
        if (currentText.isEmpty()) return
        val scheme = schemeProvider()
        val fg = sgr.fgTrue ?: sgr.fgIndex?.let { idx ->
            val adjustedIdx = if (sgr.bold && idx in 0..7) idx + 8 else idx
            scheme.ansiColors.getOrNull(adjustedIdx)
        }
        val bg = sgr.bgTrue ?: sgr.bgIndex?.let { idx ->
            scheme.ansiColors.getOrNull(idx)
        }
        currentSpans.add(
            TerminalSpan(
                text = currentText.toString(),
                fgColor = fg,
                bgColor = bg,
                isBold = sgr.bold,
                isDim = sgr.dim,
                isItalic = sgr.italic,
                isUnderline = sgr.underline,
                isInverse = sgr.inverse,
            )
        )
        currentText.setLength(0)
    }

    private fun trimScrollback() {
        val limit = maxScrollback().coerceIn(200, 10000)
        while (lines.size > limit) {
            lines.removeFirst()
        }
    }

    fun snapshot(): List<TerminalLine> = synchronized(lock) {
        val result = ArrayList<TerminalLine>(lines.size + 1)
        lines.forEach { stored ->
            result.add(TerminalLine(id = stored.id, spans = stored.spans.toList()))
        }
        // Include incomplete in-progress line if non-empty
        if (currentText.isNotEmpty() || currentSpans.isNotEmpty()) {
            val pending = currentSpans.toMutableList()
            if (currentText.isNotEmpty()) {
                val scheme = schemeProvider()
                val fg = sgr.fgTrue ?: sgr.fgIndex?.let { idx ->
                    val adjusted = if (sgr.bold && idx in 0..7) idx + 8 else idx
                    scheme.ansiColors.getOrNull(adjusted)
                }
                val bg = sgr.bgTrue ?: sgr.bgIndex?.let { idx -> scheme.ansiColors.getOrNull(idx) }
                pending.add(
                    TerminalSpan(
                        text = currentText.toString(),
                        fgColor = fg,
                        bgColor = bg,
                        isBold = sgr.bold,
                        isDim = sgr.dim,
                        isItalic = sgr.italic,
                        isUnderline = sgr.underline,
                        isInverse = sgr.inverse,
                    )
                )
            }
            result.add(TerminalLine(id = Long.MAX_VALUE, spans = pending))
        }
        result
    }

    fun snapshotWithStableIds(): List<TerminalLine> = snapshot()

    private fun xterm256ToColor(code: Int): Color {
        val c = code.coerceIn(0, 255)
        val scheme = schemeProvider()
        return when {
            c < 16 -> scheme.ansiColors[c]
            c < 232 -> {
                val idx = c - 16
                val r = (idx / 36)
                val g = (idx % 36) / 6
                val b = idx % 6
                fun comp(v: Int): Int = if (v == 0) 0 else 55 + v * 40
                Color(red = comp(r), green = comp(g), blue = comp(b))
            }
            else -> {
                val gray = 8 + (c - 232) * 10
                Color(red = gray, green = gray, blue = gray)
            }
        }
    }
}

fun TerminalLine.toAnnotatedString(
    scheme: TerminalColorScheme,
    searchQuery: String = "",
    isActiveMatchLine: Boolean = false,
): AnnotatedString = buildAnnotatedString {
    spans.forEach { span ->
        val start = length
        append(span.text)
        val end = length
        if (start < end) {
            val resolvedFg = when {
                span.isInverse -> span.bgColor ?: scheme.background
                else -> span.fgColor ?: scheme.foreground
            }.let { if (span.isDim) it.copy(alpha = 0.65f) else it }

            val resolvedBg = when {
                span.isInverse -> span.fgColor ?: scheme.foreground
                else -> span.bgColor
            }

            addStyle(
                style = SpanStyle(
                    color = resolvedFg,
                    background = resolvedBg ?: Color.Unspecified,
                    fontWeight = if (span.isBold) FontWeight.Bold else FontWeight.Normal,
                    fontStyle = if (span.isItalic) FontStyle.Italic else FontStyle.Normal,
                    textDecoration = if (span.isUnderline) TextDecoration.Underline else TextDecoration.None,
                ),
                start = start,
                end = end,
            )
        }
    }

    if (searchQuery.isNotBlank()) {
        val full = toString()
        var index = full.indexOf(searchQuery, ignoreCase = true)
        val highlightBg = if (isActiveMatchLine) Color(0xFFFFB454) else Color(0xFF6B531F)
        val highlightFg = if (isActiveMatchLine) Color(0xFF000000) else Color(0xFFFFFFFF)
        while (index >= 0) {
            addStyle(
                style = SpanStyle(background = highlightBg, color = highlightFg, fontWeight = FontWeight.Bold),
                start = index,
                end = (index + searchQuery.length).coerceAtMost(full.length),
            )
            index = full.indexOf(searchQuery, startIndex = index + searchQuery.length, ignoreCase = true)
        }
    }
}
