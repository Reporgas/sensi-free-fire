package com.synapse.sensiff.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.synapse.sensiff.model.BoostConfig
import com.synapse.sensiff.model.SETTING_UNSET_SENTINEL
import com.synapse.sensiff.model.SystemSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sensiDataStore: DataStore<Preferences> by preferencesDataStore(name = "synapse_store")

class SnapshotRepository(private val context: Context) {

    private object Keys {
        val IS_ACTIVE = booleanPreferencesKey("snap_is_active")
        val CAPTURED_AT = longPreferencesKey("snap_captured_at")

        val MOD_BRIGHTNESS = booleanPreferencesKey("mod_brightness")
        val MOD_TIMEOUT = booleanPreferencesKey("mod_timeout")
        val MOD_DND = booleanPreferencesKey("mod_dnd")
        val MOD_AUDIO = booleanPreferencesKey("mod_audio")
        val MOD_ROTATE = booleanPreferencesKey("mod_rotate")
        val MOD_DPI = booleanPreferencesKey("mod_dpi")
        val MOD_POINTER = booleanPreferencesKey("mod_pointer")
        val MOD_ANIM = booleanPreferencesKey("mod_anim")
        val MOD_REFRESH = booleanPreferencesKey("mod_refresh")
        val MOD_LONG_PRESS = booleanPreferencesKey("mod_long_press")
        val MOD_GAME_MODE = booleanPreferencesKey("mod_game_mode")

        val ORIG_BRIGHTNESS = intPreferencesKey("orig_brightness")
        val ORIG_BRIGHTNESS_MODE = intPreferencesKey("orig_brightness_mode")
        val ORIG_TIMEOUT = intPreferencesKey("orig_timeout")
        val ORIG_DND = intPreferencesKey("orig_dnd")
        val ORIG_MUSIC_VOL = intPreferencesKey("orig_music_vol")
        val ORIG_RING_VOL = intPreferencesKey("orig_ring_vol")
        val ORIG_NOTIF_VOL = intPreferencesKey("orig_notif_vol")
        val ORIG_ROTATE = intPreferencesKey("orig_rotate")

        val ORIG_SCREEN_SMALLEST_PX = intPreferencesKey("orig_screen_smallest_px")
        val ORIG_PHYSICAL_DPI = intPreferencesKey("orig_physical_dpi")
        val ORIG_OVERRIDE_DPI = stringPreferencesKey("orig_override_dpi")
        val ORIG_POINTER = stringPreferencesKey("orig_pointer")
        val ORIG_ANIM_WIN = stringPreferencesKey("orig_anim_win")
        val ORIG_ANIM_TRANS = stringPreferencesKey("orig_anim_trans")
        val ORIG_ANIM_DUR = stringPreferencesKey("orig_anim_dur")
        val ORIG_MIN_HZ = stringPreferencesKey("orig_min_hz")
        val ORIG_PEAK_HZ = stringPreferencesKey("orig_peak_hz")
        val ORIG_LONG_PRESS = stringPreferencesKey("orig_long_press")

        val CFG_BRIGHTNESS_EN = booleanPreferencesKey("cfg_brightness_en")
        val CFG_BRIGHTNESS_PCT = intPreferencesKey("cfg_brightness_pct")
        val CFG_TIMEOUT_EN = booleanPreferencesKey("cfg_timeout_en")
        val CFG_TIMEOUT_MIN = intPreferencesKey("cfg_timeout_min")
        val CFG_DND_EN = booleanPreferencesKey("cfg_dnd_en")
        val CFG_AUDIO_EN = booleanPreferencesKey("cfg_audio_en")
        val CFG_MEDIA_VOL = intPreferencesKey("cfg_media_vol")
        val CFG_MUTE_RING = booleanPreferencesKey("cfg_mute_ring")
        val CFG_LOCK_ROTATE = booleanPreferencesKey("cfg_lock_rotate")
        val CFG_DPI_EN = booleanPreferencesKey("cfg_dpi_en")
        val CFG_SMALLEST_WIDTH_DP = intPreferencesKey("cfg_smallest_width_dp")
        val CFG_POINTER_EN = booleanPreferencesKey("cfg_pointer_en")
        val CFG_POINTER_VAL = intPreferencesKey("cfg_pointer_val")
        val CFG_ANIM_EN = booleanPreferencesKey("cfg_anim_en")
        val CFG_ANIM_VAL = floatPreferencesKey("cfg_anim_val")
        val CFG_HZ_EN = booleanPreferencesKey("cfg_hz_en")
        val CFG_HZ_VAL = intPreferencesKey("cfg_hz_val")
        val CFG_LP_EN = booleanPreferencesKey("cfg_lp_en")
        val CFG_LP_VAL = intPreferencesKey("cfg_lp_val")
        val CFG_GAME_MODE_EN = booleanPreferencesKey("cfg_game_mode_en")
        val CFG_AUTO_REVERSE = booleanPreferencesKey("cfg_auto_reverse")
        val CFG_AUTO_LAUNCH = booleanPreferencesKey("cfg_auto_launch")
    }

