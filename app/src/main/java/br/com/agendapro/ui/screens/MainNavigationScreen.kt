package br.com.agendapro.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.agendapro.data.model.ModoUsoApp
import br.com.agendapro.ui.components.FormularioServicoSheet
import br.com.agendapro.ui.components.MetaJornadaIcon
import br.com.agendapro.ui.components.MetasFluxoDialog
import br.com.agendapro.ui.components.PassoTutorialAssistido
import br.com.agendapro.ui.components.ResumoTrimestralDialog
import br.com.agendapro.ui.components.TriagemDiariaDialog
import br.com.agendapro.ui.components.TutorialAssistidoOverlay
import br.com.agendapro.ui.theme.BentoBackgroundOled
import br.com.agendapro.ui.theme.BentoBorderSubtle
import br.com.agendapro.ui.theme.BentoSurfaceCard
import br.com.agendapro.ui.theme.BentoSurfacePressed
import br.com.agendapro.ui.theme.BentoTextMuted
import br.com.agendapro.ui.theme.BentoTextSecondary
import br.com.agendapro.ui.theme.BentoWhite
import br.com.agendapro.ui.viewmodel.AgendaViewModel

private enum class AbaNavegacao(
    val titulo: String,
    val icone: ImageVector
) {
    DASHBOARD("Painel", Icons.Default.GridView),
    TIMELINE("Agenda", Icons.Default.CalendarMonth),
    STATS("Stats", Icons.Default.BarChart),
    VISAO_GERAL("Visão geral", Icons.Default.Insights),
    NOTES("Notas", Icons.Default.StickyNote2)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainNavigationScreen(
    viewModel: AgendaViewModel,
    onReverIntroducao: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle(
        minActiveState = Lifecycle.State.RESUMED
    )

    if (!uiState.modoUsoDefinido) {
        SelecaoModoInicialScreen(
            onConfirmarModo = viewModel::definirModoInicial
        )
        return
    }

    val ehFinanceiro = uiState.modoUso == ModoUsoApp.FINANCEIRO
    val abasDisponiveis = remember(ehFinanceiro) {
        if (ehFinanceiro) {
            listOf(AbaNavegacao.DASHBOARD, AbaNavegacao.STATS, AbaNavegacao.VISAO_GERAL)
        } else {
            listOf(
                AbaNavegacao.DASHBOARD,
                AbaNavegacao.TIMELINE,
                AbaNavegacao.STATS,
                AbaNavegacao.NOTES
            )
        }
    }

    var abaAtual by rememberSaveable { mutableStateOf(AbaNavegacao.DASHBOARD) }
    var exibirDialogoMetas by rememberSaveable { mutableStateOf(false) }
    var exibirNotasSheet by rememberSaveable { mutableStateOf(false) }

    val context = LocalContext.current
    val density = LocalDensity.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(ehFinanceiro) {
        if (ehFinanceiro && (abaAtual == AbaNavegacao.TIMELINE || abaAtual == AbaNavegacao.NOTES)) {
            abaAtual = AbaNavegacao.DASHBOARD
        } else if (!ehFinanceiro && abaAtual == AbaNavegacao.VISAO_GERAL) {
            abaAtual = AbaNavegacao.DASHBOARD
        }
    }

    var tutorialAtivo by rememberSaveable { mutableStateOf(false) }
    var passoTutorialIdx by rememberSaveable { mutableIntStateOf(0) }
    val alvosTutorial = remember { mutableStateMapOf<String, Rect>() }

    val roteiroTutorial = remember(ehFinanceiro) {
        buildList {
            add(
                AbaNavegacao.DASHBOARD to PassoTutorialAssistido(
                    chaveAlvo = "dashboard_hoje",
                    titulo = if (ehFinanceiro) "Saldo Líquido do Mês" else "Resumo do Dia e Próximo Horário",
                    descricao = if (ehFinanceiro) {
                        "Acompanhe seu saldo líquido do mês e o previsto de forma limpa e direta."
                    } else {
                        "Acompanhe em tempo real quantos serviços já realizou hoje e qual é o próximo cliente agendado."
                    }
                )
            )
            add(
                AbaNavegacao.DASHBOARD to PassoTutorialAssistido(
                    chaveAlvo = "dashboard_financeiro",
                    titulo = if (ehFinanceiro) "Fluxo Semanal" else "Receita Confirmada vs. A Confirmar",
                    descricao = if (ehFinanceiro) {
                        "Visualize a proporção entre entradas e saídas da semana atual e os lançamentos recentes."
                    } else {
                        "Veja com clareza o valor já confirmado como pago e o saldo previsto dos serviços ainda agendados."
                    }
                )
            )
            add(
                AbaNavegacao.DASHBOARD to PassoTutorialAssistido(
                    chaveAlvo = "fab_novo_servico",
                    titulo = if (ehFinanceiro) "Botões Rápidos" else "Agendar por Texto ou Voz",
                    descricao = if (ehFinanceiro) {
                        "Use os botões flutuantes para abrir Notas, configurar ou acompanhar Metas e registrar um novo lançamento."
                    } else {
                        "Toque no botão + para cadastrar um serviço manualmente ou ditar por voz para a IA extrair data, hora e valor."
                    }
                )
            )
            if (!ehFinanceiro) {
                add(
                    AbaNavegacao.TIMELINE to PassoTutorialAssistido(
                        chaveAlvo = "timeline_dias",
                        titulo = "Agenda Rápida em 1 Toque",
                        descricao = "Deslize entre os dias e toque uma única vez em qualquer data para visualizar, confirmar ou editar seus registros."
                    )
                )
                add(
                    AbaNavegacao.TIMELINE to PassoTutorialAssistido(
                        chaveAlvo = "topbar_calendar",
                        titulo = "Sincronização com Google Calendar",
                        descricao = "Importe feriados e compromissos do calendário do Android em modo somente leitura para evitar conflitos de horário."
                    )
                )
            }
            add(
                AbaNavegacao.STATS to PassoTutorialAssistido(
                    chaveAlvo = "nav_stats",
                    titulo = if (ehFinanceiro) "Calendário Anual e Stats" else "Métricas e Constância",
                    descricao = if (ehFinanceiro) {
                        "Na aba Stats você visualiza o calendário anual com pontinhos e os resumos mensais após 1 mês de uso."
                    } else {
                        "Na aba Stats você acompanha sua taxa de conclusão, sequência de dias ativos e distribuição semanal."
                    }
                )
            )
        }
    }

    LaunchedEffect(tutorialAtivo, passoTutorialIdx, roteiroTutorial) {
        if (tutorialAtivo && passoTutorialIdx in roteiroTutorial.indices) {
            abaAtual = roteiroTutorial[passoTutorialIdx].first
        }
    }

    val tecladoVisivel = WindowInsets.ime.getBottom(density) > 0
    val exibirFab = !tecladoVisivel && !uiState.formulario.aberto

    val totalEntradasGeral = remember(uiState.todosServicos, uiState.resumosTrimestrais) {
        uiState.todosServicos.filter { !it.estaCancelado && !it.ehSaida }.sumOf { it.valor } +
            uiState.resumosTrimestrais.sumOf { it.totalEntradas }
    }
    val totalSaidasGeral = remember(uiState.todosServicos, uiState.resumosTrimestrais) {
        uiState.todosServicos.filter { !it.estaCancelado && it.ehSaida }.sumOf { it.valor } +
            uiState.resumosTrimestrais.sumOf { it.totalSaidas }
    }

    val permissaoAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    val permissaoCalendarioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedida ->
        viewModel.processarRetornoPermissaoCalendar(concedida)
    }

    LaunchedEffect(uiState.pedirPermissaoCalendario) {
        if (uiState.pedirPermissaoCalendario) {
            permissaoCalendarioLauncher.launch(Manifest.permission.READ_CALENDAR)
        }
    }

    LaunchedEffect(uiState.mensagemFeedback) {
        uiState.mensagemFeedback?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.limparFeedback()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = BentoBackgroundOled,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = BentoSurfaceCard,
                        contentColor = BentoWhite,
                        shape = RoundedCornerShape(16.dp)
                    )
                }
            },
            floatingActionButton = {
                AnimatedVisibility(
                    visible = exibirFab,
                    enter = fadeIn(animationSpec = tween(180)) + scaleIn(initialScale = 0.85f, animationSpec = tween(180)),
                    exit = fadeOut(animationSpec = tween(140)) + scaleOut(targetScale = 0.85f, animationSpec = tween(140))
                ) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (ehFinanceiro) {
                            // Botão Notas
                            SmallFloatingActionButton(
                                onClick = { exibirNotasSheet = true },
                                shape = RoundedCornerShape(14.dp),
                                containerColor = BentoSurfaceCard,
                                contentColor = BentoWhite,
                                modifier = Modifier.size(46.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.StickyNote2,
                                    contentDescription = "Abrir Notas",
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // Botão Metas (ícone da 3ª foto)
                            SmallFloatingActionButton(
                                onClick = { exibirDialogoMetas = true },
                                shape = RoundedCornerShape(14.dp),
                                containerColor = BentoWhite,
                                contentColor = BentoBackgroundOled,
                                modifier = Modifier.size(46.dp)
                            ) {
                                Icon(
                                    imageVector = MetaJornadaIcon,
                                    contentDescription = "Abrir Metas",
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        // Botão + Novo Lançamento / Serviço
                        FloatingActionButton(
                            onClick = { viewModel.abrirFormularioNovoServico() },
                            shape = RoundedCornerShape(18.dp),
                            containerColor = BentoWhite,
                            contentColor = BentoBackgroundOled,
                            elevation = FloatingActionButtonDefaults.elevation(
                                defaultElevation = 4.dp,
                                pressedElevation = 8.dp
                            ),
                            modifier = Modifier
                                .size(56.dp)
                                .onGloballyPositioned { coords ->
                                    if (coords.isAttached) {
                                        alvosTutorial["fab_novo_servico"] = coords.boundsInRoot()
                                    }
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Adicionar novo registro",
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = BentoBackgroundOled,
                        titleContentColor = BentoWhite
                    ),
                    title = {
                        Column {
                            Text(
                                text = "AgendaPro",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = BentoWhite
                            )
                            Text(
                                text = if (ehFinanceiro && abaAtual == AbaNavegacao.DASHBOARD) {
                                    "FINANCEIRO"
                                } else {
                                    abaAtual.titulo.uppercase()
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = BentoTextSecondary
                            )
                        }
                    },
                    actions = {
                        if (!ehFinanceiro) {
                            Surface(
                                onClick = { viewModel.sincronizarGoogleCalendarSobDemanda() },
                                shape = RoundedCornerShape(50),
                                color = if (uiState.googleCalendarConectado) BentoWhite else BentoSurfaceCard,
                                border = BorderStroke(
                                    1.dp,
                                    if (uiState.googleCalendarConectado) BentoWhite else BentoBorderSubtle
                                ),
                                modifier = Modifier
                                    .padding(end = 12.dp)
                                    .onGloballyPositioned { coords ->
                                        if (coords.isAttached) {
                                            alvosTutorial["topbar_calendar"] = coords.boundsInRoot()
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val corConteudo = if (uiState.googleCalendarConectado) {
                                        BentoBackgroundOled
                                    } else {
                                        BentoWhite
                                    }

                                    if (uiState.carregandoGoogleCalendar) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 2.dp,
                                            color = corConteudo
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Sync,
                                            contentDescription = "Sincronizar Calendário do Sistema (Somente Leitura)",
                                            tint = corConteudo,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (uiState.googleCalendarConectado) "Calendar OK" else "Calendar",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = corConteudo
                                    )
                                }
                            }
                        }
                    }
                )
            },
            bottomBar = {
                Column {
                    HorizontalDivider(thickness = 1.dp, color = BentoBorderSubtle)
                    NavigationBar(
                        containerColor = BentoBackgroundOled,
                        tonalElevation = 0.dp
                    ) {
                        abasDisponiveis.forEach { aba ->
                            val selecionada = aba == abaAtual
                            NavigationBarItem(
                                selected = selecionada,
                                onClick = { abaAtual = aba },
                                modifier = if (aba == AbaNavegacao.STATS) {
                                    Modifier.onGloballyPositioned { coords ->
                                        if (coords.isAttached) {
                                            alvosTutorial["nav_stats"] = coords.boundsInRoot()
                                        }
                                    }
                                } else {
                                    Modifier
                                },
                                icon = {
                                    Icon(
                                        imageVector = aba.icone,
                                        contentDescription = aba.titulo
                                    )
                                },
                                label = {
                                    Text(
                                        text = aba.titulo,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = BentoWhite,
                                    selectedTextColor = BentoWhite,
                                    indicatorColor = BentoSurfacePressed,
                                    unselectedIconColor = BentoTextMuted,
                                    unselectedTextColor = BentoTextSecondary
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            val contentModifier = Modifier.padding(innerPadding)

            when (abaAtual) {
                AbaNavegacao.DASHBOARD -> BentoDashboardScreen(
                    uiState = uiState,
                    onAbrirNovoServico = viewModel::abrirFormularioNovoServico,
                    onEditarServico = viewModel::abrirFormularioEdicao,
                    onAbrirTimeline = {
                        if (!ehFinanceiro) {
                            abaAtual = AbaNavegacao.TIMELINE
                        }
                    },
                    onRegistrarAlvoTutorial = { chave, rect -> alvosTutorial[chave] = rect },
                    onSalvarMetas = viewModel::salvarMetasFinanceiras,
                    onAbrirResumoTrimestral = viewModel::abrirResumoTrimestral,
                    modifier = contentModifier
                )
                AbaNavegacao.TIMELINE -> TimelineScreen(
                    uiState = uiState,
                    onSelecionarData = viewModel::selecionarData,
                    onAlterarMes = viewModel::alterarMes,
                    onAbrirNovoServico = viewModel::abrirFormularioNovoServico,
                    onAlternarConclusao = viewModel::alternarConclusaoServico,
                    onEditarServico = viewModel::abrirFormularioEdicao,
                    onExcluirServico = viewModel::excluirServico,
                    onRegistrarAlvoTutorial = { chave, rect -> alvosTutorial[chave] = rect },
                    modifier = contentModifier
                )
                AbaNavegacao.STATS -> StatsScreen(
                    uiState = uiState,
                    modifier = contentModifier
                )
                AbaNavegacao.VISAO_GERAL -> VisaoGeralFinanceiraScreen(
                    uiState = uiState,
                    modifier = contentModifier
                )
                AbaNavegacao.NOTES -> NotesScreen(
                    uiState = uiState,
                    onAdicionarNota = viewModel::adicionarNota,
                    onExcluirNota = viewModel::excluirNota,
                    onAlterarModoUso = viewModel::alterarModoUso,
                    onIniciarTutorialAssistido = {
                        passoTutorialIdx = 0
                        abaAtual = AbaNavegacao.DASHBOARD
                        tutorialAtivo = true
                    },
                    onRegistrarAlvoTutorial = { chave, rect -> alvosTutorial[chave] = rect },
                    modifier = contentModifier
                )
            }

            if (uiState.formulario.aberto) {
                FormularioServicoSheet(
                    formulario = uiState.formulario,
                    modoUso = uiState.modoUso,
                    conflitos = uiState.conflitosFormulario,
                    onDismiss = viewModel::fecharFormulario,
                    onAtualizarCampos = viewModel::atualizarCamposFormulario,
                    onSolicitarPermissaoAudio = {
                        val concedida = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!concedida) {
                            permissaoAudioLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                        concedida
                    },
                    onIniciarGravacao = viewModel::iniciarGravacaoVoz,
                    onFinalizarGravacao = viewModel::finalizarGravacaoEExtrairComIA,
                    onConfirmarSalvar = viewModel::confirmarESalvarFormulario
                )
            }

            if (exibirDialogoMetas) {
                MetasFluxoDialog(
                    configAtual = uiState.metasFinanceiras,
                    totalEntradasGeral = totalEntradasGeral,
                    totalSaidasGeral = totalSaidasGeral,
                    onDismiss = { exibirDialogoMetas = false },
                    onSalvarMetas = viewModel::salvarMetasFinanceiras
                )
            }

            if (exibirNotasSheet) {
                ModalBottomSheet(
                    onDismissRequest = { exibirNotasSheet = false },
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                    containerColor = BentoBackgroundOled
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 560.dp)
                    ) {
                        NotesScreen(
                            uiState = uiState,
                            onAdicionarNota = viewModel::adicionarNota,
                            onExcluirNota = viewModel::excluirNota,
                            onAlterarModoUso = { novoModo ->
                                exibirNotasSheet = false
                                viewModel.alterarModoUso(novoModo)
                            },
                            onIniciarTutorialAssistido = {
                                exibirNotasSheet = false
                                passoTutorialIdx = 0
                                abaAtual = AbaNavegacao.DASHBOARD
                                tutorialAtivo = true
                            },
                            onRegistrarAlvoTutorial = { chave, rect -> alvosTutorial[chave] = rect }
                        )
                    }
                }
            }

            val triagemVisivel = !tutorialAtivo &&
                !uiState.carregando &&
                !uiState.triagemHojeDispensada &&
                uiState.servicosPendentesTriagemHoje.isNotEmpty()

            if (triagemVisivel) {
                TriagemDiariaDialog(
                    servicosHoje = uiState.servicosPendentesTriagemHoje,
                    onConfirmarRealizado = viewModel::confirmarServicoTriagem,
                    onMarcarNaoRealizado = viewModel::marcarServicoNaoRealizado,
                    onDispensar = viewModel::dispensarTriagemHoje
                )
            }

            val resumoParaExibir = uiState.resumoTrimestralParaExibir
            if (!triagemVisivel &&
                !tutorialAtivo &&
                !uiState.carregando &&
                uiState.modoUso == ModoUsoApp.FINANCEIRO &&
                resumoParaExibir != null
            ) {
                ResumoTrimestralDialog(
                    resumo = resumoParaExibir,
                    onDispensar = viewModel::dispensarResumoTrimestral
                )
            }
        }

        if (tutorialAtivo) {
            TutorialAssistidoOverlay(
                passos = roteiroTutorial.map { it.second },
                indiceAtual = passoTutorialIdx,
                alvosRegistrados = alvosTutorial,
                onAvancar = {
                    if (passoTutorialIdx < roteiroTutorial.lastIndex) {
                        passoTutorialIdx += 1
                    } else {
                        tutorialAtivo = false
                    }
                },
                onConcluir = {
                    tutorialAtivo = false
                }
            )
        }
    }
}
