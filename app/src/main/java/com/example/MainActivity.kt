package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.isSpecified
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppViewModel
import com.example.ui.MainScreen
import com.example.ui.components.AnimatedLaunchSplashOverlay
import com.example.ui.components.LiquidThemeTransitionHost
import com.example.ui.components.ThemeTransitionOrigin
import com.example.ui.components.resolveIsDarkTheme
import com.example.ui.theme.ArthFoodTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            val vm: AppViewModel = viewModel(factory = AppViewModel.Factory(application))
            val themeMode by vm.themeMode.collectAsStateWithLifecycle()
            val launchSplashDone by vm.launchSplashDone.collectAsStateWithLifecycle()
            val targetDarkTheme = resolveIsDarkTheme(themeMode)

            var originToken by remember { mutableIntStateOf(0) }
            var pendingOrigin by remember { mutableStateOf<ThemeTransitionOrigin?>(null) }

            Box(modifier = Modifier.fillMaxSize()) {
                LiquidThemeTransitionHost(
                    darkTheme = targetDarkTheme,
                    transitionOrigin = pendingOrigin
                ) { displayedDarkTheme ->
                    ArthFoodTheme(darkTheme = displayedDarkTheme) {
                        MainScreen(
                            viewModel = vm,
                            isDarkTheme = displayedDarkTheme,
                            onRequestThemeChange = { nextMode, originOffset ->
                                if (originOffset != null && originOffset.isSpecified) {
                                    originToken += 1
                                    pendingOrigin = ThemeTransitionOrigin(
                                        offset = originOffset,
                                        token = originToken
                                    )
                                }
                                vm.setThemeMode(nextMode)
                            }
                        )
                    }
                }

                if (!launchSplashDone) {
                    ArthFoodTheme(darkTheme = targetDarkTheme) {
                        AnimatedLaunchSplashOverlay(
                            darkTheme = targetDarkTheme,
                            onFinished = vm::markLaunchSplashDone
                        )
                    }
                }
            }
        }
    }
}
