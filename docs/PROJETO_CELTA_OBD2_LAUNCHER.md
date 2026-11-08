# Projeto: Car Launcher 3D & Telemetria OBD2 (Celta 2010 + ESP32 + ELM327)

> **Documento de Transição / Handover**  
> Utilize o conteúdo deste documento para iniciar um novo chat com todo o contexto, decisões de arquitetura e inventário técnico alinhados.

---

## 1. Visão Geral do Projeto

O objetivo do projeto é construir um **Android Car Launcher personalizado com painel dinâmico/3D** para a Central Multimídia de um **Chevrolet Celta 2010 Flex**, exibindo telemetria em tempo real (RPM, velocidade, temperatura do motor, tensão da bateria, cálculo de consumo, códigos de falha e atalhos de apps).

### O "Pulo do Gato" da Arquitetura:
Muitas centrais multimídia Android universais possuem o Bluetooth travado pelo fabricante apenas para áudio/ligações (hands-free A2DP/HFP) e rejeitam pareamento com scanners automotivos.  
**Solução adotada:**
* O **ESP32** atua como *gateway*: conecta-se sem fio ao **Scanner ELM327** via Bluetooth clássico (SPP).
* O **ESP32** é alimentado diretamente pela porta USB da multimídia (ligando e desligando no pós-chave do carro).
* Os dados lidos da injeção são transmitidos do ESP32 para o aplicativo na multimídia via **USB Serial** (ou WebSocket Wi-Fi) com latência mínima e sem depender do Bluetooth da central.

---

## 2. Inventário de Hardware Confirmado

| Item | Modelo / Especificação | Status | Função no Projeto |
|---|---|---|---|
| **Microcontrolador** | **ESP32-WROOM-32** (ESP32-D0WD-V3 rev 3.1) | Em mãos (configurado na COM8) | Gateway de comunicação Bluetooth/Serial |
| **Scanner OBD2** | **ELM327 v1.5 Placa Dupla (chip PIC18F25K80)** | Em mãos | Leitura física da porta OBD2 (protocolo ISO 9141-2) |
| **Veículo** | **Chevrolet Celta 2010 1.0 Flex** | Disponível | Origem dos dados de injeção (ECU) |
| **Central Multimídia** | Central Android instalada no veículo | Disponível | Hospeda o aplicativo Launcher 3D e alimenta o ESP32 |
| **Alimentação** | Cabo USB comum (Multimídia -> ESP32) | Disponível | 5V pós-chave (desliga com o carro) |

> [!IMPORTANT]
> **Componentes Descartados (Não é necessário comprar nada):**
> Como o usuário já possui o scanner **ELM327 v1.5 com PIC18F25K80 de placa dupla**, foram eliminados do projeto:
> - ❌ Chip conversor L9637D
> - ❌ Adaptador SMD SOP8 para DIP8
> - ❌ Conversor de tensão LM2596 (12V para 5V)
> - ❌ Conector macho OBD2 avulso, resistores e protoboard

---

## 3. Protocolo e Especificações do Veículo

* **Carro:** Chevrolet Celta 2010 Flex (Injeção Multec / Delphi).
* **Protocolo de Diagnose:** **ISO 9141-2 (Linha K)** via **Pino 7** do conector OBD2.
* **Baud rate inicialização:** 5-baud init padrão OBD2 ou fast-init gerenciado pelo PIC18F25K80.
* **Comandos OBD2 padrão (PIDs Modo 01):**
  * `010C`: Rotação do Motor (RPM)
  * `010D`: Velocidade do Veículo (km/h)
  * `0105`: Temperatura do Líquido de Arrefecimento (°C)
  * `0111`: Posição da Borboleta / Acelerador (`TPS` em %)
  * `010E`: Avanço de Ignição (Timing Advance)
  * `010F`: Temperatura do Ar de Admissão (IAT)
  * `ATRV`: Tensão da bateria do veículo lida pelo conversor analógico do ELM327
  * `03` e `04`: Leitura e limpeza de códigos de falha de injeção (DTC)

---

## 4. Diagrama de Fluxo e Conexões

```
   [ Porta OBD2 do Celta (12V) ]
                |
                | (Plugado diretamente)
                v
  [ Scanner ELM327 PIC18F25K80 ]
                |
                | ~~~ Conexão Bluetooth Clássico (SPP - PIN 1234) ~~~
                v
            [ ESP32 ]
                |
                | === Cabo USB (5V Alimentação + Dados Serial 115200) ===
                v
  [ Central Multimídia Android ]
        |
        +---> [ App Android Launcher Personalizado ]
                    |-- Painel Dinâmico / Cluster 3D
                    |-- Mostradores de Telemetria (RPM, Vel, Temp, Bateria)
                    |-- Cálculo de Consumo Estimado
                    |-- Launcher com Atalhos (Waze, Spotify, etc.)
```

