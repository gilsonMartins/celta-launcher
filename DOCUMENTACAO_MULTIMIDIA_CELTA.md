# 🏎️ Central Multimídia Celta 2010 • Documentação Técnica Completa

> **Projeto:** Car Launcher 3D, Telemetria OBD2 & Assistente Veicular Offline  
> **Veículo Alvo:** Chevrolet Celta 2010 1.0 Flex (ECU Multec/Delphi • ISO 9141-2)  
> **Dispositivo Principal:** Central Multimídia ADAK K2401 (Android 10 • Allwinner Ceres-B3 • 2GB RAM)  
> **Microcontrolador Gateway:** ESP32-WROOM-32 (Firmware v1.0 BLE/SPP $\rightarrow$ USB Serial 115200)  
> **Aplicativo:** `com.celta.launcher` (Kotlin + Jetpack Compose + Clean Architecture)

---

## 1. Visão Geral da Arquitetura & O "Pulo do Gato"

```mermaid
flowchart TD
    subgraph Carro ["Chevrolet Celta 2010 Flex"]
        ECU["ECU Multec / Delphi\n(Linha K - Pino 7)"]
        OBDPort["Porta OBD2 (12V)"]
        ECU <--> OBDPort
    end

    subgraph Scanner ["Diagnóstico Automotivo"]
        ELM["Scanner ELM327 v1.5\n(PIC18F25K80 Placa Dupla)"]
        OBDPort --> ELM
    end

    subgraph Gateway ["Ponte de Hardware (ESP32)"]
        ESP["ESP32-WROOM-32 (COM8)\nFirmware obd2_gateway.ino"]
        ELM -- "Bluetooth SPP / BLE\n(PIN 1234 - Sem dependência da multimídia)" --> ESP
    end

    subgraph Multimidia ["Central Multimídia ADAK K2401 (Android 10 - 2GB RAM)"]
        USB["Porta USB Traseira\n(5V Pós-Chave + USB Serial 115200)"]
        ESP -- "Cabo USB de Dados" --> USB

        subgraph AndroidApp ["Celta Launcher (com.celta.launcher)"]
            UsbMgr["UsbSerialManager.kt\n(usb-serial-for-android)"]
            Repo["DefaultTelemetryRepository.kt\n(StateFlow / Parser JSON)"]
            VM["MainScreenViewModel.kt"]
            
            subgraph ModulosUI ["Interface & Recursos (Jetpack Compose)"]
                Cluster["Cluster Digital Dinâmico\n(RPM, Vel, Temp, Bateria)"]
                Studio3D["Modelo 3D Celta WebGL\n(Three.js / Garagem estilo Tesla)"]
                DTC["Scanner DTC (Modo 03/04)\n(Leitura e Limpeza de Falhas)"]
                Fuel["Análise de Combustível\n(LTFT, STFT, AFR e Flex)"]
                Cam["Câmera de Ré (Camera2)\n(Ativação com marcha 'R')"]
            end

            subgraph AudioAssist ["Assistente de Voz Offline 'Jarvis'"]
                Mic["Microfone da Central"] --> VoskEngine["Vosk STT pt-BR (~60MB RAM)\nvosk-model-small-pt-0.3"]
                VoskEngine --> Router["JarvisCommandRouter.kt\n(Gramática Veicular < 2% CPU)"]
                Router --> VoiceUI["HUD Visual & Modal Tátil\n(JarvisVoiceDialog.kt)"]
                Router --> TTS["Piper TTS / Android TTS\n(Com supressão de eco)"]
            end
        end

        USB --> UsbMgr
        UsbMgr --> Repo
        Repo --> VM
        VM --> Cluster
        VM --> Studio3D
        VM --> DTC
        VM --> Fuel
        VM --> Cam
        VM --> Router
    end
```

