package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.service.NotificationHelper
import com.example.ui.FormatProAppRoot
import com.example.ui.theme.FormatProTheme
import com.example.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        viewModel.openTabFromIntent(intent?.getStringExtra(NotificationHelper.EXTRA_OPEN_TAB))
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            FormatProTheme(themeMode = settings.themeMode) {
                FormatProAppRoot(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.openTabFromIntent(intent.getStringExtra(NotificationHelper.EXTRA_OPEN_TAB))
    }
}
