# Celta Launcher — Pendências e próximos passos

> Documento de acompanhamento técnico. Atualizado em 08/11/2026, após a integração do PR #10.

## Estado atual

- Arquitetura SOLID, módulos `core:model`, `core:domain`, `core:data`, Koin e UDF Compose presentes na `main`.
- Telemetria USB/OBD2, modo demonstração, DTC, computador de bordo, manutenção e voz offline implementados.
- Modo seguro em movimento implementado com bloqueio de telas detalhadas e ações visuais durante deslocamento.
- Interface responsiva para smartphones integrada na `main`.
- PR #10 incorporado: `feat(ui): adaptar launcher para telas pequenas`.
- Não há APK gerado como parte desta etapa; a prioridade permanece em código e testes.

## Pendências prioritárias

### P0 — Validar no hardware real

- [ ] Executar o fluxo completo Celta → OBD2 → ELM327 → ESP32 → USB → aplicativo.
- [ ] Confirmar reconexão automática após desligar/ligar a ignição.
- [ ] Medir latência e perda de mensagens da linha K em uso real.
- [ ] Validar câmera de ré com a marcha `R` e o hardware instalado.
- [ ] Registrar logs de campo para temperatura, tensão, RPM, velocidade e DTC.

### P1 — Qualidade e segurança

- [ ] Corrigir/evitar locks do Gradle no ambiente de desenvolvimento e documentar o comando oficial de testes.
- [ ] Rodar a suíte completa `:app:testDebugUnitTest` e testes dos módulos `core` em CI.
- [ ] Adicionar testes para a regra de modo seguro: limiar de 10 km/h, leitura antiga, retorno ao cluster e bloqueio de ações.
- [ ] Adicionar testes de recomposição/navegação para as dimensões de telefone, tablet e central automotiva.
- [ ] Validar permissões, ciclo de vida e liberação de USB, áudio, Bluetooth e câmera.
- [ ] Criar um fluxo de diagnóstico exportável para facilitar suporte em campo.

### P1 — Interface responsiva e acessível

- [ ] Testar visualmente em pelo menos 360dp, 412dp, 600dp, 800dp e na resolução da central ADAK.
- [ ] Garantir que textos longos, valores de telemetria e nomes de músicas não sejam cortados.
- [ ] Revisar áreas de toque, contraste, foco e suporte a fonte ampliada.
- [ ] Ajustar orientação paisagem/retrato e `safeDrawingInsets` em aparelhos com recorte ou barra de navegação.
- [ ] Padronizar ícones e estados de desabilitado do dock, especialmente Apps e Jarvis em movimento.
- [ ] Substituir capturas estáticas por screenshots automatizados de referência no CI.

### P1 — Jarvis e áudio

- [ ] Validar comandos em ruído de cabine e com microfone externo P2/USB.
- [ ] Melhorar feedback visual/sonoro de escuta, processamento, erro e cancelamento.
- [ ] Revisar confirmações para ações destrutivas, como apagar DTC e resetar trip.
- [ ] Medir tamanho dos assets de voz e tempo de inicialização do modelo Vosk.
- [ ] Cobrir Bluetooth/AVRCP com teste físico na central e no telefone.

### P2 — Dados e manutenção

- [ ] Persistir histórico de viagens e permitir exportação/importação.
- [ ] Definir migração/versionamento para preferências e dados do veículo.
- [ ] Adicionar alertas configuráveis por usuário para temperatura, tensão e manutenção.
- [ ] Melhorar tratamento de combustível flex, preço por litro e consumo com dados reais.
- [ ] Implementar backup seguro das configurações antes de alterações na central.

### P2 — Firmware e operação

- [ ] Adicionar watchdog, telemetria de saúde do ESP32 e versão do firmware no protocolo.
- [ ] Definir mensagem de erro padronizada para Bluetooth SPP, ELM327 e USB serial.
- [ ] Documentar atualização do firmware e recuperação após falha de gravação.
- [ ] Validar consumo elétrico e comportamento do gateway no pós-chave.

## Próxima sequência recomendada

1. Executar os testes unitários completos e eliminar o problema de lock do Gradle.
2. Criar testes de regra do modo seguro e testes de layout responsivo.
3. Fazer validação visual nos tamanhos de smartphone definidos acima.
4. Realizar teste de bancada com ESP32/ELM327 antes do teste no veículo.
5. Executar teste de campo e registrar logs para ajustar os limiares.
6. Só depois preparar uma nova versão instalável; APK não é necessário para cada alteração.

## Critérios de conclusão

- Nenhuma tela principal apresenta corte ou sobreposição entre 360dp e a resolução da central.
- O modo seguro bloqueia ações visuais detalhadas de forma consistente e não interrompe navegação/música permitidas.
- USB, Bluetooth, voz e câmera liberam recursos corretamente no ciclo de vida.
- Suíte de testes passa localmente e em CI, incluindo os módulos `core`.
- Fluxo OBD2 real permanece estável durante uma viagem de teste.
