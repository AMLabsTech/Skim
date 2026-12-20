package com.amlabstech.skim

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil3.compose.AsyncImage
import com.amlabstech.skim.data.FeedItem
import com.amlabstech.skim.data.SourceEntity
import com.amlabstech.skim.data.formatRelativeTimestamp
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    items: List<FeedItem>,
    sources: List<SourceEntity>,
    selectedSourceId: Long?,
    isRefreshing: Boolean,
    onSelectSourceFilter: (Long?) -> Unit,
    onRefresh: () -> Unit,
    onItemClick: (FeedItem) -> Unit,
    onItemSwipe: (FeedItem) -> Unit,
    onMarkRead: (ids: Set<Long>, read: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Feed",
    emptyText: String = "No feed items yet",
) {
    var showFilterDialog by remember { mutableStateOf(false) }
    var showSelectionMenu by remember { mutableStateOf(false) }
    var selectedIds by remember(title) { mutableStateOf<Set<Long>>(emptySet()) }

    val filteredItems = remember(items, selectedSourceId) {
        if (selectedSourceId == null) items else items.filter { it.sourceId == selectedSourceId }
    }
    val listState = rememberLazyListState()
    val topItemId = filteredItems.firstOrNull()?.id
    var previousFilterId by remember { mutableStateOf(selectedSourceId) }
    var previousTopItemId by remember { mutableStateOf<Long?>(null) }
    var wasRefreshing by remember { mutableStateOf(isRefreshing) }

    LaunchedEffect(selectedSourceId, topItemId, isRefreshing) {
        val filterChanged = selectedSourceId != previousFilterId
        val refreshFinished = wasRefreshing && !isRefreshing
        val newTopArrived = previousTopItemId != null && topItemId != null && topItemId != previousTopItemId

        if ((filterChanged || refreshFinished || newTopArrived) && filteredItems.isNotEmpty()) {
            listState.scrollToItem(0)
        }

        previousFilterId = selectedSourceId
        previousTopItemId = topItemId
        wasRefreshing = isRefreshing
    }
    val selectedItems = remember(filteredItems, selectedIds) {
        filteredItems.filter { it.id in selectedIds }
    }
    val isSelectionMode = selectedIds.isNotEmpty()
    val allSelected = filteredItems.isNotEmpty() && selectedItems.size == filteredItems.size
    val hasUnreadSelected = selectedItems.any { !it.isRead }
    val hasReadSelected = selectedItems.any { it.isRead }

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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    IconButton(
                        onClick = {
                            showSelectionMenu = false
                            selectedIds = emptySet()
                        },
                    ) {
                        FeedCloseIcon()
                    }
                    Text(
                        text = "${selectedIds.size} selected",
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = allSelected,
                        onCheckedChange = { checked ->
                            selectedIds = if (checked) {
                                filteredItems.map { it.id }.toSet()
                            } else {
                                emptySet()
                            }
                        },
                        modifier = Modifier.semantics {
                            contentDescription = if (allSelected) "Deselect all" else "Select all"
                        },
                    )
                    Box {
                        IconButton(onClick = { showSelectionMenu = true }) {
                            MoreVertIcon()
                        }
                        DropdownMenu(
                            expanded = showSelectionMenu,
                            onDismissRequest = { showSelectionMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Mark as read") },
                                enabled = hasUnreadSelected,
                                onClick = {
                                    showSelectionMenu = false
                                    onMarkRead(selectedIds, true)
                                    selectedIds = emptySet()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Mark as unread") },
                                enabled = hasReadSelected,
                                onClick = {
                                    showSelectionMenu = false
                                    onMarkRead(selectedIds, false)
                                    selectedIds = emptySet()
                                },
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                )
                IconButton(onClick = { showFilterDialog = true }) {
                    FilterIcon(
                        tint = if (selectedSourceId != null) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            LocalContentColor.current
                        },
                    )
                }
            }
        }

        HorizontalDivider()

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            if (filteredItems.isEmpty()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillParentMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = emptyText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(filteredItems, key = { it.id }) { item ->
                        val isSelected = item.id in selectedIds
                        FeedListItem(
                            item = item,
                            isSelectionMode = isSelectionMode,
                            isSelected = isSelected,
                            onClick = {
                                if (isSelectionMode) {
                                    selectedIds = if (isSelected) {
                                        selectedIds - item.id
                                    } else {
                                        selectedIds + item.id
                                    }
                                } else {
                                    onItemClick(item)
                                }
                            },
                            onLongClick = {
                                selectedIds = if (isSelected) {
                                    selectedIds - item.id
                                } else {
                                    selectedIds + item.id
                                }
                            },
                            onSwipe = { onItemSwipe(item) },
                        )
                    }
                }
            }
        }
    }

    if (showFilterDialog) {
        FeedFilterDialog(
            sources = sources,
            selectedSourceId = selectedSourceId,
            onDismiss = { showFilterDialog = false },
            onSelect = { sourceId ->
                onSelectSourceFilter(sourceId)
                showFilterDialog = false
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FeedListItem(
    item: FeedItem,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onSwipe: () -> Unit,
) {
    val latestOnSwipe by rememberUpdatedState(onSwipe)
    val unreadDotColor = MaterialTheme.colorScheme.primary
    val rowBackground = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer
            .copy(alpha = 0.45f)
            .compositeOver(MaterialTheme.colorScheme.background)
    } else {
        MaterialTheme.colorScheme.background
    }
    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    val thresholdPx = with(LocalDensity.current) { 96.dp.toPx() }
    val formattedDate = remember(item.pubDate) {
        formatRelativeTimestamp(item.pubDate).orEmpty()
    }
    val metaStyle = MaterialTheme.typography.titleMedium
    val titleStyle = metaStyle.copy(
        fontSize = metaStyle.fontSize * 1.15f,
        lineHeight = metaStyle.lineHeight * 1.15f,
    )

    Box(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(MaterialTheme.colorScheme.primaryContainer)
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Text(
                text = if (item.isSaved) "Unsave" else "Save",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }

        Row(
            modifier = Modifier
                .pointerInput(isSelectionMode) {
                    if (!isSelectionMode) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                scope.launch {
                                    val released = offsetX.value
                                    offsetX.animateTo(0f)
                                    if (released <= -thresholdPx) latestOnSwipe()
                                }
                            },
                            onDragCancel = { scope.launch { offsetX.animateTo(0f) } },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                scope.launch {
                                    offsetX.snapTo((offsetX.value + dragAmount).coerceIn(-thresholdPx * 1.5f, 0f))
                                }
                            },
                        )
                    }
                }
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .fillMaxWidth()
                .background(rowBackground)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick,
                )
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .heightIn(min = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                FeedRssIcon(tint = MaterialTheme.colorScheme.onSecondaryContainer)
                if (!item.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = item.imageUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!item.isRead) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(unreadDotColor),
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = item.sourceName,
                        style = metaStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (formattedDate.isNotEmpty()) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = formattedDate,
                            style = metaStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    if (item.isSaved) {
                        Spacer(Modifier.width(6.dp))
                        BookmarkIcon()
                    }
                }
                Text(
                    text = item.title,
                    style = titleStyle,
                    fontWeight = if (item.isRead) FontWeight.Medium else FontWeight.Bold,
                    color = if (item.isRead) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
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
}

