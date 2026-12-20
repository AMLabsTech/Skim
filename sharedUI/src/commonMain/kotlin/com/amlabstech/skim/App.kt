package com.amlabstech.skim

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.amlabstech.skim.data.AppSettings
import com.amlabstech.skim.data.AppTheme
import com.amlabstech.skim.data.FeedItem
import com.amlabstech.skim.data.MIN_REFRESH_INTERVAL_MINUTES
import com.amlabstech.skim.data.SettingsRepository
import com.amlabstech.skim.data.SourceEntity
import com.amlabstech.skim.data.SourceRepository
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private enum class NavDestination(val label: String) {
    Feed("Feed"),
    Sources("Sources"),
    Saved("Saved"),
    Settings("Settings"),
}

data class PendingArticleOpen(
    val itemId: Long,
    val sourceName: String,
    val link: String,
)

@Composable
@Preview
fun App(
    sourceRepository: SourceRepository? = null,
    settingsRepository: SettingsRepository? = null,
    pendingArticleOpen: PendingArticleOpen? = null,
    onPendingArticleHandled: () -> Unit = {},
) {
    val coroutineScope = rememberCoroutineScope()
    val requestNotificationPermission = rememberNotificationPermissionRequester()
    var previewSources by remember { mutableStateOf(emptyList<SourceEntity>()) }
    var previewSettings by remember { mutableStateOf(AppSettings()) }
    var selectedSourceFilter by remember { mutableStateOf<Long?>(null) }
    var isRefreshing by remember { mutableStateOf(false) }

    val sources = if (sourceRepository != null) {
        sourceRepository.observeSources().collectAsState(initial = emptyList()).value
    } else {
        previewSources
    }
    val loadedSettings = remember(settingsRepository) { settingsRepository?.settings }
        ?.collectAsState(initial = null)?.value
    val settings = loadedSettings ?: previewSettings
    val latestNotifyNewArticles by rememberUpdatedState(settings.notifyNewArticles)

    LaunchedEffect(settingsRepository, loadedSettings != null) {
        val currentSettings = loadedSettings ?: return@LaunchedEffect
        if (settingsRepository != null && !currentSettings.hasPromptedNotificationPermission) {
            requestNotificationPermission { granted ->
                coroutineScope.launch {
                    settingsRepository.setHasPromptedNotificationPermission(true)
                    settingsRepository.setNotifyNewArticles(granted)
                }
            }
        }
    }

    val feedItemsFlow = remember(sourceRepository) { sourceRepository?.observeFeedItems() }
    val feedItems = feedItemsFlow?.collectAsState(initial = emptyList())?.value ?: emptyList<FeedItem>()
    val savedItems = remember(feedItems) { feedItems.filter { it.isSaved } }
    var savedSourceFilter by remember { mutableStateOf<Long?>(null) }
    val sourceIcons = remember(sources) {
        sources.mapNotNull { source -> source.iconUrl?.let { source.id to it } }.toMap()
    }

    val sourcesRefreshConfig = remember(sources) {
        sources.map { it.id to it.refreshIntervalMinutes }
    }
    LaunchedEffect(sourceRepository, sourcesRefreshConfig) {
        if (sourceRepository == null || sources.isEmpty()) return@LaunchedEffect
        coroutineScope {
            sources.forEach { source ->
                launch {
                    val intervalMs = source.refreshIntervalMinutes.coerceAtLeast(MIN_REFRESH_INTERVAL_MINUTES) * 60_000L
                    while (isActive) {
                        sourceRepository.refreshSource(
                            source = source,
                            notifyNewArticles = latestNotifyNewArticles,
                        )
                        delay(intervalMs)
                    }
                }
            }
        }
    }

    val useDarkTheme = when (settings.theme) {
        AppTheme.Light -> false
        AppTheme.Dark -> true
        AppTheme.System -> isSystemInDarkTheme()
    }

    ConfigureSystemBars(darkTheme = useDarkTheme)

    MaterialTheme(
        colorScheme = if (useDarkTheme) SkimDarkColorScheme else SkimLightColorScheme,
    ) {
        val openLink = rememberLinkOpener()
        val settingsLoaded = settingsRepository == null || loadedSettings != null
        LaunchedEffect(pendingArticleOpen, settingsLoaded) {
            val pending = pendingArticleOpen ?: return@LaunchedEffect
            if (!settingsLoaded) return@LaunchedEffect
            val link = pending.link.trim()
            if (link.isNotEmpty()) {
                openLink(link, pending.sourceName, settings.openLinksIn, settings.zoomType)
                if (sourceRepository != null && pending.itemId > 0L) {
                    coroutineScope.launch { sourceRepository.markRead(pending.itemId) }
                }
            }
            onPendingArticleHandled()
        }
        var currentDestination by remember { mutableStateOf(NavDestination.Feed) }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            bottomBar = {
                NavigationBar {
                    NavDestination.entries.forEach { destination ->
                        NavigationBarItem(
                            selected = currentDestination == destination,
                            onClick = { currentDestination = destination },
                            icon = { NavIcon(destination) },
                            label = { Text(destination.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                when (currentDestination) {
                    NavDestination.Feed, NavDestination.Saved -> FeedScreen(
                        title = currentDestination.label,
                        emptyText = if (currentDestination == NavDestination.Saved) "No saved items yet" else "No feed items yet",
                        items = if (currentDestination == NavDestination.Saved) savedItems else feedItems,
                        sources = sources,
                        selectedSourceId = if (currentDestination == NavDestination.Saved) savedSourceFilter else selectedSourceFilter,
                        isRefreshing = isRefreshing,
                        onSelectSourceFilter = {
                            if (currentDestination == NavDestination.Saved) {
                                savedSourceFilter = it
                            } else {
                                selectedSourceFilter = it
                            }
                        },
                        onRefresh = {
                            if (sourceRepository != null && !isRefreshing) {
                                coroutineScope.launch {
                                    isRefreshing = true
                                    try {
                                        sourceRepository.refreshAllSources(
                                            notifyNewArticles = latestNotifyNewArticles,
                                        )
                                    } finally {
                                        isRefreshing = false
                                    }
                                }
                            }
                        },
                        onItemClick = { item ->
                            val link = item.link?.trim()
                            if (!link.isNullOrEmpty()) {
                                openLink(link, item.sourceName, settings.openLinksIn, settings.zoomType)
                                if (sourceRepository != null && !item.isRead) {
                                    coroutineScope.launch { sourceRepository.markRead(item.id) }
                                }
                            }
                        },
                        onItemSwipe = { item ->
                            if (sourceRepository != null) {
                                coroutineScope.launch { sourceRepository.setSaved(item.id, !item.isSaved) }
                            }
                        },
                        onMarkRead = { ids, read ->
                            if (sourceRepository != null) {
                                coroutineScope.launch { sourceRepository.setRead(ids, read) }
                            }
                        },
                    )
                    NavDestination.Sources -> SourcesScreen(
                        sources = sources,
                        sourceIcons = sourceIcons,
                        onAddSource = { name, url, refreshIntervalMinutes ->
                            if (sourceRepository != null) {
                                coroutineScope.launch {
                                    sourceRepository.addSource(
                                        name = name,
                                        url = url,
                                        refreshIntervalMinutes = refreshIntervalMinutes,
                                    )
                                }
                            } else {
                                previewSources = listOf(
                                    SourceEntity(
                                        id = (previewSources.maxOfOrNull { it.id } ?: 0L) + 1L,
                                        name = name,
                                        url = url,
                                        refreshIntervalMinutes = refreshIntervalMinutes,
                                    ),
                                ) + previewSources
                            }
                        },
                        onEditSource = { source, name, url, refreshIntervalMinutes ->
                            if (sourceRepository != null) {
                                coroutineScope.launch {
                                    sourceRepository.updateSource(
                                        source = source,
                                        name = name,
                                        url = url,
                                        refreshIntervalMinutes = refreshIntervalMinutes,
                                    )
                                }
                            } else {
                                previewSources = previewSources.map {
                                    if (it.id == source.id) {
                                        it.copy(
                                            name = name,
                                            url = url,
                                            refreshIntervalMinutes = refreshIntervalMinutes,
                                        )
                                    } else {
                                        it
                                    }
                                }
                            }
                        },
                        onDeleteSources = { ids ->
                            if (sourceRepository != null) {
                                coroutineScope.launch {
                                    sourceRepository.deleteSources(ids)
                                }
                            } else {
                                previewSources = previewSources.filterNot { it.id in ids }
                            }
                        },
                    )
                    NavDestination.Settings -> SettingsScreen(
                        settings = settings,
                        onNotifyNewArticlesChange = { enabled ->
                            if (enabled) {
                                requestNotificationPermission { granted ->
                                    if (settingsRepository != null) {
                                        coroutineScope.launch {
                                            settingsRepository.setHasPromptedNotificationPermission(true)
                                            settingsRepository.setNotifyNewArticles(granted)
                                        }
                                    } else {
                                        previewSettings = previewSettings.copy(notifyNewArticles = granted)
                                    }
                                }
                            } else {
                                if (settingsRepository != null) {
                                    coroutineScope.launch { settingsRepository.setNotifyNewArticles(false) }
                                } else {
                                    previewSettings = previewSettings.copy(notifyNewArticles = false)
                                }
                            }
                        },
                        onOpenLinksInChange = { option ->
                            if (settingsRepository != null) {
                                coroutineScope.launch { settingsRepository.setOpenLinksIn(option) }
                            } else {
                                previewSettings = previewSettings.copy(openLinksIn = option)
                            }
                        },
                        onThemeChange = { theme ->
                            if (settingsRepository != null) {
                                coroutineScope.launch { settingsRepository.setTheme(theme) }
                            } else {
                                previewSettings = previewSettings.copy(theme = theme)
                            }
                        },
                        onZoomTypeChange = { zoomType ->
                            if (settingsRepository != null) {
                                coroutineScope.launch { settingsRepository.setZoomType(zoomType) }
                            } else {
                                previewSettings = previewSettings.copy(zoomType = zoomType)
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun NavIcon(destination: NavDestination, tint: Color = androidx.compose.material3.LocalContentColor.current) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        val w = size.width
        val h = size.height
        when (destination) {
            NavDestination.Feed -> {
                drawRoundRect(tint, Offset(w * 0.12f, h * 0.15f), Size(w * 0.76f, h * 0.7f), CornerRadius(3.dp.toPx()), style = stroke)
                drawLine(tint, Offset(w * 0.28f, h * 0.4f), Offset(w * 0.72f, h * 0.4f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.28f, h * 0.6f), Offset(w * 0.6f, h * 0.6f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }
            NavDestination.Sources -> {
                drawCircle(tint, radius = w * 0.12f, center = Offset(w * 0.25f, h * 0.75f))
                drawArc(tint, startAngle = -90f, sweepAngle = 90f, useCenter = false, topLeft = Offset(w * -0.15f, h * 0.35f), size = Size(w * 0.8f, h * 0.8f), style = stroke)
                drawArc(tint, startAngle = -90f, sweepAngle = 90f, useCenter = false, topLeft = Offset(w * -0.45f, h * 0.1f), size = Size(w * 1.3f, h * 1.3f), style = stroke)
            }
            NavDestination.Saved -> {
                val path = Path().apply {
                    moveTo(w * 0.25f, h * 0.15f)
                    lineTo(w * 0.75f, h * 0.15f)
                    lineTo(w * 0.75f, h * 0.85f)
                    lineTo(w * 0.5f, h * 0.65f)
                    lineTo(w * 0.25f, h * 0.85f)
                    close()
                }
                drawPath(path, tint, style = stroke)
            }
            NavDestination.Settings -> {
                drawCircle(tint, radius = w * 0.18f, style = stroke)
                drawCircle(tint, radius = w * 0.36f, style = Stroke(width = 2.dp.toPx()))
            }
        }
    }
}

private val SkimLightColorScheme = lightColorScheme(
    primary = Color(0xFFE65100),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFE0B2),
    onPrimaryContainer = Color(0xFF4A1800),
    secondary = Color(0xFF424242),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEDEDED),
    onSecondaryContainer = Color(0xFF212121),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF111111),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111111),
    surfaceVariant = Color(0xFFEEEEEE),
    onSurfaceVariant = Color(0xFF5A5A5A),
    outline = Color(0xFFBDBDBD),
    outlineVariant = Color(0xFFE0E0E0),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F7F7),
    surfaceContainer = Color(0xFFF2F2F2),
    surfaceContainerHigh = Color(0xFFECECEC),
    surfaceContainerHighest = Color(0xFFE5E5E5),
)

private val SkimDarkColorScheme = darkColorScheme(
    primary = Color(0xFFFF8A3D),
    onPrimary = Color(0xFF2E0F00),
    primaryContainer = Color(0xFF5C2600),
    onPrimaryContainer = Color(0xFFFFDBB8),
    secondary = Color(0xFFCFCFCF),
    onSecondary = Color(0xFF1A1A1A),
    secondaryContainer = Color(0xFF262626),
    onSecondaryContainer = Color(0xFFE5E5E5),
    background = Color(0xFF121212),
    onBackground = Color(0xFFF2F2F2),
    surface = Color(0xFF121212),
    onSurface = Color(0xFFF2F2F2),
    surfaceVariant = Color(0xFF2A2A2A),
    onSurfaceVariant = Color(0xFFA6A6A6),
    outline = Color(0xFF525252),
    outlineVariant = Color(0xFF2E2E2E),
    surfaceContainerLowest = Color(0xFF0A0A0A),
    surfaceContainerLow = Color(0xFF181818),
    surfaceContainer = Color(0xFF1E1E1E),
    surfaceContainerHigh = Color(0xFF262626),
    surfaceContainerHighest = Color(0xFF303030),
)