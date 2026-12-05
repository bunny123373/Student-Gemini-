package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.AppContainer
import com.example.core.configureAppCheck
import com.example.domain.model.ThemeMode
import com.example.navigation.BaluToolsApp
import com.example.presentation.MainViewModel
import com.example.ui.theme.BaluToolsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val container = remember { AppContainer(applicationContext) }
            val mainViewModel: MainViewModel = viewModel(
                factory = MainViewModel.provideFactory(container)
            )
            val settings by mainViewModel.settings.collectAsStateWithLifecycle()
            val darkTheme = when (settings.themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            BaluToolsTheme(darkTheme = darkTheme) {
                BaluToolsApp(
                    container = container,
                    mainViewModel = mainViewModel
                )
            }
        }
    }
}
