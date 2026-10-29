package com.example.yearlydot.ui.settings

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.yearlydot.R
import com.example.yearlydot.data.model.ThemeColors
import com.example.yearlydot.ui.components.ColorPicker
import com.example.yearlydot.ui.components.DotCell
import com.example.yearlydot.ui.theme.YearlyDotTheme

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory)) {
    val themeColors by viewModel.themeColors.collectAsStateWithLifecycle()

    SettingsContent(
        themeColors = themeColors,
        onPresetClick = viewModel::applyPreset,
        onColorChange = viewModel::setColor
    )
}

/** @param initiallyExpanded 처음에 팔레트를 펼쳐 둘 칸 색(미리보기용) */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsContent(
    themeColors: ThemeColors?,
    onPresetClick: (ThemePreset) -> Unit,
    onColorChange: (ColorSlot, Int) -> Unit,
    initiallyExpanded: ColorSlot? = null
) {
    var expandedSlot by rememberSaveable { mutableStateOf(initiallyExpanded) }

    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.tab_settings)) }) }) { padding ->
        val colors = themeColors ?: return@Scaffold
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SectionTitle(stringResource(R.string.settings_preview))
            ThemePreview(colors, modifier = Modifier.padding(horizontal = 16.dp))

            SectionTitle(stringResource(R.string.settings_presets))
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemePresets.forEach { preset ->
                    PresetCard(
                        preset = preset,
                        isSelected = colors.presetId == preset.id,
                        onClick = { onPresetClick(preset) }
                    )
                }
            }

            SectionTitle(stringResource(R.string.settings_colors))
            ColorSlot.entries.forEach { slot ->
                ColorSlotRow(
                    slot = slot,
                    color = slot.get(colors),
                    expanded = expandedSlot == slot,
                    onToggle = { expandedSlot = if (expandedSlot == slot) null else slot },
                    onSelect = { onColorChange(slot, it) }
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

// 채운 칸·특별한 날·오늘·빈 칸이 모두 보이는 두 줄짜리 미니 그리드
@Composable
private fun ThemePreview(colors: ThemeColors, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.settings_preview)
    Column(
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        repeat(PREVIEW_ROWS) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(PREVIEW_COLUMNS) { column ->
                    val index = row * PREVIEW_COLUMNS + column
                    DotCell(
                        filled = index <= PREVIEW_TODAY,
                        isToday = index == PREVIEW_TODAY,
                        specialBorder = colors.specialBorder.takeIf { index == PREVIEW_SPECIAL },
                        colors = colors,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PresetCard(preset: ThemePreset, isSelected: Boolean, onClick: () -> Unit) {
    OutlinedCard(
        onClick = onClick,
        border = if (isSelected) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        },
        modifier = Modifier.semantics { selected = isSelected }
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                ColorSlot.entries.forEach { slot -> ColorDot(slot.get(preset.colors), size = 16) }
            }
            Text(stringResource(preset.name), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun ColorSlotRow(
    slot: ColorSlot,
    color: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    onSelect: (Int) -> Unit
) {
    Column {
        ListItem(
            headlineContent = { Text(stringResource(slot.label)) },
            trailingContent = { ColorDot(color, size = 28) },
            modifier = Modifier
                .clickable(onClick = onToggle)
                .semantics { stateDescription = "#%06X".format(color and 0xFFFFFF) }
        )
        AnimatedVisibility(visible = expanded) {
            ColorPicker(
                selected = color,
                onSelect = onSelect,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun ColorDot(color: Int, size: Int) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .background(Color(color), CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
    )
}

@Preview(name = "Light", showBackground = true, heightDp = 1000)
@Preview(name = "Dark", showBackground = true, heightDp = 1000, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SettingsContentPreview() {
    YearlyDotTheme(dynamicColor = false) {
        SettingsContent(
            themeColors = ThemePresets[1].colors,
            onPresetClick = {},
            onColorChange = { _, _ -> },
            initiallyExpanded = ColorSlot.Filled
        )
    }
}

private const val PREVIEW_ROWS = 2
private const val PREVIEW_COLUMNS = 14
private const val PREVIEW_TODAY = 16
private const val PREVIEW_SPECIAL = 9
