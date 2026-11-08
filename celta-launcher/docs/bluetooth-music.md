# Música do celular por Bluetooth

Pedido: a central não tem biblioteca de músicas internas. O CarLauncher deve iniciar a música do celular automaticamente quando ele conectar ao áudio Bluetooth da central.

## Comportamento

- O launcher monitora a conexão enquanto estiver em execução, mesmo fora da aba Música.
- Pareamento, conexão de chamadas e adaptador Bluetooth ligado não habilitam reprodução. É necessária a conexão A2DP de entrada, informada pelo serviço nativo da central.
- Com A2DP e AVRCP conectados, aguarda um segundo e solicita reprodução. Também detecta um celular que já estava conectado ao iniciar o launcher.
- A primeira solicitação de Play abre o app nativo `com.nwd.bt.music`, responsável por selecionar a fonte Bluetooth no MCU/DSP da ADAK. O player original pode aparecer em primeiro plano. Os controles do launcher e do Jarvis continuam disponíveis ao voltar.
- Usa FORCE_PLAY, nunca o comando nativo que alterna Play/Pause. Não envia outro Play se a central já informa reprodução ativa e áudio Bluetooth desmutado.
- Limita o início automático a três tentativas, com intervalo mínimo de 2,5 segundos e prazo de 15 segundos. Se o celular não iniciar, informa para abrir um app de música no celular. O celular precisa ter um app/faixa disponível para retomar.
- Pause ou qualquer comando manual cancela as tentativas automáticas pendentes. Atualizar o painel ou retornar à tela não inicia novamente uma música pausada. Uma nova conexão de áudio permite uma nova tentativa automática.
- Ao desconectar, limpa título/artista, desabilita os controles e volta a aguardar o celular. Revalida a conexão antes de cada comando; não existe fallback para músicas locais, Spotify instalado na central ou um destinatário de mídia genérico.
- Informa reprodução somente após confirmação do serviço. Enviar um comando não significa que o celular já começou a tocar.
- Não pede acesso ao armazenamento ou varredura de dispositivos. Android 12+ pede somente a permissão de conexão Bluetooth, além das permissões independentes do restante do app.

## Integração específica desta central

Implementação: `BluetoothMusicPlayer.kt` (estado, automação, comandos e limites) e `NwdBluetoothGateway.kt` (Android/NWD). Não usa `AudioManager.isBluetoothA2dpOn`: essa propriedade indica uma rota de saída, não confirma a entrada de áudio do celular.

Contrato conferido por `aapt` e `dexdump` nos APKs já extraídos da própria ADAK, sem executar ou modificar os APKs originais:

- `com.nwd.bt.music`, versão 1.1.0.2 (1102). SHA-256: `111E326E7AF9BEB4ACB47ECA464AD7F74A186F8A69A521768A69004BE8FFD6EC`.
- `com.bt.bc03`, versão 2.5.0 (250). SHA-256: `55DC494658B26194859DF1FA85B313E3FA3F798A561EFD327F2B512BD1AFBCD7`.
- Serviço exportado `com.bt.bc03/com.bt.bc03.BTService`, ação `com.bt.ACTION_START_SERVICE`, interface Binder `com.bt.BTFeature`.
- Transações AIDL verificadas nos dois APKs: `playControl=23`, `isBTMusicPlaying=24`, `isConnectA2DP=36`, `isConnectAVRCP=37`, `setBtMusicMute=39`, `isBtMusicMute=59`, `queryA2dpId3Info=60`.
- Argumentos de `playControl`: FORCE_PLAY=4, PAUSE=1, NEXT=2, PREVIOUS=3. O retorno é booleano (`readInt() != 0`).
- Metadados: `com.bt.ACTION_AVRCP_MUSIC_ID3`, extras `extra_avrcp_id3_title` e `extra_avrcp_id3_artist`. Esses broadcasts atualizam apenas texto; não autorizam reprodução. Conexão e estado vêm de consultas ao serviço.
- O observador e o vínculo são liberados no encerramento do ViewModel. IPC de consulta/comando ocorre fora da thread principal.

Não é uma integração genérica para qualquer Android: em celular/emulador sem o serviço NWD mostra “Bluetooth da central indisponível”. Outros firmwares precisam de outro gateway, sem presumir que um fone, teclado, scanner OBD2 ou aparelho apenas pareado seja uma fonte de música.

## Validação

Em 08/11/2026, `:app:testDebugUnitTest` passou: 45 testes, zero falhas, zero erros e zero testes ignorados. Inclui os 15 testes de `BluetoothMusicPlayerTest`. A compilação Kotlin também passou. O usuário definiu a entrega desta tarefa como código e testes, sem necessidade de gerar/entregar outro APK.

O lint completo terminou com um erro preexistente em `data/UsbSerialManager.kt:81` (`UnspecifiedRegisterReceiverFlag`) e 59 avisos. Esse módulo não foi alterado nesta tarefa; o novo observador Bluetooth usa `ContextCompat.registerReceiver` com a flag explícita. Não considerar a análise estática global aprovada. Relatório: `app/build/intermediates/lint_intermediate_text_report/debug/lintReportDebug/lint-results-debug.txt`.

O cache incremental Kotlin anterior estava corrompido; foi removido apenas `app/build/kotlin/compileDebugKotlin/cacheable/caches-jvm`. A execução de validação usou JDK 17, um worker, `-Dorg.gradle.jvmargs=-Xmx1024m -XX:ActiveProcessorCount=2`, `-Pkotlin.compiler.execution.strategy=in-process`, `-Pkotlin.incremental=false` e `--no-configuration-cache`. Os resultados unitários estão em `app/build/test-results/testDebugUnitTest/`.

Os testes unitários simulam ausência de conexão, controles atrasados, conexão já existente, reprodução já ativa, desconexão antes do início, retorno à tela, pausa manual, reconexão, metadados antigos, comandos sem resposta, falha do serviço e liberação de recursos.

A validação física permanece pendente: a central ADAK não estava acessível via ADB durante o desenvolvimento. Compilar/testar no computador não confirma roteamento MCU/DSP, resposta AVRCP do celular ou comportamento visual do app nativo.

Roteiro na central: abrir o launcher sem celular e confirmar controles desabilitados; conectar um celular com áudio de mídia habilitado e um app de música pronto; conferir início automático e áudio nos alto-falantes; pausar e voltar ao launcher sem reinício; testar próxima/anterior pelo painel e Jarvis; desligar o Bluetooth do celular e verificar o estado desconectado; reconectar e conferir uma nova reprodução automática; repetir com o celular conectado antes de iniciar o launcher.
