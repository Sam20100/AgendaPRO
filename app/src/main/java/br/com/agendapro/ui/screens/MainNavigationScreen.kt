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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import br.com.agendapro.ui.components.PassoTutorialAssistido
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
    var abaAtual by rememberSaveable { mutableStateOf(AbaNavegacao.DASHBOARD) }
    val context = LocalContext.current
    val density = LocalDensity.current
    val snackbarHostState = remember { SnackbarHostState() }

    // Controle do Tutorial Assistido (Spotlight tela a tela)
    var tutorialAtivo by rememberSaveable { mutableStateOf(false) }
    var passoTutorialIdx by rememberSaveable { mutableIntStateOf(0) }
    val alvosTutorial = remember { mutableStateMapOf<String, Rect>() }

    val roteiroTutorial = remember(uiState.modoUso) {
        val ehFinanceiro = uiState.modoUso == ModoUsoApp.FINANCEIRO
        listOf(
            AbaNavegacao.DASHBOARD to PassoTutorialAssistido(
                chaveAlvo = "dashboard_hoje",
                titulo = if (ehFinanceiro) "Resumo do Dia e Próximo Lançamento" else "Resumo do Dia e Próximo Horário",
                descricao = if (ehFinanceiro) {
                    "Acompanhe em tempo real quantas entradas e saídas já confirmou hoje e qual é o próximo lançamento previsto."
                } else {
                    "Acompanhe em tempo real quantos serviços já realizou hoje e qual é o próximo cliente agendado."
                }
            ),
            AbaNavegacao.DASHBOARD to PassoTutorialAssistido(
                chaveAlvo = "dashboard_financeiro",
                titulo = if (ehFinanceiro) "Entradas, Saídas e Saldo" else "Receita Confirmada vs. A Confirmar",
                descricao = if (ehFinanceiro) {
                    "Veja o total que entrou, o que saiu e o seu saldo líquido da semana e do mês."
                } else {
                    "Veja com clareza o valor já confirmado como pago e o saldo previsto dos serviços ainda agendados."
                }
            ),
            AbaNavegacao.DASHBOARD to PassoTutorialAssistido(
                chaveAlvo = "fab_novo_servico",
                titulo = if (ehFinanceiro) "Registrar Entrada ou Saída" else "Agendar por Texto ou Voz",
                descricao = if (ehFinanceiro) {
                    "Toque no botão + para lançar uma entrada ou saída manualmente ou ditar por voz para a IA preencher data e valor."
                } else {
                    "Toque no botão + para cadastrar um serviço manualmente ou ditar por voz para a IA extrair data, hora e valor."
                }
            ),
            AbaNavegacao.TIMELINE to PassoTutorialAssistido(
                chaveAlvo = "timeline_dias",
                titulo = "Agenda Rápida em 1 Toque",
                descricao = "Deslize entre os dias e toque uma única vez em qualquer data para visualizar, confirmar ou editar seus registros."
            ),
            AbaNavegacao.TIMELINE to PassoTutorialAssistido(
                chaveAlvo = "topbar_calendar",
                titulo = "Sincronização com Google Calendar",
                descricao = "Importe feriados e compromissos do calendário do Android em modo somente leitura para evitar conflitos de horário."
            ),
            AbaNavegacao.STATS to PassoTutorialAssistido(
                chaveAlvo = "nav_stats",
                titulo = "Métricas e Constância",
                descricao = "Na aba Stats você acompanha sua taxa de conclusão, sequência de dias ativos e distribuição semanal."
            ),
            AbaNavegacao.NOTES to PassoTutorialAssistido(
                chaveAlvo = "notes_wallet_handle",
                titulo = "Notas Offline e Modo de Uso",
                descricao = "Anote lembretes mesmo sem internet. Arraste esta aba inferior para cima para trocar entre Agenda & Serviços e Entradas & Saídas, buscar atualizações ou rever este guia."
            )
        )
    }

    // Sincroniza automaticamente a aba exibida com o passo atual do tutorial
    LaunchedEffect(tutorialAtivo, passoTutorialIdx) {
        if (tutorialAtivo && passoTutorialIdx in roteiroTutorial.indices) {
            abaAtual = roteiroTutorial[passoTutorialIdx].first
        }
    }

    val tecladoVisivel = WindowInsets.ime.getBottom(density) > 0
    val exibirFab = !tecladoVisivel && !uiState.formulario.aberto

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
                                text = abaAtual.titulo.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = BentoTextSecondary
                            )
                        }
                    },
                    actions = {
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
                )
            },
            bottomBar = {
                Column {
                    HorizontalDivider(thickness = 1.dp, color = BentoBorderSubtle)
                    NavigationBar(
                        containerColor = BentoBackgroundOled,
                        tonalElevation = 0.dp
                    ) {
                        AbaNavegacao.entries.forEach { aba ->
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
                    onAbrirTimeline = { abaAtual = AbaNavegacao.TIMELINE },
                    onRegistrarAlvoTutorial = { chave, rect -> alvosTutorial[chave] = rect },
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

            if (!tutorialAtivo &&
                !uiState.carregando &&
                !uiState.triagemHojeDispensada &&
                uiState.servicosPendentesTriagemHoje.isNotEmpty()
            ) {
                TriagemDiariaDialog(
                    servicosHoje = uiState.servicosPendentesTriagemHoje,
                    onConfirmarRealizado = viewModel::confirmarServicoTriagem,
                    onMarcarNaoRealizado = viewModel::marcarServicoNaoRealizado,
                    onDispensar = viewModel::dispensarTriagemHoje
                )
            }
        }

        // Camada Superior de Tutorial Assistido (Escurece a tela com destaque Spotlight)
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
