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
import com.example.yearlydot.ui.components.SplashContent
import com.example.yearlydot.ui.navigation.AppNavHost
import com.example.yearlydot.ui.theme.YearlyDotTheme
import kotlinx.coroutines.delay
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 위젯에서 열렸으면 그날 상세로 바로 이동한다. 화면 회전 등으로 복원될 때는 다시 이동하지 않는다.
        val openDate = if (savedInstanceState == null) {
            intent.getStringExtra(EXTRA_DATE)?.let(LocalDate::parse)
        } else {
            null
        }

        setContent {
            YearlyDotTheme {
                var showSplash by rememberSaveable { mutableStateOf(savedInstanceState == null && openDate == null) }
                LaunchedEffect(Unit) {
                    delay(1200)
                    showSplash = false
                }
                Box {
                    AppNavHost(openDate = openDate)   // 밑에서 미리 데이터를 불러 둔다
                    AnimatedVisibility(visible = showSplash, exit = fadeOut()) { SplashContent() }
                }
            }
        }
    }

    companion object {
        const val EXTRA_DATE = "com.example.yearlydot.extra.DATE"
    }
}
