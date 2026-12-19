package com.amlabstech.skim

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.amlabstech.skim.data.getSettingsRepository
import com.amlabstech.skim.data.getSourceRepository

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        FeedRefreshWorker.schedule(applicationContext)

        val sourceRepository = getSourceRepository(applicationContext)
        val settingsRepository = getSettingsRepository(applicationContext)
        setContent {
            App(
                sourceRepository = sourceRepository,
                settingsRepository = settingsRepository,
            )
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}