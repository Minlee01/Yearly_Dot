package com.example.yearlydot

import android.app.ActivityManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.yearlydot.ui.backup.BackupNoticeDialog
import com.example.yearlydot.ui.backup.BackupViewModel
import com.example.yearlydot.ui.backup.rememberBackupLauncher
import com.example.yearlydot.ui.theme.YearlyDotTheme

/**
 * 시스템 설정 > 앱 > 저장공간에서 "저장공간 관리(데이터 삭제)"를 누르면 바로 지우는 대신 이 화면이 열린다
 * (manifest의 android:manageSpaceActivity). 백업 방법을 먼저 알리고, 원하면 여기서 모두 지운다.
 * 캐시 삭제는 기록에 영향이 없으므로 팝업 없이 시스템이 그대로 처리한다.
 */
class ManageSpaceActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            YearlyDotTheme {
                val viewModel: BackupViewModel = viewModel(factory = BackupViewModel.Factory)
                val backup = rememberBackupLauncher(viewModel)
                BackupNoticeDialog(
                    onBackup = backup,
                    onDismiss = ::finish,
                    onClearAll = {
                        // 앱 데이터를 모두 지우고 프로세스를 끝낸다(시스템의 데이터 삭제와 같다)
                        getSystemService(ActivityManager::class.java).clearApplicationUserData()
                    }
                )
            }
        }
    }
}
