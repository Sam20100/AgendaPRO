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

data class FormularioServicoState(
    val aberto: Boolean = false,
    val idEdicao: String? = null,
    val titulo: String = "",
    val data: LocalDate = LocalDate.now(),
    val hora: LocalTime = LocalTime.of(9, 0),
    val valorTexto: String = "",
    val concluido: Boolean = false,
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
    val formulario: FormularioServicoState = FormularioServicoState(),
    val mensagemFeedback: String? = null
)

class AgendaViewModel(application: Application) : AndroidViewModel(application) {

    private companion object {
        const val PREFS_NAME = "agendapro_prefs"
        const val KEY_MODO_USO = "modo_uso_app"
    }

    private val prefs = application.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val repository = ServicoRepository()
    private val notaRepository = NotaRepository()
    private val geminiParser = GeminiAudioParser(application.applicationContext)
    private val calendarSync = GoogleCalendarSync(application.applicationContext)
    private val updateManager = AppUpdateManager(application.applicationContext)

    private val _uiState = MutableStateFlow(AgendaUiState(modoUso = carregarModoUsoSalvo()))
    val uiState: StateFlow<AgendaUiState> = _uiState.asStateFlow()

    private var uidAtual: String? = null
    private var observadorServicosJob: Job? = null
    private var observadorNotasJob: Job? = null

    private fun carregarModoUsoSalvo(): ModoUsoApp {
        val salvo = prefs.getString(KEY_MODO_USO, ModoUsoApp.PRESTADOR.name)
        return runCatching { ModoUsoApp.valueOf(salvo ?: ModoUsoApp.PRESTADOR.name) }
            .getOrDefault(ModoUsoApp.PRESTADOR)
    }

    fun alterarModoUso(modo: ModoUsoApp) {
        prefs.edit().putString(KEY_MODO_USO, modo.name).apply()
        val labelModo = if (modo == ModoUsoApp.FINANCEIRO) "Entradas & Saídas" else "Agenda & Serviços"
        _uiState.update {
            it.copy(
                modoUso = modo,
                mensagemFeedback = "Modo alterado para: $labelModo."
            )
        }
    }

    fun aoEntrarEmPrimeiroPlano() {
        viewModelScope.launch {
            try {
                val uid = repository.garantirUsuarioAutenticado()
                uidAtual = uid

                repository.executarExpurgo90Dias(uid)
                updateManager.limparApksObsoletos()

                iniciarObservacaoFirestore(uid)
                iniciarObservacaoNotas(uid)

                if (calendarSync.temPermissaoLeitura()) {
                    carregarEventosCalendarioLocal(_uiState.value.mesAtual, notificarSucesso = false)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        carregando = false,
                        mensagemFeedback = "Erro ao iniciar dados locais/nuvem: ${e.localizedMessage}"
                    )
                }
            }
        }
    }

    fun aoSairDoPrimeiroPlano() {
        observadorServicosJob?.cancel()
        observadorServicosJob = null
        observadorNotasJob?.cancel()
        observadorNotasJob = null

        if (_uiState.value.formulario.gravandoAudio) {
            geminiParser.cancelarGravacao()
            _uiState.update { state ->
                state.copy(
                    formulario = state.formulario.copy(
                        gravandoAudio = false,
                        processandoIA = false
                    )
                )
            }
        }
    }

    private fun iniciarObservacaoFirestore(uid: String) {
        observadorServicosJob?.cancel()
        observadorServicosJob = viewModelScope.launch {
            repository.observarServicos(uid)
                .catch { erro ->
                    _uiState.update {
                        it.copy(
                            carregando = false,
                            mensagemFeedback = "Falha na sincronização Firestore: ${erro.localizedMessage}"
                        )
                    }
                }
                .collect { servicos ->
                    atualizarEstadoComServicos(servicos)
                }
        }
    }

    private fun iniciarObservacaoNotas(uid: String) {
        observadorNotasJob?.cancel()
        observadorNotasJob = viewModelScope.launch {
            notaRepository.observarNotas(uid)
                .catch { erro ->
                    _uiState.update {
                        it.copy(
                            mensagemFeedback = "Falha ao sincronizar notas: ${erro.localizedMessage}"
                        )
                    }
                }
                .collect { notas ->
                    _uiState.update { it.copy(notasRapidas = notas) }
                }
        }
    }

    private fun atualizarEstadoComServicos(servicos: List<Servico>) {
        val hoje = LocalDate.now()
        val agora = LocalDateTime.now()
        val inicioJanela90Dias = hoje.minusDays(89)

        _uiState.update { state ->
            val servicosDia = servicos.filter {
                it.toLocalDateTime().toLocalDate() == state.dataSelecionada
            }
            val resumo = repository.calcularResumoFinanceiro(
                servicos = servicos,
                mesSelecionado = state.mesAtual,
                hoje = hoje
            )

            val servicosHoje = servicos
                .filter { it.toLocalDateTime().toLocalDate() == hoje }
                .sortedBy { it.toLocalDateTime() }
            val pendentesHojeLista = servicosHoje.filter { it.estaPendente }
            val concluidosHoje = servicosHoje.count { it.estaRealizado }
            val proximoHoje = pendentesHojeLista
                .firstOrNull { !it.toLocalDateTime().isBefore(agora.minusMinutes(15)) }
                ?: pendentesHojeLista.firstOrNull()

            val densidade90Dias = servicos
                .filter {
                    val data = it.toLocalDateTime().toLocalDate()
                    !data.isBefore(inicioJanela90Dias) && !data.isAfter(hoje) && !it.estaCancelado
                }
                .groupBy { it.toLocalDateTime().toLocalDate() }

            val servicosValidos = servicos.filter { !it.estaCancelado }
            val taxaConclusao = if (servicosValidos.isEmpty()) {
                0f
            } else {
                servicosValidos.count { it.estaRealizado }.toFloat() / servicosValidos.size.toFloat()
            }

            val streak = calcularStreakDiasAtivos(servicos, hoje)
            val distribuicao = calcularDistribuicaoSemanal(servicosValidos, hoje)

            state.copy(
                carregando = false,
                todosServicos = servicos,
                servicosDoDia = servicosDia,
                resumoFinanceiro = resumo,
                proximoServicoHoje = proximoHoje,
                servicosPendentesHoje = pendentesHojeLista.size,
                servicosConcluidosHoje = concluidosHoje,
                servicosPendentesTriagemHoje = pendentesHojeLista,
                densidadeTrimestral = densidade90Dias,
                taxaConclusaoGeral = taxaConclusao,
                streakDiasAtivos = streak,
                distribuicaoSemanal = distribuicao
            )
        }
    }

    private fun calcularStreakDiasAtivos(servicos: List<Servico>, hoje: LocalDate): Int {