    val snapshotFlow: Flow<SystemSnapshot> = context.sensiDataStore.data.map { prefs ->
        SystemSnapshot(
            isActive = prefs[Keys.IS_ACTIVE] ?: false,
            capturedAtMillis = prefs[Keys.CAPTURED_AT] ?: 0L,
            modifiedBrightness = prefs[Keys.MOD_BRIGHTNESS] ?: false,
            modifiedScreenTimeout = prefs[Keys.MOD_TIMEOUT] ?: false,
            modifiedDnd = prefs[Keys.MOD_DND] ?: false,
            modifiedAudio = prefs[Keys.MOD_AUDIO] ?: false,
            modifiedAutoRotate = prefs[Keys.MOD_ROTATE] ?: false,
            modifiedDpi = prefs[Keys.MOD_DPI] ?: false,
            modifiedPointerSpeed = prefs[Keys.MOD_POINTER] ?: false,
            modifiedAnimations = prefs[Keys.MOD_ANIM] ?: false,
            modifiedRefreshRate = prefs[Keys.MOD_REFRESH] ?: false,
            modifiedLongPress = prefs[Keys.MOD_LONG_PRESS] ?: false,
            modifiedGameMode = prefs[Keys.MOD_GAME_MODE] ?: false,
            originalBrightness = prefs[Keys.ORIG_BRIGHTNESS] ?: 128,
            originalBrightnessMode = prefs[Keys.ORIG_BRIGHTNESS_MODE] ?: 1,
            originalScreenTimeoutMs = prefs[Keys.ORIG_TIMEOUT] ?: 60000,
            originalDndFilter = prefs[Keys.ORIG_DND] ?: 1,
            originalMusicVolume = prefs[Keys.ORIG_MUSIC_VOL] ?: 7,
            originalRingVolume = prefs[Keys.ORIG_RING_VOL] ?: 5,
            originalNotificationVolume = prefs[Keys.ORIG_NOTIF_VOL] ?: 5,
            originalAutoRotate = prefs[Keys.ORIG_ROTATE] ?: 1,
            originalScreenSmallestPx = prefs[Keys.ORIG_SCREEN_SMALLEST_PX] ?: 1080,
            originalPhysicalDpi = prefs[Keys.ORIG_PHYSICAL_DPI] ?: 420,
            originalOverrideDpi = prefs[Keys.ORIG_OVERRIDE_DPI] ?: SETTING_UNSET_SENTINEL,
            originalPointerSpeed = prefs[Keys.ORIG_POINTER] ?: SETTING_UNSET_SENTINEL,
            originalWindowAnimScale = prefs[Keys.ORIG_ANIM_WIN] ?: SETTING_UNSET_SENTINEL,
            originalTransitionAnimScale = prefs[Keys.ORIG_ANIM_TRANS] ?: SETTING_UNSET_SENTINEL,
            originalAnimatorDurationScale = prefs[Keys.ORIG_ANIM_DUR] ?: SETTING_UNSET_SENTINEL,
            originalMinRefreshRate = prefs[Keys.ORIG_MIN_HZ] ?: SETTING_UNSET_SENTINEL,
            originalPeakRefreshRate = prefs[Keys.ORIG_PEAK_HZ] ?: SETTING_UNSET_SENTINEL,
            originalLongPressTimeout = prefs[Keys.ORIG_LONG_PRESS] ?: SETTING_UNSET_SENTINEL
        )
    }

