# 🚗 Celta Launcher & Telemetria OBD2

[![Platform](https://img.shields.io/badge/Platform-Android_7.0%2B-green.svg)](https://android.com)
[![Language](https://img.shields.io/badge/Kotlin-Jetpack_Compose-blue.svg)](https://kotlinlang.org)
[![Hardware](https://img.shields.io/badge/Hardware-ESP32_%2B_ELM327-orange.svg)](https://espressif.com)
[![Voice](https://img.shields.io/badge/Voice-Vosk_Offline-purple.svg)](https://alphacephei.com/vosk/)

Ecossistema completo de **Car Launcher automotivo com painel dinâmico**, telemetria em tempo real via **OBD2/Linha K** e reconhecimento de voz offline, projetado especialmente para a central multimídia do **Chevrolet Celta 2010 Flex**.

Versão atual: **1.2.0**. Esta versão prioriza o painel 2D leve, diagnóstico direto, dados de viagem/combustível persistidos e estados de telemetria honestos quando o hardware não está disponível.

---

## 📸 Demonstração da Interface

| Painel Digital & Telemetria | Cena animada leve |
|:---:|:---:|
| ![Launcher Full](docs/screenshots/v1/launcher_full.png) | ![Cena animada](docs/screenshots/cena-serra/celta-lottie-melhorado.png) |

| Diagnóstico de Falhas (DTC) | Computador de Bordo / Trip |
|:---:|:---:|
| ![Launcher DTC](docs/screenshots/v1/launcher_dtc.png) | ![Launcher Trip](docs/screenshots/v1/launcher_trip.png) |

---

## ⚡ O "Pulo do Gato" da Arquitetura

Muitas centrais multimídia Android universais bloqueiam o pareamento Bluetooth convencional apenas para chamadas telefônicas e áudio (`A2DP/HFP`), impedindo a conexão direta com scanners OBD2.

### Solução Desenvolvida:
1. O **ESP32** funciona como *gateway* de hardware independente.
2. O **ESP32** conecta-se via Bluetooth SPP ao scanner **ELM327 v1.5 (PIC18F25K80)** conectado à porta OBD2 do Celta.
3. O **ESP32** é alimentado diretamente pela porta USB da multimídia (ligando e desligando no pós-chave).
4. Os dados de injeção (RPM, velocidade, temperatura, TPS, bateria, DTCs) são transmitidos via **USB Serial** em alta taxa e baixa latência diretamente para o **Celta Launcher**.

```
  [ Porta OBD2 do Celta (12V) ]
                |
                v (Linha K - ISO 9141-2)
  [ Scanner ELM327 PIC18F25K80 ]
                |
                | ~~~ Bluetooth SPP (PIN 1234) ~~~
                v
            [ ESP32 ]
                |
                | === Conexão USB Serial (CH340/CP2102) ===
                v
  [ Central Multimídia Android / Celta Launcher ]
```

---

## 🛠️ Tecnologias e Módulos

### 📱 Aplicativo Android (`celta-launcher/`)
* **Linguagem**: Kotlin 2.x
* **UI**: Jetpack Compose (Design System automotivo escuro de alto contraste)
* **Comunicação Serial**: `usb-serial-for-android` (suporte a CH340, CP2102, FTDI)
* **Reconhecimento de Voz**: Vosk Android SDK (modelo offline em português `model-pt`)
* **Navegação & Ciclo de Vida**: Android Navigation3 + Compose Lifecycle

### 🔌 Firmware Microcontrolador (`firmware/obd2_gateway/`)
* Firmware para **ESP32** em C++/Arduino.
* Gerenciador de conexão Bluetooth SPP com reconexão automática e pareamento com ELM327.
* Parser e roteador serial JSON/AT para telemetria contínua.

### 🎞️ Cena animada (`docs/screenshots/cena-serra/`)
* Paisagem 2D otimizada para a central ADAK, com transições de horário e movimento leve.

---

## 📂 Estrutura do Repositório

```text
celta-launcher/
├── celta-launcher/             # Código-fonte do aplicativo Android (Kotlin + Compose)
│   ├── app/src/main/java/      # Telas, ViewModels, Drivers Serial e Voz
│   └── app/src/main/assets/    # Modelo acústico offline Vosk (pt-BR)
├── firmware/                   # Códigos de firmware para ESP32
│   └── obd2_gateway/           # Gateway Bluetooth SPP <-> USB Serial
├── neoncar3d-studio/           # Visualizador e assets 3D do veículo
├── tools/                      # Utilitários de áudio, sintetizadores e voz
├── scripts/                    # Automação ADB/PowerShell da central ADAK
│   ├── extrair_apks.ps1        # Backup dos APKs da multimídia
│   ├── otimizar_adak.ps1       # Otimização de serviços da central
│   └── restaurar_adak.ps1      # Restauração de fábrica
├── .githooks/                  # Hooks locais: CI a cada commit/push + políticas GitFlow
├── .github/                    # Workflows (CI, Branch Policy, Release), CODEOWNERS, templates
└── docs/                       # Documentação e capturas de tela
    ├── GITFLOW.md                        # Constituição de fluxo, versão e entrega
    ├── DOCUMENTACAO_MULTIMIDIA_CELTA.md  # Sistema ADAK completo
    ├── PROJETO_CELTA_OBD2_LAUNCHER.md    # Especificação técnica
    ├── RELATORIO_PROGRESSO.md            # Relatório de progresso
    └── screenshots/v1/         # Capturas de tela (versionadas por pasta)
```

---

## 📚 Documentação

- [📜 Constituição GitFlow (branches, PRs, versionamento, CI)](docs/GITFLOW.md)
- [Sistema multimídia ADAK](docs/DOCUMENTACAO_MULTIMIDIA_CELTA.md)
- [Especificação técnica](docs/PROJETO_CELTA_OBD2_LAUNCHER.md)
- [Relatório de progresso](docs/RELATORIO_PROGRESSO.md)
- Capturas de tela: `docs/screenshots/v1/` (novas versões em `v2/`, `v3/`...)
- Scripts PowerShell: `scripts/`

---

## 🤝 Contribuindo

Fluxo completo em [docs/GITFLOW.md](docs/GITFLOW.md). Resumo:

```powershell
.\scripts\install-hooks.ps1                  # uma vez após o clone (ativa CI local por commit/push)
git switch develop; git switch -c feat/minha-feature
```

- `feat|fix|chore|hotfix/*` → PR para `develop`
- `develop` / `hotfix/*` → PR para `release/X.Y.Z` → PR para `main` (única porta de entrada, sempre com versão maior)
- Push direto em `main`, `develop` e `release/*` é bloqueado; commits seguem Conventional Commits.

## 🚀 Como Executar

### 1. Compilar e Instalar o App Android
Com o Android SDK instalado e o dispositivo conectado via depuração USB:
```powershell
cd celta-launcher
.\gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.celta.launcher/.MainActivity
```

### 2. Gravar o Firmware no ESP32
Utilize a IDE Arduino ou PlatformIO abrindo a pasta `firmware/obd2_gateway/`:
- Selecione a placa `ESP32 Dev Module`.
- Conecte o ESP32 via USB e faça o upload.
- Conecte o scanner ELM327 na porta OBD2 do Celta e ligue a ignição.

---

## 📜 Licença
Projeto pessoal desenvolvido para o Chevrolet Celta 2010. Todos os direitos reservados.
