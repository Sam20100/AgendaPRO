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

enum class StatusServico {
    PENDENTE,
    REALIZADO,
    CANCELADO
}

enum class TipoLancamento {
    ENTRADA,
    SAIDA
}

enum class ModoUsoApp {
    PRESTADOR,
    FINANCEIRO
}

data class Servico(
    @DocumentId
    val id: String = "",
    val titulo: String = "",
    val dataExecucao: Timestamp = Timestamp.now(),
    val valor: Double = 0.0,
    val concluido: Boolean = false,
    val status: String = "",
    val tipo: String = "",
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

    fun statusEnum(): StatusServico {
        if (status.isNotBlank()) {
            return runCatching { StatusServico.valueOf(status) }
                .getOrDefault(if (concluido) StatusServico.REALIZADO else StatusServico.PENDENTE)
        }
        return if (concluido) StatusServico.REALIZADO else StatusServico.PENDENTE
    }

    fun tipoEnum(): TipoLancamento {
        if (tipo.isNotBlank()) {
            return runCatching { TipoLancamento.valueOf(tipo) }
                .getOrDefault(TipoLancamento.ENTRADA)
        }
        return TipoLancamento.ENTRADA
    }

    val estaRealizado: Boolean
        get() = statusEnum() == StatusServico.REALIZADO

    val estaPendente: Boolean
        get() = statusEnum() == StatusServico.PENDENTE

    val estaCancelado: Boolean
        get() = statusEnum() == StatusServico.CANCELADO

    val ehEntrada: Boolean
        get() = tipoEnum() == TipoLancamento.ENTRADA

    val ehSaida: Boolean
        get() = tipoEnum() == TipoLancamento.SAIDA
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
    val receitaConfirmadaSemana: Double = 0.0,
    val receitaAConfirmarSemana: Double = 0.0,
    val receitaConfirmadaMes: Double = 0.0,
    val receitaAConfirmarMes: Double = 0.0,
    val saidasConfirmadasSemana: Double = 0.0,
    val saidasAConfirmarSemana: Double = 0.0,
    val saidasConfirmadasMes: Double = 0.0,
    val saidasAConfirmarMes: Double = 0.0,
    val totalServicosSemana: Int = 0,
    val totalServicosMes: Int = 0
) {
    val receitaSemanaAtual: Double
        get() = receitaConfirmadaSemana

    val receitaMesSelecionado: Double
        get() = receitaConfirmadaMes

    val saldoSemana: Double
        get() = receitaConfirmadaSemana - saidasConfirmadasSemana

    val saldoMes: Double
        get() = receitaConfirmadaMes - saidasConfirmadasMes
}
