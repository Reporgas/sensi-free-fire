package com.synapse.sensiff.service

import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.synapse.sensiff.MainActivity
import com.synapse.sensiff.SynapseSensiFFApp
import com.synapse.sensiff.data.SnapshotRepository
import com.synapse.sensiff.engine.SystemTweakEngine
import com.synapse.sensiff.model.FREE_FIRE_MAX_PKG
import com.synapse.sensiff.model.FREE_FIRE_PKG
import com.synapse.sensiff.shizuku.ShizukuManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class GameMonitorService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorJob: Job? = null

    private lateinit var repository: SnapshotRepository
    private lateinit var shizukuManager: ShizukuManager
    private lateinit var engine: SystemTweakEngine

    override fun onCreate() {
        super.onCreate()
        repository = SnapshotRepository(applicationContext)
        shizukuManager = ShizukuManager(applicationContext).also { it.bindServiceIfReady() }
        engine = SystemTweakEngine(applicationContext, repository, shizukuManager)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_REVERSE_NOW -> {
                scope.launch {
                    shizukuManager.awaitBind(timeoutMs = 2000L)
                    engine.reverseToSnapshot()
                    stopSelf()
                }
                return START_NOT_STICKY
            }
            ACTION_STOP_MONITOR -> {
                stopSelf()
                return START_NOT_STICKY
            }
        }

        startForeground(NOTIFICATION_ID, buildNotification())
        startMonitoringLoop()
        return START_STICKY
    }

    private fun startMonitoringLoop() {
        monitorJob?.cancel()
        monitorJob = scope.launch {
            var gameWasSeen = false
            var leftGameSince = 0L

            while (isActive) {
                delay(3000)
                val snapshot = repository.getSnapshot()
                if (!snapshot.isActive) {
                    stopSelf()
                    break
                }

                val config = repository.getConfig()
                if (!config.autoReverseOnGameExit) continue

                val foregroundPkg = detectForegroundPackage() ?: continue
                val inFreeFire = foregroundPkg == FREE_FIRE_PKG || foregroundPkg == FREE_FIRE_MAX_PKG

                if (inFreeFire) {
                    gameWasSeen = true
                    leftGameSince = 0L
                } else if (gameWasSeen && foregroundPkg != packageName) {
                    val now = System.currentTimeMillis()
                    if (leftGameSince == 0L) {
                        leftGameSince = now
                    } else if (now - leftGameSince >= 15_000L) {
                        shizukuManager.awaitBind(timeoutMs = 2000L)
                        engine.reverseToSnapshot()
                        stopSelf()
                        break
                    }
                }
            }
        }
    }

    private fun detectForegroundPackage(): String? {
        return try {
            val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val now = System.currentTimeMillis()
            val events = usm.queryEvents(now - 10_000L, now)
            val event = UsageEvents.Event()
            var lastPkg: String? = null
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                    lastPkg = event.packageName
                }
            }
            lastPkg
        } catch (_: Exception) {
            null
        }
    }

    private fun buildNotification() = NotificationCompat.Builder(this, SynapseSensiFFApp.CHANNEL_ID)
        .setSmallIcon(android.R.drawable.ic_menu_manage)
        .setContentTitle("SynapseSensiFF ativo — Snapshot salvo")
        .setContentText("Toque em Reverse Agora para devolver tudo exatamente como estava.")
        .setOngoing(true)
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .setContentIntent(
            PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        )
        .addAction(
            android.R.drawable.ic_menu_revert,
            "REVERSE AGORA",
            PendingIntent.getService(
                this,
                1,
                Intent(this, GameMonitorService::class.java).apply { action = ACTION_REVERSE_NOW },
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        )
        .build()

    override fun onDestroy() {
        monitorJob?.cancel()
        shizukuManager.unbindService()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val NOTIFICATION_ID = 707
        const val ACTION_START = "com.synapse.sensiff.ACTION_START"
        const val ACTION_REVERSE_NOW = "com.synapse.sensiff.ACTION_REVERSE_NOW"
        const val ACTION_STOP_MONITOR = "com.synapse.sensiff.ACTION_STOP_MONITOR"

        fun start(context: Context) {
            val intent = Intent(context, GameMonitorService::class.java).apply {
                action = ACTION_START
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (e: Exception) {
                Log.w("GameMonitorService", "Unable to start foreground service", e)
            }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, GameMonitorService::class.java))
            } catch (_: Exception) {
            }
        }
    }
}
