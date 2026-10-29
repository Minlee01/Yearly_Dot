package com.example.yearlydot.ui.special

import android.content.res.Configuration
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.yearlydot.R
import com.example.yearlydot.data.model.SpecialDay
import com.example.yearlydot.ui.PreviewSamples
import com.example.yearlydot.ui.components.ColorPicker
import com.example.yearlydot.ui.theme.YearlyDotTheme
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun SpecialDayScreen(viewModel: SpecialDayViewModel = viewModel(factory = SpecialDayViewModel.Factory)) {
    val specialDays by viewModel.specialDays.collectAsStateWithLifecycle()
    val defaultBorder by viewModel.defaultBorder.collectAsStateWithLifecycle()

    SpecialDayContent(
        specialDays = specialDays,
        defaultBorder = defaultBorder,
        onAdd = viewModel::startAdd,
        onEdit = viewModel::startEdit
    )

    viewModel.draft?.let { draft ->
        SpecialDayEditorSheet(
            draft = draft,
            onChange = viewModel::updateDraft,
            onSave = viewModel::saveDraft,
            onDelete = viewModel::deleteDraft,
            onDismiss = viewModel::dismissEditor
        )
    }
}

/** @param specialDays 날짜순 목록. null은 불러오는 중 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpecialDayContent(
    specialDays: List<SpecialDay>?,
    defaultBorder: Int,
    onAdd: () -> Unit,
    onEdit: (SpecialDay) -> Unit
) {
    val formatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.tab_special)) }) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.special_add))
            }
        }
    ) { padding ->
        val days = specialDays ?: return@Scaffold
        if (days.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(R.string.special_empty))
            }
        } else {
            LazyColumn(modifier = Modifier.padding(padding)) {
                items(days, key = { it.id }) { day ->
                    SpecialDayItem(
                        day = day,
                        borderColor = day.colorArgb ?: defaultBorder,
                        dateText = day.date.format(formatter),
                        onClick = { onEdit(day) }
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun SpecialDayItem(day: SpecialDay, borderColor: Int, dateText: String, onClick: () -> Unit) {
    val repeatLabel = stringResource(R.string.special_repeat_badge)
    ListItem(
        headlineContent = { Text(day.title) },
        supportingContent = { Text(if (day.repeatYearly) "$dateText · $repeatLabel" else dateText) },
        // 그리드와 같은 모양(테두리 원)으로 색을 보여 준다
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .border(3.dp, Color(borderColor), CircleShape)
            )
        },
        modifier = Modifier.clickable(onClick = onClick)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpecialDayEditorSheet(
    draft: SpecialDayDraft,
    onChange: ((SpecialDayDraft) -> SpecialDayDraft) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        SpecialDayEditor(
            draft = draft,
            onChange = onChange,
            onPickDate = { showDatePicker = true },
            onSave = onSave,
            onDelete = onDelete,
            modifier = Modifier.verticalScroll(rememberScrollState())
        )
    }

    if (showDatePicker) {
        // DatePicker는 UTC 자정 기준 millis를 쓴다
        val state = rememberDatePickerState(
            initialSelectedDateMillis = draft.date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        val date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        onChange { it.copy(date = date) }
                    }
                    showDatePicker = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.cancel)) }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

// BottomSheet 안의 편집 폼. 시트 없이 미리보기할 수 있게 분리했다.
@Composable
private fun SpecialDayEditor(
    draft: SpecialDayDraft,
    onChange: ((SpecialDayDraft) -> SpecialDayDraft) -> Unit,
    onPickDate: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL) }

    Column(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(if (draft.isNew) R.string.special_add else R.string.special_edit),
            style = MaterialTheme.typography.titleLarge
        )
        OutlinedTextField(
            value = draft.title,
            onValueChange = { title -> onChange { it.copy(title = title) } },
            label = { Text(stringResource(R.string.special_title_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedButton(onClick = onPickDate, modifier = Modifier.fillMaxWidth()) {
            Text(draft.date.format(formatter))
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) { role = Role.Switch }
                .clickable { onChange { it.copy(repeatYearly = !it.repeatYearly) } }
        ) {
            Text(stringResource(R.string.special_repeat), modifier = Modifier.weight(1f))
            Switch(checked = draft.repeatYearly, onCheckedChange = null)
        }
        Text(stringResource(R.string.special_color), style = MaterialTheme.typography.titleSmall)
        ColorPicker(
            selected = draft.colorArgb,
            onSelect = { color -> onChange { it.copy(colorArgb = color) } },
            onSelectDefault = { onChange { it.copy(colorArgb = null) } }
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!draft.isNew) {
                TextButton(onClick = onDelete) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.weight(1f))
            Button(onClick = onSave, enabled = draft.canSave) {
                Text(stringResource(R.string.save))
            }
        }
    }
}

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SpecialDayContentPreview() {
    YearlyDotTheme(dynamicColor = false) {
        SpecialDayContent(
            specialDays = PreviewSamples.specialDays,
            defaultBorder = PreviewSamples.colors.specialBorder,
            onAdd = {},
            onEdit = {}
        )
    }
}

@Preview(name = "Empty", showBackground = true)
@Composable
private fun SpecialDayContentEmptyPreview() {
    YearlyDotTheme(dynamicColor = false) {
        SpecialDayContent(specialDays = emptyList(), defaultBorder = PreviewSamples.colors.specialBorder, onAdd = {}, onEdit = {})
    }
}

@Preview(name = "Editor", showBackground = true)
@Composable
private fun SpecialDayEditorPreview() {
    val day = PreviewSamples.specialDays[1]
    YearlyDotTheme(dynamicColor = false) {
        Surface {
            SpecialDayEditor(
                draft = SpecialDayDraft(day.id, day.date, day.title, day.colorArgb, day.repeatYearly),
                onChange = {},
                onPickDate = {},
                onSave = {},
                onDelete = {}
            )
        }
    }
}
