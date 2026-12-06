package com.synapse.sensiff.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import android.util.Log
import com.synapse.sensiff.BuildConfig
import com.synapse.sensiff.IShellUserService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku

class ShizukuManager(private val context: Context) {

    private var shellService: IShellUserService? = null

    private val _isBound = MutableStateFlow(false)
    val isBound: StateFlow<Boolean> = _isBound

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            shellService = IShellUserService.Stub.asInterface(service)
            _isBound.value = shellService != null
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            shellService = null
            _isBound.value = false
        }
    }

    private val userServiceArgs by lazy {
        Shizuku.UserServiceArgs(
            ComponentName(context.packageName, ShellUserService::class.java.name)
        )
            .daemon(false)
            .processNameSuffix("synapse_shell")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)
    }

    fun isShizukuInstalled(): Boolean {
        return try {
            context.packageManager.getPackageInfo("moe.shizuku.privileged.api", 0)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun isShizukuRunning(): Boolean {
        return try {
            Shizuku.pingBinder()
        } catch (_: Throwable) {
            false
        }
    }

    fun isPermissionGranted(): Boolean {
        return try {
            if (!isShizukuRunning()) return false
            if (Shizuku.isPreV11()) return false
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (_: Throwable) {
            false
        }
    }

    fun requestPermission(requestCode: Int = 1001) {
        try {
            if (isShizukuRunning() && !isPermissionGranted()) {
                Shizuku.requestPermission(requestCode)
            }
        } catch (e: Throwable) {
            Log.w("ShizukuManager", "Failed to request Shizuku permission", e)
        }
    }

    fun bindServiceIfReady() {
        if (!isPermissionGranted() || _isBound.value) return
        try {
            Shizuku.bindUserService(userServiceArgs, serviceConnection)
        } catch (e: Throwable) {
            Log.e("ShizukuManager", "Failed to bind Shizuku UserService", e)
        }
    }

    suspend fun awaitBind(timeoutMs: Long = 2000L): Boolean {
        if (_isBound.value) return true
        if (!isPermissionGranted()) return false
        bindServiceIfReady()
        return withTimeoutOrNull(timeoutMs) {
            isBound.first { it }
        } ?: false
    }

    fun unbindService() {
        try {
            if (_isBound.value) {
                Shizuku.unbindUserService(userServiceArgs, serviceConnection, true)
            }
        } catch (_: Throwable) {
        } finally {
            shellService = null
            _isBound.value = false
        }
    }

    suspend fun runShell(command: String): String? = withContext(Dispatchers.IO) {
        val svc = shellService ?: return@withContext null
        try {
            val result = svc.runCommand(command)
            if (result.startsWith("ERROR:")) null else result
        } catch (e: Exception) {
            Log.e("ShizukuManager", "Shell command error: $command", e)
            null
        }
    }
}
