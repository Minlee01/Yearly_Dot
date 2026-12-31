package com.example.yearlydot.ui.settings

import android.content.res.Configuration
import androidx.activity.compose.LocalActivity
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.yearlydot.R
import com.example.yearlydot.data.model.DEFAULT_SPECIAL_BORDER_COLOR
import com.example.yearlydot.data.model.ThemeColors
import com.example.yearlydot.ui.components.ColorPicker
import com.example.yearlydot.ui.backup.BackupSection
import com.example.yearlydot.ui.components.DotCell
import com.example.yearlydot.ui.theme.YearlyDotTheme

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory)) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // 적용하지 않은 채 설정 탭을 떠나거나 앱을 내리면 편집 중인 조합은 버린다(화면 회전은 제외)
    val activity = LocalActivity.current
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (activity?.isChangingConfigurations != true) viewModel.cancel()
    }

    SettingsContent(
        uiState = uiState,
        onPresetClick = viewModel::selectPreset,
        onRecentClick = viewModel::selectRecent,
        onColorChange = viewModel::setColor,
        onApply = viewModel::apply,
        onCancel = viewModel::cancel,
        footer = {
            SectionTitle(stringResource(R.string.backup_section))
            BackupSection()
        }
    )
}

/** @param initiallyExpanded 처음에 컬러 휠을 펼쳐 둘 칸 색(미리보기용) */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsContent(
    uiState: SettingsUiState?,
    onPresetClick: (ThemePreset) -> Unit,
    onRecentClick: (ThemeColors) -> Unit,
    onColorChange: (ColorSlot, Int) -> Unit,
    onApply: () -> Unit,
    onCancel: () -> Unit,
    initiallyExpanded: ColorSlot? = null,
    footer: @Composable () -> Unit = {}
) {
    var expandedSlot by rememberSaveable { mutableStateOf(initiallyExpanded) }

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.tab_settings)) }) },
        // 색을 바꾸면 미리보기로 확인한 뒤 여기서 적용한다
        bottomBar = {
            AnimatedVisibility(visible = uiState?.hasChanges == true) {
                ApplyBar(onApply = onApply, onCancel = onCancel)
            }
        }
    ) { padding ->
        val state = uiState ?: return@Scaffold
        val colors = state.colors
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
                    val name = stringResource(preset.name)
                    ThemeCard(
                        colors = preset.colors,
                        label = name,
                        description = name,
                        isSelected = colors.presetId == preset.id,
                        onClick = { onPresetClick(preset) }
                    )
                }
            }

            if (state.recentThemes.isNotEmpty()) {
                SectionTitle(stringResource(R.string.settings_recent))
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.recentThemes.forEachIndexed { index, recent ->
                        ThemeCard(
                            colors = recent,
                            label = null,
                            description = stringResource(R.string.settings_recent_item, index + 1),
                            isSelected = colors.presetId == null && colors == recent,
                            onClick = { onRecentClick(recent) }
                        )
                    }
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
            footer()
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
                        specialBorder = DEFAULT_SPECIAL_BORDER_COLOR.takeIf { index == PREVIEW_SPECIAL },
                        colors = colors,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ApplyBar(onApply: () -> Unit, onCancel: () -> Unit) {
    Surface(tonalElevation = 3.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
        ) {
            OutlinedButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) }
            Button(onClick = onApply) { Text(stringResource(R.string.apply)) }
        }
    }
}

/** 프리셋·최근 조합 카드. [label]이 없으면 색 점만 보여 준다 */
@Composable
private fun ThemeCard(
    colors: ThemeColors,
    label: String?,
    description: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    OutlinedCard(
        onClick = onClick,
        border = if (isSelected) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        },
        modifier = Modifier.semantics {
            selected = isSelected
            contentDescription = description
        }
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                ColorSlot.entries.forEach { slot -> ColorDot(slot.get(colors), size = 16) }
            }
            if (label != null) Text(label, style = MaterialTheme.typography.labelLarge)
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
            uiState = SettingsUiState(
                colors = ThemePresets[1].colors,
                hasChanges = true,
                recentThemes = listOf(
                    ThemePresets[2].colors.copy(presetId = null),
                    ThemePresets[3].colors.copy(presetId = null)
                )
            ),
            onPresetClick = {},
            onRecentClick = {},
            onColorChange = { _, _ -> },
            onApply = {},
            onCancel = {},
            initiallyExpanded = ColorSlot.Filled
        )
    }
}

private const val PREVIEW_ROWS = 2
private const val PREVIEW_COLUMNS = 14
private const val PREVIEW_TODAY = 16
private const val PREVIEW_SPECIAL = 9
