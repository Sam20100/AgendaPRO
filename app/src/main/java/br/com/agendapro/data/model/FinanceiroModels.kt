package br.com.agendapro.data.model

import androidx.annotation.Keep

@Keep
data class ResumoTrimestral(
    val id: String = "", // Ex.: "2026-Q4"
    val rotulo: String = "", // Ex.: "4º Trimestre de 2026"
    val ano: Int = 0,
    val trimestre: Int = 0, // 1..4
    val totalEntradas: Double = 0.0,
    val totalSaidas: Double = 0.0,
    val saldoLiquido: Double = 0.0,
    val quantidadeLancamentos: Int = 0,
    val dataInicioIso: String = "",
    val dataFimIso: String = "",
    val exportadoEmEpochMs: Long = System.currentTimeMillis(),
    val idsConsolidados: List<String> = emptyList()
)

data class MetasFinanceirasConfig(
    val meta3Meses: Double = 0.0,
    val meta6Meses: Double = 0.0,
    val meta1Ano: Double = 0.0
) {
    val possuiAlgumaMeta: Boolean
        get() = meta3Meses > 0.0 || meta6Meses > 0.0 || meta1Ano > 0.0
}

data class ProgressoMeta(
    val titulo: String,
    val periodoLabel: String,
    val valorAtual: Double,
    val valorMeta: Double
) {
    val percentual: Float
        get() = if (valorMeta > 0.0) {
            (valorAtual / valorMeta).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }

    val concluida: Boolean
        get() = valorMeta > 0.0 && valorAtual >= valorMeta

    val faltaValor: Double
        get() = (valorMeta - valorAtual).coerceAtLeast(0.0)
}
