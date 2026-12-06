![SynapseSensiFF](logo.png)

# SynapseSensiFF — Otimizador de Sensibilidade & Sistema para Free Fire (com Reverse por Snapshot)

Aplicativo Android nativo (**Kotlin + Jetpack Compose**) criado para otimizar todas as configurações do celular para **Free Fire** e **Free Fire MAX** sem Root, sem modificar arquivos do jogo (**100% Anti-Ban**) e com sistema **Reverse por Snapshot** que devolve exatamente os valores anteriores ao clique — sem nunca resetar o aparelho para o padrão de fábrica.

## Como funciona o sistema Reverse (Snapshot Exato)

Diferente de apps comuns que dão `wm density reset` ou resetam configurações para valores fixos de fábrica, o **SynapseSensiFF**:

1. **Captura um Snapshot imutável antes de aplicar:** no momento em que você clica em **Ativar Modo Sensi**, o app lê e salva no `Jetpack DataStore` o valor exato de cada ajuste do seu aparelho (sua DPI atual — seja física ou customizada —, brilho, brilho automático, tempo de tela, volume de mídia/toque/notificação, Não Perturbe, velocidade do ponteiro, escalas de animação, taxa de atualização da tela, atraso de toque e modo de jogo).
2. **Proteção contra sobrescrita:** se o Modo Sensi já estiver ativo e você ajustar algum slider e aplicar de novo, o snapshot original **não é sobrescrito**.
3. **Reverse em 1 toque (ou automático):** ao clicar em **REVERSE (Voltar ao Normal)** — no app ou direto pela notificação —, cada ajuste volta **exatamente** ao valor salvo antes da ativação. Se uma chave do sistema não existia antes (`null`), ela é removida em vez de receber um número inventado.
4. **Auto-Reverse + Proteção contra reinício:** se o Auto-Reverse estiver ligado, sair ou minimizar o Free Fire por mais de 15 segundos restaura tudo sozinho. Se a bateria acabar ou o celular reiniciar no meio da partida, o `BootRestoreReceiver` restaura tudo automaticamente ao ligar.

## Camadas de Otimização

### Camada 1 — Permissões Nativas do Android (Funciona na hora, sem PC e sem Root)
- Brilho de tela para partida + desativação temporária do brilho automático
- Tempo de tela ligada estendido durante o jogo
- Modo Não Perturbe (bloqueio de notificações e pop-ups)
- Volume de mídia otimizado para passos/tiros e silenciamento temporário de toque/notificações
- Controle de rotação automática
- Calculadora de Sensi In-Game (Geral, Ponto Vermelho, 2x, 4x, AWM, Olhadinha + Botão de Atirar) calibrada para o seu estilo e DPI
- Atalho direto para abrir Free Fire ou Free Fire MAX

### Camada 2 — Ajustes Avançados via Shizuku (Sem Root, 100% no celular via Depuração Wi-Fi)
- **DPI (Menor Largura)** com trava de segurança (320 a 960) e restauração fiel da DPI anterior
- **Velocidade do Ponteiro** (`pointer_speed` até `+7`)
- **Escalas de Animação** (`window`, `transition`, `animator` em `0.0x` ou `0.5x`)
- **Taxa de Atualização** (forçar 90Hz / 120Hz quando suportado)
- **Atraso ao Manter Pressionado** (`long_press_timeout` reduzido para resposta mais rápida)
- **Game Mode Performance** nativo do Android 12+ (`cmd game mode performance`) para Free Fire e Free Fire MAX

## Como gerar o `.apk` automaticamente no GitHub (sem PC)

1. Suba todos os arquivos desta pasta para um repositório no GitHub (pelo Muse ou interface web).
2. Abra a aba **Actions** no seu repositório.
3. O workflow **Build SynapseSensiFF APK** será executado automaticamente a cada push na branch `main` (ou clique em **Run workflow**).
4. Ao terminar, clique na execução concluída e baixe o artefato **`SynapseSensiFF-debug-apk`** (contém o arquivo `app-debug.apk` pronto para instalar no celular).

## Como ativar o Shizuku no celular (para DPI e ajustes avançados sem PC)

1. Instale o app **Shizuku** pela Play Store.
2. Ative **Opções do Desenvolvedor** e **Depuração por Wi-Fi** nas configurações do Android.
3. Pareie o Shizuku pela Depuração por Wi-Fi e toque em **Iniciar**.
4. Abra o **SynapseSensiFF** → aba **Sensi & Permissões** → toque em **Autorizar Shizuku**.
