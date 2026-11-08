# Plano de avaliação de reconhecimento de voz offline

## Objetivo

Medir a cadeia completa — microfone, captura, transcrição e roteamento — antes de trocar o motor. O resultado deve mostrar se a perda acontece no áudio, no reconhecedor ou no filtro de comandos.

## Ordem de execução

1. Validar a captura atual com logs de entrada, estado do `AudioRecord`, nível RMS e tempo entre o fim da resposta do Jarvis e o primeiro áudio aceito.
2. Repetir o mesmo conjunto de frases no Vosk atual, com e sem gramática restrita.
3. Integrar um adaptador experimental para Whisper.cpp e medir o modelo `tiny` quantizado primeiro. O modelo é mais tolerante a fala natural, mas pode exigir mais CPU e memória na central de 2 GB.
4. Integrar um adaptador experimental para Sherpa-ONNX e medir um modelo de streaming compatível com Android. O runtime é flexível, mas a qualidade dependerá do modelo português escolhido.
5. Escolher o motor somente depois de comparar acerto, latência, consumo e comportamento com ruído.

## Alternativas offline

| Opção | Vantagem | Custo ou risco | Uso recomendado |
|---|---|---|---|
| Vosk atual, corrigido | Pequena mudança, baixa latência e gramática de comandos | Modelo compacto pode perder fala natural e sotaque; filtros podem esconder erros | Linha de base e comandos curtos |
| Whisper.cpp | Melhor tolerância esperada a fala livre e ruído; projeto nativo Android | Mais CPU/RAM e latência; precisa testar modelo multilíngue e quantização | Comparação de qualidade em push-to-talk |
| Sherpa-ONNX | Arquitetura para streaming local e vários modelos | Integração mais trabalhosa; o modelo escolhido define o resultado | Candidato para escuta contínua eficiente |
| Android SpeechRecognizer local | API do sistema quando disponível | A central Android 10 não garante reconhecimento local; comportamento depende do fabricante | Apenas teste exploratório |
| Detector de palavra-chave + STT | Reduz falsos acionamentos e permite manter STT desligado | É mais um modelo e uma etapa para calibrar | Evolução posterior para escuta passiva |

## Métricas de aprovação

- taxa de comando correto;
- taxa de perda de fala audível;
- taxa de falso acionamento;
- latência até texto e até ação;
- memória máxima, CPU média e estabilidade após 30 minutos;
- entrada selecionada, duração, resultado bruto e motivo de descarte.

As mesmas frases devem ser repetidas com a voz real no veículo, incluindo motor ligado, ventilação, música baixa e janela aberta.

## Próximos passos

- [ ] Executar testes A/B no dispositivo real entre gramática restrita e modo livre.
- [ ] Medir taxa de acerto, latência até o primeiro áudio, latência até o texto e falsos reconhecimentos.
- [ ] Validar RMS, pico, rota de entrada e estabilidade da captura com microfone interno e Bluetooth.
- [ ] Testar desconexão, reconexão e troca de rota do microfone durante o uso.
- [ ] Calibrar limiar de silêncio e margem de início/fim da fala para evitar cortes.
- [ ] Validar reinicialização automática após erro do `AudioRecord` ou do Vosk.
- [ ] Implementar coleta/exportação local das métricas para comparar sessões offline.
- [ ] Integrar e medir o protótipo Whisper.cpp com modelo `tiny` quantizado.
- [ ] Integrar e medir o protótipo Sherpa-ONNX com modelo de streaming em português.
- [ ] Executar a suíte completa de testes e o teste de estabilidade por 30 minutos.
- [ ] Escolher o modo padrão e o motor definitivo com base nos dados coletados.
- [ ] Abrir o PR da branch para `develop` após a validação no dispositivo.
