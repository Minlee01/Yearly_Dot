package com.example.yearlydot.ui.special

import android.content.res.Configuration
import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.platform.LocalContext
import com.example.yearlydot.data.calendar.DeviceCalendarInfo
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.IconButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.LifecycleResumeEffect
import java.time.LocalDate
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
import com.example.yearlydot.data.model.DEFAULT_SPECIAL_BORDER_COLOR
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
    var today by remember { mutableStateOf(LocalDate.now()) }
    LifecycleResumeEffect(Unit) {
        today = LocalDate.now()   // 자정을 넘겨 돌아오면 D-day를 다시 센다
        onPauseOrDispose { }
    }

    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbar.showSnackbar(context.getString(it)) }
    }

    // "휴대폰 캘린더에도 추가"를 켤 때만 권한을 묻는다(필요한 순간에 요청)
    val permissionDenied = stringResource(R.string.calendar_permission_denied)
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.all { it }) {
            viewModel.enableCalendar()
        } else {
            // 시트가 열려 있어 스낵바가 가려지므로 토스트로 알린다
            Toast.makeText(context, permissionDenied, Toast.LENGTH_LONG).show()
        }
    }

    SpecialDayContent(
        specialDays = specialDays,
        today = today,
        defaultBorder = DEFAULT_SPECIAL_BORDER_COLOR,
        onAdd = viewModel::startAdd,
        onEdit = viewModel::startEdit,
        snackbar = snackbar
    )

    viewModel.draft?.let { draft ->
        SpecialDayEditorSheet(
            draft = draft,
            calendars = viewModel.calendars,
            onToggleCalendar = { on ->
                when {
                    !on -> viewModel.disableCalendar()
                    viewModel.canWriteCalendar() -> viewModel.enableCalendar()
                    else -> permissionLauncher.launch(
                        arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
                    )
                }
            },
            onChange = viewModel::updateDraft,
            onSave = viewModel::saveDraft,
            onDelete = viewModel::deleteDraft,
            onDismiss = viewModel::dismissEditor
        )
    }
}

/**
 * 저장한 날이 많아져도 찾기 쉽게: 다가오는 날을 먼저 월별로, 지난 날은 접어서 연도별로 보여 주고 이름 검색을 둔다.
 * @param specialDays 날짜순 목록. null은 불러오는 중
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun SpecialDayContent(
    specialDays: List<SpecialDay>?,
    today: LocalDate,
    defaultBorder: Int,
    onAdd: () -> Unit,
    onEdit: (SpecialDay) -> Unit,
    snackbar: SnackbarHostState = remember { SnackbarHostState() }
) {
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var pastExpanded by rememberSaveable { mutableStateOf(false) }
    val groups = remember(specialDays, today, query) {
        specialDays?.let { groupSpecialDays(it, today, query) }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = {
                    if (searching) {
                        SearchField(query = query, onQueryChange = { query = it })
                    } else {
                        Text(stringResource(R.string.tab_special))
                    }
                },
                actions = {
                    if (searching) {
                        IconButton(onClick = {
                            searching = false
                            query = ""
                        }) { Icon(Icons.Default.Close, stringResource(R.string.close)) }
                    } else if (!specialDays.isNullOrEmpty()) {
                        IconButton(onClick = { searching = true }) {
                            Icon(Icons.Default.Search, stringResource(R.string.special_search))
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.special_add))
            }
        }
    ) { padding ->
        val days = specialDays ?: return@Scaffold
        val grouped = groups ?: return@Scaffold
        if (days.isEmpty() || grouped.isEmpty) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    stringResource(if (days.isEmpty()) R.string.special_empty else R.string.special_no_result),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@Scaffold
        }
        // 검색 중에는 지난 날도 펼쳐서 결과를 바로 보여 준다
        val showPast = pastExpanded || query.isNotBlank()

        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(bottom = 88.dp)   // FAB에 마지막 줄이 가리지 않게
        ) {
            grouped.upcoming.forEach { (month, rows) ->
                stickyHeader(key = "m$month") {
                    SectionHeader(stringResource(R.string.calendar_title, month.year, month.monthValue))
                }
                items(rows, key = { "u${it.day.id}" }) { row ->
                    SpecialDayItem(row, row.day.colorArgb ?: defaultBorder, onClick = { onEdit(row.day) })
                }
            }
            if (grouped.pastCount > 0) {
                item(key = "past") {
                    PastToggle(
                        count = grouped.pastCount,
                        expanded = showPast,
                        onToggle = { pastExpanded = !pastExpanded },
                        enabled = query.isBlank()
                    )
                }
                if (showPast) {
                    grouped.past.forEach { (year, rows) ->
                        stickyHeader(key = "y$year") {
                            SectionHeader(stringResource(R.string.special_year_header, year))
                        }
                        items(rows, key = { "p${it.day.id}" }) { row ->
                            SpecialDayItem(row, row.day.colorArgb ?: defaultBorder, onClick = { onEdit(row.day) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    val style = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.onSurface)
    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        textStyle = style,
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester),
        decorationBox = { inner ->
            Box {
                if (query.isEmpty()) {
                    Text(
                        stringResource(R.string.special_search_hint),
                        style = style,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                inner()
            }
        }
    )
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp)
    )
}

@Composable
private fun PastToggle(count: Int, expanded: Boolean, enabled: Boolean, onToggle: () -> Unit) {
    val rotation by animateFloatAsState(if (expanded) 180f else 0f, label = "chevron")
    Column {
        HorizontalDivider(modifier = Modifier.padding(top = 8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled, onClick = onToggle)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Text(stringResource(R.string.special_past), style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.width(8.dp))
            Text(
                count.toString(),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.weight(1f))
            Icon(
                Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                modifier = Modifier.rotate(rotation)
            )
        }
    }
}

@Composable
private fun SpecialDayItem(row: SpecialDayRow, borderColor: Int, onClick: () -> Unit) {
    val formatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    val dateText = row.date.format(formatter)
    val repeatLabel = stringResource(R.string.special_repeat_badge)
    ListItem(
        headlineContent = { Text(row.day.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = { Text(if (row.day.repeatYearly) "$dateText · $repeatLabel" else dateText) },
        // 그리드와 같은 모양(테두리 원)으로 색을 보여 준다
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .border(3.dp, Color(borderColor), CircleShape)
            )
        },
        trailingContent = {
            when {
                row.daysUntil == 0L -> Text(
                    stringResource(R.string.special_today),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                row.daysUntil > 0 -> Text(
                    stringResource(R.string.special_dday, row.daysUntil),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        modifier = Modifier.clickable(onClick = onClick)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpecialDayEditorSheet(
    draft: SpecialDayDraft,
    calendars: List<DeviceCalendarInfo>?,
    onToggleCalendar: (Boolean) -> Unit,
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
            calendars = calendars,
            onToggleCalendar = onToggleCalendar,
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
    calendars: List<DeviceCalendarInfo>?,
    onToggleCalendar: (Boolean) -> Unit,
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
        CalendarOption(
            draft = draft,
            calendars = calendars,
            onToggle = onToggleCalendar,
            onPickCalendar = { id -> onChange { it.copy(calendarId = id) } }
        )
        Text(stringResource(R.string.special_color), style = MaterialTheme.typography.titleSmall)
        ColorPicker(
            selected = draft.colorArgb,
            onSelect = { color -> onChange { it.copy(colorArgb = color) } }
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

/**
 * "휴대폰 캘린더에도 추가" 스위치. 기본은 꺼져 있고, 켜면 넣을 캘린더를 고른다.
 * 이미 연결된 날은 어디에 연결됐는지와 끄면 어떻게 되는지를 미리 알려 준다.
 */
