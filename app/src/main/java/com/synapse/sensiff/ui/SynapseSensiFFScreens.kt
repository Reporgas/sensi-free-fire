package com.synapse.sensiff.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.synapse.sensiff.engine.SystemTweakEngine
import com.synapse.sensiff.model.BoostConfig
import com.synapse.sensiff.model.OemGameBooster
import com.synapse.sensiff.model.OperationReport
import com.synapse.sensiff.model.PermissionStatus
import com.synapse.sensiff.model.PlayStylePreset
import com.synapse.sensiff.model.SETTING_UNSET_SENTINEL
import com.synapse.sensiff.model.SystemSnapshot
import com.synapse.sensiff.ui.theme.AccentCyan
import com.synapse.sensiff.ui.theme.AccentFlame
import com.synapse.sensiff.ui.theme.BgObsidian
import com.synapse.sensiff.ui.theme.DangerRed
import com.synapse.sensiff.ui.theme.ReverseEmerald
import com.synapse.sensiff.ui.theme.SurfaceCard
import com.synapse.sensiff.ui.theme.SurfaceElevated
import com.synapse.sensiff.ui.theme.TextPrimary
import com.synapse.sensiff.ui.theme.TextSecondary
import kotlin.math.min
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SynapseSensiFFRoot(viewModel: SensiViewModel) {
    val snapshot by viewModel.snapshot.collectAsState()
    val config by viewModel.config.collectAsState()
    val preset by viewModel.selectedPreset.collectAsState()
    val permissions by viewModel.permissions.collectAsState()
    val shizukuError by viewModel.shizukuError.collectAsState()
    val oemBooster by viewModel.installedOemBooster.collectAsState()
    val report by viewModel.lastReport.collectAsState()
    val isBusy by viewModel.isBusy.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = BgObsidian,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "SynapseSensiFF",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp,
                            color = TextPrimary
                        )
                        Text(
                            text = if (snapshot.isActive) "MODO SENSI ATIVO • SNAPSHOT PROTEGIDO" else "100% ANTI-BAN • REVERSE POR SNAPSHOT",
                            fontSize = 11.sp,
                            color = if (snapshot.isActive) ReverseEmerald else TextSecondary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BgObsidian)
            )
        },
        bottomBar = {
            NavigationBar(containerColor = SurfaceCard) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Bolt, contentDescription = null) },
                    label = { Text("Turbo & Reverse") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Tune, contentDescription = null) },
                    label = { Text("Celular") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Security, contentDescription = null) },
                    label = { Text("Sensi & Acesso") }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            when (selectedTab) {
                0 -> DashboardTab(
                    snapshot = snapshot,
                    config = config,
                    selectedPreset = preset,
                    report = report,
                    isBusy = isBusy,
                    onSelectPreset = viewModel::selectPreset,
                    onActivate = { viewModel.activateSensiMode(launchGameAfter = false) },
                    onActivateAndPlay = { viewModel.activateSensiMode(launchGameAfter = true) },
                    onReverse = viewModel::triggerReverse
                )
                1 -> DeviceTweaksTab(
                    config = config,
                    shizukuReady = permissions.shizukuServiceBound,
                    onUpdateConfig = viewModel::updateConfig
                )
                2 -> SensiAndPermissionsTab(
                    preset = preset,
                    config = config,
                    permissions = permissions,
                    shizukuError = shizukuError,
                    oemBooster = oemBooster,
                    onLaunchOemBooster = { viewModel.launchOemBooster(it) },
                    onRequestShizuku = { viewModel.handleShizukuAction() },
                    onRefresh = viewModel::refreshPermissions
                )
            }
        }
    }
}

