package com.example.yearlydot.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.yearlydot.R
import com.example.yearlydot.data.model.ThemeColors
import com.example.yearlydot.domain.YearGridCalculator
import com.example.yearlydot.ui.PreviewSamples
import com.example.yearlydot.ui.theme.YearlyDotTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * 연간 도트 그리드. 오늘까지의 칸만 탭할 수 있다(FR-08).
 * 색 외에도 오늘은 원형, 특별한 날은 테두리로 구분한다(NFR-07).
 *
 * @param specialBorders 특별한 날 → 테두리 색(ARGB)
 */
@Composable
fun YearGrid(
    today: LocalDate,
    colors: ThemeColors,
    specialBorders: Map<LocalDate, Int>,
    onDayClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    year: Int = today.year,
    columns: Int = 15
) {
    val days = remember(year) {
        List(YearGridCalculator.daysInYear(year)) { YearGridCalculator.dateAt(year, it) }
    }
    val formatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    val todayLabel = stringResource(R.string.grid_today)
    val specialLabel = stringResource(R.string.grid_special)

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items(days, key = { it.toEpochDay() }) { date ->
            val isToday = date == today
            val specialBorder = specialBorders[date]
            val description = listOfNotNull(
                date.format(formatter),
                todayLabel.takeIf { isToday },
                specialLabel.takeIf { specialBorder != null }
            ).joinToString(", ")

            DotCell(
                filled = !date.isAfter(today),
                isToday = isToday,
                specialBorder = specialBorder,
                colors = colors,
                description = description,
                onClick = { onDayClick(date) }
            )
        }
    }
}

/** 그리드 칸 하나. 설정 화면 미리보기에서도 같은 모양을 쓴다. [onClick]은 채운 칸에서만 동작한다. */
@Composable
fun DotCell(
    filled: Boolean,
    isToday: Boolean,
    specialBorder: Int?,
    colors: ThemeColors,
    modifier: Modifier = Modifier,
    description: String? = null,
    onClick: (() -> Unit)? = null
) {
    val shape = if (isToday) CircleShape else RoundedCornerShape(3.dp)
    val fill = when {
        isToday -> colors.today
        filled -> colors.filled
        else -> colors.empty
    }
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(Color(fill))
            .then(if (specialBorder != null) Modifier.border(2.dp, Color(specialBorder), shape) else Modifier)
            .then(if (onClick != null) Modifier.clickable(enabled = filled, onClick = onClick) else Modifier)
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier)
    )
}

@Preview(showBackground = true)
@Composable
private fun YearGridPreview() {
    YearlyDotTheme(dynamicColor = false) {
        YearGrid(
            today = PreviewSamples.today,
            colors = PreviewSamples.colors,
            specialBorders = PreviewSamples.specialBorders,
            onDayClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DotCellPreview() {
    val colors = PreviewSamples.colors
    YearlyDotTheme(dynamicColor = false) {
        // 채운 칸, 특별한 날, 오늘, 오늘+특별한 날, 빈 칸
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val cell = Modifier.size(32.dp)
            DotCell(filled = true, isToday = false, specialBorder = null, colors = colors, modifier = cell)
            DotCell(filled = true, isToday = false, specialBorder = colors.specialBorder, colors = colors, modifier = cell)
            DotCell(filled = true, isToday = true, specialBorder = null, colors = colors, modifier = cell)
            DotCell(filled = true, isToday = true, specialBorder = colors.specialBorder, colors = colors, modifier = cell)
            DotCell(filled = false, isToday = false, specialBorder = null, colors = colors, modifier = cell)
        }
    }
}
