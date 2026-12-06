package com.synapse.sensiff.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.Intent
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

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError

    /** Called whenever the Shizuku binder arrives or dies, so the UI can refresh. */
    var onStateChanged: (() -> Unit)? = null

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            shellService = IShellUserService.Stub.asInterface(service)
            _isBound.value = shellService != null
            _lastError.value = null
            onStateChanged?.invoke()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            shellService = null
            _isBound.value = false
            onStateChanged?.invoke()
        }
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        bindServiceIfReady()
        onStateChanged?.invoke()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        shellService = null
        _isBound.value = false
        onStateChanged?.invoke()
    }

    init {
        try {
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
        } catch (_: Throwable) {
        }
    }

    /** Removes the binder listeners and unbinds the user service. Call from onCleared. */
    fun release() {
        try {
            Shizuku.removeBinderReceivedListener(binderReceivedListener)
        } catch (_: Throwable) {
        }
        try {
            Shizuku.removeBinderDeadListener(binderDeadListener)
        } catch (_: Throwable) {
        }
        unbindService()
    }

    private val userServiceArgs by lazy {
        Shizuku.UserServiceArgs(
            ComponentName(context.packageName, ShellUserService::class.java.name)
        )
            .daemon(false)
            .processNameSuffix("synapse_shell")
            .debuggable(false)
            .tag("synapse_shell")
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

    /**
     * One-tap Shizuku connect flow, driven by the UI button:
     * - Shizuku not running: opens the Shizuku app so the user can start it.
     * - Running without permission: requests the runtime permission.
     * - Running with permission: forces a fresh bind of the user service.
     * Any failure is recorded in [lastError] for the UI to show.
     */
    fun connectOrRequestPermission() {
        try {
            when {
                !isShizukuRunning() -> {
                    val intent = context.packageManager
                        .getLaunchIntentForPackage("moe.shizuku.privileged.api")
                    if (intent != null) {
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                        _lastError.value = "Abra o Shizuku e toque em Iniciar"
                    } else {
                        _lastError.value = "Shizuku não instalado — instale na Play Store"
                    }
                }
                !isPermissionGranted() -> {
                    Shizuku.requestPermission(1001)
                }
                else -> {
                    try {
                        unbindService()
                        Shizuku.bindUserService(userServiceArgs, serviceConnection)
                    } catch (e: Throwable) {
                        _lastError.value = e.message ?: "Falha ao conectar ao serviço Shizuku"
                        Log.e("ShizukuManager", "Failed to rebind Shizuku UserService", e)
                    }
                }
            }
        } catch (e: Throwable) {
            _lastError.value = e.message ?: "Falha ao conectar ao Shizuku"
            Log.e("ShizukuManager", "connectOrRequestPermission failed", e)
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
