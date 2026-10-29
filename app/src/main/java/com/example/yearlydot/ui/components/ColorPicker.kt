package com.example.yearlydot.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.yearlydot.R
import com.example.yearlydot.ui.theme.YearlyDotTheme

/** 팔레트 색(ARGB). 기본 테마와 프리셋 색이 모두 들어 있다. */
val PaletteColors: List<Int> = listOf(
    0xFFE53935, 0xFFD81B60, 0xFF8E24AA, 0xFF5E35B1, 0xFF3949AB, 0xFF1E88E5,
    0xFF039BE5, 0xFF00ACC1, 0xFF00897B, 0xFF43A047, 0xFF2E7D32, 0xFF7CB342,
    0xFFC0CA33, 0xFFFDD835, 0xFFFFB300, 0xFFFB8C00, 0xFFFF7043, 0xFFF4511E,
    0xFFFFCDD2, 0xFFF8BBD0, 0xFFBBDEFB, 0xFFB2DFDB, 0xFFC8E6C9, 0xFFFFF9C4,
    0xFFFFFFFF, 0xFFE0E0E0, 0xFFBDBDBD, 0xFF757575, 0xFF424242, 0xFF000000
).map { it.toInt() }

/**
 * 직접 구현한 팔레트 그리드 색 선택기.
 *
 * @param selected 선택된 색. [onSelectDefault]가 있으면 null은 "테마 기본"을 뜻한다.
 * @param onSelectDefault 주어지면 맨 앞에 "테마 기본" 칸을 보여 준다.
 */
@Composable
fun ColorPicker(
    selected: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onSelectDefault: (() -> Unit)? = null,
    columns: Int = 6
) {
    val items: List<Int?> = buildList {
        if (onSelectDefault != null) add(null)
        addAll(PaletteColors)
    }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { color ->
                    Swatch(
                        color = color,
                        isSelected = color == selected,
                        onClick = { if (color == null) onSelectDefault?.invoke() else onSelect(color) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun Swatch(color: Int?, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val defaultLabel = stringResource(R.string.color_default)
    val fill = color?.let(::Color) ?: MaterialTheme.colorScheme.surfaceVariant
    val onFill = if (fill.luminance() > 0.5f) Color.Black else Color.White
    val description = color?.let { "#%06X".format(it and 0xFFFFFF) } ?: defaultLabel

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(fill)
            // 흰색 등 배경과 비슷한 색도 보이게 외곽선을 둔다. 선택은 색이 아니라 굵은 테두리와 체크로 구분한다.
            .border(
                width = if (isSelected) 3.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = CircleShape
            )
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        when {
            isSelected -> Icon(Icons.Default.Check, contentDescription = null, tint = if (color == null) MaterialTheme.colorScheme.onSurfaceVariant else onFill)
            color == null -> Text(defaultLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Preview(name = "Palette", showBackground = true)
@Composable
private fun ColorPickerPreview() {
    YearlyDotTheme(dynamicColor = false) {
        ColorPicker(selected = PaletteColors[10], onSelect = {}, modifier = Modifier.padding(16.dp))
    }
}

@Preview(name = "With default, dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ColorPickerWithDefaultPreview() {
    YearlyDotTheme(dynamicColor = false) {
        Surface {
            ColorPicker(selected = null, onSelect = {}, onSelectDefault = {}, modifier = Modifier.padding(16.dp))
        }
    }
}
