package com.amlabstech.skim

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import com.amlabstech.skim.data.EXTRA_ARTICLE_ID
import com.amlabstech.skim.data.EXTRA_ARTICLE_LINK
import com.amlabstech.skim.data.EXTRA_ARTICLE_SOURCE
import com.amlabstech.skim.data.getSettingsRepository
import com.amlabstech.skim.data.getSourceRepository

class MainActivity : ComponentActivity() {
    private var pendingArticleOpen by mutableStateOf<PendingArticleOpen?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        FeedRefreshWorker.schedule(applicationContext)
        handleArticleIntent(intent)

        val sourceRepository = getSourceRepository(applicationContext)
        val settingsRepository = getSettingsRepository(applicationContext)
        setContent {
            App(
                sourceRepository = sourceRepository,
                settingsRepository = settingsRepository,
                pendingArticleOpen = pendingArticleOpen,
                onPendingArticleHandled = { pendingArticleOpen = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleArticleIntent(intent)
    }

    private fun handleArticleIntent(intent: Intent?) {
        val link = intent?.getStringExtra(EXTRA_ARTICLE_LINK)?.trim()
        if (link.isNullOrEmpty()) return
        val itemId = intent.getLongExtra(EXTRA_ARTICLE_ID, 0L)
        val sourceName = intent.getStringExtra(EXTRA_ARTICLE_SOURCE).orEmpty()
        pendingArticleOpen = PendingArticleOpen(
            itemId = itemId,
            sourceName = sourceName,
            link = link,
        )
        intent.removeExtra(EXTRA_ARTICLE_LINK)
        intent.removeExtra(EXTRA_ARTICLE_ID)
        intent.removeExtra(EXTRA_ARTICLE_SOURCE)
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}