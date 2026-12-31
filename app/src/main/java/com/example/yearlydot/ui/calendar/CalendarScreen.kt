package com.example.yearlydot.ui.calendar

import android.Manifest
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.yearlydot.R
import com.example.yearlydot.data.calendar.DeviceEvent
import com.example.yearlydot.data.model.DEFAULT_SPECIAL_BORDER_COLOR
import com.example.yearlydot.data.model.SpecialDay
import com.example.yearlydot.data.model.ThemeColors
import com.example.yearlydot.ui.PreviewSamples
import com.example.yearlydot.ui.print.PrintSheet
import com.example.yearlydot.ui.theme.YearlyDotTheme
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

private val CALENDAR_PERMISSIONS = arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)

private enum class PendingCalendarAction { Import, Export }

/**
 * 기본 캘린더 앱처럼 월 표의 칸마다 그날 일정·특별한 날·기록을 막대로 보여 주고,
 * 고른 날의 일정·기록은 아래 목록으로 보여 준다. 기록 편집은 [onOpenRecord]로 상세 화면에서 한다.
 */
@Composable
fun CalendarScreen(
    onOpenRecord: (LocalDate) -> Unit,
    viewModel: CalendarViewModel = viewModel(factory = CalendarViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedDay by viewModel.selectedDay.collectAsStateWithLifecycle()
    var showPrint by rememberSaveable { mutableStateOf(false) }
    var showExport by rememberSaveable { mutableStateOf(false) }
    var pending by rememberSaveable { mutableStateOf<PendingCalendarAction?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val permissionDenied = stringResource(R.string.calendar_permission_denied)
    val openSettings = stringResource(R.string.calendar_open_settings)
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        val granted = CALENDAR_PERMISSIONS.all { result[it] == true }
        when (pending) {
            PendingCalendarAction.Import -> if (result[Manifest.permission.READ_CALENDAR] == true) viewModel.setShowDeviceEvents(true)
            PendingCalendarAction.Export -> if (granted) showExport = true
            null -> Unit
        }
        val needed = if (pending == PendingCalendarAction.Import) result[Manifest.permission.READ_CALENDAR] == true else granted
        pending = null
        if (!needed) {
            // 두 번 거절하면 시스템이 더 묻지 않으므로 앱 설정으로 안내한다
            scope.launch {
                if (snackbar.showSnackbar(permissionDenied, actionLabel = openSettings) == SnackbarResult.ActionPerformed) {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                    )
                }
            }
        }
    }

    LifecycleResumeEffect(viewModel) {
        viewModel.refreshToday()
        onPauseOrDispose { }
    }

    CalendarContent(
        uiState = uiState,
        selectedDay = selectedDay,
        snackbar = snackbar,
        onPreviousMonth = viewModel::showPreviousMonth,
        onNextMonth = viewModel::showNextMonth,
        onToday = viewModel::showToday,
        onDayClick = viewModel::selectDate,
        onOpenRecord = onOpenRecord,
        onToggleDeviceEvents = { show ->
            if (!show) {
                viewModel.setShowDeviceEvents(false)
            } else {
                pending = PendingCalendarAction.Import
                permissionLauncher.launch(CALENDAR_PERMISSIONS)
            }
        },
        onExport = {
            pending = PendingCalendarAction.Export
            permissionLauncher.launch(CALENDAR_PERMISSIONS)
        },
        onPrint = { showPrint = true }
    )

    val month = uiState?.month
    if (showPrint && month != null) {
        PrintSheet(initialMonth = month, onDismiss = { showPrint = false })
    }
    if (showExport) {
        val doneMessage = stringResource(R.string.export_done)
        val partialMessage = stringResource(R.string.export_partial)
        ExportDialog(
            loadCalendars = viewModel::writableCalendars,
            lastCalendarId = viewModel::lastExportCalendarId,
            onDismiss = { showExport = false },
            onExport = { calendarId, special, memos ->
                showExport = false
                scope.launch {
                    val result = viewModel.export(calendarId, special, memos)
                    snackbar.showSnackbar(
                        if (result.failed == 0) doneMessage.format(result.exported)
                        else partialMessage.format(result.exported, result.failed)
                    )
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarContent(
    uiState: CalendarUiState?,
    selectedDay: SelectedDayState?,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToday: () -> Unit,
    onDayClick: (LocalDate) -> Unit,
    onOpenRecord: (LocalDate) -> Unit,
    onToggleDeviceEvents: (Boolean) -> Unit,
    onExport: () -> Unit,
    onPrint: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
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
                    TextButton(onClick = onToday) { Text(stringResource(R.string.calendar_today)) }
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Default.MoreVert, stringResource(R.string.more))
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            val showing = uiState?.showDeviceEvents == true
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.calendar_show_device_events)) },
                                trailingIcon = { if (showing) Icon(Icons.Default.Check, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    onToggleDeviceEvents(!showing)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.export_title)) },
                                onClick = {
                                    menuOpen = false
                                    onExport()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.print_title)) },
                                leadingIcon = { Icon(painterResource(R.drawable.ic_print), contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    onPrint()
                                }
                            )
                        }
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
        ) {
            WeekdayHeader(state.days.take(7).map { it.dayOfWeek })
            state.days.chunked(7).forEach { week ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(modifier = Modifier.fillMaxWidth()) {
                    week.forEach { date ->
                        DayCell(
                            date = date,
                            inMonth = date.month == state.month.month,
                            isToday = date == state.today,
                            isSelected = date == selectedDay?.date,
                            items = cellItems(state, date),
                            colors = state.colors,
                            onClick = { onDayClick(date) }
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            selectedDay?.let { day ->
                DayAgenda(
                    day = day,
                    colors = state.colors,
                    showDeviceEvents = state.showDeviceEvents,
                    onOpenRecord = { onOpenRecord(day.date) },
                    onEnableDeviceEvents = { onToggleDeviceEvents(true) }
                )
            }
        }
    }
}

// ── 월 표 ─────────────────────────────────────────────────────────

/** 칸 안 막대 하나 */
private data class CellItem(val label: String, val kind: Kind, val color: Int) {
    enum class Kind { Special, Event, Memo }
}

// 특별한 날 → 휴대폰 일정 → 기록 순으로 쌓는다
private fun cellItems(state: CalendarUiState, date: LocalDate): List<CellItem> = buildList {
    state.specialDays[date].orEmpty().forEach {
        add(CellItem(it.title, CellItem.Kind.Special, it.colorArgb ?: DEFAULT_SPECIAL_BORDER_COLOR))
    }
    state.deviceEvents[date].orEmpty().forEach {
        add(CellItem(it.title, CellItem.Kind.Event, it.color or 0xFF000000.toInt()))
    }
    state.memos[date]?.let { memo ->
        val firstLine = memo.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }.orEmpty()
        add(CellItem(firstLine, CellItem.Kind.Memo, state.colors.filled))
    }
}

@Composable
private fun WeekdayHeader(daysOfWeek: List<DayOfWeek>) {
    Row(modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 6.dp)) {
        daysOfWeek.forEach { day ->
            Text(
                text = day.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

private const val MAX_CELL_ITEMS = 3

@Composable
private fun RowScope.DayCell(
    date: LocalDate,
    inMonth: Boolean,
    isToday: Boolean,
    isSelected: Boolean,
    items: List<CellItem>,
    colors: ThemeColors,
    onClick: () -> Unit
) {
    val formatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    val description = (listOf(date.format(formatter)) +
        listOfNotNull(stringResource(R.string.grid_today).takeIf { isToday }) +
        items.map { it.label }).joinToString(", ")

    val todayColor = Color(colors.today)
    // 넘치면 마지막 줄을 "+N"으로 바꾼다
    val visible = if (items.size > MAX_CELL_ITEMS) items.take(MAX_CELL_ITEMS - 1) else items
    val hidden = items.size - visible.size

    Column(
        modifier = Modifier
            .weight(1f)
            .heightIn(min = 84.dp)
            .alpha(if (inMonth) 1f else 0.38f)
            .background(if (isSelected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f) else Color.Transparent)
            .clickable(onClick = onClick)
            .clearAndSetSemantics { contentDescription = description }
            .padding(horizontal = 2.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (isToday) todayColor else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                fontSize = 12.sp,
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                color = if (isToday) contentColorFor(todayColor) else MaterialTheme.colorScheme.onSurface
            )
        }
        visible.forEach { CellChip(it) }
        if (hidden > 0) {
            Text(
                text = stringResource(R.string.calendar_more_items, hidden),
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CellChip(item: CellItem) {
    val shape = RoundedCornerShape(3.dp)
    val color = Color(item.color)
    val modifier = Modifier
        .fillMaxWidth()
        .height(15.dp)
        .clip(shape)
        .then(
            when (item.kind) {
                CellItem.Kind.Event -> Modifier.background(color)
                CellItem.Kind.Special -> Modifier.border(1.dp, color, shape)
                CellItem.Kind.Memo -> Modifier.background(color.copy(alpha = 0.14f))
            }
        )
        .padding(horizontal = 3.dp)
    val textColor = when (item.kind) {
        CellItem.Kind.Event -> contentColorFor(color)
        else -> MaterialTheme.colorScheme.onSurface
    }
    Box(modifier = modifier, contentAlignment = Alignment.CenterStart) {
        Text(
            text = item.label,
            fontSize = 9.sp,
            lineHeight = 11.sp,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )
    }
}

private fun contentColorFor(background: Color) = if (background.luminance() > 0.5f) Color.Black else Color.White

// ── 고른 날 목록 ───────────────────────────────────────────────────

@Composable
private fun DayAgenda(
    day: SelectedDayState,
    colors: ThemeColors,
    showDeviceEvents: Boolean,
    onOpenRecord: () -> Unit,
    onEnableDeviceEvents: () -> Unit
) {
    val locale = Locale.getDefault()
    Column(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = stringResource(R.string.calendar_agenda_date, day.date.monthValue, day.date.dayOfMonth),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = day.date.dayOfWeek.getDisplayName(TextStyle.FULL, locale),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }

        day.specialDays.forEach { special ->
            AgendaRow(
                marker = { RingMarker(Color(special.colorArgb ?: DEFAULT_SPECIAL_BORDER_COLOR)) },
                title = special.title,
                subtitle = stringResource(if (special.repeatYearly) R.string.agenda_special_yearly else R.string.agenda_special)
            )
        }
        day.events.forEach { event ->
            AgendaRow(
                marker = { BarMarker(Color(event.color or 0xFF000000.toInt())) },
                title = event.title.ifBlank { stringResource(R.string.agenda_untitled) },
                subtitle = listOf(eventTime(event, day.date), event.calendarName).filter { it.isNotBlank() }.joinToString(" · ")
            )
        }

        // 기록: 있으면 앞부분을 보여 주고 누르면 상세로, 없으면 쓰러 가기
        val memo = day.memo.trim()
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(colors.filled).copy(alpha = 0.08f))
                .clickable(onClick = onOpenRecord)
                .padding(14.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.agenda_record),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = memo.ifEmpty { stringResource(R.string.calendar_no_memo) },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (memo.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (memo.isEmpty()) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = stringResource(R.string.calendar_add_record),
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }

        if (!showDeviceEvents) {
            TextButton(onClick = onEnableDeviceEvents, modifier = Modifier.padding(top = 0.dp)) {
                Text(stringResource(R.string.calendar_device_events_hint))
            }
        }
    }
}

@Composable
private fun AgendaRow(marker: @Composable () -> Unit, title: String, subtitle: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.width(16.dp), contentAlignment = Alignment.Center) { marker() }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotEmpty()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun BarMarker(color: Color) {
    Box(
        modifier = Modifier
            .width(4.dp)
            .height(34.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(color)
    )
}

@Composable
private fun RingMarker(color: Color) {
    Box(
        modifier = Modifier
            .size(12.dp)
            .border(2.dp, color, CircleShape)
    )
}

@Composable
private fun eventTime(event: DeviceEvent, day: LocalDate): String {
    if (event.allDay) return stringResource(R.string.agenda_all_day)
    val zone = ZoneId.systemDefault()
    val time = remember { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT) }
    val begin = Instant.ofEpochMilli(event.beginMillis).atZone(zone)
    val end = Instant.ofEpochMilli(event.endMillis).atZone(zone)
    // 여러 날에 걸친 일정은 그날 밖의 끝을 날짜로 보여 준다
    val beginText = if (begin.toLocalDate() == day) begin.format(time) else stringResource(R.string.agenda_continues)
    val endText = if (end.toLocalDate() == day) end.format(time) else ""
    return if (endText.isEmpty()) beginText else "$beginText – $endText"
}

@Preview(name = "Light", showBackground = true, heightDp = 1000)
@Preview(name = "Dark", showBackground = true, heightDp = 1000, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CalendarContentPreview() {
    val month = YearMonth.from(PreviewSamples.today)
    val today = PreviewSamples.today
    val zone = ZoneId.systemDefault()
    val meeting = DeviceEvent(
        eventId = 1, title = "팀 회의",
        beginMillis = today.atTime(10, 0).atZone(zone).toInstant().toEpochMilli(),
        endMillis = today.atTime(11, 0).atZone(zone).toInstant().toEpochMilli(),
        allDay = false, color = 0xFF039BE5.toInt(), calendarName = "업무"
    )
    YearlyDotTheme(dynamicColor = false) {
        CalendarContent(
            uiState = CalendarUiState(
                month = month,
                today = today,
                firstDayOfWeek = DayOfWeek.SUNDAY,
                days = calendarDays(month, DayOfWeek.SUNDAY),
                memos = PreviewSamples.memoDates.associateWith { "산책하고 책 읽음" },
                specialDays = PreviewSamples.specialDays.groupBy { it.date },
                deviceEvents = mapOf(today to listOf(meeting)),
                colors = PreviewSamples.colors,
                showDeviceEvents = true
            ),
            selectedDay = SelectedDayState(
                date = today,
                memo = "오늘은 일찍 일어나서 산책했다.",
                specialDays = emptyList<SpecialDay>(),
                events = listOf(meeting)
            ),
            onPreviousMonth = {},
            onNextMonth = {},
            onToday = {},
            onDayClick = {},
            onOpenRecord = {},
            onToggleDeviceEvents = {},
            onExport = {},
            onPrint = {}
        )
    }
}
