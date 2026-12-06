package com.synapse.sensiff.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.synapse.sensiff.data.SnapshotRepository
import com.synapse.sensiff.engine.SystemTweakEngine
import com.synapse.sensiff.shizuku.ShizukuManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Safety net: if the device reboots or runs out of battery while Sensi Mode is active,
 * restores the exact saved snapshot automatically on boot.
 */
class BootRestoreReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_LOCKED_BOOT_COMPLETED) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = SnapshotRepository(context.applicationContext)
                if (repo.getSnapshot().isActive) {
                    val shizuku = ShizukuManager(context.applicationContext)
                    val engine = SystemTweakEngine(context.applicationContext, repo, shizuku)
                    engine.reverseToSnapshot()
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
