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
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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

    DayDetailContent(
        date = viewModel.date,
        memo = viewModel.memo,
        isLoaded = viewModel.isLoaded,
        canEdit = viewModel.canEdit,
        specialDays = specialDays,
        onMemoChange = viewModel::onMemoChange,
        // 취소는 시스템 뒤로가기와 같다: 저장하지 않고 닫는다
        onCancel = onBack,
        onSave = {
            viewModel.save()
            onBack()
        }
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
    onMemoChange: (String) -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit
) {
    val formatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL) }

    Scaffold(
        topBar = { TopAppBar(title = { Text(date.format(formatter)) }) },
        bottomBar = {
            // 키보드가 올라와도 버튼이 키보드 바로 위에 보이게 한다
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) }
                Button(onClick = onSave, enabled = canEdit && isLoaded) { Text(stringResource(R.string.save)) }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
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
            onMemoChange = {},
            onCancel = {},
            onSave = {}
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
            onMemoChange = {},
            onCancel = {},
            onSave = {}
        )
    }
}
