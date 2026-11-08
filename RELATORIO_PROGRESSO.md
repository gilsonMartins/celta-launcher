# 🚗 Celta Launcher & Telemetria OBD2 — Relatório de Progresso

> **Atualizado em:** 07/11/2026 · **Veículo:** Chevrolet Celta 2010 1.0 Flex · **Central:** ADAK K2401 (Allwinner `ceres_b3`, Android 10, 2 GB RAM, root)

Documento consolidado de tudo o que foi feito no projeto até agora. Os detalhes técnicos completos estão em [DOCUMENTACAO_MULTIMIDIA_CELTA.md](DOCUMENTACAO_MULTIMIDIA_CELTA.md) e [PROJETO_CELTA_OBD2_LAUNCHER.md](PROJETO_CELTA_OBD2_LAUNCHER.md).

---

## 1. Histórico do Git

**Repositório:** [gilsonMartins/celta-launcher](https://github.com/gilsonMartins/celta-launcher) · **Branch:** `main` (sincronizada com `origin/main`) · **Autor:** Gilson Martins Junior

```mermaid
flowchart LR
    A["32615b8 · MVP Lebol Finanças"] --> B["3290ac5 · first commit (develop)"]
    B --> C["42c7630 · 05/11 00:13 · Inicialização"]
    C --> D["9b26d14 · 07/11 01:46 · Fish Audio"]
    D --> E["eb7a4a7 · 07/11 16:25 · Números neurais (HEAD)"]
```

### `42c7630` — 05/11/2026 00:13 · `feat: inicializacao do projeto Celta Launcher e ecossistema OBD2`
**121 arquivos · +20.073 linhas.** Commit de base com todo o ecossistema:
- App `celta-launcher` (Gradle, tema, modelos, dados, telas, componentes, diálogos, teste `MainScreenViewModelTest`).
- `firmware/obd2_gateway/obd2_gateway.ino` (419 linhas).
- `neoncar3d-studio/index.html` (1.231 linhas, visualizador 3D).
- Scripts `extrair_apks.ps1`, `otimizar_adak.ps1`, `restaurar_adak.ps1`.
- `tools/jarvis-voice/generate_jarvis.py` + modelo Piper `pt_BR-faber-medium`.

### `9b26d14` — 07/11/2026 01:46 · `feat(audio): integrar vozes neurais Fish Audio e alertas no Celta Launcher`
**73 arquivos · +1.301 / −422 linhas.**
- 20 clipes neurais WAV gerados via Fish Audio em `assets/fish_jarvis/`.
- Script `tools/jarvis-voice/generate_fish_jarvis.py`.
- `AudioAlertManager`: novo enum `JarvisClip`, monitoramento automotivo e fallback seguro.
- `JarvisCommandRouter`: comandos de voz para telas, mídia, volume e confirmações.
- `MainScreenViewModel`: avisos de scanner aguardando, telemetria desatualizada e falha de resposta.
- Novas telas `SmartLauncherScreen`, `VehicleInfoScreen` e player `LocalMusicPlayer`.

### `eb7a4a7` — 07/11/2026 16:25 · `feat(voice): expandir biblioteca de numeros neurais, sequenciamento PCM e respostas de diagnostico`
**82 arquivos · +513 / −76 linhas.**
- ~75 novos WAVs: números (`num_0`…`num_7000`, `cento`, `mil`), `horas`, `minutos`, `meio_dia`, `meia_noite`, `virgula`, `ponto`, relatórios (motor, bateria, temperatura), alertas de tensão e confirmações de DTC.
- `AudioAlertManager` (+424 linhas): sequenciamento PCM para frases dinâmicas.
- Ajustes em `JarvisCommandRouter`, `JarvisVoiceManager` e `MainActivity`.

> [!NOTE]
> A branch `develop` e os dois commits mais antigos (`32615b8`, `3290ac5`) pertencem a outro projeto (Lebol Finanças) e não fazem parte do Celta Launcher. Não há alterações pendentes além deste relatório.

---

## 2. Arquitetura Geral (o "Pulo do Gato")

O Bluetooth da central é travado para A2DP/HFP e não pareia com scanners OBD2. Solução:

```mermaid
flowchart LR
    OBD["Porta OBD2 Celta (Linha K, ISO 9141-2)"] --> ELM["ELM327 v1.5 PIC18F25K80"]
    ELM -- "Bluetooth SPP (PIN 1234)" --> ESP["ESP32-WROOM-32"]
    ESP -- "USB Serial 115200 8N1 (JSON)" --> APP["Celta Launcher (ADAK K2401)"]
    APP -- "5V pós-chave" --> ESP
```

- Nenhum componente extra precisou ser comprado (L9637D, LM2596 etc. descartados).
- PIDs usados: `010C` RPM, `010D` velocidade, `0105` temperatura, `0111` TPS, `010E` avanço, `010F` IAT, `ATRV` bateria, `03`/`04` leitura/limpeza de DTC.

---

## 3. Componentes Entregues

### 3.1 Firmware ESP32 — `firmware/obd2_gateway/`
- Conexão SPP com o ELM327 com reconexão automática.
- Inicialização AT, polling cíclico de PIDs e envio de telemetria em JSON pela serial USB.

### 3.2 Central ADAK K2401 — scripts PowerShell (ADB/root)
| Script | Função |
|---|---|
| [extrair_apks.ps1](extrair_apks.ps1) | Backup de todos os APKs da central em `extracted_apks/` |
| [otimizar_adak.ps1](otimizar_adak.ps1) | Desativa serviços desnecessários e melhora desempenho/RAM |
| [restaurar_adak.ps1](restaurar_adak.ps1) | Reverte as otimizações (restauração de fábrica) |

APKs NWD analisados (Clean-Room, apenas como especificação): `com.nwd.can.setting`, `com.nwd.backcar`, `com.nwd.android.phone`, `com.nwd.audioset`, `com.bt.bc03` entre outros.

### 3.3 App Android — `celta-launcher/` (Kotlin + Compose, ~37 arquivos-fonte)

| Camada | Arquivos principais | O que faz |
|---|---|---|
| **Modelo** | `VehicleTelemetry`, `DtcFault`, `Car3DConfiguration` | Entidades de telemetria, falhas e configuração 3D |
| **Dados** | `UsbSerialManager`, `DefaultTelemetryRepository`, `TripComputer`, `MaintenanceManager`, `SettingsStore` | Serial USB (CH340/CP2102/FTDI/CH9102), modos `MOCK_DEMO` e `USB_SERIAL`, consumo, manutenção, preferências |
| **ViewModel** | `MainScreenViewModel` (382 linhas) | Estado central da UI via `StateFlow` |
| **Telas** | `SmartLauncherScreen`, `MainScreen`, `DiagnosticsFuelScreen`, `RearCameraScreen`, `VehicleInfoScreen`, `GarageEditor3DScreen` | Launcher, painel, diagnóstico/combustível, câmera de ré automática (marcha R) |
| **Componentes** | `TachometerGauge`, `SpeedometerCard`, `TelemetryMetricsCard`, `DynamicVehicle3DView`, `CeltaFront2DView`, `LauncherDock`, `JarvisVoiceActiveHud` | Tacômetro até 7.000 RPM, velocímetro, modelo 3D WebGL (temas Neon/CAD/Térmico/Sólido), dock de apps (Waze, Maps, Spotify, Telefone…) |
| **Diálogos** | `DtcScannerDialog`, `TripEconomyDialog`, `MaintenanceDialog`, `JarvisVoiceDialog` | Scanner DTC modo 03/04, computador de bordo, manutenção, voz |

### 3.4 Assistente de Voz "Jarvis" — `audio/`
| Arquivo | Função |
|---|---|
| `JarvisVoiceManager.kt` | Reconhecimento offline com Vosk (`vosk-model-small-pt-0.3`, pt-BR) |
| `JarvisCommandRouter.kt` | Gramática veicular: abrir telas/apps, música, relatórios de motor/bateria/temperatura, apagar DTC, reset de trip, silenciar/reativar |
| `AudioAlertManager.kt` (977 linhas) | Reprodução das vozes neurais, **sequenciamento PCM** para frases dinâmicas (números, horas, unidades) e alertas automáticos |
| `LocalMusicPlayer.kt` | Player de música local controlado por voz |

**Vozes neurais Fish Audio** (`app/src/main/assets/fish_jarvis/`, ~110 WAVs) geradas pelos scripts em `tools/jarvis-voice/`:
- Frases de navegação ("abrindo painel", "abrindo Waze"…), confirmações e cancelamentos.
- Alertas: temperatura crítica, aquecimento, tensão baixa/sobretensão, alternador, combustível ruim.
- Biblioteca numérica: `num_0`–`num_20`, dezenas, centenas, milhares (até 7000), "vírgula", "ponto", "horas", "minutos", "meio-dia", "meia-noite" — permite falar RPM, velocidade, temperatura, tensão e horário.

### 3.5 Outros
- `neoncar3d-studio/`: estúdio de modelagem/renderização 3D neon do Celta (Three.js).
- Capturas de tela da interface (`launcher_*.png`, `emulator_screen.png`, `smartphone_screen.png`).

---

## 4. Status Atual

| Item | Status |
|---|---|
| Firmware ESP32 | ✅ Gravado (COM8) — falta validar no carro |
| App compilando e rodando no emulador/smartphone | ✅ |
| Modo simulação (`MOCK_DEMO`) | ✅ |
| Voz offline + vozes neurais Fish Audio | ✅ Commitado |
| Scripts da central ADAK | ✅ |
| Teste real no Celta (OBD2 → ESP32 → central) | ⏳ Pendente |
| Câmera de ré com hardware real | ⏳ Pendente |
| Módulo de vidros elétricos inteligentes | 📝 Especificado na documentação |

---

## 5. Próximos Passos Sugeridos
1. Teste de bancada/no carro seguindo o roteiro da seção 8 de [DOCUMENTACAO_MULTIMIDIA_CELTA.md](DOCUMENTACAO_MULTIMIDIA_CELTA.md).
2. Validar latência e estabilidade da linha K (5-baud init) com o ELM327.
3. Ajustar limiares de alerta (temperatura/tensão) com dados reais.
4. Limpar arquivos de crash da JVM (`hs_err_pid*.log`) em `celta-launcher/`.
5. Avaliar evolução para módulos Gradle (`:core:model`, `:core:data`, `:core:domain`, `:feature:*`).
