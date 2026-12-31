package com.example.yearlydot.ui.print

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.yearlydot.R
import com.example.yearlydot.domain.DiaryPrintPlanner
import com.example.yearlydot.domain.PrintPage
import com.example.yearlydot.domain.PrintRange
import com.example.yearlydot.domain.PrintScope
import com.example.yearlydot.ui.theme.YearlyDotTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/** 달력 탭의 출력 버튼에서 연다. [initialMonth]는 달력에서 보던 달. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrintSheet(
    initialMonth: YearMonth,
    onDismiss: () -> Unit,
    viewModel: PrintViewModel = viewModel(factory = PrintViewModel.Factory)
) {
    val context = LocalContext.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        PrintOptions(
            initialMonth = initialMonth,
            firstDayOfWeek = viewModel.firstDayOfWeek,
            isPreparing = viewModel.isPreparing,
            onPrint = { range, label ->
                viewModel.print(context, range, label)
                onDismiss()
            }
        )
    }
}

@Composable
private fun PrintOptions(
    initialMonth: YearMonth,
    firstDayOfWeek: DayOfWeek,
    isPreparing: Boolean,
    onPrint: (PrintRange, String) -> Unit
) {
    var scope by rememberSaveable { mutableStateOf(PrintScope.Month) }
    // 범위의 기준 날짜. 단위를 바꿔도 가까운 기간이 그대로 선택되게 한 날짜로 들고 있는다
    var anchor by rememberSaveable {
        val today = LocalDate.now()
        mutableStateOf(if (YearMonth.from(today) == initialMonth) today else initialMonth.atDay(1))
    }

    val range = when (scope) {
        PrintScope.Year -> PrintRange.year(anchor.year)
        PrintScope.Month -> PrintRange.month(YearMonth.from(anchor))
        PrintScope.Week -> PrintRange.week(anchor, firstDayOfWeek)
    }
    val label = rangeLabel(range)
    val pages = remember(range, firstDayOfWeek) { DiaryPrintPlanner.plan(range, firstDayOfWeek) }
    val monthPages = pages.count { it is PrintPage.MonthOverview }

    fun move(step: Long) {
        anchor = when (scope) {
            PrintScope.Year -> anchor.plusYears(step)
            PrintScope.Month -> anchor.plusMonths(step)
            PrintScope.Week -> anchor.plusWeeks(step)
        }
    }

    Column(
        modifier = Modifier
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(stringResource(R.string.print_title), style = MaterialTheme.typography.titleLarge)

        val scopes = listOf(
            PrintScope.Year to R.string.print_scope_year,
            PrintScope.Month to R.string.print_scope_month,
            PrintScope.Week to R.string.print_scope_week
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            scopes.forEachIndexed { index, (value, text) ->
                SegmentedButton(
                    selected = scope == value,
                    onClick = { scope = value },
                    shape = SegmentedButtonDefaults.itemShape(index, scopes.size)
                ) { Text(stringResource(text)) }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = { move(-1) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.print_previous))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { move(1) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.print_next))
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = if (monthPages > 0) {
                    stringResource(R.string.print_summary_with_month, pages.size, monthPages, pages.size - monthPages)
                } else {
                    stringResource(R.string.print_summary, pages.size)
                },
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                stringResource(R.string.print_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Button(
            onClick = { onPrint(range, label) },
            enabled = !isPreparing,
            modifier = Modifier.fillMaxWidth()
        ) { Text(stringResource(R.string.print_action)) }
    }
}

@Composable
private fun rangeLabel(range: PrintRange): String = when (range.scope) {
    PrintScope.Year -> stringResource(R.string.special_year_header, range.start.year)
    PrintScope.Month -> stringResource(R.string.calendar_title, range.start.year, range.start.monthValue)
    PrintScope.Week -> stringResource(
        R.string.print_week_range,
        range.start.monthValue, range.start.dayOfMonth,
        range.end.monthValue, range.end.dayOfMonth
    )
}

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PrintOptionsPreview() {
    YearlyDotTheme(dynamicColor = false) {
        Surface {
            PrintOptions(
                initialMonth = YearMonth.of(2026, 10),
                firstDayOfWeek = DayOfWeek.SUNDAY,
                isPreparing = false,
                onPrint = { _, _ -> }
            )
        }
    }
}
