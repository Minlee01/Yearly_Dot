package com.example.yearlydot.ui.home

import android.content.res.Configuration
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.yearlydot.R
import com.example.yearlydot.domain.YearGridCalculator
import com.example.yearlydot.ui.PreviewSamples
import com.example.yearlydot.ui.components.YearGrid
import com.example.yearlydot.ui.theme.YearlyDotTheme
import java.time.LocalDate

@Composable
fun HomeScreen(
    onDayClick: (LocalDate) -> Unit,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleResumeEffect(viewModel) {
        viewModel.refreshToday()
        onPauseOrDispose { }
    }

    HomeContent(uiState = uiState, onDayClick = onDayClick)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeContent(uiState: HomeUiState?, onDayClick: (LocalDate) -> Unit) {
    Scaffold(
        topBar = { TopAppBar(title = { Text(uiState?.progress?.year?.toString().orEmpty()) }) }
    ) { padding ->
        val state = uiState ?: return@Scaffold
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = stringResource(
                    R.string.home_progress,
                    state.progress.elapsedDays,
                    state.progress.totalDays,
                    state.progress.percent
                ),
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { state.progress.fraction },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            YearGrid(
                today = state.today,
                colors = state.colors,
                specialBorders = state.specialBorders,
                onDayClick = onDayClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(bottom = 16.dp)
            )
        }
    }
}

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HomeContentPreview() {
    YearlyDotTheme(dynamicColor = false) {
        HomeContent(
            uiState = HomeUiState(
                today = PreviewSamples.today,
                progress = YearGridCalculator.progress(PreviewSamples.today),
                colors = PreviewSamples.colors,
                specialBorders = PreviewSamples.specialBorders
            ),
            onDayClick = {}
        )
    }
}
