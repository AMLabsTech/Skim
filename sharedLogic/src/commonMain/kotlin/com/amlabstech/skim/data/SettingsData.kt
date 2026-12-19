package com.amlabstech.skim.data

enum class OpenLinksIn(val label: String) {
    InAppBrowser("In-App Browser"),
    Browser("Browser"),
}

enum class AppTheme(val label: String) {
    Light("Light"),
    Dark("Dark"),
    System("System"),
}

enum class ZoomType(val label: String) {
    TextZoom("Text zoom"),
    ViewportZoom("Viewport zoom"),
}

data class AppSettings(
    val notifyNewArticles: Boolean = true,
    val hasPromptedNotificationPermission: Boolean = false,
    val openLinksIn: OpenLinksIn = OpenLinksIn.InAppBrowser,
    val textSizePx: Int = 16,
    val theme: AppTheme = AppTheme.System,
    val zoomType: ZoomType = ZoomType.TextZoom,
)