    val configFlow: Flow<BoostConfig> = context.sensiDataStore.data.map { prefs ->
        BoostConfig(
            enableBrightness = prefs[Keys.CFG_BRIGHTNESS_EN] ?: true,
            brightnessPercent = prefs[Keys.CFG_BRIGHTNESS_PCT] ?: 90,
            enableScreenTimeout = prefs[Keys.CFG_TIMEOUT_EN] ?: true,
            screenTimeoutMinutes = prefs[Keys.CFG_TIMEOUT_MIN] ?: 10,
            enableDnd = prefs[Keys.CFG_DND_EN] ?: true,
            enableAudioBoost = prefs[Keys.CFG_AUDIO_EN] ?: true,
            mediaVolumePercent = prefs[Keys.CFG_MEDIA_VOL] ?: 85,
            muteRingAndNotifications = prefs[Keys.CFG_MUTE_RING] ?: true,
            lockAutoRotate = prefs[Keys.CFG_LOCK_ROTATE] ?: false,
            enableDpi = prefs[Keys.CFG_DPI_EN] ?: true,
            targetSmallestWidthDp = prefs[Keys.CFG_SMALLEST_WIDTH_DP] ?: 560,
            enablePointerSpeed = prefs[Keys.CFG_POINTER_EN] ?: true,
            pointerSpeed = prefs[Keys.CFG_POINTER_VAL] ?: 7,
            enableAnimations = prefs[Keys.CFG_ANIM_EN] ?: true,
            animationScale = prefs[Keys.CFG_ANIM_VAL] ?: 0.0f,
            enableRefreshRate = prefs[Keys.CFG_HZ_EN] ?: true,
            targetRefreshHz = prefs[Keys.CFG_HZ_VAL] ?: 120,
            enableLongPress = prefs[Keys.CFG_LP_EN] ?: true,
            longPressTimeoutMs = prefs[Keys.CFG_LP_VAL] ?: 200,
            enableGameModePerformance = prefs[Keys.CFG_GAME_MODE_EN] ?: true,
            autoReverseOnGameExit = prefs[Keys.CFG_AUTO_REVERSE] ?: true,
            autoLaunchGame = prefs[Keys.CFG_AUTO_LAUNCH] ?: false
        )
    }

    suspend fun getSnapshot(): SystemSnapshot = snapshotFlow.first()

    suspend fun getConfig(): BoostConfig = configFlow.first()

    suspend fun saveSnapshot(snapshot: SystemSnapshot) {
        context.sensiDataStore.edit { prefs ->
            prefs[Keys.IS_ACTIVE] = snapshot.isActive
            prefs[Keys.CAPTURED_AT] = snapshot.capturedAtMillis
            prefs[Keys.MOD_BRIGHTNESS] = snapshot.modifiedBrightness
            prefs[Keys.MOD_TIMEOUT] = snapshot.modifiedScreenTimeout
            prefs[Keys.MOD_DND] = snapshot.modifiedDnd
            prefs[Keys.MOD_AUDIO] = snapshot.modifiedAudio
            prefs[Keys.MOD_ROTATE] = snapshot.modifiedAutoRotate
            prefs[Keys.MOD_DPI] = snapshot.modifiedDpi
            prefs[Keys.MOD_POINTER] = snapshot.modifiedPointerSpeed
            prefs[Keys.MOD_ANIM] = snapshot.modifiedAnimations
            prefs[Keys.MOD_REFRESH] = snapshot.modifiedRefreshRate
            prefs[Keys.MOD_LONG_PRESS] = snapshot.modifiedLongPress
            prefs[Keys.MOD_GAME_MODE] = snapshot.modifiedGameMode

            prefs[Keys.ORIG_BRIGHTNESS] = snapshot.originalBrightness
            prefs[Keys.ORIG_BRIGHTNESS_MODE] = snapshot.originalBrightnessMode
            prefs[Keys.ORIG_TIMEOUT] = snapshot.originalScreenTimeoutMs
            prefs[Keys.ORIG_DND] = snapshot.originalDndFilter
            prefs[Keys.ORIG_MUSIC_VOL] = snapshot.originalMusicVolume
            prefs[Keys.ORIG_RING_VOL] = snapshot.originalRingVolume
            prefs[Keys.ORIG_NOTIF_VOL] = snapshot.originalNotificationVolume
            prefs[Keys.ORIG_ROTATE] = snapshot.originalAutoRotate

            prefs[Keys.ORIG_SCREEN_SMALLEST_PX] = snapshot.originalScreenSmallestPx
            prefs[Keys.ORIG_PHYSICAL_DPI] = snapshot.originalPhysicalDpi
            prefs[Keys.ORIG_OVERRIDE_DPI] = snapshot.originalOverrideDpi
            prefs[Keys.ORIG_POINTER] = snapshot.originalPointerSpeed
            prefs[Keys.ORIG_ANIM_WIN] = snapshot.originalWindowAnimScale
            prefs[Keys.ORIG_ANIM_TRANS] = snapshot.originalTransitionAnimScale
            prefs[Keys.ORIG_ANIM_DUR] = snapshot.originalAnimatorDurationScale
            prefs[Keys.ORIG_MIN_HZ] = snapshot.originalMinRefreshRate
            prefs[Keys.ORIG_PEAK_HZ] = snapshot.originalPeakRefreshRate
            prefs[Keys.ORIG_LONG_PRESS] = snapshot.originalLongPressTimeout
        }
    }

