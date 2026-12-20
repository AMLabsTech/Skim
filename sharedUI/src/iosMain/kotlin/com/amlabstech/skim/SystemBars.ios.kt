package com.amlabstech.skim

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import platform.UIKit.UIApplication
import platform.UIKit.UIUserInterfaceStyle

@Composable
actual fun ConfigureSystemBars(darkTheme: Boolean) {
    LaunchedEffect(darkTheme) {
        val style = if (darkTheme) {
            UIUserInterfaceStyle.UIUserInterfaceStyleDark
        } else {
            UIUserInterfaceStyle.UIUserInterfaceStyleLight
        }
        UIApplication.sharedApplication.keyWindow?.overrideUserInterfaceStyle = style
    }
}