@Composable
private fun FeedFilterDialog(
    sources: List<SourceEntity>,
    selectedSourceId: Long?,
    onDismiss: () -> Unit,
    onSelect: (Long?) -> Unit,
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
                    text = "Filter by source",
                    style = MaterialTheme.typography.headlineSmall,
                )
                Spacer(modifier = Modifier.height(12.dp))
                FilterOptionRow(
                    label = "All sources",
                    selected = selectedSourceId == null,
                    onClick = { onSelect(null) },
                )
                sources.forEach { source ->
                    FilterOptionRow(
                        label = source.name,
                        selected = selectedSourceId == source.id,
                        onClick = { onSelect(source.id) },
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
private fun FilterOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun FeedCloseIcon(tint: Color = LocalContentColor.current) {
    Canvas(
        modifier = Modifier
            .size(22.dp)
            .semantics { contentDescription = "Clear selection" },
    ) {
        val stroke = 2.dp.toPx()
        val inset = size.width * 0.22f
        drawLine(tint, Offset(inset, inset), Offset(size.width - inset, size.height - inset), stroke, StrokeCap.Round)
        drawLine(tint, Offset(size.width - inset, inset), Offset(inset, size.height - inset), stroke, StrokeCap.Round)
    }
}

@Composable
private fun MoreVertIcon(tint: Color = LocalContentColor.current) {
    Canvas(
        modifier = Modifier
            .size(22.dp)
            .semantics { contentDescription = "More actions" },
    ) {
        val cx = size.width / 2f
        val r = 2.dp.toPx()
        drawCircle(color = tint, radius = r, center = Offset(cx, size.height * 0.24f))
        drawCircle(color = tint, radius = r, center = Offset(cx, size.height * 0.5f))
        drawCircle(color = tint, radius = r, center = Offset(cx, size.height * 0.76f))
    }
}

@Composable
private fun FilterIcon(tint: Color = LocalContentColor.current) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val stroke = 2.dp.toPx()
        val w = size.width
        val h = size.height
        drawLine(tint, Offset(w * 0.15f, h * 0.25f), Offset(w * 0.85f, h * 0.25f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.28f, h * 0.5f), Offset(w * 0.72f, h * 0.5f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.4f, h * 0.75f), Offset(w * 0.6f, h * 0.75f), stroke, StrokeCap.Round)
    }
}

@Composable
private fun BookmarkIcon(tint: Color = MaterialTheme.colorScheme.primary) {
    Canvas(
        modifier = Modifier
            .size(16.dp)
            .semantics { contentDescription = "Saved" },
    ) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.2f, h * 0.05f)
            lineTo(w * 0.8f, h * 0.05f)
            lineTo(w * 0.8f, h * 0.95f)
            lineTo(w * 0.5f, h * 0.7f)
            lineTo(w * 0.2f, h * 0.95f)
            close()
        }
        drawPath(path, tint)
    }
}
@Composable
private fun FeedRssIcon(tint: Color = LocalContentColor.current) {
    Canvas(modifier = Modifier.size(32.dp)) {
        val stroke = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        val w = size.width
        val h = size.height
        drawCircle(tint, radius = w * 0.12f, center = Offset(w * 0.25f, h * 0.75f))
        drawArc(tint, -90f, 90f, false, Offset(w * -0.15f, h * 0.35f), Size(w * 0.8f, h * 0.8f), style = stroke)
        drawArc(tint, -90f, 90f, false, Offset(w * -0.45f, h * 0.1f), Size(w * 1.3f, h * 1.3f), style = stroke)
    }
}