### O Desafio Resolvido
As centrais multimídia Android universais possuem o Bluetooth travado pelo fabricante apenas para chamadas hands-free (HFP) e reprodução de música (A2DP), **recusando o pareamento com scanners automotivos OBD2**.  
**A Solução Implementada:**
1. O **ESP32** funciona como um gateway dedicado: ele se conecta diretamente ao scanner **ELM327** por Bluetooth (sem envolver o Android).
2. O ESP32 é alimentado pela porta USB traseira da central multimídia (liga e desliga junto com a ignição no pós-chave de 5V).
3. O ESP32 envia os dados dos sensores já interpretados em formato **JSON via USB Serial a 115.200 bps**, com latência insignificante (< 10 ms).

---

## 2. Inventário de Hardware & Especificações do Veículo

| Item | Especificação | Status | Detalhes no Projeto |
| :--- | :--- | :---: | :--- |
| **Veículo** | Chevrolet Celta 2010 1.0 Flex | Confirmado | Injeção Eletrônica Multec/Delphi; protocolo ISO 9141-2 na Linha K (Pino 7 do conector OBD2) |
| **Scanner OBD2** | ELM327 v1.5 com chip **PIC18F25K80** (Placa Dupla) | Em mãos | Leitor com suporte a comandos rápidos AT e barramento analógico `ATRV` |
| **Microcontrolador** | **ESP32-WROOM-32** (ESP32-D0WD-V3 rev 3.1) | Gravado na COM8 | Roda o firmware [`obd2_gateway.ino`](file:///C:/Users/samar/Documents/antigravity/cool-franklin/firmware/obd2_gateway/obd2_gateway.ino) |
| **Central Multimídia** | **ADAK K2401** (Allwinner `ceres_b3`) | Configurada | Android 10 (API 29), 2GB RAM, tela 720x1280 px landscape, Root total (`uid=0`) |
| **Alimentação** | Cabo USB (Central $\rightarrow$ ESP32) | Disponível | 5V Pós-Chave estável fornecido pela multimídia |

> [!TIP]
> Graças ao scanner ELM327 placa dupla com chip PIC18F25K80, **não é necessário nenhum circuito intermediário** (chips L9637D, transceptores avulsos ou conversores step-down externos para leitura OBD foram descartados).

---

## 3. Firmware do Gateway ESP32 (`firmware/obd2_gateway/`)

O firmware [`obd2_gateway.ino`](file:///C:/Users/samar/Documents/antigravity/cool-franklin/firmware/obd2_gateway/obd2_gateway.ino) roda no ESP32 com a biblioteca Arduino-ESP32 e realiza o seguinte fluxo contínuo:

1. **Varredura e Conexão Automática:**
   - Varre dispositivos BLE/Bluetooth com nome `OBDBLE`, `OBDII` ou MAC pré-definido.
   - Autentica no serviço serial SPP (UUIDs `0000ffe0...` / `0000fff0...`).
2. **Inicialização da ECU (Celta Flex):**
   - Envia sequência de handshake: `ATZ` (Reset), `ATE0` (Desativa eco), `ATL0` (Desativa linefeed), `ATSP0` ou `ATSP5` (Protocolo ISO 9141-2 / KWP).
3. **Loop de Polling Rápido de PIDs:**
   - `010C`: Rotação do motor (RPM).
   - `010D`: Velocidade instantânea (km/h).
   - `0105`: Temperatura do líquido de arrefecimento (°C).
   - `0111`: Abertura da borboleta / acelerador (`TPS` em %).
   - `010E`: Ponto de ignição / avanço (`Timing Advance`).
   - `010F`: Temperatura do ar de admissão (`IAT`).
   - `0106` / `0107`: Ajuste de combustível a curto e longo prazo (`STFT` / `LTFT` para análise Flex).
   - `ATRV`: Tensão real da bateria em Volts lida pelo conversor AD do ELM327.
4. **Saída JSON Serial (115200 baud):**
   ```json
   {"status":"ok","rpm":880.0,"speed":0.0,"coolant":89.0,"tps":12.5,"volt":14.2,"timing":14.0,"iat":31.0,"stft":1.2,"ltft":2.5,"ts":1730768400000}
   ```

---

## 4. Central Multimídia ADAK K2401: Engenharia Reversa e Ajustes de Desempenho

- **Especificação Completa:** [`especificacao_tecnica_adak_k2401.md`](file:///C:/Users/samar/.gemini/antigravity/brain/5bfc32b5-ccae-43ce-8b6c-50e74ea3abb1/especificacao_tecnica_adak_k2401.md)
- **Depuração Remota via Wi-Fi:** Conexão direta pelo IP `192.168.0.154:5555` com shell de superusuário (`root`).
- **Arquitetura Interna da Central:**
  - Microcontrolador veicular (MCU) integrado via UART para comandos resistivos de volante (Key1 / Key2).
  - Chip decodificador de vídeo analógico Pixelplus `PR2000` para a câmera de ré AHD/CVBS.
  - Processador de som DSP dedicado (`com.nwd.audioset`) e rádio FM/AM (`com.nwd.radio.service`).

### Scripts PowerShell Desenvolvidos para a Central:
1. **[`otimizar_adak.ps1`](file:///C:/Users/samar/Documents/antigravity/cool-franklin/otimizar_adak.ps1):**
   - Congela serviços desnecessários em segundo plano para liberar os **2GB de RAM**.
   - Reduz as escalas de animação do Android (`window_animation_scale`, `transition_animation_scale`, `animator_duration_scale`) de `1.0x` para `0.5x`.
   - Ajusta o buffer de renderização para garantir 60 FPS no Launcher 3D.
2. **[`restaurar_adak.ps1`](file:///C:/Users/samar/Documents/antigravity/cool-franklin/restaurar_adak.ps1):**
   - Reverte instantaneamente todas as modificações aos padrões de fábrica com segurança.
3. **[`extrair_apks.ps1`](file:///C:/Users/samar/Documents/antigravity/cool-franklin/extrair_apks.ps1):**
   - Extrai automaticamente todos os pacotes nativos da partição `/system/app/` da central para a pasta local [`extracted_apks/`](file:///C:/Users/samar/Documents/antigravity/cool-franklin/extracted_apks).

---

## 5. Aplicativo Android: `celta-launcher`

Localizado em [`celta-launcher/`](file:///C:/Users/samar/Documents/antigravity/cool-franklin/celta-launcher), o aplicativo foi desenvolvido sob arquitetura **MVVM + Clean Architecture** em Kotlin e Jetpack Compose.

### 5.1. Camada de Dados e Hardware USB
- **[`UsbSerialManager.kt`](file:///C:/Users/samar/Documents/antigravity/cool-franklin/celta-launcher/app/src/main/kotlin/com/celta/launcher/data/UsbSerialManager.kt):**
  - Implementa auto-detecção via `UsbSerialProber` (compatível com os drivers CH340, CP2102, FTDI e WCH CH9102 do ESP32).
  - Configura baud rate para **115.200 bps, 8N1** com DTR/RTS habilitados.
  - Processa os bytes recebidos em buffer assíncrono e extrai linhas JSON completas.
- **[`DefaultTelemetryRepository.kt`](file:///C:/Users/samar/Documents/antigravity/cool-franklin/celta-launcher/app/src/main/kotlin/com/celta/launcher/data/DefaultTelemetryRepository.kt):**
  - Gerencia o `StateFlow<VehicleTelemetry>`.
  - Possui o modo **`MOCK_DEMO`** (simulação senoidal com tacômetro ativo e modos de teste de superaquecimento a 99°C e combustível adulterado) e o modo **`USB_SERIAL`** (dados reais da injeção).

### 5.2. Módulos de Interface (Jetpack Compose)
1. **Cluster Digital Automotivo:**
   - [`ClusterGauges.kt`](file:///C:/Users/samar/Documents/antigravity/cool-franklin/celta-launcher/app/src/main/kotlin/com/celta/launcher/ui/components/ClusterGauges.kt) e [`TachometerGauge.kt`](file:///C:/Users/samar/Documents/antigravity/cool-franklin/celta-launcher/app/src/main/kotlin/com/celta/launcher/ui/components/TachometerGauge.kt):
   - Tacômetro analógico/digital até 7.000 RPM com faixa vermelha (*Redline*) progressiva a partir de 6.000 RPM.
   - Velocímetro em destaque central com indicação de marcha estimada.
   - Mostradores de temperatura do líquido de arrefecimento (°C) e voltímetro de bateria com alertas visuais coloridos (Verde = Normal, Amarelo = Alerta, Vermelho = Crítico).
2. **Modelo 3D Interativo do Celta (Garagem & Cluster):**
   - [`DynamicVehicle3DView.kt`](file:///C:/Users/samar/Documents/antigravity/cool-franklin/celta-launcher/app/src/main/kotlin/com/celta/launcher/ui/components/DynamicVehicle3DView.kt) e [`GarageEditor3DScreen.kt`](file:///C:/Users/samar/Documents/antigravity/cool-franklin/celta-launcher/app/src/main/kotlin/com/celta/launcher/ui/main/GarageEditor3DScreen.kt):
   - Renderizador WebGL/Three.js embutido via `WebView` com ponte JavaScript bidirecional ([`CarWebGLBridge`](file:///C:/Users/samar/Documents/antigravity/cool-franklin/celta-launcher/app/src/main/kotlin/com/celta/launcher/ui/components/DynamicVehicle3DView.kt#L43)).
   - Estilo interativo moderno inspirado na Tesla e BYD: o modelo 3D reflete em tempo real o acionamento de faróis, pisca-alerta, abertura de portas/capô, giro 360° em turntable e personalização da pintura automotiva (Prata, Preto, Vermelho, etc.).
   - Suporta 4 temas de renderização: `NEON`, `CAD / BLUEPRINT`, `TÉRMICO` e `SÓLIDO`.
3. **Diagnóstico DTC & Laboratório de Combustível:**
   - [`DiagnosticsFuelScreen.kt`](file:///C:/Users/samar/Documents/antigravity/cool-franklin/celta-launcher/app/src/main/kotlin/com/celta/launcher/ui/main/DiagnosticsFuelScreen.kt) e [`DtcScannerDialog.kt`](file:///C:/Users/samar/Documents/antigravity/cool-franklin/celta-launcher/app/src/main/kotlin/com/celta/launcher/ui/dialogs/DtcScannerDialog.kt):
   - Consulta de falhas ativas na ECU (PIDs Modo 03) com descrição traduzida do banco de dados local [`DtcDatabase.kt`](file:///C:/Users/samar/Documents/antigravity/cool-franklin/celta-launcher/app/src/main/kotlin/com/celta/launcher/model/DtcDatabase.kt).
   - Botão para envio do comando de limpeza de erros (Modo 04).
   - Análise de mistura ar/combustível através de LTFT (*Long Term Fuel Trim*) e AFR para detectar combustível adulterado com etanol de má qualidade ou excesso de água.
4. **Computador de Bordo & Manutenção:**
   - [`TripEconomyDialog.kt`](file:///C:/Users/samar/Documents/antigravity/cool-franklin/celta-launcher/app/src/main/kotlin/com/celta/launcher/ui/dialogs/TripEconomyDialog.kt) e [`MaintenanceDialog.kt`](file:///C:/Users/samar/Documents/antigravity/cool-franklin/celta-launcher/app/src/main/kotlin/com/celta/launcher/ui/dialogs/MaintenanceDialog.kt):
   - Cálculo de consumo instantâneo e médio (km/L) baseado no fluxo de ar (MAP/TPS/RPM).
   - Registro de quilometragem para troca de óleo, filtro de combustível e correia dentada do motor 1.0 VHCE.
5. **Câmera de Ré com Comutação Automática:**
   - [`RearCameraScreen.kt`](file:///C:/Users/samar/Documents/antigravity/cool-franklin/celta-launcher/app/src/main/kotlin/com/celta/launcher/ui/main/RearCameraScreen.kt):
   - Monitora o estado da marcha e, ao detectar ré (`gear == "R"`), sobrepõe instantaneamente a tela cheia da câmera traseira (suporte a USB/UVC ou decodificador PR2000) com guias dinâmicas de estacionamento.
6. **Launcher Integrado com Dock de Aplicativos:**
   - [`LauncherDock.kt`](file:///C:/Users/samar/Documents/antigravity/cool-franklin/celta-launcher/app/src/main/kotlin/com/celta/launcher/ui/components/LauncherDock.kt):
   - Atalhos de um toque para Waze, Google Maps, Spotify, Telefone Bluetooth, Rádio FM e Configurações da multimídia.

---

## 6. Assistente de Voz Offline "Jarvis"

O assistente veicular opera **100% desconectado da internet**, sem enviar gravações para servidores externos e sem sobrecarregar a memória RAM da central multimídia.

```mermaid
sequenceDiagram
    autonumber
    actor Motorista
    participant UI as Botão / HUD Jarvis
    participant STT as Vosk STT (Offline)
    participant Router as JarvisCommandRouter
    participant Car as Atuadores / Telemetria
    participant TTS as AudioAlertManager (TTS)

    Motorista->>UI: Toca no ícone ou fala comando
    UI->>STT: Inicia captura de áudio (16kHz Mono)
    STT-->>Router: Texto reconhecido (ex: "temperatura do motor")
    Router->>Car: Consulta telemetria (Coolant = 89°C)
    Router->>TTS: Solicita resposta falada
    Note over TTS,STT: Pausa escuta do mic para evitar eco
    TTS-->>Motorista: "A temperatura do motor está ótima, em 89 graus."
    TTS->>STT: Libera escuta após dissipação acústica
```

### Componentes de Voz:
- **Modelo Acústico:** Vosk pt-BR compacto ([`vosk-model-small-pt-0.3`](file:///C:/Users/samar/Documents/antigravity/cool-franklin/tools/vosk-model-small-pt-0.3.zip) ~45MB) integrado em assets.
- **[`JarvisVoiceManager.kt`](file:///C:/Users/samar/Documents/antigravity/cool-franklin/celta-launcher/app/src/main/kotlin/com/celta/launcher/audio/JarvisVoiceManager.kt):** Gerencia a sessão de escuta, limites de volume e estados (Ouvindo, Processando, Falando).
- **[`JarvisCommandRouter.kt`](file:///C:/Users/samar/Documents/antigravity/cool-franklin/celta-launcher/app/src/main/kotlin/com/celta/launcher/audio/JarvisCommandRouter.kt):** Mapeia frases faladas para ações sem uso de LLM pesado (< 5 ms de processamento):
  - **Telemetria:** *"Qual a temperatura do motor?"*, *"Como está a bateria?"*, *"Velocidade atual"*, *"Qual o consumo?"*.
  - **Ações Físicas e 3D:** *"Ligar faróis"*, *"Desligar faróis"*, *"Ligar pisca-alerta"*, *"Girar carro"*, *"Mudar cor do carro para vermelho/preto/prata"*.
  - **Navegação e Telas:** *"Abrir garagem"*, *"Abrir cluster"*, *"Ver erros do motor"*, *"Limpar falhas"*, *"Abrir Waze"*, *"Abrir Spotify"*.
  - **Multimídia:** *"Aumentar volume"*, *"Diminuir volume"*, *"Pausar música"*, *"Continuar música"*, *"Próxima faixa"*.
- **[`AudioAlertManager.kt`](file:///C:/Users/samar/Documents/antigravity/cool-franklin/celta-launcher/app/src/main/kotlin/com/celta/launcher/audio/AudioAlertManager.kt):** Reproduz clipes de voz pré-sintetizados ou TTS nativo pt-BR com **supressão de eco / anti-auto-chamada** através da interface [`AudioPlaybackListener`](file:///C:/Users/samar/Documents/antigravity/cool-franklin/celta-launcher/app/src/main/kotlin/com/celta/launcher/audio/AudioAlertManager.kt#L19).

---

## 7. Módulo de Vidros Elétricos Inteligentes (Automação Veicular)

- **Documento de Referência:** [`esquema_vidros.md`](file:///C:/Users/samar/.gemini/antigravity/brain/f878a9ca-6520-4de6-88c5-0eb8c0c33740/esquema_vidros.md)
- **Objetivo:** Permitir o comando de subir e descer os vidros das duas portas dianteiras do Celta pelo aplicativo e assistente de voz.
- **Topologia Elétrica Segura:**
  - Cada janela utiliza uma **ponte H com 2 relés SPDT de 10A** para inverter a polaridade do motor DC.
  - Cada janela utiliza **1 relé isolador DPDT** que mantém o interruptor físico original conectado em repouso e o desconecta durante o comando eletrônico, **evitando curto-circuito** caso alguém aperte o botão da porta no momento da automação.
- **Proteções de Software:**
  - Timeout rígido de acionamento de **7 segundos** no firmware.
  - Pausa obrigatória de 100 ms antes de qualquer inversão de sentido.
  - Desligamento imediato de todos os relés caso a conexão serial USB com a multimídia seja interrompida por mais de 2 segundos.
  - Comandos seriais: `!WIN:FL:UP`, `!WIN:FL:DOWN`, `!WIN:FR:UP`, `!WIN:FR:DOWN`, `!WIN:STOP`.

---

## 8. Roteiro de Teste no Carro (Passo a Passo)

```
[1. No Carro] ──> Plugar o ELM327 na tomada OBD2 (abaixo do volante do Celta)
       │
[2. Ignição]  ──> Girar a chave para a posição 2 (sem dar partida imediata)
       │
[3. ESP32]    ──> Conectar o cabo USB do ESP32 na porta USB da Central ADAK
       │
[4. Multimídia]─> Abrir o app "Celta Launcher" na tela
       │
[5. Validação]──> Verificar no app se o status muda de "demo" para "ok" e se os 
                  mostradores (tensão de ~12.4V e temp) começam a se mexer
       │
[6. Partida]  ──> Ligar o motor do Celta e acompanhar a subida do tacômetro (RPM)
```

---

## 9. Estrutura de Arquivos do Projeto no Workspace

```
C:\Users\samar\Documents\antigravity\cool-franklin
├── celta-launcher/                     # Código-fonte completo do app Android
│   ├── app/src/main/kotlin/com/celta/launcher/
│   │   ├── audio/                      # Módulo Jarvis STT, Router e Alertas de Voz
│   │   ├── data/                       # USB Serial, Repositórios, Manutenção, Trip
│   │   ├── model/                      # Modelos de Telemetria, DTC e Configurações 3D
│   │   └── ui/                         # Telas Jetpack Compose, Gauges, WebGL 3D, Dialogs
│   └── build.gradle.kts                # Configuração com Vosk, JNA e usb-serial
├── firmware/
│   └── obd2_gateway/
│       └── obd2_gateway.ino            # Firmware ESP32 (BLE/SPP -> USB Serial)
├── tools/
│   ├── jarvis-voice/                   # Scripts de voz, áudios e modelo Vosk pt-BR
│   ├── Amagine3D/                      # Engine e estúdio de prototipagem 3D
│   └── vosk-model-small-pt-0.3.zip     # Pacote de IA acústica offline em português
├── neoncar3d-studio/                   # Projeto visual 3D do Celta
├── otimizar_adak.ps1                   # Script para liberar RAM e acelerar a central
├── restaurar_adak.ps1                  # Script para restaurar padrões de fábrica
├── extrair_apks.ps1                    # Script de extração de APKs via ADB
└── PROJETO_CELTA_OBD2_LAUNCHER.md      # Resumo técnico consolidado
```
