![SynapseSensiFF](logo.png)

# SynapseSensiFF — Otimizador de Sensibilidade & Sistema para Free Fire (com Reverse por Snapshot)

Aplicativo Android nativo (**Kotlin + Jetpack Compose**) criado para otimizar todas as configurações do celular para **Free Fire** e **Free Fire MAX** sem Root, sem modificar arquivos do jogo (**100% Anti-Ban**) e com sistema **Reverse por Snapshot** que devolve exatamente os valores anteriores ao clique — sem nunca resetar o aparelho para o padrão de fábrica.

## Como funciona o sistema Reverse (Snapshot Exato)

Diferente de apps comuns que dão `wm density reset` ou resetam configurações para valores fixos de fábrica, o **SynapseSensiFF**:

1. **Captura um Snapshot imutável antes de aplicar:** no momento em que você clica em **Ativar Modo Sensi**, o app lê e salva no `Jetpack DataStore` o valor exato de cada ajuste do seu aparelho (sua densidade/Menor Largura atual — seja física ou customizada —, brilho, brilho automático, tempo de tela, volume de mídia/toque/notificação, Não Perturbe, velocidade do ponteiro, escalas de animação, taxa de atualização da tela, atraso de toque e modo de jogo).
2. **Conversão real de Menor Largura (dp) ↔ `wm density`:** calcula a densidade correta a partir da largura física real da tela (`densityDpi = (menorLadoPx * 160) / menorLarguraAlvoDp`) com travas de segurança (`160..640` dpi), garantindo que escolher `600 dp` realmente aumente a sensibilidade como nas Opções do Desenvolvedor.
3. **Proteção contra sobrescrita:** se o Modo Sensi já estiver ativo e você ajustar algum slider e aplicar de novo, o snapshot original **não é sobrescrito**.
4. **Reverse em 1 toque (ou automático):** ao clicar em **REVERSE (Voltar ao Normal)** — no app ou direto pela notificação —, cada ajuste volta **exatamente** ao valor salvo antes da ativação. Se uma chave do sistema não existia antes (`null`), ela é removida em vez de receber um número inventado.
5. **Auto-Reverse + Proteção contra reinício:** se o Auto-Reverse estiver ligado, sair ou minimizar o Free Fire por mais de 15 segundos restaura tudo sozinho. Se a bateria acabar ou o celular reiniciar no meio da partida, o `BootRestoreReceiver` restaura tudo automaticamente ao ligar.

## Como gerar o `.apk` automaticamente no GitHub (sem PC)

1. Suba todos os arquivos desta pasta para um repositório no GitHub (pelo Muse ou interface web).
2. Abra a aba **Actions** no seu repositório.
3. O workflow **Build SynapseSensiFF APK** executará os testes unitários (`testDebugUnitTest`) e compilará o `.apk` (`assembleDebug`) automaticamente.
4. Ao terminar, clique na execução concluída e baixe o artefato **`SynapseSensiFF-debug-apk`** (`app-debug.apk`).

## Como ativar o Shizuku no celular (para Menor Largura/DPI e ajustes avançados sem PC)

1. Instale o app **Shizuku** pela Play Store.
2. Ative **Opções do Desenvolvedor** e **Depuração por Wi-Fi** nas configurações do Android.
3. Pareie o Shizuku pela Depuração por Wi-Fi e toque em **Iniciar**.
4. Abra o **SynapseSensiFF** → aba **Sensi & Acesso** → toque em **Ativar** no card do Shizuku.
