package com.amlabstech.skim

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.amlabstech.skim.data.AppSettings
import com.amlabstech.skim.data.AppTheme
import com.amlabstech.skim.data.OpenLinksIn
import com.amlabstech.skim.data.ZoomType

private enum class ActiveSettingsDialog {
    RefreshInterval,
    OpenLinksIn,
    Theme,
    ZoomType,
    About,
}

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onNotifyNewArticlesChange: (Boolean) -> Unit,
    onRefreshIntervalChange: (Int) -> Unit,
    onOpenLinksInChange: (OpenLinksIn) -> Unit,
    onThemeChange: (AppTheme) -> Unit,
    onZoomTypeChange: (ZoomType) -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeDialog by remember { mutableStateOf<ActiveSettingsDialog?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineSmall,
            )
        }

        HorizontalDivider()

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNotifyNewArticlesChange(!settings.notifyNewArticles) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Notify about new articles",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = settings.notifyNewArticles,
                        onCheckedChange = onNotifyNewArticlesChange,
                    )
                }
            }
            item {
                SettingsRow(
                    title = "Refresh interval",
                    subtitle = "${settings.refreshIntervalMinutes} minutes",
                    onClick = { activeDialog = ActiveSettingsDialog.RefreshInterval },
                )
            }
            item {
                SettingsRow(
                    title = "Open links in",
                    subtitle = settings.openLinksIn.label,
                    onClick = { activeDialog = ActiveSettingsDialog.OpenLinksIn },
                )
            }
            item {
                SettingsRow(
                    title = "Theme",
                    subtitle = settings.theme.label,
                    onClick = { activeDialog = ActiveSettingsDialog.Theme },
                )
            }
            item {
                SettingsRow(
                    title = "Zoom type",
                    subtitle = settings.zoomType.label,
                    onClick = { activeDialog = ActiveSettingsDialog.ZoomType },
                )
            }
            item {
                SettingsRow(
                    title = "About",
                    subtitle = "App information",
                    onClick = { activeDialog = ActiveSettingsDialog.About },
                )
            }
        }
    }

    when (activeDialog) {
        ActiveSettingsDialog.RefreshInterval -> IntSettingDialog(
            title = "Refresh interval",
            label = "Minutes",
            initialValue = settings.refreshIntervalMinutes,
            onDismiss = { activeDialog = null },
            onSave = {
                onRefreshIntervalChange(it)
                activeDialog = null
            },
        )
        ActiveSettingsDialog.OpenLinksIn -> OptionPickerDialog(
            title = "Open links in",
            options = OpenLinksIn.entries,
            selectedOption = settings.openLinksIn,
            labelOf = { it.label },
            onDismiss = { activeDialog = null },
            onSelect = {
                onOpenLinksInChange(it)
                activeDialog = null
            },
        )
        ActiveSettingsDialog.Theme -> OptionPickerDialog(
            title = "Theme",
            options = AppTheme.entries,
            selectedOption = settings.theme,
            labelOf = { it.label },
            onDismiss = { activeDialog = null },
            onSelect = {
                onThemeChange(it)
                activeDialog = null
            },
        )
        ActiveSettingsDialog.ZoomType -> OptionPickerDialog(
            title = "Zoom type",
            options = ZoomType.entries,
            selectedOption = settings.zoomType,
            labelOf = { it.label },
            footerNote = "Note: Viewport zoom doesn't always work on websites that disable zooming.",
            onDismiss = { activeDialog = null },
            onSelect = {
                onZoomTypeChange(it)
                activeDialog = null
            },
        )
        ActiveSettingsDialog.About -> AboutDialog(onDismiss = { activeDialog = null })
        null -> Unit
    }
}

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun IntSettingDialog(
    title: String,
    label: String,
    initialValue: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit,
) {
    var input by remember(initialValue) { mutableStateOf(initialValue.toString()) }
    val parsed = input.trim().toIntOrNull()?.takeIf { it > 0 }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = input,
                    onValueChange = { value ->
                        if (value.all { it.isDigit() }) {
                            input = value
                        }
                    },
                    label = { Text(label) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { parsed?.let(onSave) },
                        enabled = parsed != null,
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> OptionPickerDialog(
    title: String,
    options: List<T>,
    selectedOption: T,
    labelOf: (T) -> String,
    footerNote: String? = null,
    onDismiss: () -> Unit,
    onSelect: (T) -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                )
                Spacer(modifier = Modifier.height(12.dp))
                options.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(option) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = option == selectedOption,
                            onClick = { onSelect(option) },
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = labelOf(option),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
                if (footerNote != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = footerNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
            ) {
                Text(
                    text = "About Skim",
                    style = MaterialTheme.typography.headlineSmall,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Skim",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.alignByBaseline(),
                    )
                    Text(
                        text = "Version 0.1",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.alignByBaseline(),
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "A simple RSS reader for Android & iOS.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(modifier = Modifier.height(8.dp))
                LinkText("github.com/AMLabsTech/Skim" to "https://github.com/AMLabsTech/Skim")
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Licenses",
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(modifier = Modifier.height(4.dp))
                LinkText(
                    "Skim (GPLv3)" to "https://github.com/AMLabsTech/Skim/blob/master/LICENSE",
                    "Source" to "https://github.com/AMLabsTech/Skim",
                )
                Spacer(modifier = Modifier.height(4.dp))
                LinkText(
                    "RSS Parser (Apache 2.0)" to "https://github.com/prof18/RSS-Parser/blob/master/LICENSE",
                    "Source" to "https://github.com/prof18/RSS-Parser",
                )
                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

@Composable
private fun LinkText(vararg links: Pair<String, String>) {
    val linkColor = MaterialTheme.colorScheme.primary
    Text(
        text = buildAnnotatedString {
            links.forEachIndexed { index, (label, url) ->
                if (index > 0) append("  ·  ")
                withLink(
                    LinkAnnotation.Url(
                        url = url,
                        styles = TextLinkStyles(
                            style = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline),
                        ),
                    ),
                ) {
                    append(label)
                }
            }
        },
        style = MaterialTheme.typography.bodyMedium,
    )
}