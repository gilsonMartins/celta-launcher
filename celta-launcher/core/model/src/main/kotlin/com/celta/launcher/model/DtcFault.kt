package com.celta.launcher.model

data class DtcFault(
    val code: String,
    val title: String,
    val description: String,
    val probableCause: String,
    val severity: DtcSeverity
)

enum class DtcSeverity(val label: String) {
    CRITICAL("Crítico - Parada recomendada"),
    MODERATE("Moderado - Desempenho / Consumo"),
    LIGHT("Informativo - Sensor auxiliar")
}

object DtcDatabase {
    private val database = mapOf(
        "P0171" to DtcFault(
            code = "P0171",
            title = "Mistura Excessivamente Pobre",
            description = "A ECU detectou pouco combustível ou excesso de ar na queima.",
            probableCause = "Gasolina adulterada (solvente/água), entrada falsa de ar ou bicos injetores entupidos.",
            severity = DtcSeverity.CRITICAL
        ),
        "P0172" to DtcFault(
            code = "P0172",
            title = "Mistura Excessivamente Rica",
            description = "A ECU detectou excesso de combustível na queima.",
            probableCause = "Sonda lambda travada rica, bico injetor gotejando ou regulador de pressão de combustível furado.",
            severity = DtcSeverity.MODERATE
        ),
        "P0115" to DtcFault(
            code = "P0115",
            title = "Falha no Sensor de Temperatura do Arrefecimento (CTS)",
            description = "O sinal do sensor de temperatura da água está fora da faixa esperada.",
            probableCause = "Sensor de temperatura queimado, plugue desconectado ou chicote em curto.",
            severity = DtcSeverity.CRITICAL
        ),
        "P0300" to DtcFault(
            code = "P0300",
            title = "Falha Aleatória de Ignição / Falha de Cilindros",
            description = "O motor está falhando ou 'engasgando' em aceleração.",
            probableCause = "Velas de ignição gastas, cabos de vela com fuga de faísca, bobina de ignição ou combustível ruim.",
            severity = DtcSeverity.CRITICAL
        ),
        "P0335" to DtcFault(
            code = "P0335",
            title = "Sensor de Posição da Árvore de Manivelas (CKP - Roda Fônica)",
            description = "A injeção perdeu a leitura da rotação do virabrequim.",
            probableCause = "Sensor de rotação com folga, chicote rompido ou sensor com falha interna (carro pode não pegar).",
            severity = DtcSeverity.CRITICAL
        ),
        "P0120" to DtcFault(
            code = "P0120",
            title = "Sensor de Posição da Borboleta (TPS)",
            description = "Falha na leitura de abertura do pedal/borboleta de aceleração.",
            probableCause = "Potenciômetro do TPS gasto, mau contato no conector ou sujeira no corpo TBI.",
            severity = DtcSeverity.MODERATE
        ),
        "P0420" to DtcFault(
            code = "P0420",
            title = "Eficiência do Catalisador Abaixo do Limite",
            description = "A conversão de gases do escapamento está abaixo da especificação.",
            probableCause = "Catalisador desgastado/esgotado ou segunda sonda lambda defeituosa.",
            severity = DtcSeverity.LIGHT
        ),
        "P0500" to DtcFault(
            code = "P0500",
            title = "Falha no Sensor de Velocidade (VSS)",
            description = "Sinal de velocidade do veículo ausente ou intermitente.",
            probableCause = "Sensor VSS no câmbio desconectado ou quebrado (velocímetro oscila ou motor apaga ao parar no sinal).",
            severity = DtcSeverity.MODERATE
        )
    )

    fun lookup(code: String): DtcFault {
        val normalized = code.trim().uppercase()
        return database[normalized] ?: DtcFault(
            code = normalized,
            title = "Código Genérico de Injeção",
            description = "Falha registrada na memória de diagnose da ECU.",
            probableCause = "Verifique o componente associado ou sensores relacionados ao código $normalized.",
            severity = DtcSeverity.MODERATE
        )
    }

    fun getSampleFaults(): List<DtcFault> {
        return listOf(lookup("P0171"), lookup("P0300"))
    }
}
