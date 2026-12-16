package com.amlabstech.skim

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.amlabstech.skim.data.getSourceRepository

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val repository = getSourceRepository(applicationContext)
        setContent {
            App(sourceRepository = repository)
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
