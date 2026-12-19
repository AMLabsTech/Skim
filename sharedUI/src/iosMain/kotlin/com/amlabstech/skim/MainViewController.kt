package com.amlabstech.skim

import androidx.compose.ui.window.ComposeUIViewController
import com.amlabstech.skim.data.getSettingsRepository
import com.amlabstech.skim.data.getSourceRepository
import platform.UIKit.UIViewController

fun MainViewController(): UIViewController = ComposeUIViewController {
    App(
        sourceRepository = getSourceRepository(),
        settingsRepository = getSettingsRepository(),
    )
}