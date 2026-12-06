package com.synapse.sensiff.engine

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import com.synapse.sensiff.data.SnapshotRepository
import com.synapse.sensiff.model.BoostConfig
import com.synapse.sensiff.model.FREE_FIRE_MAX_PKG
import com.synapse.sensiff.model.FREE_FIRE_PKG
import com.synapse.sensiff.model.OperationReport
import com.synapse.sensiff.model.SETTING_UNSET_SENTINEL
import com.synapse.sensiff.model.SystemSnapshot
import com.synapse.sensiff.shizuku.ShizukuManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Core engine that:
 * 1) Captures an immutable exact snapshot of the device BEFORE touching any setting.
 * 2) Applies Layer 1 (Native Android) and Layer 2 (Shizuku/ADB) Free Fire optimizations,
 *    converting Free Fire's "Menor Largura (dp)" accurately into `wm density`.
 * 3) Restores ONLY the modified settings back to their EXACT pre-boost values on Reverse,
 *    tracking partial restores safely so already-restored settings are never overwritten twice.
 */
class SystemTweakEngine(
    private val context: Context,
    private val repository: SnapshotRepository,
    private val shizuku: ShizukuManager
) {

    private val contentResolver = context.contentResolver
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    suspend fun applyBoost(config: BoostConfig): OperationReport = withContext(Dispatchers.IO) {
        val existingSnapshot = repository.getSnapshot()

        // CRITICAL GUARDRAIL: Only capture a fresh snapshot if Sensi Mode is NOT already active.
        var snapshot = if (existingSnapshot.isActive) {
            existingSnapshot
        } else {
            captureCurrentSnapshot()
        }

        val applied = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        // ---------------- LAYER 1: NATIVE ANDROID SETTINGS ----------------
        val canWrite = Settings.System.canWrite(context)

        if (config.enableBrightness) {
            if (canWrite) {
                try {
                    val targetBrightness = ((config.brightnessPercent.coerceIn(10, 100) / 100f) * 255f).roundToInt()
                    Settings.System.putInt(
                        contentResolver,
                        Settings.System.SCREEN_BRIGHTNESS_MODE,
                        Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
                    )
                    Settings.System.putInt(
                        contentResolver,
                        Settings.System.SCREEN_BRIGHTNESS,
                        targetBrightness
                    )
                    snapshot = snapshot.copy(modifiedBrightness = true)
                    applied.add("Brilho fixado em ${config.brightnessPercent}% (auto-brilho pausado)")
                } catch (e: Exception) {
                    warnings.add("Não foi possível ajustar o brilho: ${e.message}")
                }
            } else {
                warnings.add("Permissão 'Modificar configurações do sistema' pendente para brilho")
            }
        }

        if (config.enableScreenTimeout) {
            if (canWrite) {
                try {
                    val timeoutMs = config.screenTimeoutMinutes.coerceIn(1, 30) * 60 * 1000
                    Settings.System.putInt(contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, timeoutMs)
                    snapshot = snapshot.copy(modifiedScreenTimeout = true)
                    applied.add("Tempo de tela estendido para ${config.screenTimeoutMinutes} min")
                } catch (_: Exception) {
                    warnings.add("Não foi possível ajustar o tempo de tela")
                }
            }
        }

        if (config.lockAutoRotate) {
            if (canWrite) {
                try {
                    Settings.System.putInt(contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0)
                    snapshot = snapshot.copy(modifiedAutoRotate = true)
                    applied.add("Rotação automática travada durante a partida")
                } catch (_: Exception) {
                    warnings.add("Não foi possível travar rotação automática")
                }
            }
        }

        // Apply audio BEFORE enabling DND so DND never blocks ring/notification volume adjustments
        if (config.enableAudioBoost) {
            try {
                val maxMusic = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                val targetMusic = ((config.mediaVolumePercent.coerceIn(0, 100) / 100f) * maxMusic).roundToInt()
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetMusic, 0)
                if (config.muteRingAndNotifications && notificationManager.isNotificationPolicyAccessGranted) {
                    audioManager.setStreamVolume(AudioManager.STREAM_RING, 0, 0)
                    audioManager.setStreamVolume(AudioManager.STREAM_NOTIFICATION, 0, 0)
                }
                snapshot = snapshot.copy(modifiedAudio = true)
                val muteLabel = if (config.muteRingAndNotifications && notificationManager.isNotificationPolicyAccessGranted) {
                    " (toques silenciados)"
                } else {
                    ""
                }
                applied.add("Áudio de jogo em ${config.mediaVolumePercent}%$muteLabel")
            } catch (_: Exception) {
                warnings.add("Ajuste de áudio bloqueado pelo sistema (verifique Não Perturbe)")
            }
        }

        if (config.enableDnd) {
            if (notificationManager.isNotificationPolicyAccessGranted) {
                try {
                    notificationManager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                    snapshot = snapshot.copy(modifiedDnd = true)
                    applied.add("Não Perturbe ativado (sem pop-ups atrapalhando)")
                } catch (_: Exception) {
                    warnings.add("Falha ao ativar Não Perturbe")
                }
            } else {
                warnings.add("Permissão 'Não Perturbe' pendente")
            }
        }

        // ---------------- LAYER 2: SHIZUKU / ADB SYSTEM TWEAKS ----------------
        val shizukuReady = shizuku.isBound.value

        if (config.enableDpi) {
            if (shizukuReady) {
                val targetDensityDpi = smallestWidthDpToDensityDpi(
                    smallestWidthPx = snapshot.originalScreenSmallestPx,
                    targetSmallestWidthDp = config.targetSmallestWidthDp
                )
                val res = shizuku.runShell("wm density $targetDensityDpi")
                if (res != null) {
                    snapshot = snapshot.copy(modifiedDpi = true)
                    applied.add("Menor Largura aplicada: ${config.targetSmallestWidthDp} dp (wm density $targetDensityDpi)")
                } else {
                    warnings.add("Falha ao aplicar Menor Largura via Shizuku")
                }
            } else {
                warnings.add("Ative o Shizuku para aplicar Menor Largura (${config.targetSmallestWidthDp} dp)")
            }
        }

        if (config.enablePointerSpeed) {
            if (shizukuReady) {
                val safeSpeed = config.pointerSpeed.coerceIn(-7, 7)
                val res = shizuku.runShell("settings put system pointer_speed $safeSpeed")
                if (res != null) {
                    snapshot = snapshot.copy(modifiedPointerSpeed = true)
                    applied.add("Velocidade do ponteiro ajustada para $safeSpeed")
                }
            } else {
                warnings.add("Ative o Shizuku para alterar velocidade do ponteiro")
            }
        }

        if (config.enableAnimations) {
            if (shizukuReady) {
                val scaleStr = config.animationScale.coerceIn(0f, 1f).toString()
                val r1 = shizuku.runShell("settings put global window_animation_scale $scaleStr")
                val r2 = shizuku.runShell("settings put global transition_animation_scale $scaleStr")
                val r3 = shizuku.runShell("settings put global animator_duration_scale $scaleStr")
                if (r1 != null && r2 != null && r3 != null) {
                    snapshot = snapshot.copy(modifiedAnimations = true)
                    applied.add("Escalas de animação ajustadas para ${scaleStr}x")
                }
            } else {
                warnings.add("Ative o Shizuku para zerar animações do sistema")
            }
        }

        if (config.enableRefreshRate) {
            if (shizukuReady) {
                val hz = config.targetRefreshHz.coerceIn(60, 144).toFloat().toString()
                val r1 = shizuku.runShell("settings put system min_refresh_rate $hz")
                val r2 = shizuku.runShell("settings put system peak_refresh_rate $hz")
                if (r1 != null && r2 != null) {
                    snapshot = snapshot.copy(modifiedRefreshRate = true)
                    applied.add("Taxa de atualização travada em ${config.targetRefreshHz}Hz")
                }
            } else {
                warnings.add("Ative o Shizuku para forçar ${config.targetRefreshHz}Hz")
            }
        }

        if (config.enableLongPress) {
            if (shizukuReady) {
                val ms = config.longPressTimeoutMs.coerceIn(150, 500)
                val res = shizuku.runShell("settings put secure long_press_timeout $ms")
                if (res != null) {
                    snapshot = snapshot.copy(modifiedLongPress = true)
                    applied.add("Atraso ao manter pressionado reduzido para ${ms}ms")
                }
            } else {
                warnings.add("Ative o Shizuku para ajustar atraso de toque")
            }
        }

        if (config.enableGameModePerformance && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (shizukuReady) {
                shizuku.runShell("cmd game mode performance $FREE_FIRE_PKG")
                shizuku.runShell("cmd game mode performance $FREE_FIRE_MAX_PKG")
                snapshot = snapshot.copy(modifiedGameMode = true)
                applied.add("Android Game Mode Performance ativado para FF / FF MAX")
            }
        }

        if (applied.isNotEmpty()) {
            snapshot = snapshot.copy(
                isActive = true,
                capturedAtMillis = if (existingSnapshot.isActive) existingSnapshot.capturedAtMillis else System.currentTimeMillis()
            )
            repository.saveSnapshot(snapshot)
        }

        OperationReport(
            success = applied.isNotEmpty(),
            title = if (applied.isNotEmpty()) "Modo Sensi ativado com Snapshot protegido" else "Nenhum ajuste pôde ser aplicado",
            details = applied,
            warnings = warnings
        )
    }

    /**
     * Exact REVERSE: Restores ONLY the settings currently marked as modified back to their exact
     * pre-boost values. Clears each flag individually on success so partial restores (e.g., on boot
     * before Shizuku reconnects) never overwrite Layer 1 settings a second time.
     */
    suspend fun reverseToSnapshot(): OperationReport = withContext(Dispatchers.IO) {
        var snapshot = repository.getSnapshot()
        if (!snapshot.isActive) {
            return@withContext OperationReport(
                success = false,
                title = "Nenhum snapshot ativo para reverter",
                details = listOf("Seu aparelho já está com as configurações normais.")
            )
        }

        val restored = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val canWrite = Settings.System.canWrite(context)

        // ---------------- RESTORE LAYER 1 ----------------
        // Restore DND FIRST so it never blocks unmuting STREAM_RING / STREAM_NOTIFICATION
        if (snapshot.modifiedDnd) {
            if (notificationManager.isNotificationPolicyAccessGranted) {
                try {
                    notificationManager.setInterruptionFilter(snapshot.originalDndFilter)
                    snapshot = snapshot.copy(modifiedDnd = false)
                    restored.add("Modo Não Perturbe devolvido ao estado anterior")
                } catch (_: Exception) {
                    warnings.add("Falha ao restaurar Não Perturbe")
                }
            } else {
                warnings.add("Permissão Não Perturbe ausente para restaurar filtro")
            }
        }

        if (snapshot.modifiedAudio) {
            try {
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, snapshot.originalMusicVolume, 0)
                if (notificationManager.isNotificationPolicyAccessGranted) {
                    audioManager.setStreamVolume(AudioManager.STREAM_RING, snapshot.originalRingVolume, 0)
                    audioManager.setStreamVolume(AudioManager.STREAM_NOTIFICATION, snapshot.originalNotificationVolume, 0)
                }
                snapshot = snapshot.copy(modifiedAudio = false)
                restored.add("Volumes de mídia, toque e notificação restaurados")
            } catch (_: Exception) {
                warnings.add("Falha ao restaurar volumes")
            }
        }

        if (snapshot.modifiedBrightness && canWrite) {
            try {
                Settings.System.putInt(
                    contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS_MODE,
                    snapshot.originalBrightnessMode
                )
                Settings.System.putInt(
                    contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS,
                    snapshot.originalBrightness
                )
                snapshot = snapshot.copy(modifiedBrightness = false)
                restored.add("Brilho e modo automático devolvidos ao estado exato anterior")
            } catch (_: Exception) {
                warnings.add("Falha ao restaurar brilho")
            }
        }

        if (snapshot.modifiedScreenTimeout && canWrite) {
            try {
                Settings.System.putInt(
                    contentResolver,
                    Settings.System.SCREEN_OFF_TIMEOUT,
                    snapshot.originalScreenTimeoutMs
                )
                snapshot = snapshot.copy(modifiedScreenTimeout = false)
                restored.add("Tempo de tela restaurado (${snapshot.originalScreenTimeoutMs / 1000}s)")
            } catch (_: Exception) {
                warnings.add("Falha ao restaurar tempo de tela")
            }
        }

        if (snapshot.modifiedAutoRotate && canWrite) {
            try {
                Settings.System.putInt(
                    contentResolver,
                    Settings.System.ACCELEROMETER_ROTATION,
                    snapshot.originalAutoRotate
                )
                snapshot = snapshot.copy(modifiedAutoRotate = false)
                restored.add("Rotação automática restaurada")
            } catch (_: Exception) {
                warnings.add("Falha ao restaurar rotação")
            }
        }

        // ---------------- RESTORE LAYER 2 ----------------
        val shizukuReady = shizuku.isBound.value

        if (snapshot.modifiedDpi) {
            if (shizukuReady) {
                val res = if (snapshot.originalOverrideDpi == SETTING_UNSET_SENTINEL) {
                    shizuku.runShell("wm density reset")
                } else {
                    shizuku.runShell("wm density ${snapshot.originalOverrideDpi}")
                }
                if (res != null) {
                    snapshot = snapshot.copy(modifiedDpi = false)
                    val restoredDpiVal = if (snapshot.originalOverrideDpi == SETTING_UNSET_SENTINEL) {
                        snapshot.originalPhysicalDpi
                    } else {
                        snapshot.originalOverrideDpi.toIntOrNull() ?: snapshot.originalPhysicalDpi
                    }
                    val origDp = densityDpiToSmallestWidthDp(snapshot.originalScreenSmallestPx, restoredDpiVal)
                    restored.add("Menor Largura restaurada (~${origDp} dp / ${restoredDpiVal} dpi)")
                } else {
                    warnings.add("Falha ao executar comando de restauração da Menor Largura")
                }
            } else {
                warnings.add("Shizuku desconectado: reconecte para restaurar a Menor Largura anterior")
            }
        }

        if (snapshot.modifiedPointerSpeed && shizukuReady) {
            if (restoreShellSetting("system", "pointer_speed", snapshot.originalPointerSpeed)) {
                snapshot = snapshot.copy(modifiedPointerSpeed = false)
                restored.add("Velocidade do ponteiro restaurada")
            }
        }

        if (snapshot.modifiedAnimations && shizukuReady) {
            val r1 = restoreShellSetting("global", "window_animation_scale", snapshot.originalWindowAnimScale)
            val r2 = restoreShellSetting("global", "transition_animation_scale", snapshot.originalTransitionAnimScale)
            val r3 = restoreShellSetting("global", "animator_duration_scale", snapshot.originalAnimatorDurationScale)
            if (r1 && r2 && r3) {
                snapshot = snapshot.copy(modifiedAnimations = false)
                restored.add("Escalas de animação devolvidas exatamente ao padrão anterior")
            }
        }

        if (snapshot.modifiedRefreshRate && shizukuReady) {
            val r1 = restoreShellSetting("system", "min_refresh_rate", snapshot.originalMinRefreshRate)
            val r2 = restoreShellSetting("system", "peak_refresh_rate", snapshot.originalPeakRefreshRate)
            if (r1 && r2) {
                snapshot = snapshot.copy(modifiedRefreshRate = false)
                restored.add("Taxa de atualização da tela restaurada")
            }
        }

        if (snapshot.modifiedLongPress && shizukuReady) {
            if (restoreShellSetting("secure", "long_press_timeout", snapshot.originalLongPressTimeout)) {
                snapshot = snapshot.copy(modifiedLongPress = false)
                restored.add("Atraso ao manter pressionado restaurado")
            }
        }

        if (snapshot.modifiedGameMode && shizukuReady && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            shizuku.runShell("cmd game mode standard $FREE_FIRE_PKG")
            shizuku.runShell("cmd game mode standard $FREE_FIRE_MAX_PKG")
            snapshot = snapshot.copy(modifiedGameMode = false)
            restored.add("Android Game Mode devolvido ao modo padrão")
        }

        val stillPending = snapshot.hasAnyPendingRestore()
        if (!stillPending) {
            repository.clearActiveSnapshot()
        } else {
            // Save partially-cleared snapshot so already-restored items are not touched again
            repository.saveSnapshot(snapshot.copy(isActive = true))
        }

        OperationReport(
            success = !stillPending,
            title = if (!stillPending) {
                "Reverse concluído: tudo voltou exatamente como estava"
            } else {
                "Reverse parcial (reconecte o Shizuku para concluir a restauração)"
            },
            details = restored,
            warnings = warnings
        )
    }

    private suspend fun captureCurrentSnapshot(): SystemSnapshot {
        val brightness = Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
        val brightnessMode = Settings.System.getInt(
            contentResolver,
            Settings.System.SCREEN_BRIGHTNESS_MODE,
            Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        )
        val timeoutMs = Settings.System.getInt(contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 60000)
        val autoRotate = Settings.System.getInt(contentResolver, Settings.System.ACCELEROMETER_ROTATION, 1)
        val dndFilter = if (notificationManager.isNotificationPolicyAccessGranted) {
            notificationManager.currentInterruptionFilter
        } else {
            NotificationManager.INTERRUPTION_FILTER_ALL
        }

        val musicVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val ringVol = audioManager.getStreamVolume(AudioManager.STREAM_RING)
        val notifVol = audioManager.getStreamVolume(AudioManager.STREAM_NOTIFICATION)

        val dm = context.resources.displayMetrics
        var smallestPx = min(dm.widthPixels, dm.heightPixels).coerceAtLeast(360)
        var physicalDpi = dm.densityDpi
        var overrideDpi = SETTING_UNSET_SENTINEL
        var pointerSpeed = SETTING_UNSET_SENTINEL
        var winAnim = SETTING_UNSET_SENTINEL
        var transAnim = SETTING_UNSET_SENTINEL
        var durAnim = SETTING_UNSET_SENTINEL
        var minHz = SETTING_UNSET_SENTINEL
        var peakHz = SETTING_UNSET_SENTINEL
        var longPress = SETTING_UNSET_SENTINEL

        if (shizuku.isBound.value) {
            val sizeOutput = shizuku.runShell("wm size").orEmpty()
            smallestPx = parseWmSizeSmallestPx(sizeOutput, smallestPx)

            val densityOutput = shizuku.runShell("wm density").orEmpty()
            val parsed = parseWmDensity(densityOutput, physicalDpi)
            physicalDpi = parsed.first
            overrideDpi = parsed.second

            pointerSpeed = readShellSetting("system", "pointer_speed")
            winAnim = readShellSetting("global", "window_animation_scale")
            transAnim = readShellSetting("global", "transition_animation_scale")
            durAnim = readShellSetting("global", "animator_duration_scale")
            minHz = readShellSetting("system", "min_refresh_rate")
            peakHz = readShellSetting("system", "peak_refresh_rate")
            longPress = readShellSetting("secure", "long_press_timeout")
        }

        return SystemSnapshot(
            isActive = false,
            capturedAtMillis = System.currentTimeMillis(),
            originalBrightness = brightness,
            originalBrightnessMode = brightnessMode,
            originalScreenTimeoutMs = timeoutMs,
            originalDndFilter = dndFilter,
            originalMusicVolume = musicVol,
            originalRingVolume = ringVol,
            originalNotificationVolume = notifVol,
            originalAutoRotate = autoRotate,
            originalScreenSmallestPx = smallestPx,
            originalPhysicalDpi = physicalDpi,
            originalOverrideDpi = overrideDpi,
            originalPointerSpeed = pointerSpeed,
            originalWindowAnimScale = winAnim,
            originalTransitionAnimScale = transAnim,
            originalAnimatorDurationScale = durAnim,
            originalMinRefreshRate = minHz,
            originalPeakRefreshRate = peakHz,
            originalLongPressTimeout = longPress
        )
    }

    private suspend fun readShellSetting(namespace: String, key: String): String {
        val raw = shizuku.runShell("settings get $namespace $key")?.trim()
        return if (raw.isNullOrEmpty() || raw.equals("null", ignoreCase = true)) {
            SETTING_UNSET_SENTINEL
        } else {
            raw
        }
    }

    private suspend fun restoreShellSetting(namespace: String, key: String, originalValue: String): Boolean {
        val cmd = if (originalValue == SETTING_UNSET_SENTINEL) {
            "settings delete $namespace $key"
        } else {
            "settings put $namespace $key $originalValue"
        }
        return shizuku.runShell(cmd) != null
    }

    companion object {
        const val MIN_SAFE_DENSITY_DPI = 160
        const val MAX_SAFE_DENSITY_DPI = 640

        fun smallestWidthDpToDensityDpi(smallestWidthPx: Int, targetSmallestWidthDp: Int): Int {
            val safePx = smallestWidthPx.coerceAtLeast(360)
            val safeDp = targetSmallestWidthDp.coerceIn(320, 960)
            return ((safePx * 160f) / safeDp).roundToInt()
                .coerceIn(MIN_SAFE_DENSITY_DPI, MAX_SAFE_DENSITY_DPI)
        }

        fun densityDpiToSmallestWidthDp(smallestWidthPx: Int, densityDpi: Int): Int {
            val safePx = smallestWidthPx.coerceAtLeast(360)
            val safeDpi = densityDpi.coerceAtLeast(120)
            return ((safePx * 160f) / safeDpi).roundToInt()
        }

        fun parseWmSizeSmallestPx(output: String, fallbackPx: Int): Int {
            var resolved = fallbackPx
            output.lines().forEach { line ->
                val trimmed = line.trim()
                if (trimmed.startsWith("Physical size:", ignoreCase = true) ||
                    trimmed.startsWith("Override size:", ignoreCase = true)
                ) {
                    val dims = trimmed.substringAfter(":").trim().lowercase().split("x")
                    if (dims.size == 2) {
                        val w = dims[0].trim().toIntOrNull()
                        val h = dims[1].trim().toIntOrNull()
                        if (w != null && h != null && w > 0 && h > 0) {
                            resolved = min(w, h)
                        }
                    }
                }
            }
            return resolved
        }

        fun parseWmDensity(output: String, fallbackPhysical: Int): Pair<Int, String> {
            var physical = fallbackPhysical
            var overrideVal = SETTING_UNSET_SENTINEL
            output.lines().forEach { line ->
                val trimmed = line.trim()
                when {
                    trimmed.startsWith("Physical density:", ignoreCase = true) -> {
                        trimmed.substringAfter(":").trim().toIntOrNull()?.let { physical = it }
                    }
                    trimmed.startsWith("Override density:", ignoreCase = true) -> {
                        val candidate = trimmed.substringAfter(":").trim()
                        if (candidate.toIntOrNull() != null) {
                            overrideVal = candidate
                        }
                    }
                }
            }
            return Pair(physical, overrideVal)
        }
    }
}
