package com.amlabstech.skim

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil3.compose.AsyncImage
import com.amlabstech.skim.data.MIN_REFRESH_INTERVAL_MINUTES
import com.amlabstech.skim.data.SourceEntity

@Composable
fun SourcesScreen(
    sources: List<SourceEntity>,
    sourceIcons: Map<Long, String> = emptyMap(),
    onAddSource: (name: String, url: String, refreshIntervalMinutes: Int) -> Unit,
    onEditSource: (source: SourceEntity, name: String, url: String, refreshIntervalMinutes: Int) -> Unit,
    onDeleteSources: (ids: Set<Long>) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingSource by remember { mutableStateOf<SourceEntity?>(null) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val isSelectionMode = selectedIds.isNotEmpty()

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isSelectionMode) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { selectedIds = emptySet() }) {
                        CloseIcon()
                    }
                    Text(
                        text = "${selectedIds.size} selected",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                }
                IconButton(
                    onClick = {
                        onDeleteSources(selectedIds)
                        selectedIds = emptySet()
                    },
                ) {
                    DeleteIcon(tint = MaterialTheme.colorScheme.error)
                }
            } else {
                Text(
                    text = "Sources",
                    style = MaterialTheme.typography.headlineSmall,
                )
                IconButton(onClick = { showAddDialog = true }) {
                    PlusIcon()
                }
            }
        }

        HorizontalDivider()

        if (sources.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No sources yet",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                items(sources, key = { it.id }) { source ->
                    val isSelected = source.id in selectedIds
                    SourceItem(
                        source = source,
                        iconUrl = sourceIcons[source.id],
                        isSelectionMode = isSelectionMode,
                        isSelected = isSelected,
                        onClick = {
                            if (isSelectionMode) {
                                selectedIds = if (isSelected) {
                                    selectedIds - source.id
                                } else {
                                    selectedIds + source.id
                                }
                            } else {
                                editingSource = source
                            }
                        },
                        onLongClick = {
                            selectedIds = if (isSelected) {
                                selectedIds - source.id
                            } else {
                                selectedIds + source.id
                            }
                        },
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        SourceFormDialog(
            title = "Add Source",
            confirmLabel = "Add",
            onDismiss = { showAddDialog = false },
            onConfirm = { name, url, refreshIntervalMinutes ->
                onAddSource(name, url, refreshIntervalMinutes)
                showAddDialog = false
            },
        )
    }

    editingSource?.let { source ->
        SourceFormDialog(
            title = "Edit Source",
            confirmLabel = "Save",
            initialName = source.name,
            initialUrl = source.url,
            initialRefreshIntervalMinutes = source.refreshIntervalMinutes,
            onDismiss = { editingSource = null },
            onConfirm = { name, url, refreshIntervalMinutes ->
                onEditSource(source, name, url, refreshIntervalMinutes)
                editingSource = null
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SourceItem(
    source: SourceEntity,
    iconUrl: String?,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                else Color.Transparent,
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .aspectRatio(1f, matchHeightConstraintsFirst = true)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            SourceItemIcon(tint = MaterialTheme.colorScheme.onSecondaryContainer)
            if (!iconUrl.isNullOrBlank()) {
                AsyncImage(
                    model = iconUrl,
                    contentDescription = source.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = source.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = MaterialTheme.typography.titleMedium.fontSize * 1.25f,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    RefreshIntervalIcon(tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "${source.refreshIntervalMinutes.coerceAtLeast(MIN_REFRESH_INTERVAL_MINUTES)} min",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            Text(
                text = source.url,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (isSelectionMode) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onClick() },
            )
        }
    }
}

@Composable
private fun SourceFormDialog(
    title: String,
    confirmLabel: String,
    initialName: String = "",
    initialUrl: String = "",
    initialRefreshIntervalMinutes: Int = 30,
    onDismiss: () -> Unit,
    onConfirm: (name: String, url: String, refreshIntervalMinutes: Int) -> Unit,
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var url by remember(initialUrl) { mutableStateOf(initialUrl) }
    var refreshIntervalInput by remember(initialRefreshIntervalMinutes) {
        mutableStateOf(initialRefreshIntervalMinutes.coerceAtLeast(MIN_REFRESH_INTERVAL_MINUTES).toString())
    }
    val parsedRefreshInterval = refreshIntervalInput.trim().toIntOrNull()?.takeIf { it >= MIN_REFRESH_INTERVAL_MINUTES }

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
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = refreshIntervalInput,
                    onValueChange = { value ->
                        if (value.all { it.isDigit() }) {
                            refreshIntervalInput = value
                        }
                    },
                    label = { Text("Refresh interval (minutes)") },
                    isError = refreshIntervalInput.isNotEmpty() && parsedRefreshInterval == null,
                    supportingText = { Text("Minimum $MIN_REFRESH_INTERVAL_MINUTES minutes") },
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
                        onClick = {
                            parsedRefreshInterval?.let { interval ->
                                onConfirm(name.trim(), url.trim(), interval)
                            }
                        },
                        enabled = name.isNotBlank() && url.isNotBlank() && parsedRefreshInterval != null,
                    ) {
                        Text(confirmLabel)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlusIcon(tint: Color = LocalContentColor.current) {
    Canvas(modifier = Modifier.size(24.dp)) {
        val stroke = 2.dp.toPx()
        val half = size.width / 2f
        val inset = size.width * 0.2f
        drawLine(tint, Offset(half, inset), Offset(half, size.height - inset), stroke, StrokeCap.Round)
        drawLine(tint, Offset(inset, half), Offset(size.width - inset, half), stroke, StrokeCap.Round)
    }
}

@Composable
private fun CloseIcon(tint: Color = LocalContentColor.current) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val stroke = 2.dp.toPx()
        val inset = size.width * 0.22f
        drawLine(tint, Offset(inset, inset), Offset(size.width - inset, size.height - inset), stroke, StrokeCap.Round)
        drawLine(tint, Offset(size.width - inset, inset), Offset(inset, size.height - inset), stroke, StrokeCap.Round)
    }
}

@Composable
private fun DeleteIcon(tint: Color = LocalContentColor.current) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val stroke = 2.dp.toPx()
        val w = size.width
        val h = size.height
        drawLine(tint, Offset(w * 0.2f, h * 0.26f), Offset(w * 0.8f, h * 0.26f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.38f, h * 0.16f), Offset(w * 0.62f, h * 0.16f), stroke, StrokeCap.Round)
        drawRect(tint, Offset(w * 0.28f, h * 0.26f), Size(w * 0.44f, h * 0.58f), style = Stroke(stroke))
        drawLine(tint, Offset(w * 0.42f, h * 0.4f), Offset(w * 0.42f, h * 0.7f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.58f, h * 0.4f), Offset(w * 0.58f, h * 0.7f), stroke, StrokeCap.Round)
    }
}

@Composable
private fun SourceItemIcon(tint: Color = LocalContentColor.current) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        val w = size.width
        val h = size.height
        drawCircle(tint, radius = w * 0.12f, center = Offset(w * 0.25f, h * 0.75f))
        drawArc(tint, -90f, 90f, false, Offset(w * -0.15f, h * 0.35f), Size(w * 0.8f, h * 0.8f), style = stroke)
        drawArc(tint, -90f, 90f, false, Offset(w * -0.45f, h * 0.1f), Size(w * 1.3f, h * 1.3f), style = stroke)
    }
}

@Composable
private fun RefreshIntervalIcon(tint: Color = LocalContentColor.current) {
    Canvas(modifier = Modifier.size(16.dp)) {
        val strokeWidth = 1.6.dp.toPx()
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        val w = size.width
        val h = size.height
        val inset = w * 0.16f
        val arcSize = w - inset * 2f
        drawArc(
            color = tint,
            startAngle = 30f,
            sweepAngle = 280f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = Size(arcSize, arcSize),
            style = stroke,
        )
        val tip = Offset(w * 0.72f, h * 0.24f)
        drawLine(tint, Offset(w * 0.73f, h * 0.05f), tip, strokeWidth, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.53f, h * 0.25f), tip, strokeWidth, StrokeCap.Round)
    }
}