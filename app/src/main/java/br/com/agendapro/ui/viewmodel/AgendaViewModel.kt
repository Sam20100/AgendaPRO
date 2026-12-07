package br.com.agendapro.ui.viewmodel

import android.app.Application
import android.content.Intent
import androidx.activity.result.IntentSenderRequest
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.com.agendapro.data.ai.GeminiAudioParser
import br.com.agendapro.data.calendar.GoogleCalendarSync
import br.com.agendapro.data.calendar.ResultadoAutorizacaoCalendario
import br.com.agendapro.data.model.ConfiancaExtracao
import br.com.agendapro.data.model.EventoCalendarioExterno
import br.com.agendapro.data.model.NotaRapida
import br.com.agendapro.data.model.OrigemCadastro
import br.com.agendapro.data.model.ResumoFinanceiro
import br.com.agendapro.data.model.Servico
import br.com.agendapro.data.repository.NotaRepository
import br.com.agendapro.data.repository.ServicoRepository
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
    val origem: OrigemCadastro = OrigemCadastro.TEXTO,
    val gravandoAudio: Boolean = false,
    val processandoIA: Boolean = false,
    val horarioInferidoPelaIA: Boolean = false,
    val confiancaIA: ConfiancaExtracao? = null,
    val erroFormulario: String? = null
)

data class AgendaUiState(
    val carregando: Boolean = true,
    val mesAtual: YearMonth = YearMonth.now(),
    val dataSelecionada: LocalDate = LocalDate.now(),
    val todosServicos: List<Servico> = emptyList(),
    val servicosDoDia: List<Servico> = emptyList(),
    val resumoFinanceiro: ResumoFinanceiro = ResumoFinanceiro(),
    val proximoServicoHoje: Servico? = null,
    val servicosPendentesHoje: Int = 0,
    val servicosConcluidosHoje: Int = 0,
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
    val pedidoConsentimentoCalendar: IntentSenderRequest? = null,
    val formulario: FormularioServicoState = FormularioServicoState(),
    val mensagemFeedback: String? = null
)

class AgendaViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ServicoRepository()
    private val notaRepository = NotaRepository()
    private val geminiParser = GeminiAudioParser(application.applicationContext)
    private val calendarSync = GoogleCalendarSync(application.applicationContext)

    private val _uiState = MutableStateFlow(AgendaUiState())
    val uiState: StateFlow<AgendaUiState> = _uiState.asStateFlow()

    private var uidAtual: String? = null
    private var observadorServicosJob: Job? = null
    private var observadorNotasJob: Job? = null
    private var tokenGoogleCalendar: String? = null

    /**
     * Acionado estritamente no evento ON_RESUME.
     * Garante autenticação, executa limpeza em lote (90 dias) e liga listeners em primeiro plano.
     */
    fun aoEntrarEmPrimeiroPlano() {
        viewModelScope.launch {
            try {
                val uid = repository.garantirUsuarioAutenticado()
                uidAtual = uid

                // Política de Expurgo: limpeza silenciosa em lote (> 90 dias)
                repository.executarExpurgo90Dias(uid)

                iniciarObservacaoFirestore(uid)
                iniciarObservacaoNotas(uid)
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

    /**
     * Acionado em ON_PAUSE para garantir zero processamento/escuta em segundo plano.
     */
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

            // Métricas de hoje para Bento Dashboard e RadialProgressRing
            val servicosHoje = servicos
                .filter { it.toLocalDateTime().toLocalDate() == hoje }
                .sortedBy { it.toLocalDateTime() }
            val pendentesHojeLista = servicosHoje.filter { !it.concluido }
            val concluidosHoje = servicosHoje.count { it.concluido }
            val proximoHoje = pendentesHojeLista
                .firstOrNull { !it.toLocalDateTime().isBefore(agora.minusMinutes(15)) }
                ?: pendentesHojeLista.firstOrNull()

            // Matriz de Densidade Trimestral (últimos 90 dias)
            val densidade90Dias = servicos
                .filter {
                    val data = it.toLocalDateTime().toLocalDate()
                    !data.isBefore(inicioJanela90Dias) && !data.isAfter(hoje)
                }
                .groupBy { it.toLocalDateTime().toLocalDate() }

            // Métricas para StatsScreen
            val taxaConclusao = if (servicos.isEmpty()) {
                0f
            } else {
                servicos.count { it.concluido }.toFloat() / servicos.size.toFloat()
            }

            val streak = calcularStreakDiasAtivos(servicos, hoje)
            val distribuicao = calcularDistribuicaoSemanal(servicos, hoje)

            state.copy(
                carregando = false,
                todosServicos = servicos,
                servicosDoDia = servicosDia,
                resumoFinanceiro = resumo,
                proximoServicoHoje = proximoHoje,
                servicosPendentesHoje = pendentesHojeLista.size,
                servicosConcluidosHoje = concluidosHoje,
                densidadeTrimestral = densidade90Dias,
                taxaConclusaoGeral = taxaConclusao,
                streakDiasAtivos = streak,
                distribuicaoSemanal = distribuicao
            )
        }
    }

    private fun calcularStreakDiasAtivos(servicos: List<Servico>, hoje: LocalDate): Int {
        val diasComConclusao = servicos
            .filter { it.concluido }
            .map { it.toLocalDateTime().toLocalDate() }
            .toSet()

        if (diasComConclusao.isEmpty()) return 0

        var cursor = if (diasComConclusao.contains(hoje)) {
            hoje
        } else if (diasComConclusao.contains(hoje.minusDays(1))) {
            hoje.minusDays(1)
        } else {
            return 0
        }

        var streak = 0
        while (diasComConclusao.contains(cursor)) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    private fun calcularDistribuicaoSemanal(
        servicos: List<Servico>,
        hoje: LocalDate
    ): List<Pair<String, Int>> {
        val inicioSemana = hoje.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
        val rotulos = listOf("DOM", "SEG", "TER", "QUA", "QUI", "SEX", "SÁB")

        return (0..6).map { deslocamento ->
            val dia = inicioSemana.plusDays(deslocamento.toLong())
            val contagem = servicos.count { it.toLocalDateTime().toLocalDate() == dia }
            rotulos[deslocamento] to contagem
        }
    }

    fun selecionarData(data: LocalDate) {
        _uiState.update { state ->
            val servicosDia = state.todosServicos.filter {
                it.toLocalDateTime().toLocalDate() == data
            }
            val externosDia = state.eventosExternosDoMes.filter {
                it.inicio.toLocalDate() == data
            }
            state.copy(
                dataSelecionada = data,
                servicosDoDia = servicosDia,
                eventosExternosDoDia = externosDia
            )
        }
    }

    fun alterarMes(deltaMeses: Long) {
        val novoMes = _uiState.value.mesAtual.plusMonths(deltaMeses)
        _uiState.update { state ->
            val resumo = repository.calcularResumoFinanceiro(
                servicos = state.todosServicos,
                mesSelecionado = novoMes
            )
            state.copy(
                mesAtual = novoMes,
                resumoFinanceiro = resumo
            )
        }

        val token = tokenGoogleCalendar
        if (token != null) {
            carregarEventosGoogleCalendar(token, novoMes)
        }
    }

    fun abrirFormularioNovoServico() {
        val dataRef = _uiState.value.dataSelecionada
        val form = FormularioServicoState(
            aberto = true,
            data = dataRef,
            hora = LocalTime.of(9, 0),
            origem = OrigemCadastro.TEXTO
        )
        atualizarFormularioEConflitos(form)
    }

    fun abrirFormularioEdicao(servico: Servico) {
        val dt = servico.toLocalDateTime()
        val form = FormularioServicoState(
            aberto = true,
            idEdicao = servico.id,
            titulo = servico.titulo,
            data = dt.toLocalDate(),
            hora = dt.toLocalTime(),
            valorTexto = if (servico.valor > 0) String.format("%.2f", servico.valor) else "",
            concluido = servico.concluido,
            origem = servico.origemEnum()
        )
        atualizarFormularioEConflitos(form)
    }

    fun fecharFormulario() {
        geminiParser.cancelarGravacao()
        _uiState.update {
            it.copy(
                formulario = FormularioServicoState(aberto = false),
                conflitosFormulario = emptyList()
            )
        }
    }

    fun atualizarCamposFormulario(
        titulo: String? = null,
        data: LocalDate? = null,
        hora: LocalTime? = null,
        valorTexto: String? = null
    ) {
        val atual = _uiState.value.formulario
        val atualizado = atual.copy(
            titulo = titulo ?: atual.titulo,
            data = data ?: atual.data,
            hora = hora ?: atual.hora,
            valorTexto = valorTexto ?: atual.valorTexto,
            erroFormulario = null
        )
        atualizarFormularioEConflitos(atualizado)
    }

    private fun atualizarFormularioEConflitos(form: FormularioServicoState) {
        val dataHora = LocalDateTime.of(form.data, form.hora)
        val conflitos = calendarSync.filtrarConflitosParaHorario(
            eventosExternos = _uiState.value.eventosExternosDoMes,
            dataHoraDesejada = dataHora
        )
        _uiState.update {
            it.copy(
                formulario = form,
                conflitosFormulario = conflitos
            )
        }
    }

    // --- Fluxo de Voz / Áudio com Gemini (Sem salvamento automático) ---

    fun iniciarGravacaoVoz() {
        try {
            geminiParser.iniciarGravacao()
            _uiState.update { state ->
                state.copy(
                    formulario = state.formulario.copy(
                        gravandoAudio = true,
                        erroFormulario = null
                    )
                )
            }
        } catch (e: Exception) {
            _uiState.update { state ->
                state.copy(
                    formulario = state.formulario.copy(
                        gravandoAudio = false,
                        erroFormulario = "Não foi possível iniciar o microfone: ${e.localizedMessage}"
                    )
                )
            }
        }
    }

    fun finalizarGravacaoEExtrairComIA() {
        val arquivo = geminiParser.pararGravacao()
        if (arquivo == null) {
            _uiState.update { state ->
                state.copy(
                    formulario = state.formulario.copy(
                        gravandoAudio = false,
                        erroFormulario = "Áudio muito curto. Mantenha o botão pressionado enquanto fala."
                    )
                )
            }
            return
        }

        _uiState.update { state ->
            state.copy(
                formulario = state.formulario.copy(
                    gravandoAudio = false,
                    processandoIA = true,
                    erroFormulario = null
                )
            )
        }

        viewModelScope.launch {
            try {
                val resultado = geminiParser.extrairServicoDoAudio(arquivo)
                val dataHoraExtraida = runCatching {
                    LocalDateTime.parse(
                        resultado.dataHoraISO,
                        DateTimeFormatter.ISO_LOCAL_DATE_TIME
                    )
                }.getOrElse {
                    LocalDateTime.of(_uiState.value.dataSelecionada, LocalTime.of(9, 0))
                }

                // Preenche o formulário para revisão do usuário (NÃO salva automaticamente)
                val formPreenchido = _uiState.value.formulario.copy(
                    titulo = resultado.titulo,
                    data = dataHoraExtraida.toLocalDate(),
                    hora = dataHoraExtraida.toLocalTime(),
                    valorTexto = if (resultado.valor > 0.0) {
                        String.format("%.2f", resultado.valor)
                    } else {
                        ""
                    },
                    origem = OrigemCadastro.VOZ,
                    processandoIA = false,
                    horarioInferidoPelaIA = resultado.horarioInferido,
                    confiancaIA = resultado.confiancaExtracao,
                    erroFormulario = null
                )
                atualizarFormularioEConflitos(formPreenchido)
            } catch (e: Exception) {
                _uiState.update { state ->
                    state.copy(
                        formulario = state.formulario.copy(
                            processandoIA = false,
                            erroFormulario = "Falha ao interpretar áudio com Gemini: ${e.localizedMessage}"
                        )
                    )
                }
            }
        }
    }

    fun confirmarESalvarFormulario() {
        val uid = uidAtual ?: return
        val form = _uiState.value.formulario

        if (form.titulo.isBlank()) {
            _uiState.update {
                it.copy(formulario = form.copy(erroFormulario = "Informe a descrição do serviço."))
            }
            return
        }

        val valorNumerico = form.valorTexto
            .replace("R$", "", ignoreCase = true)
            .replace(" ", "")
            .replace(",", ".")
            .toDoubleOrNull() ?: 0.0

        val dataHoraFinal = LocalDateTime.of(form.data, form.hora)

        viewModelScope.launch {
            try {
                repository.salvarServico(
                    uid = uid,
                    idExistente = form.idEdicao,
                    titulo = form.titulo,
                    dataHora = dataHoraFinal,
                    valor = valorNumerico,
                    concluido = form.concluido,
                    origem = form.origem
                )
                _uiState.update {
                    it.copy(
                        formulario = FormularioServicoState(aberto = false),
                        conflitosFormulario = emptyList(),
                        dataSelecionada = form.data,
                        mesAtual = YearMonth.from(form.data),
                        mensagemFeedback = "Serviço salvo na agenda."
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        formulario = form.copy(
                            erroFormulario = "Erro ao salvar serviço: ${e.localizedMessage}"
                        )
                    )
                }
            }
        }
    }

    fun alternarConclusaoServico(servico: Servico) {
        val uid = uidAtual ?: return
        viewModelScope.launch {
            runCatching {
                repository.alternarConclusao(uid, servico.id, !servico.concluido)
            }.onFailure { erro ->
                _uiState.update {
                    it.copy(mensagemFeedback = "Erro ao atualizar status: ${erro.localizedMessage}")
                }
            }
        }
    }

    fun excluirServico(servico: Servico) {
        val uid = uidAtual ?: return
        viewModelScope.launch {
            runCatching {
                repository.excluirServico(uid, servico.id)
            }.onSuccess {
                _uiState.update { it.copy(mensagemFeedback = "Serviço removido.") }
            }.onFailure { erro ->
                _uiState.update {
                    it.copy(mensagemFeedback = "Erro ao excluir serviço: ${erro.localizedMessage}")
                }
            }
        }
    }

    // --- Notas Rápidas (Offline-First Firestore) ---

    fun adicionarNota(texto: String) {
        val uid = uidAtual ?: return
        val textoLimpo = texto.trim()
        if (textoLimpo.isEmpty()) return

        viewModelScope.launch {
            runCatching {
                notaRepository.adicionarNota(uid, textoLimpo)
            }.onFailure { erro ->
                _uiState.update {
                    it.copy(mensagemFeedback = "Erro ao salvar nota: ${erro.localizedMessage}")
                }
            }
        }
    }

    fun excluirNota(id: String) {
        val uid = uidAtual ?: return
        viewModelScope.launch {
            runCatching {
                notaRepository.excluirNota(uid, id)
            }.onFailure { erro ->
                _uiState.update {
                    it.copy(mensagemFeedback = "Erro ao excluir nota: ${erro.localizedMessage}")
                }
            }
        }
    }

    // --- Sincronização Restrita (Leitura) com Google Calendar ---

    fun sincronizarGoogleCalendarSobDemanda() {
        viewModelScope.launch {
            _uiState.update { it.copy(carregandoGoogleCalendar = true) }
            try {
                when (val auth = calendarSync.verificarOuSolicitarAutorizacao()) {
                    is ResultadoAutorizacaoCalendario.Autorizado -> {
                        tokenGoogleCalendar = auth.accessToken
                        carregarEventosGoogleCalendar(auth.accessToken, _uiState.value.mesAtual)
                    }
                    is ResultadoAutorizacaoCalendario.PrecisaConsentimento -> {
                        _uiState.update {
                            it.copy(
                                carregandoGoogleCalendar = false,
                                pedidoConsentimentoCalendar = auth.intentSenderRequest
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        carregandoGoogleCalendar = false,
                        mensagemFeedback = "Google Calendar: ${e.localizedMessage}"
                    )
                }
            }
        }
    }

    fun processarRetornoConsentimentoCalendar(resultCode: Int, data: Intent?) {
        _uiState.update { it.copy(pedidoConsentimentoCalendar = null) }
        val token = calendarSync.extrairTokenDoResultado(resultCode, data)
        if (token == null) {
            _uiState.update {
                it.copy(
                    carregandoGoogleCalendar = false,
                    mensagemFeedback = "Permissão de leitura do Google Calendar não concedida."
                )
            }
            return
        }
        tokenGoogleCalendar = token
        carregarEventosGoogleCalendar(token, _uiState.value.mesAtual)
    }

    private fun carregarEventosGoogleCalendar(accessToken: String, mes: YearMonth) {
        viewModelScope.launch {
            _uiState.update { it.copy(carregandoGoogleCalendar = true) }
            try {
                val eventos = calendarSync.consultarEventosEFeriadosDoMes(accessToken, mes)
                _uiState.update { state ->
                    val eventosDia = eventos.filter {
                        it.inicio.toLocalDate() == state.dataSelecionada
                    }
                    val conflitosForm = if (state.formulario.aberto) {
                        calendarSync.filtrarConflitosParaHorario(
                            eventosExternos = eventos,
                            dataHoraDesejada = LocalDateTime.of(
                                state.formulario.data,
                                state.formulario.hora
                            )
                        )
                    } else {
                        emptyList()
                    }
                    state.copy(
                        googleCalendarConectado = true,
                        carregandoGoogleCalendar = false,
                        eventosExternosDoMes = eventos,
                        eventosExternosDoDia = eventosDia,
                        conflitosFormulario = conflitosForm,
                        mensagemFeedback = "Google Calendar verificado (somente leitura)."
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        carregandoGoogleCalendar = false,
                        mensagemFeedback = "Falha ao ler Google Calendar: ${e.localizedMessage}"
                    )
                }
            }
        }
    }

    fun limparFeedback() {
        _uiState.update { it.copy(mensagemFeedback = null) }
    }

    override fun onCleared() {
        super.onCleared()
        aoSairDoPrimeiroPlano()
    }
}