@Composable
private fun DashboardTab(
    snapshot: SystemSnapshot,
    config: BoostConfig,
    selectedPreset: PlayStylePreset,
    report: OperationReport?,
    isBusy: Boolean,
    onSelectPreset: (PlayStylePreset) -> Unit,
    onActivate: () -> Unit,
    onActivateAndPlay: () -> Unit,
    onReverse: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(Modifier.height(4.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            border = BorderStroke(1.dp, if (snapshot.isActive) ReverseEmerald else AccentFlame.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(if (snapshot.isActive) ReverseEmerald else TextSecondary)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (snapshot.isActive) "Modo Sensi Ligado" else "Pronto para Otimizar",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = TextPrimary
                    )
                }

                Text(
                    text = if (snapshot.isActive) {
                        "Seu snapshot exato anterior está salvo. Quando terminar de jogar, clique em REVERSE para voltar exatamente como o celular estava — sem resetar nada."
                    } else {
                        "Ao clicar em Ativar, o SynapseSensiFF salva primeiro um snapshot exato de como seu celular está agora e aplica os ajustes escolhidos."
                    },
                    fontSize = 13.sp,
                    color = TextSecondary
                )

                if (isBusy) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = AccentFlame, modifier = Modifier.size(30.dp))
                    }
                } else {
                    Button(
                        onClick = onActivate,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentFlame),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Bolt, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (snapshot.isActive) "RE-APLICAR AJUSTES (MANTÉM SNAPSHOT)" else "ATIVAR MODO SENSI",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onActivateAndPlay,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            border = BorderStroke(1.dp, AccentCyan),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = AccentCyan)
                            Spacer(Modifier.width(4.dp))
                            Text("Ativar & Jogar", color = AccentCyan, fontWeight = FontWeight.SemiBold)
                        }

                        Button(
                            onClick = onReverse,
                            enabled = snapshot.isActive,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ReverseEmerald,
                                contentColor = BgObsidian,
                                disabledContainerColor = SurfaceElevated,
                                disabledContentColor = TextSecondary
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("REVERSE", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }

        if (snapshot.isActive) {
            SnapshotDiffCard(snapshot = snapshot, config = config)
        }

        Text("Perfis Prontos de Sensi", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
        PlayStylePreset.entries.forEach { preset ->
            val isSelected = preset == selectedPreset
            Card(
                onClick = { onSelectPreset(preset) },
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) SurfaceElevated else SurfaceCard
                ),
                border = if (isSelected) BorderStroke(1.5.dp, AccentFlame) else null,
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(preset.title, fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 15.sp)
                        Text(
                            text = "${preset.recommendedSmallestWidthDp} dp • ${preset.targetRefreshHz}Hz",
                            color = AccentCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(preset.subtitle, color = TextSecondary, fontSize = 12.sp)
                }
            }
        }

        if (report != null) {
            ReportCard(report)
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SnapshotDiffCard(snapshot: SystemSnapshot, config: BoostConfig) {
    val origDensity = if (snapshot.originalOverrideDpi == SETTING_UNSET_SENTINEL) {
        snapshot.originalPhysicalDpi
    } else {
        snapshot.originalOverrideDpi.toIntOrNull() ?: snapshot.originalPhysicalDpi
    }
    val origSmallestWidthDp = SystemTweakEngine.densityDpiToSmallestWidthDp(
        smallestWidthPx = snapshot.originalScreenSmallestPx,
        densityDpi = origDensity
    )
    val origDpiLabel = if (snapshot.originalOverrideDpi == SETTING_UNSET_SENTINEL) {
        "${origSmallestWidthDp} dp (padrão)"
    } else {
        "${origSmallestWidthDp} dp (custom)"
    }
    val origAnimLabel = if (snapshot.originalWindowAnimScale == SETTING_UNSET_SENTINEL) "padrão" else "${snapshot.originalWindowAnimScale}x"
    val origPointerLabel = if (snapshot.originalPointerSpeed == SETTING_UNSET_SENTINEL) "padrão" else snapshot.originalPointerSpeed

    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceElevated),
        border = BorderStroke(1.dp, ReverseEmerald.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Snapshot Salvo (O que o REVERSE vai devolver)",
                fontWeight = FontWeight.Bold,
                color = ReverseEmerald,
                fontSize = 14.sp
            )
            if (snapshot.modifiedDpi) {
                DiffRow("Menor Largura", origDpiLabel, "${config.targetSmallestWidthDp} dp")
            }
            if (snapshot.modifiedBrightness) {
                val origPct = ((snapshot.originalBrightness / 255f) * 100f).roundToInt()
                DiffRow("Brilho", "$origPct%", "${config.brightnessPercent}%")
            }
            if (snapshot.modifiedPointerSpeed) {
                DiffRow("Ponteiro", origPointerLabel, "${config.pointerSpeed}")
            }
            if (snapshot.modifiedAnimations) {
                DiffRow("Animações", origAnimLabel, "${config.animationScale}x")
            }
            if (snapshot.modifiedRefreshRate) {
                val origHz = if (snapshot.originalPeakRefreshRate == SETTING_UNSET_SENTINEL) "auto" else "${snapshot.originalPeakRefreshRate}Hz"
                DiffRow("Tela Hz", origHz, "${config.targetRefreshHz}Hz")
            }
            if (snapshot.modifiedDnd) {
                DiffRow("Não Perturbe", "Estado anterior", "Ativo")
            }
            if (snapshot.modifiedAudio) {
                DiffRow("Áudio", "Volumes anteriores", "${config.mediaVolumePercent}%")
            }
        }
    }
}

