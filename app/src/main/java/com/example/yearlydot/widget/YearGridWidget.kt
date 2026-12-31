package com.example.yearlydot.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.action.clickable
import androidx.glance.background
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import com.example.yearlydot.MainActivity
import com.example.yearlydot.R
import com.example.yearlydot.YearDotsApp
import com.example.yearlydot.data.model.ThemeColors
import com.example.yearlydot.data.repository.specialBorderColors
import com.example.yearlydot.domain.YearGridCalculator
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.time.LocalDate

class YearGridWidget : GlanceAppWidget() {

    // 위젯 크기 구간마다 열 수와 칸 크기가 다른 비트맵을 그린다
    override val sizeMode = SizeMode.Responsive(WIDGET_SIZES)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val container = (context.applicationContext as YearDotsApp).container
        val today = LocalDate.now()
        val data = combine(
            container.themeRepository.themeColors,
            container.dayRepository.observeSpecialDaysInYear(today.year)
        ) { colors, specialDays ->
            WidgetData(colors, specialBorderColors(specialDays))
        }
        val initial = data.first()

        provideContent {
            // 세션이 살아 있는 동안에는 updateAll()이 provideGlance를 다시 부르지 않고 재구성만 하므로,
            // 테마·특별한 날 변경이 바로 보이도록 Flow를 구독한다(FR-11)
            val state by data.collectAsState(initial)
            GlanceTheme {
                YearGridContent(today, state.colors, state.specialBorders)
            }
        }
    }
}

private data class WidgetData(val colors: ThemeColors, val specialBorders: Map<LocalDate, Int>)

@Composable
private fun YearGridContent(today: LocalDate, colors: ThemeColors, specialBorders: Map<LocalDate, Int>) {
    val context = LocalContext.current
    val size = LocalSize.current
    val density = context.resources.displayMetrics.density
    val progress = YearGridCalculator.progress(today)
    // 화면에는 칸만 보이고, 진행률은 TalkBack 설명으로만 제공한다
    val description = context.getString(
        R.string.home_progress,
        progress.elapsedDays,
        progress.totalDays,
        progress.percent
    )

    val padding = widgetPadding(size)

    val bitmap = remember(size, today, colors, specialBorders) {
        GridBitmapRenderer.render(
            today = today,
            colors = colors,
            specialBorders = specialBorders,
            widthPx = ((size.width - padding * 2).value * density).toInt(),
            heightPx = ((size.height - padding * 2).value * density).toInt()
        )
    }

    // 위젯 탭 → 앱 홈 화면. 이전에 보던 화면(상세 등)이 남지 않도록 태스크를 새로 시작한다
    val openHome = Intent(context, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .cornerRadius(16.dp)
            .background(GlanceTheme.colors.widgetBackground)
            .padding(padding)
            .clickable(actionStartActivity(openHome))
    ) {
        Image(
            provider = ImageProvider(bitmap),
            contentDescription = description,
            contentScale = ContentScale.FillBounds,
            modifier = GlanceModifier.fillMaxSize()
        )
    }
}

// 1×1처럼 작은 위젯은 여백을 줄여 칸이 들어갈 자리를 확보한다
internal fun widgetPadding(size: DpSize): Dp =
    if (minOf(size.width, size.height) < 100.dp) 6.dp else 16.dp

// Responsive 크기 구간(GridBitmapPreview에서도 쓴다). 1×1, 2×1, 1×2까지 줄일 수 있다
internal val WIDGET_SIZES = setOf(
    DpSize(50.dp, 50.dp),
    DpSize(110.dp, 50.dp),
    DpSize(50.dp, 110.dp),
    DpSize(110.dp, 110.dp),
    DpSize(250.dp, 110.dp),
    DpSize(180.dp, 180.dp),
    DpSize(250.dp, 250.dp)
)
