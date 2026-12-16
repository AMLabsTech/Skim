package com.amlabstech.skim

import androidx.compose.runtime.Composable
import com.amlabstech.skim.data.OpenLinksIn
import com.amlabstech.skim.data.ZoomType

@Composable
expect fun rememberLinkOpener(): (url: String, sourceName: String, mode: OpenLinksIn, zoomType: ZoomType) -> Unit
