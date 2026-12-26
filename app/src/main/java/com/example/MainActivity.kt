package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.ai.configureAppCheck

class MainActivity : ComponentActivity() {
    private lateinit var container: AppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before UI, ViewModels, or AI operations.
        configureAppCheck(this, intent)

        container = AppContainer(applicationContext)
        enableEdgeToEdge()

        setContent {
            GrandmasterApp(container = container)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::container.isInitialized && isFinishing) {
            container.ttsManager.shutdown()
        }
    }
}
