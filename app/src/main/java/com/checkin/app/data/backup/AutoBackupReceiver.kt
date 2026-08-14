package com.checkin.app.data.backup

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 自动备份接收器：AlarmManager 触发时执行一次备份（goAsync + IO 协程）。
 */
@AndroidEntryPoint
class AutoBackupReceiver : BroadcastReceiver() {

    @Inject
    lateinit var autoBackupController: AutoBackupController

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        scope.launch {
            try {
                autoBackupController.runAutoBackup()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
