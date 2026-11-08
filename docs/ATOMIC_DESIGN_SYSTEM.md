# 📐 Sistema de Atomic Design Automotivo — Celta Launcher

> **Versão:** 1.0  
> **Status:** Especificação Arquitetural e Guia de Engenharia de UI  
> **Framework:** Android Jetpack Compose & Material 3 (UDF, 60 FPS, Safe Driving)  
> **Escopo:** Padronização completa do Design System e migração progressiva das telas

---

## 📑 Sumário Executivo

1. [Visão Geral & Filosofia de Design Automotivo](#1-visão-geral--filosofia-de-design-automotivo)
2. [Hierarquia do Atomic Design](#2-hierarquia-do-atomic-design)
3. [Nível 0: Design Tokens & Fundações (Sub-atômico)](#3-nível-0-design-tokens--fundações-sub-atômico)
4. [Estratégia de Responsividade para Dispositivos Menores e Proporções Reduzidas](#4-estratégia-de-responsividade-para-dispositivos-menores-e-proporções-reduzidas)
5. [Nível 1: Átomos (Atoms)](#5-nível-1-átomos-atoms)
6. [Nível 2: Moléculas (Molecules)](#6-nível-2-moléculas-molecules)
7. [Nível 3: Organismos (Organisms)](#7-nível-3-organismos-organisms)
8. [Nível 4: Templates (Layout Shells Adaptativos)](#8-nível-4-templates-layout-shells-adaptativos)
9. [Nível 5: Páginas & Telas (Pages / Screens)](#9-nível-5-páginas--telas-pages--screens)
10. [Estudo de Caso Prático: Dissecação da Tela Base (MainScreen / Dashboard)](#10-estudo-de-caso-prático-dissecação-da-tela-base-mainscreen--dashboard)
11. [Mapeamento e Reformulação das Demais Telas](#11-mapeamento-e-reformulação-das-demais-telas)
12. [Estrutura de Pacotes Proposta](#12-estrutura-de-pacotes-proposta)
13. [Diretrizes de Performance e Recomposição (Regra Constitucional 03)](#13-diretrizes-de-performance-e-recomposição-regra-constitucional-03)
14. [Roteiro de Implementação (Roadmap de Migração)](#14-roteiro-de-implementação-roadmap-de-migração)

---

## 1. Visão Geral & Filosofia de Design Automotivo

O **Celta Launcher** é uma interface de infotainment e painel de instrumentos digital (cockpit) construída para ambientes veiculares. Desenvolver para o contexto automotivo impõe restrições severas que diferem drasticamente do design de aplicativos móveis convencionais:

```mermaid
graph TD
    A[Contexto Automotivo] --> B[Glanceability: 2 segundos de foco visual]
    A --> C[Segurança: SafeDrivingPolicy e Touch Targets >= 48dp]
    A --> D[Performance: 60 FPS sem stuttering ou GC spikes]
    A --> E[Alto Contraste: Legibilidade sob luz solar direta]
```

### Princípios Norteadores:
- **Glanceability (Legibilidade em Relance):** O condutor não pode desviar o olhar da pista por mais de 1,5 a 2 segundos. Tipografia numérica com fontes monospaçadas ou semiserifadas robustas, ícones de alto contraste e hierarquia visual rígida.
- **Áreas de Toque Generosas (Touch Targets):** Componentes interativos com altura e largura mínima de `48.dp` (ideal `56.dp` a `64.dp`), evitando toques acidentais em pistas irregulares.
- **UDF (Unidirectional Data Flow):** Composables são puramente declarativos e desacoplados de regras de negócio. Todo estado flui de cima para baixo através de `@Immutable UiState` e eventos sobem via lambdas.
- **Atomic Design:** Baseado no framework de Brad Frost, fragmentamos a UI em unidades fundamentais reutilizáveis, garantindo coerência visual, facilidade de testes de snapshot e manutenção isolada.

---

## 2. Hierarquia do Atomic Design

A estrutura visual do projeto é organizada em 5 camadas complementadas pela camada sub-atômica de Tokens:

```
┌─────────────────────────────────────────────────────────────┐
│                    NÍVEL 0: DESIGN TOKENS                   │
│   Cores Semânticas | Tipografia | Espaçamento | Elevações   │
└──────────────────────────────┬──────────────────────────────┘
                               │
┌──────────────────────────────▼──────────────────────────────┐
│                      NÍVEL 1: ÁTOMOS                        │
│   Ícones, Badges, Rótulos, Agulhas, Botões Base, Divisores  │
└──────────────────────────────┬──────────────────────────────┘
                               │
┌──────────────────────────────▼──────────────────────────────┐
│                    NÍVEL 2: MOLÉCULAS                       │
│  Célula de Telemetria, Item do Dock, Controles de Mídia     │
└──────────────────────────────┬──────────────────────────────┘
                               │
┌──────────────────────────────▼──────────────────────────────┐
│                    NÍVEL 3: ORGANISMOS                      │
│ Velocímetro, Tacômetro, Dock Bar, Player, Diagnóstico Card │
└──────────────────────────────┬──────────────────────────────┘
                               │
┌──────────────────────────────▼──────────────────────────────┐
│                    NÍVEL 4: TEMPLATES                       │
│  DashboardTemplate, DetailScreenTemplate, DialogTemplate    │
└──────────────────────────────┬──────────────────────────────┘
                               │
┌──────────────────────────────▼──────────────────────────────┐
│                 NÍVEL 5: PÁGINAS (SCREENS)                  │
│   MainScreen, DiagnosticsScreen, VehicleInfoScreen, etc.    │
└─────────────────────────────────────────────────────────────┘
```

---

## 3. Nível 0: Design Tokens & Fundações (Sub-atômico)

Representam os valores brutos e semânticos que alimentam todos os átomos. Devem residir centralizados em `ui/theme/`.

### 3.1. Cores Automotivas (`DomainColors.kt` / `Color.kt`)
| Token | Valor Hex | Finalidade Semântica |
| :--- | :--- | :--- |
| `AutomotiveBackground` | `#0E1216` | Fundo geral da aplicação (preto/cinza profundo para menor cansaço visual noturno) |
| `AutomotiveSurface` | `#171C21` | Cartões e containers elevados |
| `AutomotiveSurfaceVariant` | `#252D34` | Painéis internos, bordas sutis e chips inativos |
| `AutomotiveAccentMint` | `#78EDBD` | Status operacional nominal, OBD2 conectado, destaque ativo |
| `AutomotiveWarningAmber` | `#FFB74D` | RPM elevado, temperatura em atenção, combustível reserva |
| `AutomotiveDangerRed` | `#FF5252` | Redline do motor (>6000 RPM), superaquecimento, falha DTC crítica |
| `AutomotiveTextPrimary` | `#FFFFFF` | Leituras principais de velocímetro e dados vitais |
| `AutomotiveTextSecondary` | `#B9C1C8` | Rótulos de unidades (km/h, RPM, °C, V) |
| `AutomotiveTextDisabled` | `#5A6570` | Elementos inativos ou bloqueados em movimento |

### 3.2. Espaçamentos & Dimensionamento (`Dimensions.kt`)
```kotlin
object AutomotiveSpacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp

    // Alvos mínimos de toque em condução
    val minTouchTarget = 48.dp
    val standardTouchTarget = 56.dp
    val largeTouchTarget = 64.dp
}
```

### 3.3. Tipografia Numérica Especializada (`Type.kt`)
Valores de telemetria necessitam de largura fixa ou tabulação especial para evitar jitter/tremor visual quando os números alternam em alta velocidade (ex: 88 km/h para 100 km/h). Para acomodar telas compactas sem estourar o layout, definimos variantes de escala:

| Estilo de Texto | Escala Padrão (Widescreen >= 840dp) | Escala Compacta (< 600dp / 800x480) | Peso / Alinhamento |
| :--- | :--- | :--- | :--- |
| `DisplaySpeedometer` | `72.sp` | `44.sp` a `52.sp` | `FontWeight.Black`, Tabular |
| `DisplayTachometer` | `36.sp` | `24.sp` a `28.sp` | `FontWeight.Bold`, Tabular |
| `MetricValueText` | `24.sp` | `16.sp` a `18.sp` | `FontWeight.Bold` |
| `MetricUnitLabel` | `14.sp` | `11.sp` a `12.sp` | `FontWeight.Medium` |
| `DockLabelText` | `12.sp` | *Oculto (somente ícone)* | `FontWeight.Medium` |

---

## 4. Estratégia de Responsividade para Dispositivos Menores e Proporções Reduzidas

O Celta Launcher foi concebido primordialmente para centrais multimídia widescreen (ex: 1024x600, 1280x720, telas 7" a 10" em formato landscape). No entanto, para permitir o uso em **smartphones dedicados no suporte veicular** (tanto em modo retrato quanto paisagem), **telas menores de baixo custo** (ex: 800x480, 480x800) e **terminais compactos (4" a 5.5")**, o Atomic Design implementa uma arquitetura responsiva estrita.

### 4.1. Matriz de Breakpoints e Proporções Suportadas

```mermaid
graph TD
    Screen[Dimensões da Tela] --> Widescreen["Widescreen Expanded (>= 840dp)<br/>Centrais 7-10'', Tablets (1024x600, 1280x720)"]
    Screen --> CompactLandscape["Compact Landscape (600dp - 839dp)<br/>Telas 800x480, Smartphones Paisagem"]
    Screen --> CompactPortrait["Compact Portrait (< 600dp)<br/>Smartphones Retrato (480x800, 1080x2400)"]
```

| Perfil de Dispositivo | Dimensões Comuns | Desafio Crítico | Solução Arquitetural Atômica |
| :--- | :--- | :--- | :--- |
| **Widescreen Head Unit** | 1024x600, 1280x720 (>= 840dp) | Aproveitar a largura sem poluição visual | Layout em 3 colunas independentes + Dock inferior largo |
| **Compact Landscape** | 800x480, 854x480, Celular Paisagem | Altura vertical escassa (~480px) | Dock migra para **Barra Lateral Esquerda**; mostradores viram semicírculos horizontais |
| **Compact Portrait** | 480x800, 1080x2400 (< 600dp largura) | Largura estreita, rolagem necessária | Layout vertical em pilha única; abas deslizáveis via `HorizontalPager` e Bottom Bar compacta |

### 4.2. A Regra Inviolável de Acessibilidade: Touch Targets em Telas Reduzidas
> [!CAUTION]
> **Nunca reduza a área de toque abaixo de `48.dp` para compensar telas pequenas!**  
> Em um veículo em movimento sobre piso irregular, reduzir botões para 32dp causa distração e toques errôneos graves. Quando o espaço é escasso:
> 1. Reduza o espaçamento entre elementos (`padding` de 16dp para 8dp).
> 2. Oculte textos secundários redundantes (priorize o ícone).
> 3. Transfira funções para abas ou gavetas retráteis em vez de espremer múltiplos botões lado a lado.
> 4. Preserve sempre `minTouchTarget = 48.dp` em todos os átomos clicáveis.

---

## 5. Nível 1: Átomos (Atoms)

Componentes fundamentais, indivisíveis e puramente apresentacionais. Não guardam estado interno e não possuem dependências de regras de negócio.

### Catálogo de Átomos (com suporte a modos Compacto e Padrão):

1. **`AutomotiveIcon`**:
   - Ícone vetorial com escala semântica: `Compact = 20.dp`, `Standard = 28.dp`, `Large = 40.dp`. Tinting dinâmico.
2. **`StatusIndicatorDot`**:
   - Ponto pulsante ou estático indicando conexão (Verde = Conectado, Amarelo = Simulado, Vermelho = Desconectado). Diâmetro de `6.dp` a `10.dp`.
3. **`MetricText`**:
   - Exibição de valor numérico acompanhado de sua unidade de grandeza em formato tipográfico adequado com `TextOverflow.Ellipsis`.
4. **`CircularGaugeArc`**:
   - Arco de renderização em `Canvas` usando `drawArc` para o fundo e preenchimento dinâmico. Espessura do traço adaptativa (`strokeWidth = 8.dp` em telas compactas, `14.dp` em widescreen).
5. **`GaugeTickMark`**:
   - Traços de escala métrica para velocímetro e tacômetro desenhados com coordenadas polares. Em telas menores que 600dp, a densidade de traços é reduzida pela metade para evitar borrões visuais.
6. **`AutomotiveButton`**:
   - Botão elevado com feedback de clique e padding que garante área mínima de toque inviolável de `48.dp`.
7. **`AutomotiveIconButton`**:
   - Variação do botão contendo apenas ícone com foco de alto contraste e ripple centrado.
8. **`LinearProgressBar`**:
   - Barra de nível com cantos arredondados para combustível, acelerador ou bateria. Altura de `6.dp` (compact) a `12.dp` (standard).
9. **`SafetyShieldBadge`**:
   - Ícone de escudo indicando que a tela opera sob restrição de condução segura (`SafeDrivingPolicy`).

---

## 6. Nível 2: Moléculas (Molecules)

Agrupamentos funcionais de 2 ou mais átomos para executar uma tarefa visual clara e coesa, com capacidade de reorganização dimensional.

### Catálogo de Moléculas:

1. **`TelemetryMetricCell`**:
   - **Composição:** `AutomotiveIcon` + `MetricText` (valor + unidade) + rótulo secundário.
   - **Adaptação Responsiva:** Em widescreen, disposição horizontal (`Row`). Em telas compactas, disposição vertical (`Column`), reduzindo a largura necessária de `120.dp` para `72.dp`.
2. **`DockItem`**:
   - **Composição:** `AutomotiveIconButton` + rótulo de texto + badge/linha de estado ativo.
   - **Adaptação Responsiva:** Oculta o rótulo de texto em telas compactas, exibindo apenas o ícone centralizado com indicador de seleção.
3. **`PlaybackControls`**:
   - **Composição:** Três `AutomotiveIconButton` (Anterior, Play/Pause em destaque, Próximo).
   - **Adaptação Responsiva:** Botão central Play/Pause se mantém em `56.dp` enquanto Anterior/Próximo utilizam `48.dp` com espaçamento reduzido (`4.dp`).
4. **`TrackMetadataSnippet`**:
   - **Composição:** Texto de Título com rolagem horizontal (Marquee) + Texto de Artista + Badge de Conexão Bluetooth.
   - **Adaptação Responsiva:** Em telas compactas, limita-se a uma única linha composta com rolagem contínua automática (`basicMarquee`).
5. **`DtcCodeBadge`**:
   - **Composição:** Chip de código de falha (ex: `P0300`) com cor de severidade + botão de expansão/detalhe.
6. **`FuelEconomyIndicator`**:
   - **Composição:** `LinearProgressBar` de consumo instantâneo + valor formatado em `km/L` + ícone de bomba.
7. **`SpeedLimitWarningBadge`**:
   - **Composição:** Placa circular padrão trânsito com borda vermelha e texto numérico de velocidade máxima permitida. Escala de `32.dp` (compact) a `48.dp` (standard).

---

## 7. Nível 3: Organismos (Organisms)

Estruturas complexas, autônomas e autocontidas que combinam moléculas e átomos para formar seções inteiras de interface, possuindo variantes de layout para caber em telas reduzidas.

### Catálogo de Organismos:

1. **`SpeedometerCard`**:
   - **Composição:** `CircularGaugeArc` (átomo) + `GaugeTickMark` (átomos) + valor central de velocidade (molécula) + `SpeedLimitWarningBadge` (molécula) + indicador de status do GPS/OBD2.
   - **Variante Compacta:** Reduz o arco circular de 240° para um medidor semicircular de 180° ou mostrador numérico proeminente com barra horizontal de velocidade, economizando até 40% de altura vertical.
2. **`TachometerGauge`**:
   - **Composição:** Arco com gradiente de rotação (Verde -> Amarelo -> Vermelho) + agulha dinâmica + mostrador digital de RPM + indicador de marcha engatada.
   - **Variante Compacta:** Em telas verticais de celular, pode ser acoplado internamente ao velocímetro como um anel concêntrico secundário, eliminando a necessidade de dois instrumentos separados lado a lado.
3. **`TelemetryGridCard`**:
   - **Composição:** Container elevado contendo grade de 4 a 6 `TelemetryMetricCell` (tensão de bateria, avanço de ignição, temperatura do motor, TPS).
   - **Variante Compacta:** Grade de 2 colunas rolável ou faixa horizontal compacta de métricas vitais.
4. **`LauncherDock`**:
   - **Composição:** Barra contendo lista de `DockItem`, atalho de voz (Jarvis) e indicador de modo (Real vs Simulado).
   - **Variante Compacta:**
     - *Em telas 800x480 (paisagem baixa):* Transforma-se em **Rail Lateral Esquerdo** vertical de largura estreita (`64.dp`), deixando livre toda a altura para o velocímetro e telemetria.
     - *Em smartphones verticais:* Transforma-se em **Bottom Navigation Bar** padrão de `56.dp`.
5. **`MediaPlaybackCard`**:
   - **Composição:** `TrackMetadataSnippet` + `PlaybackControls` + barra de progresso musical + botão de seleção de fonte.
   - **Variante Compacta:** Mini-player horizontal compacto de 64dp de altura total, integrável no rodapé ou no topo do cluster.
6. **`VehicleSilhouetteCard`**:
   - **Composição:** Visualização vetorial 2D ou 3D do Celta com marcação visual de portas abertas, faróis acesos e pressão dos pneus.
   - **Variante Compacta:** Vista superior simplificada em 2D plana, otimizada para renderização leve sem sobrecarga de GPU.
7. **`JarvisVoiceActiveHud`**:
   - **Composição:** Onda senoidal animada de captura de áudio + transcrição de fala em tempo real + feedback de ação executada.

---

## 8. Nível 4: Templates (Layout Shells Adaptativos)

Estruturas esqueléticas puras que organizam o posicionamento e a responsividade dos organismos via slots (`@Composable () -> Unit`). O template **não conhece** os dados reais de telemetria ou fontes de dados; ele apenas rege a geometria e o comportamento adaptativo da tela usando `BoxWithConstraints` ou `WindowWidthSizeClass`.

### 8.1. Template Widescreen (`AutomotiveWidescreenTemplate` - >= 840dp)
Projetado para telas widescreen (1024x600, 1280x720, 1920x1080) típicas de centrais multimídia Android:

```
┌────────────────────────────────────────────────────────────────────────┐
│                        TOP BAR / STATUS SLOT                           │
├──────────────────────────┬─────────────────────────────┬───────────────┤
│                          │                             │               │
│   PRIMARY CLUSTER SLOT   │   SECONDARY WIDGET SLOT     │  RIGHT PANEL  │
│  (Speedometer/Tachometer)│  (Telemetry Grid / 3D Car)  │ (Media/Trip)  │
│                          │                             │               │
├──────────────────────────┴─────────────────────────────┴───────────────┤
│                          BOTTOM DOCK SLOT                              │
└────────────────────────────────────────────────────────────────────────┘
```

### 8.2. Template Paisagem Compacta (`AutomotiveCompactLandscapeTemplate` - 600dp a 839dp / 800x480)
Para centrais de 800x480 ou smartphones na horizontal em suporte veicular. A altura reduzida de 480px torna o dock inferior inviável; por isso, o dock é transferido para uma calha lateral esquerda:

```
┌───────┬────────────────────────────────────────────────────────────────┐
│       │                     TOP STATUS STRIP                           │
│       ├───────────────────────────────┬────────────────────────────────┤
│       │                               │                                │
│ LEFT  │     PRIMARY CLUSTER SLOT      │     COMBINED TELEMETRY &       │
│ DOCK  │     (Speedometer Compact)     │          MEDIA SLOT            │
│ RAIL  │                               │                                │
│       │                               │                                │
└───────┴───────────────────────────────┴────────────────────────────────┘
```

### 8.3. Template Retrato Compacto (`AutomotivePortraitTemplate` - < 600dp)
Para smartphones em modo vertical (ex: 480x800, 1080x2400) em suportes de painel:

```
┌────────────────────────────────────────────────────────────────────────┐
│                        TOP STATUS BAR SLOT                             │
├────────────────────────────────────────────────────────────────────────┤
│                                                                        │
│                    PRIMARY CLUSTER (SPEEDOMETER)                       │
│                     (Mostrador Central de Destaque)                    │
│                                                                        │
├────────────────────────────────────────────────────────────────────────┤
│                                                                        │
│             SWIPEABLE TABS / PAGER SLOT                                │
│             [ Telemetria ]  [ Mídia ]  [ DTCs ]                        │
│                                                                        │
├────────────────────────────────────────────────────────────────────────┤
│                       BOTTOM NAVIGATION BAR                            │
└────────────────────────────────────────────────────────────────────────┘
```

### 8.4. `AutomotiveDetailTemplate`
Usado para telas secundárias (Diagnóstico DTC, Garagem 3D, Câmera de Ré):
- Cabeçalho com botão Voltar acessível (`56.dp`).
- Área de conteúdo rolável ou fixa com suporte a orientação horizontal e vertical.
- Barra de ações primárias fixada na base.

### 8.5. `AutomotiveModalDialogTemplate`
Usado para modais (Estatísticas de Viagem, Limpeza de Falhas DTC, Manutenção Preventiva):
- Fundo escurecido com alto contraste.
- Container centralizado com cantos arredondados de `16.dp` e largura máxima de `90%` da tela em telas compactas.
- Ações de confirmação/fechamento em tamanho ampliado (`56.dp`).

---

## 9. Nível 5: Páginas & Telas (Pages / Screens)

Instâncias concretas onde o **Template Adaptativo** recebe os **Organismos** e é conectado ao estado real da aplicação fornecido pelo ViewModel (`UiState` imutável coletado com `collectAsStateWithLifecycle`).

```mermaid
graph LR
    VM[MainScreenViewModel] -->|StateFlow<LauncherUiState>| Page[MainScreen]
    Page --> Decision{Largura da Janela}
    Decision -->|>= 840dp| Widescreen[AutomotiveWidescreenTemplate]
    Decision -->|600-839dp / 800x480| CompactLand[AutomotiveCompactLandscapeTemplate]
    Decision -->|< 600dp| Portrait[AutomotivePortraitTemplate]
    Widescreen --> OrgFull[Organismos Modo Completo]
    CompactLand --> OrgCompact[Organismos Modo Compacto + Dock Lateral]
    Portrait --> OrgPaged[Organismos em Abas Paginadas + Bottom Bar]
```

---

## 10. Estudo de Caso Prático: Dissecação da Tela Base (`MainScreen` / Dashboard)
    Template --> Org1[SpeedometerCard]
    Template --> Org2[TelemetryGridCard]
    Template --> Org3[MediaPlaybackCard]
    Template --> Org4[LauncherDock]
```

---

## 10. Estudo de Caso Prático: Dissecação da Tela Base (`MainScreen` / Dashboard)

Para fundamentar a documentação com máxima clareza prática, analisamos a tela principal (`com.celta.launcher.ui.main.MainScreen` e `SmartLauncherShell`), decompondo-a em cada um dos níveis atômicos e demonstrando sua adaptação para dispositivos com telas e proporções reduzidas.

### 9.1. Inventário de Elementos da Tela Base:

| Elemento Visual Atual | Classificação Atomic Design | Responsabilidade |
| :--- | :--- | :--- |
| Cor Mint (`#78EDBD`) e Panel (`#252D34`) | **Design Token** | Identidade cromática automotiva |
| Ícones `SkipPrevious`, `PlayArrow`, `Refresh` | **Átomo** | Representação gráfica de ações |
| Texto "120 km/h" e rótulo "km/h" | **Átomo** (`MetricText`) | Tipografia de dados de telemetria |
| Agulha e anel do tacômetro | **Átomo** (`CircularGaugeArc`) | Gráfico vetorial de alta taxa de atualização |
| Célula de Voltagem da Bateria (14.2V) | **Molécula** (`TelemetryMetricCell`) | Reúne ícone, valor e legenda |
| Controles de Mídia Bluetooth | **Molécula** (`PlaybackControls`) | Agrupa Anterior, Play/Pause, Próximo |
| Botão do Dock com ícone e rótulo | **Molécula** (`DockItem`) | Ponto de toque de navegação |
| Instrumento de Velocidade Completo | **Organismo** (`SpeedometerCard`) | Gerencia arco, valor numérico e odômetro |
| Painel do Tacômetro com RPM | **Organismo** (`TachometerGauge`) | Mostra rotação e faixa de corte (Redline) |
| Player de Mídia | **Organismo** (`MediaPlaybackCard`) | Título, artista, status BT e controles |
| Barra Inferior de Aplicativos | **Organismo** (`LauncherDock`) | Dock com atalhos e comutação de abas |
| Grade de Telemetria Geral | **Organismo** (`TelemetryMetricsCard`) | Sensores do motor (ECT, TPS, MAP, IAT) |
| Layout Geral da Tela | **Template** (`AutomotiveDashboardTemplate`) | Distribuição das áreas em tela dividida |
| `MainScreen` Conectada | **Página / Screen** | Conexão com `MainScreenViewModel` e UDF |

### 9.2. Decomposição Estrutural em Código Compose (Exemplo de Arquitetura):

#### Átomo: `MetricText.kt`
```kotlin
@Composable
fun MetricText(
    value: String,
    unit: String,
    modifier: Modifier = Modifier,
    valueColor: Color = AutomotiveTheme.colors.textPrimary,
    unitColor: Color = AutomotiveTheme.colors.textSecondary
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(AutomotiveSpacing.xs)
    ) {
        Text(
            text = value,
            style = AutomotiveTheme.typography.displayMedium,
            color = valueColor
        )
        Text(
            text = unit,
            style = AutomotiveTheme.typography.labelMedium,
            color = unitColor,
            modifier = Modifier.padding(bottom = AutomotiveSpacing.xs)
        )
    }
}
```

#### Molécula: `TelemetryMetricCell.kt`
```kotlin
@Composable
fun TelemetryMetricCell(
    icon: ImageVector,
    label: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier,
    alertState: Boolean = false
) {
    Card(
        modifier = modifier.sizeIn(minWidth = 120.dp, minHeight = 64.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (alertState) AutomotiveTheme.colors.dangerContainer
                             else AutomotiveTheme.colors.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(AutomotiveSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AutomotiveSpacing.sm)
        ) {
            AutomotiveIcon(imageVector = icon, contentDescription = label)
            Column {
                Text(text = label, style = AutomotiveTheme.typography.bodySmall)
                MetricText(value = value, unit = unit)
            }
        }
    }
}
```

#### Organismo: `SpeedometerCard.kt`
```kotlin
@Composable
fun SpeedometerCard(
    currentSpeedKmh: Int,
    speedLimitKmh: Int?,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = AutomotiveTheme.colors.surface)
    ) {
        Box(contentAlignment = Alignment.Center) {
            CircularGaugeArc(
                progress = (currentSpeedKmh / 220f).coerceIn(0f, 1f),
                modifier = Modifier.fillMaxSize()
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                MetricText(
                    value = currentSpeedKmh.toString(),
                    unit = "km/h"
                )
                speedLimitKmh?.let { limit ->
                    SpeedLimitWarningBadge(limit = limit)
                }
            }
        }
    }
}
```

### 10.3. Adaptação da Tela Base para Proporções e Telas Reduzidas

Na prática, a tela principal chaveia entre os templates atômicos usando medição de restrições com `BoxWithConstraints` (ou `WindowSizeClass`), garantindo que o mesmo código de ViewModel e regras de negócio seja 100% compartilhado:

```kotlin
@Composable
fun SmartLauncherShell(
    telemetry: VehicleTelemetry,
    sourceMode: TelemetrySourceMode,
    activeTab: AppScreenTab,
    onSelectTab: (AppScreenTab) -> Unit,
    musicState: MusicUiState,
    modifier: Modifier = Modifier,
    // ... demais lambdas de ação UDF
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val screenWidth = maxWidth
        val screenHeight = maxHeight

        when {
            // Perfil 1: Widescreen Multimídia (Head Units 7-10'', >= 840dp)
            screenWidth >= 840.dp -> {
                AutomotiveWidescreenTemplate(
                    clusterSlot = {
                        SpeedometerCard(currentSpeedKmh = telemetry.speedKmh, speedLimitKmh = 110)
                    },
                    secondarySlot = {
                        TachometerGauge(currentRpm = telemetry.rpm, redlineRpm = 6200)
                    },
                    rightPanelSlot = {
                        MediaPlaybackCard(musicState = musicState /*...*/)
                    },
                    bottomDockSlot = {
                        LauncherDock(activeTab = activeTab, onSelectTab = onSelectTab)
                    }
                )
            }

            // Perfil 2: Paisagem Compacta (800x480, Celular na Horizontal)
            screenWidth > screenHeight -> {
                AutomotiveCompactLandscapeTemplate(
                    leftDockRailSlot = {
                        // Dock vertical compacto para não consumir os escassos ~480px de altura
                        LauncherDockRail(activeTab = activeTab, onSelectTab = onSelectTab)
                    },
                    clusterSlot = {
                        SpeedometerCard(
                            currentSpeedKmh = telemetry.speedKmh,
                            speedLimitKmh = 110,
                            compact = true
                        )
                    },
                    contentSlot = {
                        // Alterna entre Telemetria e Mídia de acordo com a aba selecionada
                        if (activeTab == AppScreenTab.CLUSTER) {
                            TelemetryGridCard(telemetry = telemetry, compact = true)
                        } else {
                            MediaPlaybackCard(musicState = musicState, compact = true)
                        }
                    }
                )
            }

            // Perfil 3: Retrato Compacto (Smartphones na Vertical, < 600dp)
            else -> {
                AutomotivePortraitTemplate(
                    topClusterSlot = {
                        SpeedometerCard(
                            currentSpeedKmh = telemetry.speedKmh,
                            speedLimitKmh = 110,
                            compact = true
                        )
                    },
                    pagedContentSlot = {
                        // Carrossel paginado com gestos rápidos de swipe
                        when (activeTab) {
                            AppScreenTab.CLUSTER -> TelemetryGridCard(telemetry = telemetry, compact = true)
                            AppScreenTab.DIAGNOSTICS -> DtcScannerListCard(/*...*/)
                            else -> MediaPlaybackCard(musicState = musicState, compact = true)
                        }
                    },
                    bottomNavSlot = {
                        LauncherBottomBar(activeTab = activeTab, onSelectTab = onSelectTab)
                    }
                )
            }
        }
    }
}
```

---

## 11. Mapeamento e Reformulação das Demais Telas

Com o padrão validado na tela base, mapeamos o plano de reformulação das outras telas do sistema:

### 11.1. `DiagnosticsFuelScreen` (Telemetria & Combustível)
- **Problema Atual:** Painel monolítico que mistura lista de DTCs, cálculos de custo de combustível e gráficos em uma única coluna sem separação limpa.
- **Reformulação Atômica:**
  - **Moléculas Reutilizadas:** `TelemetryMetricCell` (nível do tanque, consumo médio), `DtcCodeBadge`.
  - **Novos Organismos:**
    - `FuelTankGraphCard`: indicador vetorial com animação fluida do nível do tanque e autonomia restante em km (escala adaptativa para telas pequenas).
    - `TripCostCalculatorCard`: simulação em tempo real do custo da viagem com base no preço do combustível.
    - `DtcScannerListCard`: lista de falhas ativas com botões de limpeza ampla.
  - **Template:** `AutomotiveDetailTemplate` (painel duplo em widescreen; abas paginadas em celulares ou telas 800x480).

### 11.2. `VehicleInfoScreen` (Informações do Veículo)
- **Problema Atual:** Textos soltos e alinhamento inconsistente das portas e estados elétricos.
- **Reformulação Atômica:**
  - **Novos Organismos:**
    - `CeltaStatus2DOrganism`: visualização interativa das 4 portas, porta-malas, capô e faróis com destaque luminoso (em telas compactas, substitui o modelo 3D pesado por SVG 2D ultraleve).
    - `BatteryHealthCard`: indicador de tensão (V) alternando entre nominal (13.8V-14.4V com alternador) e bateria em repouso (12.2V-12.6V).
    - `OdometerCard`: mostrador de quilometragem total e parcial estilo rolo numérico mecânico/digital.

### 11.3. `RearCameraScreen` (Câmera de Ré)
- **Problema Atual:** Tela estática sem sobreposição estruturada de avisos.
- **Reformulação Atômica:**
  - **Novos Átomos:** `DistanceGuideLine` (linhas de guia verdes, amarelas e vermelhas com perspectiva ajustada à proporção da tela).
  - **Novo Organismo:** `CameraOverlayHUD`: reúne guias dinâmicas baseadas no ângulo do volante, alerta de obstáculo ultrassônico e botão de alternar visão (ampla / engate).
  - **Template:** Fullscreen com overlay de segurança inibindo distrações.

### 11.4. `GarageEditor3DScreen` (Customização 3D)
- **Problema Atual:** Controles de órbita 3D e botões de cor misturados diretamente na Surface do Filament/OpenGL.
- **Reformulação Atômica:**
  - **Novas Moléculas:** `ColorPickerChip` (amostra de tinta automotiva com acabamento sólido/metálico).
  - **Novos Organismos:** `Model3DViewportOrganism` (gerencia lifecycle do renderizador 3D) e `GarageCustomizationToolbar` (barra flutuante com paleta de cores, rodas e rebaixamento). Em telas menores, toolbar recolhível em bottom sheet.

### 11.5. Diálogos Modais (`MaintenanceDialog`, `TripEconomyDialog`, `DtcScannerDialog`)
- **Padronização:** Migração de todos os diálogos para `AutomotiveModalDialogTemplate`, garantindo que:
  - Em telas compactas, o modal ocupe até 95% da tela sem transbordar conteúdos com scroll interno.
  - Botão de fechar/dismiss fique posicionado de forma intuitiva para o motorista (área superior direita ou botão largo na base).
  - Todos os botões respeitem o target de `56.dp`.
  - A interface responda a toques rápidos e feedback sonoro/tátil.

---

## 12. Estrutura de Pacotes Proposta

Para materializar o Atomic Design de forma modular e limpa dentro do módulo `app`:

```
celta-launcher/app/src/main/kotlin/com/celta/launcher/ui/
├── designsystem/
│   ├── tokens/
│   │   ├── AutomotiveColors.kt
│   │   ├── AutomotiveTypography.kt
│   │   ├── AutomotiveSpacing.kt
│   │   ├── AutomotiveElevation.kt
│   │   └── AutomotiveBreakpoints.kt
│   ├── atoms/
│   │   ├── AutomotiveIcon.kt
│   │   ├── AutomotiveButton.kt
│   │   ├── MetricText.kt
│   │   ├── CircularGaugeArc.kt
│   │   ├── GaugeTickMark.kt
│   │   ├── LinearProgressBar.kt
│   │   └── StatusIndicatorDot.kt
│   ├── molecules/
│   │   ├── TelemetryMetricCell.kt
│   │   ├── DockItem.kt
│   │   ├── PlaybackControls.kt
│   │   ├── TrackMetadataSnippet.kt
│   │   ├── DtcCodeBadge.kt
│   │   └── SpeedLimitWarningBadge.kt
│   ├── organisms/
│   │   ├── SpeedometerCard.kt
│   │   ├── TachometerGauge.kt
│   │   ├── TelemetryGridCard.kt
│   │   ├── LauncherDock.kt
│   │   ├── LauncherDockRail.kt
│   │   ├── MediaPlaybackCard.kt
│   │   ├── VehicleSilhouetteCard.kt
│   │   └── JarvisVoiceActiveHud.kt
│   └── templates/
│       ├── AutomotiveWidescreenTemplate.kt
│       ├── AutomotiveCompactLandscapeTemplate.kt
│       ├── AutomotivePortraitTemplate.kt
│       ├── AutomotiveDetailTemplate.kt
│       └── AutomotiveModalDialogTemplate.kt
├── screens/
│   ├── main/
│   │   ├── MainScreen.kt
│   │   ├── MainScreenViewModel.kt
│   │   └── LauncherUiState.kt
│   ├── diagnostics/
│   ├── vehicle/
│   ├── camera/
│   └── garage/
└── theme/
    ├── Theme.kt
    └── DomainColors.kt
```

---

## 13. Diretrizes de Performance e Recomposição (Regra Constitucional 03)

Para manter 60 FPS contínuos durante a condução com telemetria via OBD2 fluindo a 10-20 Hz:

1. **Anotações de Imutabilidade Estrita:**
   - Todos os modelos consumidos por Átomos, Moléculas e Organismos devem ser marcados com `@Immutable` ou `@Stable`.
2. **Evitar Alocações dentro de Draw Scopes:**
   - Em `CircularGaugeArc` e `GaugeTickMark`, nunca instancie `Paint()`, `Path()` ou `Brush()` dentro do `onDraw` ou `drawBehind`. Instancie-os em `remember` ou passe como parâmetros.
3. **Uso de Lambdas Derivadas e `derivedStateOf`:**
   - Para valores que oscilam em micro-intervalos, utilize `derivedStateOf` antes de disparar recomposições completas de cartões.
4. **Isolamento de Recomposição:**
   - O `SpeedometerCard` deve recompor apenas o mostrador numérico de velocidade, sem provocar a recomposição do `LauncherDock` ou do `MediaPlaybackCard`.

---

## 14. Roteiro de Implementação (Roadmap de Migração)

```mermaid
gantt
    title Cronograma de Migração para Atomic Design
    dateFormat  YYYY-MM-DD
    section Fase 1: Fundações
    Consolidação de Tokens e Tema           :done, 2026-11-09, 2d
    section Fase 2: Biblioteca de Átomos
    Construção e Testes dos Átomos Base     :active, 2026-11-11, 3d
    section Fase 3: Moléculas e Organismos
    Montagem de Moléculas                   :2026-11-14, 3d
    Refatoração dos Organismos da Tela Base :2026-11-17, 4d
    section Fase 4: Templates e Tela Base
    Templates Responsivos e MainScreen      :2026-11-21, 3d
    section Fase 5: Expansão das Demais Telas
    Migração de Diagnóstico e Garagem 3D    :2026-11-24, 5d
```

1. **Fase 1 (Design Tokens):** Padronizar paleta, tipografia e espaçamentos em `designsystem/tokens/`, incluindo `AutomotiveBreakpoints.kt`.
2. **Fase 2 (Átomos):** Criar os componentes indivisíveis e isolados com seus respectivos `@Preview` (modos standard e compact).
3. **Fase 3 (Moléculas & Organismos):** Migrar `SpeedometerCard`, `TachometerGauge` e `LauncherDock` para os pacotes do Design System com suporte a layout condensado.
4. **Fase 4 (Templates & MainScreen):** Estruturar os 3 templates responsivos (`Widescreen`, `CompactLandscape` e `Portrait`) e conectar à `MainScreen`.
5. **Fase 5 (Expansão):** Aplicar o mesmo padrão responsivo em `DiagnosticsFuelScreen`, `VehicleInfoScreen` e diálogos modais.