@Composable
private fun CalendarOption(
    draft: SpecialDayDraft,
    calendars: List<DeviceCalendarInfo>?,
    onToggle: (Boolean) -> Unit,
    onPickCalendar: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) { role = Role.Switch }
                .clickable { onToggle(!draft.addToCalendar) }
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.special_add_to_calendar))
                val hint = when {
                    draft.linked && draft.addToCalendar -> R.string.special_calendar_linked_hint
                    draft.linked -> R.string.special_calendar_unlink_hint
                    else -> R.string.special_calendar_hint
                }
                Text(
                    stringResource(hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (draft.linked && !draft.addToCalendar) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(12.dp))
            Switch(checked = draft.addToCalendar, onCheckedChange = null)
        }
        // 새로 연결할 때만 캘린더를 고른다
        if (draft.addToCalendar && !draft.linked) {
            when {
                calendars == null -> Text(
                    stringResource(R.string.export_loading),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                calendars.isEmpty() -> Text(
                    stringResource(R.string.export_no_calendar),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
                else -> CalendarPicker(calendars, draft.calendarId, onPickCalendar)
            }
        }
    }
}

@Composable
private fun CalendarPicker(calendars: List<DeviceCalendarInfo>, selectedId: Long?, onPick: (Long) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val selected = calendars.firstOrNull { it.id == selectedId }
    Box {
        OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
            selected?.let { CalendarColorDot(it.color) }
            Spacer(Modifier.width(8.dp))
            Text(
                selected?.name ?: stringResource(R.string.export_choose_calendar),
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            calendars.forEach { calendar ->
                DropdownMenuItem(
                    leadingIcon = { CalendarColorDot(calendar.color) },
                    text = {
                        Column {
                            Text(calendar.name)
                            if (calendar.accountName.isNotBlank() && calendar.accountName != calendar.name) {
                                Text(
                                    calendar.accountName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    onClick = {
                        onPick(calendar.id)
                        open = false
                    }
                )
            }
        }
    }
}

@Composable
private fun CalendarColorDot(color: Int) {
    Box(
        modifier = Modifier
            .size(10.dp)
            .background(Color(color or 0xFF000000.toInt()), CircleShape)
    )
}

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SpecialDayContentPreview() {
    YearlyDotTheme(dynamicColor = false) {
        SpecialDayContent(
            specialDays = PreviewSamples.specialDays,
            today = PreviewSamples.today,
            defaultBorder = DEFAULT_SPECIAL_BORDER_COLOR,
            onAdd = {},
            onEdit = {}
        )
    }
}

@Preview(name = "Empty", showBackground = true)
@Composable
private fun SpecialDayContentEmptyPreview() {
    YearlyDotTheme(dynamicColor = false) {
        SpecialDayContent(specialDays = emptyList(), today = PreviewSamples.today, defaultBorder = DEFAULT_SPECIAL_BORDER_COLOR, onAdd = {}, onEdit = {})
    }
}

@Preview(name = "Editor", showBackground = true)
@Composable
private fun SpecialDayEditorPreview() {
    val day = PreviewSamples.specialDays[1]
    YearlyDotTheme(dynamicColor = false) {
        Surface {
            SpecialDayEditor(
                draft = SpecialDayDraft(
                    day.id, day.date, day.title, day.colorArgb ?: DEFAULT_SPECIAL_BORDER_COLOR, day.repeatYearly,
                    addToCalendar = true, calendarId = 1
                ),
                calendars = listOf(DeviceCalendarInfo(1, "개인", "me@example.com", 0xFF039BE5.toInt())),
                onToggleCalendar = {},
                onChange = {},
                onPickDate = {},
                onSave = {},
                onDelete = {}
            )
        }
    }
}
