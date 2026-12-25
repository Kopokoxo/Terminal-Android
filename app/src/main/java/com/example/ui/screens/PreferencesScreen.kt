package com.example.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.BackButtonBehavior
import com.example.model.CursorStyle
import com.example.model.TerminalColorScheme
import com.example.model.TerminalSettings
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreferencesScreen(
    settings: TerminalSettings,
    onUpdateSettings: ((TerminalSettings) -> TerminalSettings) -> Unit,
    onResetDefaults: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    var shellPathDraft by remember(settings.shellPath) { mutableStateOf(settings.shellPath) }
    var initialCmdDraft by remember(settings.initialCommand) { mutableStateOf(settings.initialCommand) }
    var termTypeDraft by remember(settings.termType) { mutableStateOf(settings.termType) }

    val activeScheme = settings.colorScheme

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                modifier = Modifier.statusBarsPadding(),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("prefs_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
                title = {
                    Text(
                        text = stringResource(R.string.prefs_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                actions = {
                    IconButton(
                        onClick = onResetDefaults,
                        modifier = Modifier.testTag("prefs_reset_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RestartAlt,
                            contentDescription = stringResource(R.string.action_reset_defaults),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Spacer(modifier = Modifier.height(4.dp)) }

            // Live Preview Card
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(activeScheme.background)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                ) {
                    Text(
                        text = stringResource(R.string.prefs_preview_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = activeScheme.foreground.copy(alpha = 0.6f),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val sampleText = buildAnnotatedString {
                        withStyle(SpanStyle(color = activeScheme.promptUser, fontWeight = FontWeight.Bold)) {
                            append("u0_a128")
                        }
                        withStyle(SpanStyle(color = activeScheme.foreground)) { append(":") }
                        withStyle(SpanStyle(color = activeScheme.promptPath, fontWeight = FontWeight.Bold)) {
                            append("~/home $ ")
                        }
                        withStyle(SpanStyle(color = activeScheme.foreground)) {
                            append("ls -la\n")
                        }
                        withStyle(SpanStyle(color = activeScheme.ansiColors.getOrElse(4) { activeScheme.promptPath }, fontWeight = FontWeight.Bold)) {
                            append("drwxr-xr-x  scripts/\n")
                        }
                        withStyle(SpanStyle(color = activeScheme.ansiColors.getOrElse(2) { activeScheme.promptUser })) {
                            append("-rwxr--r--  run.sh  ")
                        }
                        withStyle(SpanStyle(color = activeScheme.ansiColors.getOrElse(3) { activeScheme.foreground })) {
                            append("notes.txt\n")
                        }
                        withStyle(SpanStyle(color = activeScheme.promptUser, fontWeight = FontWeight.Bold)) {
                            append("u0_a128")
                        }
                        withStyle(SpanStyle(color = activeScheme.foreground)) { append(":") }
                        withStyle(SpanStyle(color = activeScheme.promptPath, fontWeight = FontWeight.Bold)) {
                            append("~/home $ ")
                        }
                        withStyle(SpanStyle(color = activeScheme.cursorColor)) {
                            append(settings.cursorStyle.glyph)
                        }
                    }
                    Text(
                        text = sampleText,
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = settings.fontSizeSp.sp,
                            lineHeight = (settings.fontSizeSp * if (settings.compactLines) 1.24f else 1.42f).sp,
                        ),
                    )
                }
            }

            // DISPLAY SECTION
            item { SectionHeader(stringResource(R.string.prefs_section_display)) }

            item {
                SettingsCard {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.prefs_font_size),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = "${settings.fontSizeSp.roundToInt()} sp",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Slider(
                            value = settings.fontSizeSp,
                            onValueChange = { value ->
                                onUpdateSettings { it.copy(fontSizeSp = value) }
                            },
                            valueRange = 8f..24f,
                            steps = 15,
                            modifier = Modifier.testTag("font_size_slider"),
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = stringResource(R.string.prefs_color_scheme),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            TerminalColorScheme.entries.forEach { scheme ->
                                val selected = scheme.id == settings.colorSchemeId
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                            else MaterialTheme.colorScheme.surfaceContainerLow
                                        )
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outlineVariant,
                                            shape = RoundedCornerShape(10.dp),
                                        )
                                        .clickable {
                                            onUpdateSettings { it.copy(colorSchemeId = scheme.id) }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                        .testTag("scheme_${scheme.id}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    // Swatch preview
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(scheme.background)
                                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(7.dp)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = ">_",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = scheme.promptUser,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = scheme.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        listOf(1, 2, 3, 4).forEach { idx ->
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(scheme.ansiColors[idx]),
                                            )
                                        }
                                    }
                                    if (selected) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = stringResource(R.string.prefs_cursor_style),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CursorStyle.entries.forEach { style ->
                                FilterChip(
                                    selected = settings.cursorStyleId == style.id,
                                    onClick = {
                                        onUpdateSettings { it.copy(cursorStyleId = style.id) }
                                    },
                                    label = { Text("${style.glyph} ${style.label}") },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SwitchRow(
                        title = stringResource(R.string.prefs_cursor_blink),
                        checked = settings.cursorBlink,
                        onCheckedChange = { checked -> onUpdateSettings { it.copy(cursorBlink = checked) } },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SwitchRow(
                        title = stringResource(R.string.prefs_line_wrap),
                        subtitle = "Aktifkan untuk membungkus teks panjang; matikan untuk gulir horizontal",
                        checked = settings.lineWrap,
                        onCheckedChange = { checked -> onUpdateSettings { it.copy(lineWrap = checked) } },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SwitchRow(
                        title = stringResource(R.string.prefs_compact_lines),
                        checked = settings.compactLines,
                        onCheckedChange = { checked -> onUpdateSettings { it.copy(compactLines = checked) } },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = stringResource(R.string.prefs_scrollback),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(500, 1000, 2000, 5000).forEach { limit ->
                                FilterChip(
                                    selected = settings.scrollbackLimit == limit,
                                    onClick = {
                                        onUpdateSettings { it.copy(scrollbackLimit = limit) }
                                    },
                                    label = { Text("$limit baris") },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }
                    }
                }
            }

            // SHELL SECTION
            item { SectionHeader(stringResource(R.string.prefs_section_shell)) }

            item {
                SettingsCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedTextField(
                            value = shellPathDraft,
                            onValueChange = {
                                shellPathDraft = it
                                onUpdateSettings { s -> s.copy(shellPath = it) }
                            },
                            label = { Text(stringResource(R.string.prefs_shell_path)) },
                            singleLine = true,
                            textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 13.sp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = termTypeDraft,
                            onValueChange = {
                                termTypeDraft = it
                                onUpdateSettings { s -> s.copy(termType = it) }
                            },
                            label = { Text(stringResource(R.string.prefs_term_type)) },
                            singleLine = true,
                            textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 13.sp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = initialCmdDraft,
                            onValueChange = {
                                initialCmdDraft = it
                                onUpdateSettings { s -> s.copy(initialCommand = it) }
                            },
                            label = { Text(stringResource(R.string.prefs_initial_cmd)) },
                            supportingText = { Text(stringResource(R.string.prefs_initial_cmd_hint)) },
                            singleLine = true,
                            textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 13.sp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SwitchRow(
                        title = stringResource(R.string.prefs_show_banner),
                        checked = settings.showWelcomeBanner,
                        onCheckedChange = { checked -> onUpdateSettings { it.copy(showWelcomeBanner = checked) } },
                    )
                }
            }

            // INPUT SECTION
            item { SectionHeader(stringResource(R.string.prefs_section_input)) }

            item {
                SettingsCard {
                    SwitchRow(
                        title = stringResource(R.string.prefs_show_extra_keys),
                        subtitle = "Bar pintas ESC, TAB, CTRL, ALT, panah, dan simbol",
                        checked = settings.showExtraKeys,
                        onCheckedChange = { checked -> onUpdateSettings { it.copy(showExtraKeys = checked) } },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SwitchRow(
                        title = stringResource(R.string.prefs_haptic_keys),
                        checked = settings.hapticFeedback,
                        onCheckedChange = { checked -> onUpdateSettings { it.copy(hapticFeedback = checked) } },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = stringResource(R.string.prefs_back_behavior),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            BackButtonBehavior.entries.forEach { behavior ->
                                val selected = settings.backButtonBehaviorId == behavior.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            onUpdateSettings { it.copy(backButtonBehaviorId = behavior.id) }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = behavior.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SwitchRow(
                        title = stringResource(R.string.prefs_close_on_exit),
                        subtitle = "Otomatis tutup jendela sekunder saat perintah exit dijalankan",
                        checked = settings.closeOnExit,
                        onCheckedChange = { checked -> onUpdateSettings { it.copy(closeOnExit = checked) } },
                    )
                }
            }

            // SYSTEM SECTION
            item { SectionHeader(stringResource(R.string.prefs_section_system)) }

            item {
                SettingsCard {
                    SwitchRow(
                        title = stringResource(R.string.prefs_keep_screen_on),
                        checked = settings.keepScreenOn,
                        onCheckedChange = { checked -> onUpdateSettings { it.copy(keepScreenOn = checked) } },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SwitchRow(
                        title = stringResource(R.string.prefs_fullscreen),
                        subtitle = "Sembunyikan bilah status sistem saat menggunakan terminal",
                        checked = settings.fullscreen,
                        onCheckedChange = { checked -> onUpdateSettings { it.copy(fullscreen = checked) } },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = stringResource(R.string.prefs_about),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "JackTerm v1.0 • Klon Emulator Terminal bergaya Jackpal\nAndroid ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) • ${Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
        ),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 6.dp),
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
    ) {
        content()
    }
}

@Composable
private fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}
