package com.example.yearlydot

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.yearlydot.ui.backup.BackupReminder
import com.example.yearlydot.ui.components.SplashContent
import com.example.yearlydot.ui.navigation.AppNavHost
import com.example.yearlydot.ui.theme.YearlyDotTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            YearlyDotTheme {
                var showSplash by rememberSaveable { mutableStateOf(savedInstanceState == null) }
                LaunchedEffect(Unit) {
                    delay(1200)
                    showSplash = false
                }
                Box {
                    AppNavHost()   // 밑에서 미리 데이터를 불러 둔다
                    AnimatedVisibility(visible = showSplash, exit = fadeOut()) { SplashContent() }
                    // 앱 삭제는 미리 알 수 없으므로, 한동안 백업하지 않았으면 앱을 열 때 알린다
                    if (!showSplash) BackupReminder()
                }
            }
        }
    }
}
