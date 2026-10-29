package com.example.yearlydot.ui.detail

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.yearlydot.R
import com.example.yearlydot.data.model.SpecialDay
import com.example.yearlydot.ui.PreviewSamples
import com.example.yearlydot.ui.theme.YearlyDotTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun DayDetailScreen(
    onBack: () -> Unit,
    viewModel: DayDetailViewModel = viewModel(factory = DayDetailViewModel.Factory)
) {
    val specialDays by viewModel.specialDays.collectAsStateWithLifecycle()

    // 화면을 나가거나 앱이 백그라운드로 가면 자동 저장
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.save() }

    DayDetailContent(
        date = viewModel.date,
        memo = viewModel.memo,
        isLoaded = viewModel.isLoaded,
        canEdit = viewModel.canEdit,
        specialDays = specialDays,
        onBack = onBack,
        onMemoChange = viewModel::onMemoChange,
        onDeleteMemo = viewModel::deleteMemo
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayDetailContent(
    date: LocalDate,
    memo: String,
    isLoaded: Boolean,
    canEdit: Boolean,
    specialDays: List<SpecialDay>,
    onBack: () -> Unit,
    onMemoChange: (String) -> Unit,
    onDeleteMemo: () -> Unit
) {
    val formatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(date.format(formatter)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (canEdit) {
                        IconButton(onClick = onDeleteMemo, enabled = memo.isNotEmpty()) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete_memo))
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            specialDays.forEach { day ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = null,
                        tint = day.colorArgb?.let(::Color) ?: MaterialTheme.colorScheme.primary
                    )
                    Text(day.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 8.dp))
                }
            }
            OutlinedTextField(
                value = memo,
                onValueChange = onMemoChange,
                enabled = canEdit && isLoaded,
                placeholder = {
                    Text(stringResource(if (canEdit) R.string.memo_hint else R.string.memo_future_locked))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }
}

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DayDetailContentPreview() {
    YearlyDotTheme(dynamicColor = false) {
        DayDetailContent(
            date = LocalDate.of(2026, 10, 9),
            memo = "한글날, 오랜만에 산책했다.",
            isLoaded = true,
            canEdit = true,
            specialDays = PreviewSamples.specialDays.filter { it.date == LocalDate.of(2026, 10, 9) },
            onBack = {},
            onMemoChange = {},
            onDeleteMemo = {}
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
            specialDays = emptyList(),
            onBack = {},
            onMemoChange = {},
            onDeleteMemo = {}
        )
    }
}
