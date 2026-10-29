package com.example.yearlydot

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.yearlydot.ui.navigation.AppNavHost
import com.example.yearlydot.ui.theme.YearlyDotTheme
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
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
                AppNavHost(openDate = openDate)
            }
        }
    }

    companion object {
        const val EXTRA_DATE = "com.example.yearlydot.extra.DATE"
    }
}
