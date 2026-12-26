package br.com.agendapro.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.com.agendapro.data.ai.GeminiAudioParser
import br.com.agendapro.data.calendar.GoogleCalendarSync
import br.com.agendapro.data.model.ConfiancaExtracao
import br.com.agendapro.data.model.EventoCalendarioExterno
import br.com.agendapro.data.model.MetasFinanceirasConfig
import br.com.agendapro.data.model.ModoUsoApp
import br.com.agendapro.data.model.NotaRapida
import br.com.agendapro.data.model.OrigemCadastro
import br.com.agendapro.data.model.ProgressoMeta
import br.com.agendapro.data.model.ResumoFinanceiro
import br.com.agendapro.data.model.ResumoTrimestral
import br.com.agendapro.data.model.Servico
import br.com.agendapro.data.model.StatusServico
import br.com.agendapro.data.model.TipoLancamento
import br.com.agendapro.data.repository.FechamentoTrimestralRepository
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
    val metasFinanceiras: MetasFinanceirasConfig = MetasFinanceirasConfig(),
    val progressosMetas: List<ProgressoMeta> = emptyList(),
    val saldoCicloAtual90d: Double = 0.0,
    val resumosTrimestrais: List<ResumoTrimestral> = emptyList(),
    val resumoTrimestralParaExibir: ResumoTrimestral? = null,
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
        const val KEY_MODO_USO_DEFINIDO = "modo_uso_definido"
    }

    private val prefs = application.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val repository = ServicoRepository()
    private val notaRepository = NotaRepository()
    private val fechamentoRepository = FechamentoTrimestralRepository(application.applicationContext)
    private val geminiParser = GeminiAudioParser(application.applicationContext)
    private val calendarSync = GoogleCalendarSync(application.applicationContext)
    private val updateManager = AppUpdateManager(application.applicationContext)

    private val _uiState = MutableStateFlow(
        AgendaUiState(
            modoUso = carregarModoUsoSalvo(),
            modoUsoDefinido = prefs.getBoolean(KEY_MODO_USO_DEFINIDO, false),
            metasFinanceiras = fechamentoRepository.carregarMetas()
        )
    )
    val uiState: StateFlow<AgendaUiState> = _uiState.asStateFlow()

    private var uidAtual: String? = null
    private var observadorServicosJob: Job? = null
    private var observadorNotasJob: Job? = null
    private var jaAvaliouFechamentoSessao = false
    private var consolidacaoEmAndamento = false

    private fun carregarModoUsoSalvo(): ModoUsoApp {
        val salvo = prefs.getString(KEY_MODO_USO, ModoUsoApp.PRESTADOR.name)
        return runCatching { ModoUsoApp.valueOf(salvo ?: ModoUsoApp.PRESTADOR.name) }
            .getOrDefault(ModoUsoApp.PRESTADOR)
    }

    private fun parseValorMonetario(texto: String): Double? {
        val limpo = texto
            .replace("R$", "", ignoreCase = true)
            .replace("\\s".toRegex(), "")
            .trim()

        if (limpo.isEmpty()) return 0.0

        val normalizado = when {
            limpo.contains(",") && limpo.contains(".") -> {
                limpo.replace(".", "").replace(",", ".")
            }
            limpo.contains(",") -> {
                limpo.replace(",", ".")
            }
            else -> limpo
        }

        return normalizado.toDoubleOrNull()?.takeIf { it >= 0.0 && it.isFinite() }
    }

    private fun calcularSaldoCicloAtual(
        servicos: List<Servico>,
        hoje: LocalDate = LocalDate.now()
    ): Double {
        val inicioJanela = hoje.minusDays(90)
        val doCiclo = servicos.filter {
            !it.estaCancelado &&
                it.estaRealizado &&
                !it.toLocalDateTime().toLocalDate().isBefore(inicioJanela)
        }
        val entradas = doCiclo.filter { !it.ehSaida }.sumOf { it.valor }
        val saidas = doCiclo.filter { it.ehSaida }.sumOf { it.valor }
        return entradas - saidas
    }

    private fun calcularProgressosMetas(
        metas: MetasFinanceirasConfig,
        saldoCicloAtual: Double,
        resumos: List<ResumoTrimestral>
    ): List<ProgressoMeta> {
        val saldoAnterior1Trim = resumos.take(1).sumOf { it.saldoLiquido }
        val saldoAnterior3Trim = resumos.take(3).sumOf { it.saldoLiquido }

        return listOfNotNull(
            if (metas.meta3Meses > 0.0) {
                ProgressoMeta(
                    titulo = "Meta de 3 Meses",
                    periodoLabel = "Ciclo atual (90 dias)",
                    valorAtual = saldoCicloAtual,
                    valorMeta = metas.meta3Meses
                )
            } else {
                null
            },
            if (metas.meta6Meses > 0.0) {
                val qtdTrim = minOf(resumos.size, 1)
                val label = if (qtdTrim > 0) {
                    "Ciclo atual + último trimestre"
                } else {
                    "Ciclo atual (aguardando 1º tri)"
                }
                ProgressoMeta(
                    titulo = "Meta de 6 Meses",
                    periodoLabel = label,
                    valorAtual = saldoCicloAtual + saldoAnterior1Trim,
                    valorMeta = metas.meta6Meses
                )
            } else {
                null
            },
            if (metas.meta1Ano > 0.0) {
                val qtdTrim = minOf(resumos.size, 3)
                val label = if (qtdTrim > 0) {
                    "Ciclo atual + $qtdTrim tri(s) na nuvem"
                } else {
                    "Ciclo atual (aguardando histórico)"
                }
                ProgressoMeta(
                    titulo = "Meta de 1 Ano",
                    periodoLabel = label,
                    valorAtual = saldoCicloAtual + saldoAnterior3Trim,
                    valorMeta = metas.meta1Ano
                )
            } else {
                null
            }
        )
    }

    private fun carregarResumosTrimestrais(uid: String) {
        viewModelScope.launch {
            val resumos = fechamentoRepository.carregarUltimosResumos(uid)
            _uiState.update { state ->
                state.copy(
                    resumosTrimestrais = resumos,
                    progressosMetas = calcularProgressosMetas(
                        metas = state.metasFinanceiras,
                        saldoCicloAtual = state.saldoCicloAtual90d,
                        resumos = resumos
                    )
                )
            }
        }
    }

    private fun avaliarEExecutarFechamentoTrimestral(uid: String, servicos: List<Servico>) {
        if (consolidacaoEmAndamento) return
        jaAvaliouFechamentoSessao = true
        consolidacaoEmAndamento = true

        viewModelScope.launch {
            try {
                fechamentoRepository.consolidarEExportarTrimestresAntigos(uid, servicos)
                    .onSuccess { resultado ->
                        if (resultado.idsParaExpurgar.isNotEmpty()) {
                            resultado.idsParaExpurgar.forEach { idAntigo ->
                                repository.excluirServico(uid, idAntigo)
                            }
                        }

                        if (resultado.ultimoResumo != null) {
                            val resumosAtualizados = fechamentoRepository.carregarUltimosResumos(uid)
                            val deveNotificar = resultado.ultimoResumo.id !=
                                fechamentoRepository.obterUltimoResumoExibido()

                            _uiState.update { state ->
                                state.copy(
                                    resumosTrimestrais = resumosAtualizados,
                                    progressosMetas = calcularProgressosMetas(
                                        metas = state.metasFinanceiras,
                                        saldoCicloAtual = state.saldoCicloAtual90d,
                                        resumos = resumosAtualizados
                                    ),
                                    resumoTrimestralParaExibir = if (deveNotificar) {
                                        resultado.ultimoResumo
                                    } else {
                                        state.resumoTrimestralParaExibir
                                    }
                                )
                            }
                        }
                    }
                    .onFailure { erro ->
                        _uiState.update {
                            it.copy(
                                mensagemFeedback = "Falha ao consolidar trimestre na nuvem: ${erro.localizedMessage}"
                            )
                        }
                    }
            } finally {
                consolidacaoEmAndamento = false
            }
        }
    }

    fun definirModoInicial(modo: ModoUsoApp) {
        prefs.edit()
            .putString(KEY_MODO_USO, modo.name)
            .putBoolean(KEY_MODO_USO_DEFINIDO, true)
            .apply()
        val labelModo = if (modo == ModoUsoApp.FINANCEIRO) "Dashboard Financeiro" else "Modo Completo"
        _uiState.update {
            it.copy(
                modoUso = modo,
                modoUsoDefinido = true,
                mensagemFeedback = "Configurado como: $labelModo."
            )
        }
        if (modo == ModoUsoApp.FINANCEIRO) {
            jaAvaliouFechamentoSessao = false
            uidAtual?.let { uid ->
                carregarResumosTrimestrais(uid)
                if (_uiState.value.todosServicos.isNotEmpty()) {
                    avaliarEExecutarFechamentoTrimestral(uid, _uiState.value.todosServicos)
                }
            }
        }
    }

    fun alterarModoUso(modo: ModoUsoApp) {
        prefs.edit()
            .putString(KEY_MODO_USO, modo.name)
            .putBoolean(KEY_MODO_USO_DEFINIDO, true)
            .apply()
        val labelModo = if (modo == ModoUsoApp.FINANCEIRO) "Dashboard Financeiro" else "Modo Completo"
        _uiState.update {
            it.copy(
                modoUso = modo,
                modoUsoDefinido = true,
                mensagemFeedback = "Modo alterado para: $labelModo."
            )
        }
        if (modo == ModoUsoApp.FINANCEIRO) {
            jaAvaliouFechamentoSessao = false
            uidAtual?.let { uid ->
                carregarResumosTrimestrais(uid)
                if (_uiState.value.todosServicos.isNotEmpty()) {
                    avaliarEExecutarFechamentoTrimestral(uid, _uiState.value.todosServicos)
                }
            }
        }
    }

    fun salvarMetasFinanceiras(
        meta3MesesTexto: String,
        meta6MesesTexto: String,
        meta1AnoTexto: String
    ): Boolean {
        val m3 = parseValorMonetario(meta3MesesTexto)
        val m6 = parseValorMonetario(meta6MesesTexto)
        val m12 = parseValorMonetario(meta1AnoTexto)

        if (m3 == null || m6 == null || m12 == null) {
            _uiState.update {
                it.copy(
                    mensagemFeedback = "Valor de meta inválido. Utilize formatos como 1500,00 ou 2.500,00."
                )
            }
            return false
        }

        val config = MetasFinanceirasConfig(
            meta3Meses = m3,
            meta6Meses = m6,
            meta1Ano = m12
        )
        fechamentoRepository.salvarMetas(config)

        _uiState.update { state ->
            state.copy(
                metasFinanceiras = config,
                progressosMetas = calcularProgressosMetas(
                    metas = config,
                    saldoCicloAtual = state.saldoCicloAtual90d,
                    resumos = state.resumosTrimestrais
                ),
                mensagemFeedback = "Metas financeiras atualizadas."
            )
        }
        return true
    }

    fun abrirResumoTrimestral(resumo: ResumoTrimestral) {
        _uiState.update { it.copy(resumoTrimestralParaExibir = resumo) }
    }

    fun dispensarResumoTrimestral() {
        val atual = _uiState.value.resumoTrimestralParaExibir
        if (atual != null && atual.id.isNotBlank()) {
            fechamentoRepository.marcarResumoComoExibido(atual.id)
        }
        _uiState.update { it.copy(resumoTrimestralParaExibir = null) }
    }

    fun aoEntrarEmPrimeiroPlano() {
        viewModelScope.launch {
            try {
                val uid = repository.garantirUsuarioAutenticado()
                uidAtual = uid

                // No Modo Completo executa o expurgo direto de 90 dias.
                // No Dashboard Financeiro o expurgo ocorre somente APÓS consolidar
                // e confirmar o envio do trimestre para a nuvem.
                if (_uiState.value.modoUso == ModoUsoApp.PRESTADOR) {
                    repository.executarExpurgo90Dias(uid)
                } else {
                    carregarResumosTrimestrais(uid)
                }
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

        if (!consolidacaoEmAndamento) {
            jaAvaliouFechamentoSessao = false
        }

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

                    if (_uiState.value.modoUso == ModoUsoApp.FINANCEIRO &&
                        !jaAvaliouFechamentoSessao &&
                        !consolidacaoEmAndamento &&
                        servicos.isNotEmpty()
                    ) {
                        avaliarEExecutarFechamentoTrimestral(uid, servicos)
                    }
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
        val saldoCiclo = calcularSaldoCicloAtual(servicos, hoje)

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
                saldoCicloAtual90d = saldoCiclo,
                progressosMetas = calcularProgressosMetas(
                    metas = state.metasFinanceiras,
                    saldoCicloAtual = saldoCiclo,
                    resumos = state.resumosTrimestrais
                ),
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
        val diasComConclusao = servicos
            .filter { it.estaRealizado }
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

    fun confirmarServicoTriagem(
        servico: Servico,
        tituloAtualizado: String,
        valorAtualizadoTexto: String
    ) {
        val uid = uidAtual ?: return
        val valorNumerico = parseValorMonetario(valorAtualizadoTexto) ?: servico.valor

        viewModelScope.launch {
            repository.atualizarStatusServico(
                uid = uid,
                servicoId = servico.id,
                novoStatus = StatusServico.REALIZADO,
                novoTitulo = tituloAtualizado.ifBlank { servico.titulo },
                novoValor = valorNumerico
            ).onSuccess {
                val msg = if (servico.ehSaida) {
                    "Saída confirmada e abatida do saldo."
                } else {
                    "Confirmado e contabilizado na receita."
                }
                _uiState.update { it.copy(mensagemFeedback = msg) }
            }.onFailure { erro ->
                _uiState.update {
                    it.copy(mensagemFeedback = "Erro ao confirmar: ${erro.localizedMessage}")
                }
            }
        }
    }

    fun marcarServicoNaoRealizado(servico: Servico) {
        val uid = uidAtual ?: return
        viewModelScope.launch {
            repository.atualizarStatusServico(
                uid = uid,
                servicoId = servico.id,
                novoStatus = StatusServico.CANCELADO
            ).onSuccess {
                _uiState.update {
                    it.copy(mensagemFeedback = "Marcado como não realizado na data.")
                }
            }.onFailure { erro ->
                _uiState.update {
                    it.copy(mensagemFeedback = "Erro ao atualizar registro: ${erro.localizedMessage}")
                }
            }
        }
    }

    fun dispensarTriagemHoje() {
        _uiState.update { it.copy(triagemHojeDispensada = true) }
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

        if (calendarSync.temPermissaoLeitura()) {
            carregarEventosCalendarioLocal(novoMes, notificarSucesso = false)
        }
    }

    fun abrirFormularioNovoServico() {
        val dataRef = _uiState.value.dataSelecionada
        val form = FormularioServicoState(
            aberto = true,
            data = dataRef,
            hora = LocalTime.of(9, 0),
            status = StatusServico.PENDENTE,
            tipo = TipoLancamento.ENTRADA,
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
            valorTexto = if (servico.valor > 0) String.format(Locale.US, "%.2f", servico.valor) else "",
            concluido = servico.estaRealizado,
            status = servico.statusEnum(),
            tipo = servico.tipoEnum(),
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
        valorTexto: String? = null,
        tipo: TipoLancamento? = null
    ) {
        val atual = _uiState.value.formulario
        val atualizado = atual.copy(
            titulo = titulo ?: atual.titulo,
            data = data ?: atual.data,
            hora = hora ?: atual.hora,
            valorTexto = valorTexto ?: atual.valorTexto,
            tipo = tipo ?: atual.tipo,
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

                val formPreenchido = _uiState.value.formulario.copy(
                    titulo = resultado.titulo,
                    data = dataHoraExtraida.toLocalDate(),
                    hora = dataHoraExtraida.toLocalTime(),
                    valorTexto = if (resultado.valor > 0.0) {
                        String.format(Locale.US, "%.2f", resultado.valor)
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
        val ehModoFinanceiro = _uiState.value.modoUso == ModoUsoApp.FINANCEIRO

        if (form.titulo.isBlank()) {
            val erroMsg = if (ehModoFinanceiro) {
                "Informe a descrição do lançamento."
            } else {
                "Informe a descrição do serviço."
            }
            _uiState.update {
                it.copy(formulario = form.copy(erroFormulario = erroMsg))
            }
            return
        }

        val valorNumerico = parseValorMonetario(form.valorTexto)
        if (valorNumerico == null) {
            _uiState.update {
                it.copy(
                    formulario = form.copy(
                        erroFormulario = "Valor inválido. Use um número como 150,00 ou 1.250,00."
                    )
                )
            }
            return
        }

        val dataHoraFinal = LocalDateTime.of(form.data, form.hora)
        val statusFinal = if (form.idEdicao != null) {
            form.status
        } else if (form.concluido) {
            StatusServico.REALIZADO
        } else {
            StatusServico.PENDENTE
        }

        viewModelScope.launch {
            repository.salvarServico(
                uid = uid,
                idExistente = form.idEdicao,
                titulo = form.titulo,
                dataHora = dataHoraFinal,
                valor = valorNumerico,
                concluido = statusFinal == StatusServico.REALIZADO,
                origem = form.origem,
                statusExplicito = statusFinal,
                tipo = form.tipo
            ).onSuccess {
                val msgSucesso = when {
                    ehModoFinanceiro && form.tipo == TipoLancamento.SAIDA -> "Saída registrada."
                    ehModoFinanceiro -> "Entrada registrada."
                    else -> "Serviço salvo na agenda."
                }

                _uiState.update {
                    it.copy(
                        formulario = FormularioServicoState(aberto = false),
                        conflitosFormulario = emptyList(),
                        dataSelecionada = form.data,
                        mesAtual = YearMonth.from(form.data),
                        mensagemFeedback = msgSucesso
                    )
                }
            }.onFailure { e ->
                _uiState.update {
                    it.copy(
                        formulario = form.copy(
                            erroFormulario = "Erro ao salvar registro: ${e.localizedMessage}"
                        )
                    )
                }
            }
        }
    }

    fun alternarConclusaoServico(servico: Servico) {
        val uid = uidAtual ?: return
        viewModelScope.launch {
            repository.alternarConclusao(uid, servico.id, !servico.estaRealizado)
                .onFailure { erro ->
                    _uiState.update {
                        it.copy(mensagemFeedback = "Erro ao atualizar status: ${erro.localizedMessage}")
                    }
                }
        }
    }

    fun excluirServico(servico: Servico) {
        val uid = uidAtual ?: return
        viewModelScope.launch {
            repository.excluirServico(uid, servico.id)
                .onSuccess {
                    _uiState.update { it.copy(mensagemFeedback = "Registro removido.") }
                }
                .onFailure { erro ->
                    _uiState.update {
                        it.copy(mensagemFeedback = "Erro ao excluir registro: ${erro.localizedMessage}")
                    }
                }
        }
    }

    fun adicionarNota(texto: String) {
        val uid = uidAtual ?: return
        val textoLimpo = texto.trim()
        if (textoLimpo.isEmpty()) return

        viewModelScope.launch {
            notaRepository.adicionarNota(uid, textoLimpo)
                .onFailure { erro ->
                    _uiState.update {
                        it.copy(mensagemFeedback = "Erro ao salvar nota: ${erro.localizedMessage}")
                    }
                }
        }
    }

    fun excluirNota(id: String) {
        val uid = uidAtual ?: return
        viewModelScope.launch {
            notaRepository.excluirNota(uid, id)
                .onFailure { erro ->
                    _uiState.update {
                        it.copy(mensagemFeedback = "Erro ao excluir nota: ${erro.localizedMessage}")
                    }
                }
        }
    }

    fun sincronizarGoogleCalendarSobDemanda() {
        if (calendarSync.temPermissaoLeitura()) {
            carregarEventosCalendarioLocal(_uiState.value.mesAtual, notificarSucesso = true)
        } else {
            _uiState.update { it.copy(pedirPermissaoCalendario = true) }
        }
    }

    fun processarRetornoPermissaoCalendar(concedida: Boolean) {
        _uiState.update { it.copy(pedirPermissaoCalendario = false) }
        if (!concedida) {
            _uiState.update {
                it.copy(
                    carregandoGoogleCalendar = false,
                    mensagemFeedback = "Permissão de leitura do calendário não concedida."
                )
            }
            return
        }
        carregarEventosCalendarioLocal(_uiState.value.mesAtual, notificarSucesso = true)
    }

    private fun carregarEventosCalendarioLocal(mes: YearMonth, notificarSucesso: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(carregandoGoogleCalendar = true) }
            try {
                val eventos = calendarSync.consultarEventosDoMesLocal(mes)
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
                        mensagemFeedback = if (notificarSucesso) {
                            "Calendário do sistema sincronizado (${eventos.size} evento(s))."
                        } else {
                            state.mensagemFeedback
                        }
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        carregandoGoogleCalendar = false,
                        mensagemFeedback = "Falha ao ler calendário local: ${e.localizedMessage}"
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