---

## 5. Status Atual do Ambiente de Desenvolvimento

* **IDE:** Arduino IDE 2.3.x no Windows.
* **Pacote de Placas:** `esp32 by Espressif Systems` (v3.3.12).
* **Porta Serial:** `COM8` (Driver WCH CH9102 funcional).
* **Placa Selecionada:** `ESP32 Dev Module`.
* **Firmware `obd2_gateway.ino`:** Gravado com sucesso no ESP32 via COM8 (v0.1 ativa na placa).

---

## 6. Roteiro e Status das Fases

### Fase 1: Teste de Validação Prático no Carro (Pendente - quando for ao carro)
- [ ] Plugar o ELM327 no Celta, girar a chave na posição ignição e parear no smartphone com o app *Car Scanner* ou *Torque Lite* para confirmar a leitura inicial dos PIDs (RPM, temperatura).
- [ ] No Monitor Serial da Arduino IDE (115200 baud), anotar o MAC e Nome do ELM327 impresso pela varredura do ESP32.

### Fase 2: Firmware do ESP32 (Gateway Bluetooth -> USB Serial) - CONCLUÍDA / GRAVADA
- [x] Sketch escrito: `firmware/obd2_gateway/obd2_gateway.ino` e `Documents/Arduino/obd2_gateway/obd2_gateway.ino` (v0.1).
- [x] Compilado com sucesso via `arduino-cli` (81% flash, 12% RAM).
- [x] Upload gravado com sucesso no ESP32 via COM8 (firmware ativo na placa).
- [ ] (Pendente pós-carro) Fixar MAC real no código e desativar `SCAN_ON_BOOT` para inicialização imediata.

### Fase 3: Aplicativo Android Launcher 3D - CONCLUÍDO (APK GERADO)
- [x] Estrutura do projeto Android criada em `celta-launcher/` (Kotlin + Jetpack Compose + compileSdk 36 + minSdk 24).
- [x] Configurado como inicializador de tela no AndroidManifest (`android.intent.category.HOME` e `sensorLandscape`).
- [x] **Painel de Instrumentos Esportivo (Dark Cluster):**
  - **Tacômetro Digital em Arco:** RPM dinâmico (0 a 7000), zona vermelha (redline) a 5600 RPM com animação fluida por molas (`Spring`).
  - **Velocímetro Central:** Display em tamanho grande com barra gradiente e cálculo automático de marcha sugerida (`N, 1ª..5ª`).
  - **Modelo 3D Real do Celta:** Malha poligonal 3D com projeção em perspectiva, sombreamento por iluminação direcional, modo turntable 360° e controle por toque (arraste para girar).
  - **Card de Diagnóstico e Sensores:**
    - **Monitor de Qualidade da Gasolina:** Medição da saúde do combustível (% e classificação) através do Ajuste de Longo Prazo (LTFT). Identifica mistura anômala e alerta de adulteração.
    - **Alerta Sonoro de Fervura Precoce (Salva-Cabeçote):** Voz nativa em português aos 95°C (preventivo) e aos 98°C (crítico com instrução de parada segura).
    - **Alerta de Morte do Alternador / Bateria:** Alerta falado se a tensão cair abaixo de 11.8V com motor em funcionamento.
    - Tensão da bateria/alternador, acelerador (TPS %) e consumo estimado em km/L.
  - **Scanner DTC Integrado com Guia em Português:**
    - Diagnóstico de falhas da injeção com causas prováveis e sintomas detalhados em português (P0171, P0300, etc.).
    - Botão de Apagar Falhas da ECU (Modo 04 OBD2).
  - **Computador de Bordo & Economia (Trip A):**
    - Custo total da viagem acumulado em tempo real em Reais (R$).
    - Distância percorrida (km), consumo médio (km/L) e litros consumidos.
    - Score de condução eficiente **Eco-Drive (0 a 100)**.
    - Preço do combustível configurável.
  - **Painel de Automação & Manutenção Preventiva:**
    - **Onde Estacionei?:** Salva automaticamente as coordenadas GPS ao desligar a ignição, com botão para traçar rota a pé direto no Google Maps.
    - **Revisão Inteligente Celta 1.0 VHCE:** Acompanhamento com barra de vida útil para Óleo 5W30, Correia Dentada & Tensor, Velas & Cabos de Ignição e Filtro de Combustível, com botão de reset de troca.
- [x] **APK Compilado e Instalado:** Rodando ao vivo no Samsung Galaxy S25 do usuário.
