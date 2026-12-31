package com.example.yearlydot.ui.detail

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.yearlydot.R
import com.example.yearlydot.data.model.DEFAULT_SPECIAL_BORDER_COLOR
import com.example.yearlydot.data.model.SpecialDay
import com.example.yearlydot.domain.YearGridCalculator
import com.example.yearlydot.ui.PreviewSamples
import com.example.yearlydot.ui.theme.YearlyDotTheme
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun DayDetailScreen(
    onBack: () -> Unit,
    viewModel: DayDetailViewModel = viewModel(factory = DayDetailViewModel.Factory)
) {
    val specialDays by viewModel.specialDays.collectAsStateWithLifecycle()

    // 저장 버튼은 없다. 뒤로가기·홈 버튼·다른 앱 전환 등 어떤 식으로 벗어나도 저장한다(FR-19)
    val leave = {
        viewModel.flush()
        onBack()
    }
    BackHandler(onBack = leave)
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.flush() }

    DayDetailContent(
        date = viewModel.date,
        memo = viewModel.memo,
        isLoaded = viewModel.isLoaded,
        canEdit = viewModel.canEdit,
        saveStatus = viewModel.saveStatus,
        specialDays = specialDays,
        onMemoChange = viewModel::onMemoChange,
        onClear = viewModel::clearMemo,
        onBack = leave
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayDetailContent(
    date: LocalDate,
    memo: String,
    isLoaded: Boolean,
    canEdit: Boolean,
    saveStatus: SaveStatus,
    specialDays: List<SpecialDay>,
    onMemoChange: (String) -> Unit,
    onClear: () -> Unit,
    onBack: () -> Unit
) {
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    val editable = canEdit && isLoaded

    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    SaveStatusLabel(saveStatus)
                    if (editable && memo.isNotEmpty()) {
                        IconButton(onClick = { confirmClear = true }) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.detail_clear))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .padding(horizontal = 24.dp)
        ) {
            DateHeader(date)
            if (specialDays.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                SpecialDayTags(specialDays)
            }
            Spacer(Modifier.height(20.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(20.dp))

            if (canEdit) {
                MemoField(
                    memo = memo,
                    enabled = editable,
                    onMemoChange = onMemoChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
                Text(
                    text = stringResource(R.string.detail_char_count, memo.length),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(vertical = 12.dp)
                )
            } else {
                LockedNotice()
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            text = { Text(stringResource(R.string.detail_clear_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    onClear()
                    confirmClear = false
                }) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

/** 큰 날짜 숫자 + 요일/연월 + 올해 몇 번째 날인지 */
@Composable
private fun DateHeader(date: LocalDate) {
    val locale = Locale.getDefault()
    Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = date.dayOfMonth.toString(),
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 64.sp,
                lineHeight = 64.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-2).sp
            )
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.padding(bottom = 6.dp).weight(1f)) {
            Text(
                text = date.dayOfWeek.getDisplayName(TextStyle.FULL, locale),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = stringResource(R.string.calendar_title, date.year, date.monthValue),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = stringResource(
                R.string.detail_day_of_year,
                date.dayOfYear,
                YearGridCalculator.daysInYear(date.year)
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )
    }
}

// 그리드·특별한 날 목록과 같은 "테두리 원"으로 표시한다
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpecialDayTags(specialDays: List<SpecialDay>) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        specialDays.forEach { day ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .border(2.dp, Color(day.colorArgb ?: DEFAULT_SPECIAL_BORDER_COLOR), CircleShape)
                )
                Spacer(Modifier.width(8.dp))
                Text(day.title, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun MemoField(
    memo: String,
    enabled: Boolean,
    onMemoChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    // 빈 날에 들어오면 바로 쓸 수 있게 키보드를 올린다. 이미 쓴 날은 읽기부터 하도록 그대로 둔다
    var autoFocused by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(enabled) {
        if (enabled && !autoFocused) {
            autoFocused = true
            if (memo.isEmpty()) focusRequester.requestFocus()
        }
    }

    val textStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = 17.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp,
        color = MaterialTheme.colorScheme.onSurface
    )
    BasicTextField(
        value = memo,
        onValueChange = onMemoChange,
        enabled = enabled,
        textStyle = textStyle,
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        modifier = modifier.focusRequester(focusRequester),
        decorationBox = { inner ->
            Box {
                if (memo.isEmpty()) {
                    Text(
                        stringResource(R.string.memo_hint),
                        style = textStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
                inner()
            }
        }
    )
}

@Composable
private fun LockedNotice() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Default.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            stringResource(R.string.memo_future_locked),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// 버튼 대신 "저장 중 / 저장됨"만 조용히 보여 준다
@Composable
private fun SaveStatusLabel(status: SaveStatus) {
    AnimatedVisibility(visible = status != SaveStatus.Idle, enter = fadeIn(), exit = fadeOut()) {
        Text(
            text = stringResource(if (status == SaveStatus.Pending) R.string.detail_saving else R.string.detail_saved),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
    }
}

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DayDetailContentPreview() {
    YearlyDotTheme(dynamicColor = false) {
        DayDetailContent(
            date = LocalDate.of(2026, 10, 9),
            memo = "한글날, 오랜만에 산책했다.\n돌아오는 길에 붕어빵을 샀다.",
            isLoaded = true,
            canEdit = true,
            saveStatus = SaveStatus.Saved,
            specialDays = PreviewSamples.specialDays.filter { it.date == LocalDate.of(2026, 10, 9) },
            onMemoChange = {},
            onClear = {},
            onBack = {}
        )
    }
}

@Preview(name = "Empty", showBackground = true)
@Composable
private fun DayDetailContentEmptyPreview() {
    YearlyDotTheme(dynamicColor = false) {
        DayDetailContent(
            date = PreviewSamples.today,
            memo = "",
            isLoaded = true,
            canEdit = true,
            saveStatus = SaveStatus.Idle,
            specialDays = emptyList(),
            onMemoChange = {},
            onClear = {},
            onBack = {}
        )
    }
}

@Preview(name = "Future, locked", showBackground = true)
@Composable
private fun DayDetailContentLockedPreview() {
    YearlyDotTheme(dynamicColor = false) {
        DayDetailContent(
            date = PreviewSamples.today.plusDays(10),
            memo = "",
            isLoaded = true,
            canEdit = false,
            saveStatus = SaveStatus.Idle,
            specialDays = emptyList(),
            onMemoChange = {},
            onClear = {},
            onBack = {}
        )
    }
}