    suspend fun clearActiveSnapshot() {
        context.sensiDataStore.edit { prefs ->
            prefs[Keys.IS_ACTIVE] = false
            prefs[Keys.MOD_BRIGHTNESS] = false
            prefs[Keys.MOD_TIMEOUT] = false
            prefs[Keys.MOD_DND] = false
            prefs[Keys.MOD_AUDIO] = false
            prefs[Keys.MOD_ROTATE] = false
            prefs[Keys.MOD_DPI] = false
            prefs[Keys.MOD_POINTER] = false
            prefs[Keys.MOD_ANIM] = false
            prefs[Keys.MOD_REFRESH] = false
            prefs[Keys.MOD_LONG_PRESS] = false
            prefs[Keys.MOD_GAME_MODE] = false
        }
    }

    suspend fun saveConfig(config: BoostConfig) {
        context.sensiDataStore.edit { prefs ->
            prefs[Keys.CFG_BRIGHTNESS_EN] = config.enableBrightness
            prefs[Keys.CFG_BRIGHTNESS_PCT] = config.brightnessPercent
            prefs[Keys.CFG_TIMEOUT_EN] = config.enableScreenTimeout
            prefs[Keys.CFG_TIMEOUT_MIN] = config.screenTimeoutMinutes
            prefs[Keys.CFG_DND_EN] = config.enableDnd
            prefs[Keys.CFG_AUDIO_EN] = config.enableAudioBoost
            prefs[Keys.CFG_MEDIA_VOL] = config.mediaVolumePercent
            prefs[Keys.CFG_MUTE_RING] = config.muteRingAndNotifications
            prefs[Keys.CFG_LOCK_ROTATE] = config.lockAutoRotate
            prefs[Keys.CFG_DPI_EN] = config.enableDpi
            prefs[Keys.CFG_SMALLEST_WIDTH_DP] = config.targetSmallestWidthDp
            prefs[Keys.CFG_POINTER_EN] = config.enablePointerSpeed
            prefs[Keys.CFG_POINTER_VAL] = config.pointerSpeed
            prefs[Keys.CFG_ANIM_EN] = config.enableAnimations
            prefs[Keys.CFG_ANIM_VAL] = config.animationScale
            prefs[Keys.CFG_HZ_EN] = config.enableRefreshRate
            prefs[Keys.CFG_HZ_VAL] = config.targetRefreshHz
            prefs[Keys.CFG_LP_EN] = config.enableLongPress
            prefs[Keys.CFG_LP_VAL] = config.longPressTimeoutMs
            prefs[Keys.CFG_GAME_MODE_EN] = config.enableGameModePerformance
            prefs[Keys.CFG_AUTO_REVERSE] = config.autoReverseOnGameExit
            prefs[Keys.CFG_AUTO_LAUNCH] = config.autoLaunchGame
        }
    }
}
