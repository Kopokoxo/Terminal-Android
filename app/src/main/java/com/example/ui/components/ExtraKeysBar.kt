package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.TerminalColorScheme
import com.example.ui.theme.AmberArmed
import com.example.ui.theme.AmberArmedContainer
import com.example.ui.theme.JetBrainsMonoFontFamily

data class ExtraKeySpec(
    val id: String,
    val label: String,
    val isModifier: Boolean = false,
    val isArmed: Boolean = false,
    val isDanger: Boolean = false,
    val action: () -> Unit,
)

@Composable
fun ExtraKeysBar(
    scheme: TerminalColorScheme,
    ctrlArmed: Boolean,
    altArmed: Boolean,
    hapticEnabled: Boolean,
    onEsc: () -> Unit,
    onTab: () -> Unit,
    onToggleCtrl: () -> Unit,
    onToggleAlt: () -> Unit,
    onHistoryUp: () -> Unit,
    onHistoryDown: () -> Unit,
    onCursorLeft: () -> Unit,
    onCursorRight: () -> Unit,
    onCursorHome: () -> Unit,
    onCursorEnd: () -> Unit,
    onCtrlC: () -> Unit,
    onCtrlD: () -> Unit,
    onCtrlL: () -> Unit,
    onInsertText: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val keys = listOf(
        ExtraKeySpec("esc", "ESC", action = onEsc),
        ExtraKeySpec("tab", "TAB", action = onTab),
        ExtraKeySpec("ctrl", "CTRL", isModifier = true, isArmed = ctrlArmed, action = onToggleCtrl),
        ExtraKeySpec("alt", "ALT", isModifier = true, isArmed = altArmed, action = onToggleAlt),
        ExtraKeySpec("dash", "-", action = { onInsertText("-") }),
        ExtraKeySpec("slash", "/", action = { onInsertText("/") }),
        ExtraKeySpec("pipe", "|", action = { onInsertText("|") }),
        ExtraKeySpec("tilde", "~", action = { onInsertText("~") }),
        ExtraKeySpec("up", "↑", action = onHistoryUp),
        ExtraKeySpec("down", "↓", action = onHistoryDown),
        ExtraKeySpec("left", "←", action = onCursorLeft),
        ExtraKeySpec("right", "→", action = onCursorRight),
        ExtraKeySpec("ctrl_c", "^C", isDanger = true, action = onCtrlC),
        ExtraKeySpec("ctrl_d", "^D", action = onCtrlD),
        ExtraKeySpec("ctrl_l", "^L", action = onCtrlL),
        ExtraKeySpec("home", "HOME", action = onCursorHome),
        ExtraKeySpec("end", "END", action = onCursorEnd),
        ExtraKeySpec("gt", ">", action = { onInsertText(">") }),
        ExtraKeySpec("lt", "<", action = { onInsertText("<") }),
        ExtraKeySpec("dollar", "$", action = { onInsertText("$") }),
        ExtraKeySpec("star", "*", action = { onInsertText("*") }),
        ExtraKeySpec("amp", "&", action = { onInsertText("&") }),
        ExtraKeySpec("quote", "\"", action = { onInsertText("\"") }),
        ExtraKeySpec("dot", ".", action = { onInsertText(".") }),
        ExtraKeySpec("underscore", "_", action = { onInsertText("_") }),
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(scheme.chromeBackground),
    ) {
        HorizontalDivider(thickness = 1.dp, color = scheme.chromeBorder)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            keys.forEach { key ->
                val bgColor = when {
                    key.isArmed -> AmberArmedContainer
                    key.isDanger -> scheme.ansiColors.getOrElse(1) { scheme.foreground }.copy(alpha = 0.16f)
                    else -> scheme.chromeSurface
                }
                val borderColor = when {
                    key.isArmed -> AmberArmed
                    key.isDanger -> scheme.ansiColors.getOrElse(1) { scheme.foreground }.copy(alpha = 0.45f)
                    else -> scheme.chromeBorder
                }
                val textColor = when {
                    key.isArmed -> AmberArmed
                    key.isDanger -> scheme.ansiColors.getOrElse(9) { scheme.foreground }
                    key.isModifier -> scheme.promptUser
                    else -> scheme.foreground
                }

                // Touch target is 48.dp high (outer clickable container), visual keycap is 36.dp sleek inside
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .widthIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            if (hapticEnabled) {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            }
                            key.action()
                        }
                        .padding(horizontal = 2.dp, vertical = 6.dp)
                        .testTag("key_${key.id}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .widthIn(min = 42.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(bgColor)
                            .border(1.dp, borderColor, RoundedCornerShape(7.dp))
                            .padding(horizontal = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = key.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = if (key.isArmed || key.isModifier || key.isDanger) {
                                    FontWeight.Bold
                                } else {
                                    FontWeight.Medium
                                },
                                fontSize = if (key.label.length >= 4) 10.sp else 12.sp,
                            ),
                            color = textColor,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
