package com.synapse.sensiff.model

/**
 * Sentinel used to distinguish a system setting that originally did NOT exist ("null")
 * from an empty string, so Reverse deletes the key instead of writing a default value.
 */
const val SETTING_UNSET_SENTINEL = "__SYNAPSE_UNSET__"
const val FREE_FIRE_PKG = "com.dts.freefireth"
const val FREE_FIRE_MAX_PKG = "com.dts.freefiremax"

enum class OemGameBooster(val displayName: String, val packageName: String) {
    SAMSUNG("Samsung Game Booster / Gaming Hub", "com.samsung.android.game.gamehome"),
    XIAOMI("Xiaomi / POCO Game Turbo", "com.miui.securitycenter"),
    MOTOROLA("Motorola Gametime", "com.motorola.gamemode")
}

enum class PlayStylePreset(
    val title: String,
    val subtitle: String,
    val recommendedSmallestWidthDp: Int,
    val pointerSpeed: Int,
    val animationScale: Float,
    val longPressMs: Int,
    val targetRefreshHz: Int,
    val brightnessPercent: Int,
    val inGameSensi: InGameSensiRecommendation
) {
    CAPA_RUSH(
        title = "Capa Fácil / Rush",
        subtitle = "Arrasto leve para subir capa rápido em curta e média distância",
        recommendedSmallestWidthDp = 560,
        pointerSpeed = 7,
        animationScale = 0.0f,
        longPressMs = 200,
        targetRefreshHz = 120,
        brightnessPercent = 90,
        inGameSensi = InGameSensiRecommendation(
            geral = 192,
            pontoVermelho = 185,
            mira2x = 178,
            mira4x = 165,
            awm = 95,
            olhadinha = 150,
            fireButtonSize = 48
        )
    ),
    X1_COMPETITIVO(
        title = "X1 / 4v4 Competitivo",
        subtitle = "Menor Largura alta com zero animação e resposta máxima de toque",
        recommendedSmallestWidthDp = 640,
        pointerSpeed = 7,
        animationScale = 0.0f,
        longPressMs = 200,
        targetRefreshHz = 120,
        brightnessPercent = 95,
        inGameSensi = InGameSensiRecommendation(
            geral = 198,
            pontoVermelho = 190,
            mira2x = 182,
            mira4x = 172,
            awm = 105,
            olhadinha = 160,
            fireButtonSize = 44
        )
    ),
    PRECISAO_LONGA(
        title = "Precisão / Mira Controlada",
        subtitle = "Menos tremida na mira 4x e controle firme em trocação longa",
        recommendedSmallestWidthDp = 480,
        pointerSpeed = 5,
        animationScale = 0.5f,
        longPressMs = 250,
        targetRefreshHz = 90,
        brightnessPercent = 85,
        inGameSensi = InGameSensiRecommendation(
            geral = 175,
            pontoVermelho = 168,
            mira2x = 160,
            mira4x = 148,
            awm = 80,
            olhadinha = 135,
            fireButtonSize = 54
        )
    ),
    BALANCEADO_BATERIA(
        title = "Balanceado / Sem Aquecer",
        subtitle = "Fluidez limpa com brilho controlado para sessões longas",
        recommendedSmallestWidthDp = 500,
        pointerSpeed = 6,
        animationScale = 0.5f,
        longPressMs = 250,
        targetRefreshHz = 90,
        brightnessPercent = 75,
        inGameSensi = InGameSensiRecommendation(
            geral = 184,
            pontoVermelho = 176,
            mira2x = 170,
            mira4x = 158,
            awm = 88,
            olhadinha = 142,
            fireButtonSize = 50
        )
    )
}

data class InGameSensiRecommendation(
    val geral: Int,
    val pontoVermelho: Int,
    val mira2x: Int,
    val mira4x: Int,
    val awm: Int,
    val olhadinha: Int,
    val fireButtonSize: Int
)

