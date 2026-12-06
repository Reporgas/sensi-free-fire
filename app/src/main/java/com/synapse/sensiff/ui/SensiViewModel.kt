package com.synapse.sensiff.ui

import android.Manifest
import android.app.AppOpsManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.synapse.sensiff.data.SnapshotRepository
import com.synapse.sensiff.engine.SystemTweakEngine
import com.synapse.sensiff.model.BoostConfig
import com.synapse.sensiff.model.FREE_FIRE_MAX_PKG
import com.synapse.sensiff.model.FREE_FIRE_PKG
import com.synapse.sensiff.model.OemGameBooster
import com.synapse.sensiff.model.OperationReport
import com.synapse.sensiff.model.PermissionStatus
import com.synapse.sensiff.model.PlayStylePreset
import com.synapse.sensiff.model.SystemSnapshot
import com.synapse.sensiff.service.GameMonitorService
import com.synapse.sensiff.shizuku.ShizukuManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import rikka.shizuku.Shizuku

class SensiViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = SnapshotRepository(appContext)
    val shizukuManager = ShizukuManager(appContext)
    private val engine = SystemTweakEngine(appContext, repository, shizukuManager)

    val snapshot: StateFlow<SystemSnapshot> = repository.snapshotFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, SystemSnapshot())

    val config: StateFlow<BoostConfig> = repository.configFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, BoostConfig())

    private val _selectedPreset = MutableStateFlow(PlayStylePreset.CAPA_RUSH)
    val selectedPreset: StateFlow<PlayStylePreset> = _selectedPreset.asStateFlow()

    private val _permissions = MutableStateFlow(PermissionStatus())
    val permissions: StateFlow<PermissionStatus> = _permissions.asStateFlow()

    val shizukuError: StateFlow<String?> = shizukuManager.lastError

    private val _installedOemBooster = MutableStateFlow<OemGameBooster?>(null)
    val installedOemBooster: StateFlow<OemGameBooster?> = _installedOemBooster.asStateFlow()

    private val _lastReport = MutableStateFlow<OperationReport?>(null)
    val lastReport: StateFlow<OperationReport?> = _lastReport.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val shizukuPermissionListener = Shizuku.OnRequestPermissionResultListener { _, grantResult ->
        if (grantResult == PackageManager.PERMISSION_GRANTED) {
            shizukuManager.bindServiceIfReady()
        }
        refreshPermissions()
    }

    init {
        try {
            Shizuku.addRequestPermissionResultListener(shizukuPermissionListener)
        } catch (_: Throwable) {
        }
        shizukuManager.onStateChanged = { refreshPermissions() }
        shizukuManager.bindServiceIfReady()
        refreshPermissions()
        _installedOemBooster.value = detectInstalledOemBooster()

        viewModelScope.launch {
            shizukuManager.isBound.collect {
                refreshPermissions()
            }
        }
    }

    fun handleShizukuAction() {
        shizukuManager.connectOrRequestPermission()
        refreshPermissions()
    }

    fun refreshPermissions() {
        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val canWrite = Settings.System.canWrite(appContext)
        val hasDnd = nm.isNotificationPolicyAccessGranted
        val hasUsage = hasUsageStatsPermission()
        val hasNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        if (shizukuManager.isPermissionGranted() && !shizukuManager.isBound.value) {
            shizukuManager.bindServiceIfReady()
        }

        _permissions.value = PermissionStatus(
            canWriteSettings = canWrite,
            hasDndAccess = hasDnd,
            hasUsageStats = hasUsage,
            hasNotifications = hasNotif,
            shizukuInstalled = shizukuManager.isShizukuInstalled(),
            shizukuRunning = shizukuManager.isShizukuRunning(),
            shizukuGranted = shizukuManager.isPermissionGranted(),
            shizukuServiceBound = shizukuManager.isBound.value
        )
    }

    fun selectPreset(preset: PlayStylePreset) {
        _selectedPreset.value = preset
        val updated = config.value.copy(
            targetSmallestWidthDp = preset.recommendedSmallestWidthDp,
            pointerSpeed = preset.pointerSpeed,
            animationScale = preset.animationScale,
            longPressTimeoutMs = preset.longPressMs,
            targetRefreshHz = preset.targetRefreshHz,
            brightnessPercent = preset.brightnessPercent
        )
        updateConfig(updated)
    }

    fun updateConfig(newConfig: BoostConfig) {
        viewModelScope.launch {
            repository.saveConfig(newConfig)
        }
    }

    fun activateSensiMode(launchGameAfter: Boolean = false) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val currentConfig = config.value
                val report = engine.applyBoost(currentConfig)
                _lastReport.value = report
                if (report.success) {
                    GameMonitorService.start(appContext)
                    if (launchGameAfter || currentConfig.autoLaunchGame) {
                        launchFreeFire()
                    }
                }
            } finally {
                _isBusy.value = false
                refreshPermissions()
            }
        }
    }

    fun triggerReverse() {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                if (shizukuManager.isPermissionGranted() && !shizukuManager.isBound.value) {
                    shizukuManager.awaitBind(timeoutMs = 2000L)
                }
                val report = engine.reverseToSnapshot()
                _lastReport.value = report
                if (report.success) {
                    GameMonitorService.stop(appContext)
                }
            } finally {
                _isBusy.value = false
                refreshPermissions()
            }
        }
    }

    fun launchFreeFire(): Boolean {
        val pm = appContext.packageManager
        val intent = pm.getLaunchIntentForPackage(FREE_FIRE_PKG)
            ?: pm.getLaunchIntentForPackage(FREE_FIRE_MAX_PKG)
            ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        appContext.startActivity(intent)
        return true
    }

    fun launchOemBooster(booster: OemGameBooster): Boolean {
        val intent = appContext.packageManager.getLaunchIntentForPackage(booster.packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        appContext.startActivity(intent)
        return true
    }

    private fun detectInstalledOemBooster(): OemGameBooster? {
        val pm = appContext.packageManager
        return OemGameBooster.entries.firstOrNull { booster ->
            pm.getLaunchIntentForPackage(booster.packageName) != null
        }
    }

    private fun hasUsageStatsPermission(): Boolean {
        val appOps = appContext.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                appContext.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                appContext.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    override fun onCleared() {
        try {
            Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener)
        } catch (_: Throwable) {
        }
        shizukuManager.release()
        super.onCleared()
    }
}
