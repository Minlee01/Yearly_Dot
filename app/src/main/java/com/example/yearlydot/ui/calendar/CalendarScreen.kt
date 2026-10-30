package com.example.yearlydot.ui.calendar

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.yearlydot.R
import com.example.yearlydot.data.model.ThemeColors
import com.example.yearlydot.ui.PreviewSamples
import com.example.yearlydot.ui.theme.YearlyDotTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

/** 날짜를 탭하면 아래에 그날 기록을 보여 주고, 편집은 [onAddRecord]로 상세 화면에서만 한다. */
@Composable
fun CalendarScreen(
    onAddRecord: (LocalDate) -> Unit,
    viewModel: CalendarViewModel = viewModel(factory = CalendarViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedDay by viewModel.selectedDay.collectAsStateWithLifecycle()

    LifecycleResumeEffect(viewModel) {
        viewModel.refreshToday()
        onPauseOrDispose { }
    }

    CalendarContent(
        uiState = uiState,
        selectedDay = selectedDay,
        onPreviousMonth = viewModel::showPreviousMonth,
        onNextMonth = viewModel::showNextMonth,
        onDayClick = viewModel::selectDate,
        onAddRecord = onAddRecord
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarContent(
    uiState: CalendarUiState?,
    selectedDay: SelectedDayState?,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDayClick: (LocalDate) -> Unit,
    onAddRecord: (LocalDate) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    uiState?.month?.let { Text(stringResource(R.string.calendar_title, it.year, it.monthValue)) }
                },
                actions = {
                    IconButton(onClick = onPreviousMonth) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.previous_month))
                    }
                    IconButton(onClick = onNextMonth) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.next_month))
                    }
                }
            )
        }
    ) { padding ->
        val state = uiState ?: return@Scaffold
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(start = 8.dp, top = 16.dp, end = 8.dp)
        ) {
            WeekdayHeader(state.days.take(7).map { it.dayOfWeek })
            Spacer(Modifier.height(4.dp))
            state.days.chunked(7).forEach { week ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    week.forEach { date ->
                        DayCell(
                            date = date,
                            inMonth = date.month == state.month.month,
                            isToday = date == state.today,
                            isSelected = date == selectedDay?.date,
                            hasMemo = date in state.memoDates,
                            specialBorder = state.specialBorders[date],
                            colors = state.colors,
                            onClick = { onDayClick(date) }
                        )
                    }
                }
            }
            selectedDay?.let { day ->
                SelectedDayPanel(day = day, onAddRecord = { onAddRecord(day.date) })
            }
        }
    }
}

@Composable
private fun SelectedDayPanel(day: SelectedDayState, onAddRecord: () -> Unit) {
    val formatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL) }
    Column(
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HorizontalDivider()
        Text(day.date.format(formatter), style = MaterialTheme.typography.titleMedium)
        day.specialDays.forEach { special ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.KeyboardArrowRight,
                    contentDescription = null,
                    tint = special.colorArgb?.let(::Color) ?: MaterialTheme.colorScheme.primary
                )
                Text(special.title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 8.dp))
            }
        }
        if (day.memo.isNotEmpty()) {
            Text(day.memo, style = MaterialTheme.typography.bodyMedium)
        } else {
            Text(
                stringResource(R.string.calendar_no_memo),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        FilledTonalButton(onClick = onAddRecord, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.calendar_add_record))
        }
    }
}

@Composable
private fun WeekdayHeader(daysOfWeek: List<DayOfWeek>) {
    Row(modifier = Modifier.fillMaxWidth()) {
        daysOfWeek.forEach { day ->
            Text(
                text = day.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun RowScope.DayCell(
    date: LocalDate,
    inMonth: Boolean,
    isToday: Boolean,
    isSelected: Boolean,
    hasMemo: Boolean,
    specialBorder: Int?,
    colors: ThemeColors,
    onClick: () -> Unit
) {
    val formatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    val description = listOfNotNull(
        date.format(formatter),
        stringResource(R.string.grid_today).takeIf { isToday },
        stringResource(R.string.grid_special).takeIf { specialBorder != null },
        stringResource(R.string.calendar_has_memo).takeIf { hasMemo }
    ).joinToString(", ")

    // 오늘은 테마의 오늘 색 원, 고른 날은 옅은 원, 특별한 날은 테두리로 구분한다(NFR-07)
    val todayColor = Color(colors.today)
    val selectedColor = MaterialTheme.colorScheme.secondaryContainer
    val textColor = when {
        isToday -> if (todayColor.luminance() > 0.5f) Color.Black else Color.White
        isSelected -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = Modifier
            .weight(1f)
            .aspectRatio(1f)
            .padding(3.dp)
            .alpha(if (inMonth) 1f else 0.4f)
            .clip(CircleShape)
            .then(
                when {
                    isToday -> Modifier.background(todayColor)
                    isSelected -> Modifier.background(selectedColor)
                    else -> Modifier
                }
            )
            .then(if (specialBorder != null) Modifier.border(2.dp, Color(specialBorder), CircleShape) else Modifier)
            .clickable(onClick = onClick)
            .clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                color = textColor,
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                style = MaterialTheme.typography.bodyMedium
            )
            // 메모 점. 없는 날도 자리를 잡아 숫자 위치가 흔들리지 않게 한다
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(if (hasMemo) textColor else Color.Transparent)
            )
        }
    }
}

@Preview(name = "Light", showBackground = true, heightDp = 900)
@Preview(name = "Dark", showBackground = true, heightDp = 900, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CalendarContentPreview() {
    val month = YearMonth.from(PreviewSamples.today)
    YearlyDotTheme(dynamicColor = false) {
        CalendarContent(
            uiState = CalendarUiState(
                month = month,
                today = PreviewSamples.today,
                firstDayOfWeek = DayOfWeek.SUNDAY,
                days = calendarDays(month, DayOfWeek.SUNDAY),
                memoDates = PreviewSamples.memoDates,
                specialBorders = PreviewSamples.specialBorders,
                colors = PreviewSamples.colors
            ),
            selectedDay = SelectedDayState(
                date = LocalDate.of(2026, 10, 9),
                memo = "한글날, 오랜만에 산책했다.",
                specialDays = PreviewSamples.specialDays.filter { it.date == LocalDate.of(2026, 10, 9) }
            ),
            onPreviousMonth = {},
            onNextMonth = {},
            onDayClick = {},
            onAddRecord = {}
        )
    }
}
