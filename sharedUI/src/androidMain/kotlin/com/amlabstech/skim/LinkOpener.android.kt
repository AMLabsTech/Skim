package com.amlabstech.skim

import android.content.Intent
import android.net.Uri
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.amlabstech.skim.data.OpenLinksIn
import com.amlabstech.skim.data.ZoomType

private data class InAppBrowserTarget(
    val url: String,
    val sourceName: String,
    val zoomType: ZoomType,
)

@Composable
actual fun rememberLinkOpener(): (url: String, sourceName: String, mode: OpenLinksIn, zoomType: ZoomType) -> Unit {
    val context = LocalContext.current
    var inAppTarget by remember { mutableStateOf<InAppBrowserTarget?>(null) }

    inAppTarget?.let { target ->
        InAppBrowserDialog(
            url = target.url,
            sourceName = target.sourceName,
            zoomType = target.zoomType,
            onDismiss = { inAppTarget = null },
        )
    }

    return remember(context) {
        { url, sourceName, mode, zoomType ->
            when (mode) {
                OpenLinksIn.Browser -> {
                    val _ = runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    }
                }
                OpenLinksIn.InAppBrowser -> {
                    inAppTarget = InAppBrowserTarget(
                        url = url,
                        sourceName = sourceName,
                        zoomType = zoomType,
                    )
                }
            }
        }
    }
}

@Composable
private fun InAppBrowserDialog(
    url: String,
    sourceName: String,
    zoomType: ZoomType,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var textZoom by remember { mutableStateOf(100) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 72.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = sourceName,
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                HorizontalDivider()

                AndroidView(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.setSupportZoom(true)
                            settings.builtInZoomControls = true
                            settings.displayZoomControls = false
                            settings.textZoom = textZoom
                            webViewClient = WebViewClient()
                            loadUrl(url)
                        }.also { webViewRef = it }
                    },
                    update = { webView ->
                        webViewRef = webView
                        if (webView.settings.textZoom != textZoom) {
                            webView.settings.textZoom = textZoom
                        }
                        if (webView.url != url) {
                            webView.loadUrl(url)
                        }
                    },
                )

                HorizontalDivider()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BrowserActionButton(
                        label = "Back",
                        onClick = {
                            val webView = webViewRef
                            if (webView != null && webView.canGoBack()) {
                                webView.goBack()
                            } else {
                                onDismiss()
                            }
                        },
                    ) { tint ->
                        val stroke = 2.dp.toPx()
                        val w = size.width
                        val h = size.height
                        drawLine(tint, Offset(w * 0.8f, h * 0.5f), Offset(w * 0.22f, h * 0.5f), stroke, StrokeCap.Round)
                        drawLine(tint, Offset(w * 0.48f, h * 0.24f), Offset(w * 0.22f, h * 0.5f), stroke, StrokeCap.Round)
                        drawLine(tint, Offset(w * 0.48f, h * 0.76f), Offset(w * 0.22f, h * 0.5f), stroke, StrokeCap.Round)
                    }

                    BrowserActionButton(
                        label = "Zoom Out",
                        onClick = {
                            when (zoomType) {
                                ZoomType.TextZoom -> textZoom = (textZoom - 15).coerceAtLeast(50)
                                ZoomType.ViewportZoom -> webViewRef?.zoomOut()
                            }
                        },
                    ) { tint ->
                        val stroke = 2.dp.toPx()
                        val w = size.width
                        val h = size.height
                        drawCircle(tint, radius = w * 0.28f, center = Offset(w * 0.42f, h * 0.42f), style = Stroke(stroke))
                        drawLine(tint, Offset(w * 0.62f, h * 0.62f), Offset(w * 0.85f, h * 0.85f), stroke, StrokeCap.Round)
                        drawLine(tint, Offset(w * 0.28f, h * 0.42f), Offset(w * 0.56f, h * 0.42f), stroke, StrokeCap.Round)
                    }

                    BrowserActionButton(
                        label = "Zoom In",
                        onClick = {
                            when (zoomType) {
                                ZoomType.TextZoom -> textZoom = (textZoom + 15).coerceAtMost(250)
                                ZoomType.ViewportZoom -> webViewRef?.zoomIn()
                            }
                        },
                    ) { tint ->
                        val stroke = 2.dp.toPx()
                        val w = size.width
                        val h = size.height
                        drawCircle(tint, radius = w * 0.28f, center = Offset(w * 0.42f, h * 0.42f), style = Stroke(stroke))
                        drawLine(tint, Offset(w * 0.62f, h * 0.62f), Offset(w * 0.85f, h * 0.85f), stroke, StrokeCap.Round)
                        drawLine(tint, Offset(w * 0.28f, h * 0.42f), Offset(w * 0.56f, h * 0.42f), stroke, StrokeCap.Round)
                        drawLine(tint, Offset(w * 0.42f, h * 0.28f), Offset(w * 0.42f, h * 0.56f), stroke, StrokeCap.Round)
                    }

                    BrowserActionButton(
                        label = "Share",
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, url)
                            }
                            val _ = runCatching {
                                context.startActivity(Intent.createChooser(shareIntent, null))
                            }
                        },
                    ) { tint ->
                        val stroke = 2.dp.toPx()
                        val w = size.width
                        val h = size.height
                        val left = Offset(w * 0.24f, h * 0.5f)
                        val topRight = Offset(w * 0.74f, h * 0.22f)
                        val bottomRight = Offset(w * 0.74f, h * 0.78f)
                        drawLine(tint, left, topRight, stroke, StrokeCap.Round)
                        drawLine(tint, left, bottomRight, stroke, StrokeCap.Round)
                        drawCircle(tint, radius = w * 0.1f, center = left)
                        drawCircle(tint, radius = w * 0.1f, center = topRight)
                        drawCircle(tint, radius = w * 0.1f, center = bottomRight)
                    }

                    BrowserActionButton(
                        label = "Save",
                        onClick = {},
                    ) { tint ->
                        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        val w = size.width
                        val h = size.height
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
                }
            }
        }
    }
}

@Composable
private fun BrowserActionButton(
    label: String,
    onClick: () -> Unit,
    drawIcon: DrawScope.(Color) -> Unit,
) {
    val tint = LocalContentColor.current
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(modifier = Modifier.size(20.dp)) {
            drawIcon(tint)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
        )
    }
}
