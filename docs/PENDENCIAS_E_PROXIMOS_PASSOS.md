# Celta Launcher — Melhorias e pendências

> Atualizado em 08/11/2026. Documento complementar à [Constituição GitFlow](GITFLOW.md).

## Entregue recentemente

- [x] Interface responsiva para smartphones e telas compactas.
- [x] Modo seguro em movimento: somente o Jarvis visual é bloqueado acima de 10 km/h.
- [x] Diagnóstico visual do Jarvis com hipótese bruta, estado e histórico de comandos.
- [x] Cenários de demonstração para superaquecimento, combustível ruim e marcha ré.
- [x] Cenários de demonstração para leitura antiga e veículo sem resposta.
- [x] Snapshot de diagnóstico/configuração copiado para a área de transferência.
- [x] Testes unitários dos cenários simulados e da política do modo seguro.
- [x] Liberação de recursos do Jarvis e player no ciclo de vida do ViewModel.

## Pendências sem hardware

### Prioridade alta

- [ ] Revisar a paleta e explorar nova direção visual para a central ADAK; apresentar opções antes de implementar, verificar contraste e legibilidade, preservar diagnóstico, viagem e estados de telemetria e avaliar movimento e desempenho no hardware.
- [ ] Adicionar testes de UI para 360dp, 412dp, tablet e resolução da central.
- [ ] Cobrir exportação do snapshot com teste unitário do formato e campos obrigatórios.
- [ ] Persistir histórico de snapshots e permitir limpar/exportar o histórico.
- [ ] Adicionar backup/restauração explícita das preferências do veículo.
- [ ] Exibir estado de permissão, microfone e disponibilidade do modelo Vosk no diagnóstico.
- [ ] Garantir que o Jarvis não inicie duas sessões de captura em recomposição ou retorno da Activity.
- [ ] Padronizar mensagens de erro de USB, Bluetooth, voz e câmera.

### Prioridade média

- [ ] Adicionar simulador de falha de Bluetooth e perda intermitente de USB.
- [ ] Criar roteiro automatizado de demonstração para apresentar todas as falhas.
- [ ] Criar histórico de viagens persistente com exportação.
- [ ] Adicionar alertas configuráveis para temperatura, tensão e manutenção.
- [ ] Validar acessibilidade: contraste, fonte ampliada, foco e áreas de toque.
- [ ] Medir tempo de inicialização, memória e CPU do Vosk no modo demonstração.

## Pendências que exigem veículo/equipamento

- [ ] Validar OBD2 → ELM327 → ESP32 → USB no Celta.
- [ ] Medir latência, perda de mensagens e reconexão da linha K.
- [ ] Validar câmera de ré com marcha `R` real.
- [ ] Testar microfone da central em ruído de motor, ventilação e música.
- [ ] Validar Bluetooth/AVRCP com telefone real.
- [ ] Ajustar limiares de temperatura, tensão e alertas usando dados reais.

## Próxima implementação recomendada

1. Testes de UI responsiva e acessibilidade.
2. Backup/restauração de configurações.
3. Histórico persistente de snapshots e viagens.
4. Simulação de falhas de Bluetooth/USB.
5. CI local completo em ambiente com Bash/WSL, seguindo `scripts/ci-local.sh`.

## Regra de entrega

Toda alteração deve partir de `develop`, usar branch válida (`feat/*`, `fix/*`, `chore/*` ou `hotfix/*`), passar pelo CI local equivalente e entrar por PR para `develop`. APK não é necessário durante o desenvolvimento.
