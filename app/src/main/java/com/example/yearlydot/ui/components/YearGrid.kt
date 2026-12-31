package com.example.yearlydot.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.yearlydot.R
import com.example.yearlydot.data.model.DEFAULT_SPECIAL_BORDER_COLOR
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
 * 스크롤하지 않는다. 주어진 너비·높이 안에 모든 칸이 들어가도록 정사각형 칸 크기를 정하고,
 * 남는 너비는 가운데 정렬한다.
 *
 * @param specialBorders 특별한 날 → 테두리 색(ARGB)
 * @param columns 열 수를 고정하려면 지정한다. null이면 [AutoColumnRange] 안에서 칸이 가장 커지는 열 수를 고른다.
 *   높이 제한이 없으면(스크롤 안 등) 자동 계산을 할 수 없어 [DefaultColumns]로 너비 기준으로 그린다.
 */
@Composable
fun YearGrid(
    today: LocalDate,
    colors: ThemeColors,
    specialBorders: Map<LocalDate, Int>,
    onDayClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    year: Int = today.year,
    columns: Int? = null
) {
    val days = remember(year) {
        List(YearGridCalculator.daysInYear(year)) { YearGridCalculator.dateAt(year, it) }
    }
    val formatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    val todayLabel = stringResource(R.string.grid_today)
    val specialLabel = stringResource(R.string.grid_special)

    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.TopCenter) {
        val height = maxHeight.takeIf { constraints.hasBoundedHeight }
        val candidates = when {
            columns != null -> listOf(columns)
            height == null -> listOf(DefaultColumns)
            else -> AutoColumnRange.toList()
        }
        // 정사각형 칸이 가장 커지는 열 수. 같으면 열이 적은 쪽(먼저 나온 쪽)을 쓴다
        val (gridColumns, cellSize) = candidates
            .map { it to cellSizeFor(days.size, it, maxWidth, height) }
            .maxBy { it.second.value }

        Column(verticalArrangement = Arrangement.spacedBy(GridSpacing)) {
            days.chunked(gridColumns).forEach { week ->
                Row(horizontalArrangement = Arrangement.spacedBy(GridSpacing)) {
                    week.forEach { date ->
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
                            onClick = { onDayClick(date) },
                            modifier = Modifier.size(cellSize)
                        )
                    }
                }
            }
        }
    }
}

private val GridSpacing = 4.dp
private const val DefaultColumns = 15
private val AutoColumnRange = 12..24

/** [count]칸을 [columns]열로 [width]×[height] 안에 넣을 때 정사각형 칸 한 변의 최대 길이 */
private fun cellSizeFor(count: Int, columns: Int, width: Dp, height: Dp?): Dp {
    val rows = (count + columns - 1) / columns
    val byWidth = (width - GridSpacing * (columns - 1)) / columns
    val byHeight = height?.let { (it - GridSpacing * (rows - 1)) / rows } ?: byWidth
    return minOf(byWidth, byHeight).coerceAtLeast(0.dp)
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
    val shape =RoundedCornerShape(3.dp)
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
            DotCell(filled = true, isToday = false, specialBorder = DEFAULT_SPECIAL_BORDER_COLOR, colors = colors, modifier = cell)
            DotCell(filled = true, isToday = true, specialBorder = null, colors = colors, modifier = cell)
            DotCell(filled = true, isToday = true, specialBorder = DEFAULT_SPECIAL_BORDER_COLOR, colors = colors, modifier = cell)
            DotCell(filled = false, isToday = false, specialBorder = null, colors = colors, modifier = cell)
        }
    }
}
