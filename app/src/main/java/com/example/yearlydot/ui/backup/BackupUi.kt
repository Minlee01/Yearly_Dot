package com.example.yearlydot.ui.backup

import android.content.res.Configuration
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.yearlydot.R
import com.example.yearlydot.data.backup.BackupRepository
import com.example.yearlydot.ui.theme.YearlyDotTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** 백업 파일 만들기: 저장 위치를 고르는 시스템 화면을 연다 */
@Composable
fun rememberBackupLauncher(viewModel: BackupViewModel, onDone: (Boolean) -> Unit = {}): () -> Unit {
    val context = LocalContext.current
    val saved = stringResource(R.string.backup_done)
    val failed = stringResource(R.string.backup_failed)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        viewModel.backup(context.contentResolver, uri) { ok ->
            Toast.makeText(context, if (ok) saved else failed, Toast.LENGTH_SHORT).show()
            onDone(ok)
        }
    }
    return { launcher.launch(BackupRepository.fileName()) }
}

/**
 * 앱 삭제·저장공간(데이터) 삭제 전에 백업 방법을 알려 주는 팝업.
 * - [onClearAll]이 있으면: 시스템 설정의 "저장공간 관리"에서 열린 경우(데이터 삭제 버튼 대신 이 화면이 뜬다)
 * - 없으면: 앱 안에서 주기적으로 띄우는 백업 알림
 */
@Composable
fun BackupNoticeDialog(
    onBackup: () -> Unit,
    onDismiss: () -> Unit,
    onClearAll: (() -> Unit)? = null
) {
    var confirmClear by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (onClearAll != null) R.string.backup_notice_title_clear else R.string.backup_notice_title))
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(stringResource(R.string.backup_notice_body), style = MaterialTheme.typography.bodyMedium)
                Text(
                    stringResource(R.string.backup_notice_how),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                NumberedLine(1, R.string.backup_way_file)
                NumberedLine(2, R.string.backup_way_google)
                NumberedLine(3, R.string.backup_way_keep)
            }
        },
        confirmButton = {
            Button(onClick = onBackup) { Text(stringResource(R.string.backup_create)) }
        },
        dismissButton = {
            Row {
                if (onClearAll != null) {
                    TextButton(onClick = { confirmClear = true }) {
                        Text(stringResource(R.string.backup_clear_all), color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(if (onClearAll != null) R.string.cancel else R.string.backup_later))
                }
            }
        }
    )

    if (confirmClear && onClearAll != null) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.backup_clear_confirm_title)) },
            text = { Text(stringResource(R.string.backup_clear_confirm_body)) },
            confirmButton = {
                TextButton(onClick = onClearAll) {
                    Text(stringResource(R.string.backup_clear_all), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@Composable
private fun NumberedLine(number: Int, text: Int) {
    Row {
        Text("$number.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(18.dp))
        Text(stringResource(text), style = MaterialTheme.typography.bodyMedium)
    }
}

/** 앱을 열 때 30일 넘게 백업하지 않았으면 한 번 알린다(앱 삭제는 앱이 미리 알 수 없어서) */
@Composable
fun BackupReminder(viewModel: BackupViewModel = viewModel(factory = BackupViewModel.Factory)) {
    var show by rememberSaveable { mutableStateOf(false) }
    var checked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!checked) {
            checked = true
            if (viewModel.shouldRemind()) {
                show = true
                viewModel.markReminderShown()
            }
        }
    }
    val backup = rememberBackupLauncher(viewModel)
    if (show) {
        BackupNoticeDialog(
            onBackup = {
                show = false
                backup()
            },
            onDismiss = { show = false }
        )
    }
}

/** 설정 탭 맨 아래 "데이터 백업" */
@Composable
fun BackupSection(viewModel: BackupViewModel = viewModel(factory = BackupViewModel.Factory)) {
    val context = LocalContext.current
    val lastBackupAt by viewModel.lastBackupAt.collectAsStateWithLifecycle()
    var showNotice by rememberSaveable { mutableStateOf(false) }
    val backup = rememberBackupLauncher(viewModel)

    val restoreFailed = stringResource(R.string.restore_failed)
    val restoreDone = stringResource(R.string.restore_done)
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        viewModel.restore(context.contentResolver, uri) { result ->
            val message = result?.let { restoreDone.format(it.entries, it.specialDays) } ?: restoreFailed
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }

    BackupSectionContent(
        lastBackupAt = lastBackupAt,
        onBackup = backup,
        onRestore = { restoreLauncher.launch(arrayOf("application/json", "application/octet-stream", "text/*")) },
        onShowNotice = { showNotice = true }
    )
    if (showNotice) {
        BackupNoticeDialog(
            onBackup = {
                showNotice = false
                backup()
            },
            onDismiss = { showNotice = false }
        )
    }
}

@Composable
private fun BackupSectionContent(
    lastBackupAt: Long?,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    onShowNotice: () -> Unit
) {
    val formatter = remember { DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT) }
    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            stringResource(R.string.backup_section_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = lastBackupAt?.let {
                stringResource(R.string.backup_last, Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).format(formatter))
            } ?: stringResource(R.string.backup_never),
            style = MaterialTheme.typography.labelMedium
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            Button(onClick = onBackup, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.backup_create)) }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(onClick = onRestore, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.restore_action)) }
        }
        TextButton(onClick = onShowNotice) { Text(stringResource(R.string.backup_how_link)) }
    }
}

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun BackupSectionPreview() {
    YearlyDotTheme(dynamicColor = false) {
        Surface {
            BackupSectionContent(lastBackupAt = null, onBackup = {}, onRestore = {}, onShowNotice = {})
        }
    }
}