@Composable
private fun DiffRow(label: String, before: String, now: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = TextSecondary, fontSize = 12.sp)
        Text("$before  →  $now", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun DeviceTweaksTab(
    config: BoostConfig,
    shizukuReady: Boolean,
    onUpdateConfig: (BoostConfig) -> Unit
) {
    val dm = LocalContext.current.resources.displayMetrics
    val smallestPx = min(dm.widthPixels, dm.heightPixels).coerceAtLeast(360)
    val equivalentDensity = SystemTweakEngine.smallestWidthDpToDensityDpi(
        smallestWidthPx = smallestPx,
        targetSmallestWidthDp = config.targetSmallestWidthDp
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(Modifier.height(4.dp))
        Text("Camada 1 — Ajustes Nativos do Celular", fontWeight = FontWeight.Bold, color = AccentFlame, fontSize = 15.sp)

        ToggleSliderCard(
            title = "Brilho de Partida",
            subtitle = "Pausa brilho automático e aplica brilho fixo: ${config.brightnessPercent}%",
            checked = config.enableBrightness,
            onCheckedChange = { onUpdateConfig(config.copy(enableBrightness = it)) },
            value = config.brightnessPercent.toFloat(),
            valueRange = 20f..100f,
            onValueChange = { onUpdateConfig(config.copy(brightnessPercent = it.roundToInt())) }
        )

        ToggleSliderCard(
            title = "Áudio de Jogo (Passos & Tiros)",
            subtitle = "Volume de mídia em ${config.mediaVolumePercent}% (silencia toque/notificações)",
            checked = config.enableAudioBoost,
            onCheckedChange = { onUpdateConfig(config.copy(enableAudioBoost = it)) },
            value = config.mediaVolumePercent.toFloat(),
            valueRange = 20f..100f,
            onValueChange = { onUpdateConfig(config.copy(mediaVolumePercent = it.roundToInt())) }
        )

        SimpleToggleCard(
            title = "Modo Não Perturbe",
            subtitle = "Bloqueia chamadas e banners na hora do capa",
            checked = config.enableDnd,
            onCheckedChange = { onUpdateConfig(config.copy(enableDnd = it)) }
        )

        SimpleToggleCard(
            title = "Manter Tela Ligada (${config.screenTimeoutMinutes} min)",
            subtitle = "Evita escurecer a tela em salas ou espera",
            checked = config.enableScreenTimeout,
            onCheckedChange = { onUpdateConfig(config.copy(enableScreenTimeout = it)) }
        )

        SimpleToggleCard(
            title = "Auto-Reverse ao Sair do Free Fire",
            subtitle = "Restaura automaticamente 15s após minimizar ou fechar o jogo",
            checked = config.autoReverseOnGameExit,
            onCheckedChange = { onUpdateConfig(config.copy(autoReverseOnGameExit = it)) }
        )

        Spacer(Modifier.height(6.dp))
        Text(
            text = if (shizukuReady) "Camada 2 — Shizuku Conectado (Avançado)" else "Camada 2 — Ajustes Avançados (Requer Shizuku)",
            fontWeight = FontWeight.Bold,
            color = if (shizukuReady) ReverseEmerald else AccentCyan,
            fontSize = 15.sp
        )

        ToggleSliderCard(
            title = "Menor Largura / DPI do Free Fire (dp)",
            subtitle = "Alvo: ${config.targetSmallestWidthDp} dp  •  wm density equivalente: $equivalentDensity dpi",
            checked = config.enableDpi,
            onCheckedChange = { onUpdateConfig(config.copy(enableDpi = it)) },
            value = config.targetSmallestWidthDp.toFloat(),
            valueRange = 360f..860f,
            onValueChange = { onUpdateConfig(config.copy(targetSmallestWidthDp = (it / 10f).roundToInt() * 10)) }
        )

        ToggleSliderCard(
            title = "Velocidade do Ponteiro",
            subtitle = "Nível: ${config.pointerSpeed} (máximo +7 para arrasto rápido)",
            checked = config.enablePointerSpeed,
            onCheckedChange = { onUpdateConfig(config.copy(enablePointerSpeed = it)) },
            value = config.pointerSpeed.toFloat(),
            valueRange = 0f..7f,
            onValueChange = { onUpdateConfig(config.copy(pointerSpeed = it.roundToInt())) }
        )

        ToggleSliderCard(
            title = "Atraso ao Manter Pressionado",
            subtitle = "${config.longPressTimeoutMs} ms (menor = resposta mais rápida de toque)",
            checked = config.enableLongPress,
            onCheckedChange = { onUpdateConfig(config.copy(enableLongPress = it)) },
            value = config.longPressTimeoutMs.toFloat(),
            valueRange = 150f..400f,
            onValueChange = { onUpdateConfig(config.copy(longPressTimeoutMs = (it / 25f).roundToInt() * 25)) }
        )

        SimpleToggleCard(
            title = "Zerar Escalas de Animação (0.0x)",
            subtitle = "Remove atraso visual nas transições do sistema",
            checked = config.enableAnimations,
            onCheckedChange = { onUpdateConfig(config.copy(enableAnimations = it)) }
        )

        SimpleToggleCard(
            title = "Forçar Alta Taxa de Atualização (${config.targetRefreshHz}Hz)",
            subtitle = "Mantém a tela no máximo suportado durante a partida",
            checked = config.enableRefreshRate,
            onCheckedChange = { onUpdateConfig(config.copy(enableRefreshRate = it)) }
        )

        SimpleToggleCard(
            title = "Android Game Mode Performance",
            subtitle = "Prioriza CPU/GPU para Free Fire e Free Fire MAX (Android 12+)",
            checked = config.enableGameModePerformance,
            onCheckedChange = { onUpdateConfig(config.copy(enableGameModePerformance = it)) }
        )

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SensiAndPermissionsTab(
    preset: PlayStylePreset,
    config: BoostConfig,
    permissions: PermissionStatus,
    shizukuError: String?,
    oemBooster: OemGameBooster?,
    onLaunchOemBooster: (OemGameBooster) -> Unit,
    onRequestShizuku: () -> Unit,
    onRefresh: () -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val dm = context.resources.displayMetrics
    val sensi = preset.inGameSensi

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(Modifier.height(4.dp))

        // In-Game Sensitivity Recommendation + Copy Button + Real Screen Info
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            border = BorderStroke(1.dp, AccentFlame.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Sensi Recomendada no Free Fire (${preset.title})",
                    fontWeight = FontWeight.Bold,
                    color = AccentFlame,
                    fontSize = 15.sp
                )
                Text(
                    text = "Tela detectada: ${dm.widthPixels}x${dm.heightPixels} px • Menor Largura atual: ${configuration.smallestScreenWidthDp} dp",
                    color = AccentCyan,
                    fontSize = 12.sp
                )
                SensiRow("Geral", "${sensi.geral}")
                SensiRow("Ponto Vermelho", "${sensi.pontoVermelho}")
                SensiRow("Mira 2x", "${sensi.mira2x}")
                SensiRow("Mira 4x", "${sensi.mira4x}")
                SensiRow("Mira AWM", "${sensi.awm}")
                SensiRow("Olhadinha", "${sensi.olhadinha}")
                SensiRow("Botão de Atirar", "${sensi.fireButtonSize}%")
                SensiRow("Menor Largura (Alvo)", "${config.targetSmallestWidthDp} dp")

                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = {
                        val textToCopy = buildString {
                            appendLine("SynapseSensiFF — ${preset.title}")
                            appendLine("Geral: ${sensi.geral}")
                            appendLine("Ponto Vermelho: ${sensi.pontoVermelho}")
                            appendLine("Mira 2x: ${sensi.mira2x}")
                            appendLine("Mira 4x: ${sensi.mira4x}")
                            appendLine("Mira AWM: ${sensi.awm}")
                            appendLine("Olhadinha: ${sensi.olhadinha}")
                            appendLine("Botão de Atirar: ${sensi.fireButtonSize}%")
                            append("Menor Largura (DPI): ${config.targetSmallestWidthDp} dp")
                        }
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("SynapseSensiFF", textToCopy))
                        Toast.makeText(context, "Sensi copiada para a área de transferência!", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentFlame),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("COPIAR SENSI", fontWeight = FontWeight.Bold)
                }
            }
        }

        // OEM Game Booster Shortcut (Samsung / Xiaomi / Motorola)
        if (oemBooster != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceElevated),
                border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Speed, contentDescription = null, tint = AccentCyan)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(oemBooster.displayName, fontWeight = FontWeight.SemiBold, color = TextPrimary, fontSize = 14.sp)
                        Text("Otimizador nativo da marca detectado", color = TextSecondary, fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = { onLaunchOemBooster(oemBooster) }) {
                        Text("Abrir", fontSize = 12.sp)
                    }
                }
            }
        }

        // Permissions Checklist
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Permissões do Aparelho", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 16.sp)
            FilterChip(selected = false, onClick = onRefresh, label = { Text("Atualizar") })
        }

        PermissionRowCard(
            title = "Modificar Configurações do Sistema",
            description = "Necessária para brilho, tempo de tela e rotação",
            granted = permissions.canWriteSettings,
            onAction = {
                val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        )

        PermissionRowCard(
            title = "Acesso ao Não Perturbe",
            description = "Necessária para silenciar pop-ups e restaurar depois",
            granted = permissions.hasDndAccess,
            onAction = {
                context.startActivity(
                    Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        )

        PermissionRowCard(
            title = "Acesso a Dados de Uso (Auto-Reverse)",
            description = "Detecta quando você sai do Free Fire para reverter sozinho",
            granted = permissions.hasUsageStats,
            onAction = {
                context.startActivity(
                    Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        )

        PermissionRowCard(
            title = "Shizuku (Menor Largura, Ponteiro, Animações, Hz)",
            description = buildString {
                append("Binder: ${if (permissions.shizukuRunning) "OK" else "OFF"}")
                append(" • Permissão: ${if (permissions.shizukuGranted) "OK" else "Pendente"}")
                append(" • Serviço: ${if (permissions.shizukuServiceBound) "Conectado" else "Desconectado"}")
                if (shizukuError != null) append("\n$shizukuError")
            },
            granted = permissions.shizukuServiceBound,
            actionLabel = if (permissions.shizukuRunning && !permissions.shizukuServiceBound) "Conectar" else "Ativar",
            onAction = onRequestShizuku
        )

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SensiRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = TextSecondary, fontSize = 13.sp)
        Text(value, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

@Composable
private fun SimpleToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(colors = CardDefaults.cardColors(containerColor = SurfaceCard), shape = RoundedCornerShape(14.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, color = TextPrimary, fontSize = 14.sp)
                Text(subtitle, color = TextSecondary, fontSize = 12.sp)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun ToggleSliderCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Card(colors = CardDefaults.cardColors(containerColor = SurfaceCard), shape = RoundedCornerShape(14.dp)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, fontWeight = FontWeight.SemiBold, color = TextPrimary, fontSize = 14.sp)
                    Text(subtitle, color = TextSecondary, fontSize = 12.sp)
                }
                Switch(checked = checked, onCheckedChange = onCheckedChange)
            }
            if (checked) {
                Slider(
                    value = value.coerceIn(valueRange.start, valueRange.endInclusive),
                    onValueChange = onValueChange,
                    valueRange = valueRange,
                    colors = SliderDefaults.colors(
                        thumbColor = AccentFlame,
                        activeTrackColor = AccentFlame
                    )
                )
            }
        }
    }
}

@Composable
private fun PermissionRowCard(
    title: String,
    description: String,
    granted: Boolean,
    actionLabel: String = "Ativar",
    onAction: () -> Unit
) {
    Card(colors = CardDefaults.cardColors(containerColor = SurfaceCard), shape = RoundedCornerShape(14.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = null,
                tint = if (granted) ReverseEmerald else AccentFlame
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, color = TextPrimary, fontSize = 14.sp)
                Text(description, color = TextSecondary, fontSize = 12.sp)
            }
            if (!granted) {
                OutlinedButton(onClick = onAction) {
                    Text(actionLabel, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun ReportCard(report: OperationReport) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = BorderStroke(1.dp, if (report.success) ReverseEmerald.copy(alpha = 0.5f) else DangerRed),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = report.title,
                fontWeight = FontWeight.Bold,
                color = if (report.success) ReverseEmerald else DangerRed,
                fontSize = 14.sp
            )
            report.details.forEach { item ->
                Text("• $item", color = TextPrimary, fontSize = 12.sp)
            }
            report.warnings.forEach { warn ->
                Text("⚠ $warn", color = Color(0xFFFFC107), fontSize = 12.sp)
            }
        }
    }
}
