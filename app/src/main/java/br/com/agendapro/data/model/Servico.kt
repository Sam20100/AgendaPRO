package br.com.agendapro.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

enum class OrigemCadastro {
    TEXTO,
    VOZ
}

enum class ConfiancaExtracao {
    ALTA,
    MEDIA,
    BAIXA
}

data class Servico(
    @DocumentId
    val id: String = "",
    val titulo: String = "",
    val dataExecucao: Timestamp = Timestamp.now(),
    val valor: Double = 0.0,
    val concluido: Boolean = false,
    val origemCadastro: String = OrigemCadastro.TEXTO.name,
    val expiraEm: Timestamp = Timestamp.now()
) {
    fun toLocalDateTime(): LocalDateTime {
        return Instant.ofEpochSecond(dataExecucao.seconds, dataExecucao.nanoseconds.toLong())
            .atZone(ZoneId.systemDefault())
            .toLocalDateTime()
    }

    fun origemEnum(): OrigemCadastro {
        return runCatching { OrigemCadastro.valueOf(origemCadastro) }
            .getOrDefault(OrigemCadastro.TEXTO)
    }
}

data class ExtracaoVozResultado(
    val titulo: String,
    val dataHoraISO: String,
    val valor: Double,
    val horarioInferido: Boolean,
    val confiancaExtracao: ConfiancaExtracao
)

data class EventoCalendarioExterno(
    val id: String,
    val titulo: String,
    val inicio: LocalDateTime,
    val fim: LocalDateTime,
    val diaInteiro: Boolean,
    val ehFeriado: Boolean
)

data class ResumoFinanceiro(
    val receitaSemanaAtual: Double = 0.0,
    val receitaMesSelecionado: Double = 0.0,
    val totalServicosSemana: Int = 0,
    val totalServicosMes: Int = 0
)
