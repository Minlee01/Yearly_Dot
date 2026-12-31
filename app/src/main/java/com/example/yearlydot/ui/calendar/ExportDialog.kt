package com.example.yearlydot.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.yearlydot.R
import com.example.yearlydot.data.calendar.DeviceCalendarInfo

/** 내보낼 캘린더와 항목을 고른다. 권한을 받은 뒤에만 연다. */
@Composable
fun ExportDialog(
    loadCalendars: suspend () -> List<DeviceCalendarInfo>,
    lastCalendarId: suspend () -> Long?,
    onDismiss: () -> Unit,
    onExport: (calendarId: Long, specialDays: Boolean, memos: Boolean) -> Unit
) {
    // 회전 시 다시 불러오면 되는 목록이라 저장하지 않는다
    var calendars by remember { mutableStateOf<List<DeviceCalendarInfo>?>(null) }
    var selectedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var includeSpecial by rememberSaveable { mutableStateOf(true) }
    var includeMemos by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val list = loadCalendars()
        calendars = list
        if (selectedId == null) {
            val last = lastCalendarId()
            selectedId = list.firstOrNull { it.id == last }?.id ?: list.firstOrNull()?.id
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.export_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val list = calendars
                when {
                    list == null -> Text(stringResource(R.string.export_loading))
                    list.isEmpty() -> Text(stringResource(R.string.export_no_calendar))
                    else -> {
                        Text(stringResource(R.string.export_choose_calendar), style = MaterialTheme.typography.labelLarge)
                        list.forEach { calendar ->
                            CalendarOption(calendar, selected = calendar.id == selectedId, onSelect = { selectedId = calendar.id })
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        Text(stringResource(R.string.export_items), style = MaterialTheme.typography.labelLarge)
                        CheckOption(stringResource(R.string.export_special_days), includeSpecial) { includeSpecial = it }
                        CheckOption(stringResource(R.string.export_memos), includeMemos) { includeMemos = it }
                        Spacer(Modifier.size(4.dp))
                        Text(
                            stringResource(R.string.export_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            val id = selectedId
            TextButton(
                onClick = { if (id != null) onExport(id, includeSpecial, includeMemos) },
                enabled = id != null && (includeSpecial || includeMemos)
            ) { Text(stringResource(R.string.export_action)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun CalendarOption(calendar: DeviceCalendarInfo, selected: Boolean, onSelect: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(Color(calendar.color or 0xFF000000.toInt()))
        )
        Spacer(Modifier.width(8.dp))
        Column {
            Text(calendar.name, style = MaterialTheme.typography.bodyMedium)
            if (calendar.accountName.isNotBlank() && calendar.accountName != calendar.name) {
                Text(
                    calendar.accountName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CheckOption(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onChange)
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}