data class BoostConfig(
    // Layer 1: Native Android settings
    val enableBrightness: Boolean = true,
    val brightnessPercent: Int = 90,
    val enableScreenTimeout: Boolean = true,
    val screenTimeoutMinutes: Int = 10,
    val enableDnd: Boolean = true,
    val enableAudioBoost: Boolean = true,
    val mediaVolumePercent: Int = 85,
    val muteRingAndNotifications: Boolean = true,
    val lockAutoRotate: Boolean = false,

    // Layer 2: Shizuku / ADB system tweaks
    val enableDpi: Boolean = true,
    /** Target Menor Largura (smallestScreenWidthDp), converted inversely to `wm density`. */
    val targetSmallestWidthDp: Int = 560,
    val enablePointerSpeed: Boolean = true,
    val pointerSpeed: Int = 7,
    val enableAnimations: Boolean = true,
    val animationScale: Float = 0.0f,
    val enableRefreshRate: Boolean = true,
    val targetRefreshHz: Int = 120,
    val enableLongPress: Boolean = true,
    val longPressTimeoutMs: Int = 200,
    val enableGameModePerformance: Boolean = true,

    // Automation
    val autoReverseOnGameExit: Boolean = true,
    val autoLaunchGame: Boolean = false
)

/**
 * Exact pre-boost snapshot captured BEFORE applying any SynapseSensiFF changes.
 * Every field records the real state of the device prior to activation.
 */
data class SystemSnapshot(
    val isActive: Boolean = false,
    val capturedAtMillis: Long = 0L,

    // Flags of what was actually modified during this session
    val modifiedBrightness: Boolean = false,
    val modifiedScreenTimeout: Boolean = false,
    val modifiedDnd: Boolean = false,
    val modifiedAudio: Boolean = false,
    val modifiedAutoRotate: Boolean = false,
    val modifiedDpi: Boolean = false,
    val modifiedPointerSpeed: Boolean = false,
    val modifiedAnimations: Boolean = false,
    val modifiedRefreshRate: Boolean = false,
    val modifiedLongPress: Boolean = false,
    val modifiedGameMode: Boolean = false,

    // Exact Layer 1 original values
    val originalBrightness: Int = 128,
    val originalBrightnessMode: Int = 1,
    val originalScreenTimeoutMs: Int = 60000,
    val originalDndFilter: Int = 1,
    val originalMusicVolume: Int = 7,
    val originalRingVolume: Int = 5,
    val originalNotificationVolume: Int = 5,
    val originalAutoRotate: Int = 1,

    // Exact Layer 2 original values
    val originalScreenSmallestPx: Int = 1080,
    val originalPhysicalDpi: Int = 420,
    val originalOverrideDpi: String = SETTING_UNSET_SENTINEL,
    val originalPointerSpeed: String = SETTING_UNSET_SENTINEL,
    val originalWindowAnimScale: String = SETTING_UNSET_SENTINEL,
    val originalTransitionAnimScale: String = SETTING_UNSET_SENTINEL,
    val originalAnimatorDurationScale: String = SETTING_UNSET_SENTINEL,
    val originalMinRefreshRate: String = SETTING_UNSET_SENTINEL,
    val originalPeakRefreshRate: String = SETTING_UNSET_SENTINEL,
    val originalLongPressTimeout: String = SETTING_UNSET_SENTINEL
) {
    fun hasAnyPendingLayer2Restore(): Boolean =
        modifiedDpi || modifiedPointerSpeed || modifiedAnimations ||
            modifiedRefreshRate || modifiedLongPress || modifiedGameMode

    fun hasAnyPendingRestore(): Boolean =
        modifiedBrightness || modifiedScreenTimeout || modifiedDnd ||
            modifiedAudio || modifiedAutoRotate || hasAnyPendingLayer2Restore()
}

data class PermissionStatus(
    val canWriteSettings: Boolean = false,
    val hasDndAccess: Boolean = false,
    val hasUsageStats: Boolean = false,
    val hasNotifications: Boolean = true,
    val shizukuInstalled: Boolean = false,
    val shizukuRunning: Boolean = false,
    val shizukuGranted: Boolean = false,
    val shizukuServiceBound: Boolean = false
)

data class OperationReport(
    val success: Boolean,
    val title: String,
    val details: List<String> = emptyList(),
    val warnings: List<String> = emptyList()
)
