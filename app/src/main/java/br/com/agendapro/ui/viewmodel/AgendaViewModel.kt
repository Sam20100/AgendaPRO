package br.com.agendapro.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.com.agendapro.data.ai.GeminiAudioParser
import br.com.agendapro.data.calendar.GoogleCalendarSync
import br.com.agendapro.data.model.ConfiancaExtracao
import br.com.agendapro.data.model.EventoCalendarioExterno
import br.com.agendapro.data.model.ModoUsoApp
import br.com.agendapro.data.model.NotaRapida
import br.com.agendapro.data.model.OrigemCadastro
import br.com.agendapro.data.model.ResumoFinanceiro
import br.com.agendapro.data.model.Servico
import br.com.agendapro.data.model.StatusServico
import br.com.agendapro.data.model.TipoLancamento
import br.com.agendapro.data.repository.NotaRepository
import br.com.agendapro.data.repository.ServicoRepository
import br.com.agendapro.data.update.AppUpdateManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

data class FormularioServicoState(
    val aberto: Boolean = false,
    val idEdicao: String? = null,
    val titulo: String = "",
    val data: LocalDate = LocalDate.now(),
    val hora: LocalTime = LocalTime.of(9, 0),
    val valorTexto: String = "",
    val concluido: Boolean = false,
    val status: StatusServico = StatusServico.PENDENTE,
    val tipo: TipoLancamento = TipoLancamento.ENTRADA,
    val origem: OrigemCadastro = OrigemCadastro.TEXTO,
    val gravandoAudio: Boolean = false,
    val processandoIA: Boolean = false,
    val horarioInferidoPelaIA: Boolean = false,
    val confiancaIA: ConfiancaExtracao? = null,
    val erroFormulario: String? = null
)

data class AgendaUiState(
    val carregando: Boolean = true,
    val modoUso: ModoUsoApp = ModoUsoApp.PRESTADOR,
    val modoUsoDefinido: Boolean = true,
    val mesAtual: YearMonth = YearMonth.now(),
    val dataSelecionada: LocalDate = LocalDate.now(),
    val todosServicos: List<Servico> = emptyList(),
    val servicosDoDia: List<Servico> = emptyList(),
    val resumoFinanceiro: ResumoFinanceiro = ResumoFinanceiro(),
    val proximoServicoHoje: Servico? = null,
    val servicosPendentesHoje: Int = 0,
    val servicosConcluidosHoje: Int = 0,
    val servicosPendentesTriagemHoje: List<Servico> = emptyList(),
    val triagemHojeDispensada: Boolean = false,
    val densidadeTrimestral: Map<LocalDate, List<Servico>> = emptyMap(),
    val taxaConclusaoGeral: Float = 0f,
    val streakDiasAtivos: Int = 0,
    val distribuicaoSemanal: List<Pair<String, Int>> = emptyList(),
    val notasRapidas: List<NotaRapida> = emptyList(),
    val googleCalendarConectado: Boolean = false,
    val carregandoGoogleCalendar: Boolean = false,
    val eventosExternosDoMes: List<EventoCalendarioExterno> = emptyList(),
    val eventosExternosDoDia: List<EventoCalendarioExterno> = emptyList(),
    val conflitosFormulario: List<EventoCalendarioExterno> = emptyList(),
    val pedirPermissaoCalendario: Boolean = false,
    val formulario: Formulario
