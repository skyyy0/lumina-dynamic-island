package com.example.core.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.core.datastore.IslandPreferences
import com.example.core.service.DynamicIslandService
import com.example.core.util.SystemPermissionsHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootRestartReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = IslandPreferences(context.applicationContext)
                val cfg = prefs.configFlow.first()
                if (cfg.bootAutoStart && cfg.wasServiceEnabled && SystemPermissionsHelper.canDrawOverlays(context)) {
                    runCatching {
                        DynamicIslandService.start(context.applicationContext)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
