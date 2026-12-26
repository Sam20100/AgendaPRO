package br.com.agendapro.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.agendapro.data.model.ModoUsoApp
import br.com.agendapro.data.model.ResumoTrimestral
import br.com.agendapro.data.model.Servico
import br.com.agendapro.ui.components.BentoCard
import br.com.agendapro.ui.components.DotMatrixHeatmap
import br.com.agendapro.ui.components.EditarMetasFinanceirasDialog
import br.com.agendapro.ui.components.MetasFinanceirasCard
import br.com.agendapro.ui.components.RadialProgressRing
import br.com.agendapro.ui.theme.BentoBackgroundOled
import br.com.agendapro.ui.theme.BentoBorderSubtle
import br.com.agendapro.ui.theme.BentoErrorAccent
import br.com.agendapro.ui.theme.BentoTextMuted
import br.com.agendapro.ui.theme.BentoTextSecondary
import br.com.agendapro.ui.theme.BentoWhite
import br.com.agendapro.ui.theme.TabularBodyStyle
import br.com.agendapro.ui.theme.TabularHeroStyle
import br.com.agendapro.ui.theme.TabularLabelStyle
import br.com.agendapro.ui.theme.TabularMetricStyle
import br.com.agendapro.ui.viewmodel.AgendaUiState
import java.text.NumberFormat
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun BentoDashboardScreen(
    uiState: AgendaUiState,
    onAbrirNovoServico: () -> Unit,
    onEditarServico: (Servico) -> Unit,
    onAbrirTimeline: () -> Unit,
    onRegistrarAlvoTutorial: (String, Rect) -> Unit = { _, _ -> },
    onSalvarMetas: (String, String, String) -> Boolean = { _, _, _ -> true },
    onAbrirResumoTrimestral: (ResumoTrimestral) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val moeda = remember { NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR")) }
    val formatoHora = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val formatoDataHoraCurta = remember { DateTimeFormatter.ofPattern("dd/MM HH:mm") }
    val agora = remember(uiState.todosServicos) { LocalDateTime.now() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(BentoBackgroundOled)
    ) {
        val telaCompacta = maxWidth < 360.dp
        val paddingHorizontal = if (telaCompacta) 12.dp else 16.dp
        val espacamentoCards = if (telaCompacta) 10.dp else 12.dp
        val tamanhoAnel = if (telaCompacta) 82.dp else 96.dp
        val heroFontSize = if (telaCompacta) 28.sp else 34.sp
        val metricFontSize = if (telaCompacta) 22.sp else 26.sp

        if (uiState.modoUso == ModoUsoApp.FINANCEIRO) {
            DashboardFinanceiroContent(
                uiState = uiState,
                moeda = moeda,
                formatoDataHoraCurta = formatoDataHoraCurta,
                paddingHorizontal = paddingHorizontal,
                espacamentoCards = espacamentoCards,
                heroFontSize = heroFontSize,
                metricFontSize = metricFontSize,
                onAbrirNovoLancamento = onAbrirNovoServico,
                onEditarLancamento = onEditarServico,
                onRegistrarAlvoTutorial = onRegistrarAlvoTutorial,
                onSalvarMetas = onSalvarMetas,
                onAbrirResumoTrimestral = onAbrirResumoTrimestral
            )
        } else {
            DashboardPrestadorContent(
                uiState = uiState,
                moeda = moeda,
                formatoHora = formatoHora,
                formatoDataHoraCurta = formatoDataHoraCurta,
                agora = agora,
                telaCompacta = telaCompacta,
                paddingHorizontal = paddingHorizontal,
                espacamentoCards = espacamentoCards,
                tamanhoAnel = tamanhoAnel,
                heroFontSize = heroFontSize,
                metricFontSize = metricFontSize,
                onAbrirNovoServico = onAbrirNovoServico,
                onEditarServico = onEditarServico,
                onAbrirTimeline = onAbrirTimeline,
                onRegistrarAlvoTutorial = onRegistrarAlvoTutorial
            )
        }
    }
}

@Composable
private fun DashboardFinanceiroContent(
    uiState: AgendaUiState,
    moeda: NumberFormat,
    formatoDataHoraCurta: DateTimeFormatter,
    paddingHorizontal: Dp,
    espacamentoCards: Dp,
    heroFontSize: TextUnit,
    metricFontSize: TextUnit,
    onAbrirNovoLancamento: () -> Unit,
    onEditarLancamento: (Servico) -> Unit,
    onRegistrarAlvoTutorial: (String, Rect) -> Unit,
    onSalvarMetas: (String, String, String) -> Boolean,
    onAbrirResumoTrimestral: (ResumoTrimestral) -> Unit
) {
    var exibirDialogoMetas by rememberSaveable { mutableStateOf(false) }

    val resumo = uiState.resumoFinanceiro
    val saldoMes = resumo.saldoMes
    val saldoPrevistoMes = (resumo.receitaConfirmadaMes + resumo.receitaAConfirmarMes) -
        (resumo.saidasConfirmadasMes + resumo.saidasAConfirmarMes)

    val entradasSemanaTotal = resumo.receitaConfirmadaSemana + resumo.receitaAConfirmarSemana
    val saidasSemanaTotal = resumo.saidasConfirmadasSemana + resumo.saidasAConfirmarSemana
    val volumeSemana = entradasSemanaTotal + saidasSemanaTotal
    val proporcaoEntradasSemana = if (volumeSemana > 0.0) {
        (entradasSemanaTotal / volumeSemana).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }

    val lancamentosRecentes = remember(uiState.todosServicos) {
        uiState.todosServicos
            .filter { !it.estaCancelado }
            .sortedByDescending { it.toLocalDateTime() }
            .take(5)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = paddingHorizontal,
            end = paddingHorizontal,
            top = 12.dp,
            bottom = 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (uiState.carregando) {
            item {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp),
                    color = BentoWhite,
                    trackColor = BentoBorderSubtle
                )
            }
        }

        // 1. Hero Card: Saldo Líquido do Mês + Grade Entradas / Saídas
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coords ->
                        if (coords.isAttached) {
                            onRegistrarAlvoTutorial("dashboard_hoje", coords.boundsInRoot())
                        }
                    },
                verticalArrangement = Arrangement.spacedBy(espacamentoCards)
            ) {
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "SALDO LÍQUIDO DO MÊS",
                        style = MaterialTheme.typography.labelMedium,
                        color = BentoTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = moeda.format(saldoMes),
                        style = TabularHeroStyle.copy(
                            color = if (saldoMes < 0.0) BentoErrorAccent else BentoWhite,
                            fontSize = heroFontSize
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Previsto: ${moeda.format(saldoPrevistoMes)}",
                            style = TabularLabelStyle.copy(color = BentoTextSecondary),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${resumo.totalServicosMes} lançamentos",
                            style = TabularLabelStyle.copy(color = BentoTextMuted),
                            maxLines = 1
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(espacamentoCards)
                ) {
                    BentoCard(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ENTRADAS (MÊS)",
                            style = MaterialTheme.typography.labelSmall,
                            color = BentoTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = moeda.format(resumo.receitaConfirmadaMes),
                            style = TabularBodyStyle.copy(
                                color = BentoWhite,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "A confirmar: ${moeda.format(resumo.receitaAConfirmarMes)}",
                            style = TabularLabelStyle.copy(color = BentoTextMuted),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    BentoCard(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SAÍDAS (MÊS)",
                            style = MaterialTheme.typography.labelSmall,
                            color = BentoTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = moeda.format(resumo.saidasConfirmadasMes),
                            style = TabularBodyStyle.copy(
                                color = if (resumo.saidasConfirmadasMes > 0.0) BentoErrorAccent else BentoWhite,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "A confirmar: ${moeda.format(resumo.saidasAConfirmarMes)}",
                            style = TabularLabelStyle.copy(color = BentoTextMuted),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 2. Fluxo Semanal Proporcional
        item {
            BentoCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coords ->
                        if (coords.isAttached) {
                            onRegistrarAlvoTutorial("dashboard_financeiro", coords.boundsInRoot())
                        }
                    }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SALDO DA SEMANA",
                            style = MaterialTheme.typography.labelMedium,
                            color = BentoTextSecondary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = moeda.format(resumo.saldoSemana),
                            style = TabularMetricStyle.copy(
                                color = if (resumo.saldoSemana < 0.0) BentoErrorAccent else BentoWhite,
                                fontSize = metricFontSize
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "ENTRADAS: ${moeda.format(resumo.receitaConfirmadaSemana)}",
                            style = TabularLabelStyle.copy(color = BentoWhite),
                            maxLines = 1
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "SAÍDAS: ${moeda.format(resumo.saidasConfirmadasSemana)}",
                            style = TabularLabelStyle.copy(color = BentoTextMuted),
                            maxLines = 1
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (saidasSemanaTotal > 0.0) BentoErrorAccent else BentoBorderSubtle)
                ) {
                    if (proporcaoEntradasSemana > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(proporcaoEntradasSemana)
                                .height(10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(BentoWhite)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${resumo.totalServicosSemana} movimentação(ões) na semana",
                        style = TabularLabelStyle.copy(color = BentoTextSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (volumeSemana > 0.0) {
                            "${(proporcaoEntradasSemana * 100).toInt()}% entradas"
                        } else {
                            "Sem fluxo"
                        },
                        style = TabularLabelStyle.copy(color = BentoWhite),
                        maxLines = 1
                    )
                }
            }
        }

        // 2.5. Metas Financeiras (3m, 6m, 1 ano) e Histórico na Nuvem
        item {
            MetasFinanceirasCard(
                config = uiState.metasFinanceiras,
                progressos = uiState.progressosMetas,
                resumosTrimestrais = uiState.resumosTrimestrais,
                onEditarMetas = { exibirDialogoMetas = true },
                onSelecionarResumo = onAbrirResumoTrimestral
            )
        }

        // 3. Matriz de Densidade Trimestral (90 dias)
        item {
            DotMatrixHeatmap(densidadeTrimestral = uiState.densidadeTrimestral)
        }

        // 4. Lançamentos Recentes (acesso direto sem aba Agenda)
        item {
            BentoCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "LANÇAMENTOS RECENTES",
                        style = MaterialTheme.typography.labelMedium,
                        color = BentoTextSecondary
                    )
                    Text(
                        text = "+ Novo",
                        style = MaterialTheme.typography.labelMedium,
                        color = BentoWhite,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onAbrirNovoLancamento)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Spacer(Modifier.height(10.dp))

                if (lancamentosRecentes.isEmpty()) {
                    Text(
                        text = "Nenhum lançamento ainda. Toque em + para adicionar sua primeira entrada ou saída.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BentoTextMuted
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        lancamentosRecentes.forEachIndexed { index, item ->
                            if (index > 0) {
                                HorizontalDivider(color = BentoBorderSubtle, thickness = 1.dp)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onEditarLancamento(item) }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.titulo,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = BentoWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.toLocalDateTime().format(formatoDataHoraCurta)} • " +
                                            if (item.estaRealizado) "Confirmado" else "A confirmar",
                                        style = TabularLabelStyle.copy(color = BentoTextMuted),
                                        maxLines = 1
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                val prefixo = if (item.ehSaida) "- " else "+ "
                                Text(
                                    text = "$prefixo${moeda.format(item.valor)}",
                                    style = TabularBodyStyle.copy(
                                        color = if (item.ehSaida) BentoErrorAccent else BentoWhite,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (exibirDialogoMetas) {
        EditarMetasFinanceirasDialog(
            configAtual = uiState.metasFinanceiras,
            onDismiss = { exibirDialogoMetas = false },
            onSalvarMetas = { m3, m6, m12 ->
                val salvo = onSalvarMetas(m3, m6, m12)
                if (salvo) {
                    exibirDialogoMetas = false
                }
                salvo
            }
        )
    }
}

@Composable
private fun DashboardPrestadorContent(
    uiState: AgendaUiState,
    moeda: NumberFormat,
    formatoHora: DateTimeFormatter,
    formatoDataHoraCurta: DateTimeFormatter,
    agora: LocalDateTime,
    telaCompacta: Boolean,
    paddingHorizontal: Dp,
    espacamentoCards: Dp,
    tamanhoAnel: Dp,
    heroFontSize: TextUnit,
    metricFontSize: TextUnit,
    onAbrirNovoServico: () -> Unit,
    onEditarServico: (Servico) -> Unit,
    onAbrirTimeline: () -> Unit,
    onRegistrarAlvoTutorial: (String, Rect) -> Unit
) {
    val proximo = uiState.proximoServicoHoje
    val filaProximos = remember(uiState.todosServicos, proximo) {
        uiState.todosServicos
            .filter { servico ->
                servico.estaPendente &&
                    servico.id != proximo?.id &&
                    !servico.toLocalDateTime().isBefore(agora.minusHours(1))
            }
            .sortedBy { it.toLocalDateTime() }
            .take(2)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = paddingHorizontal,
            end = paddingHorizontal,
            top = 12.dp,
            bottom = 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (uiState.carregando) {
            item {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp),
                    color = BentoWhite,
                    trackColor = BentoBorderSubtle
                )
            }
        }

        // 1. Grade Assimétrica Superior Unificada: Anel Radial + (Próximo Atendimento + Fila Mista)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coords ->
                        if (coords.isAttached) {
                            onRegistrarAlvoTutorial("dashboard_hoje", coords.boundsInRoot())
                        }
                    },
                horizontalArrangement = Arrangement.spacedBy(espacamentoCards),
                verticalAlignment = Alignment.Top
            ) {
                BentoCard(
                    modifier = Modifier
                        .weight(if (telaCompacta) 0.82f else 0.85f)
                        .heightIn(min = 216.dp),
                    onClick = onAbrirTimeline
                ) {
                    Text(
                        text = "HOJE",
                        style = MaterialTheme.typography.labelMedium,
                        color = BentoTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(14.dp))
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        RadialProgressRing(
                            concluidos = uiState.servicosConcluidosHoje,
                            pendentes = uiState.servicosPendentesHoje,
                            size = tamanhoAnel,
                            strokeWidth = if (telaCompacta) 7.dp else 8.dp
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "${uiState.servicosConcluidosHoje}/${uiState.servicosConcluidosHoje + uiState.servicosPendentesHoje} feitos",
                        style = TabularLabelStyle.copy(color = BentoTextMuted),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                BentoCard(
                    modifier = Modifier
                        .weight(1.35f)
                        .heightIn(min = 216.dp),
                    onClick = {
                        proximo?.let(onEditarServico) ?: onAbrirNovoServico()
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PRÓXIMO ATENDIMENTO",
                            style = MaterialTheme.typography.labelMedium,
                            color = BentoTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onAbrirTimeline)
                                .padding(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Ver fila completa",
                                tint = BentoTextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    if (proximo != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = proximo.toLocalDateTime().format(formatoHora),
                                style = TabularHeroStyle.copy(
                                    color = BentoWhite,
                                    fontSize = heroFontSize
                                ),
                                maxLines = 1
                            )
                            Text(
                                text = moeda.format(proximo.valor),
                                style = TabularLabelStyle.copy(color = BentoTextSecondary),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = proximo.titulo,
                            style = MaterialTheme.typography.titleSmall,
                            color = BentoWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = "--:--",
                            style = TabularHeroStyle.copy(
                                color = BentoTextMuted,
                                fontSize = heroFontSize
                            ),
                            maxLines = 1
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Agenda livre • Toque p/ agendar",
                            style = MaterialTheme.typography.bodySmall,
                            color = BentoTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = BentoBorderSubtle, thickness = 1.dp)
                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = "NA FILA",
                        style = MaterialTheme.typography.labelSmall,
                        color = BentoTextMuted,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(4.dp))

                    if (filaProximos.isEmpty()) {
                        Text(
                            text = "Sem pendências futuras na fila.",
                            style = MaterialTheme.typography.bodySmall,
                            color = BentoTextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            filaProximos.forEach { itemFila ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onEditarServico(itemFila) },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = itemFila.toLocalDateTime().format(formatoDataHoraCurta),
                                        style = TabularLabelStyle.copy(color = BentoWhite),
                                        maxLines = 1
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = itemFila.titulo,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = BentoTextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Matriz de Densidade Trimestral (90 dias)
        item {
            DotMatrixHeatmap(densidadeTrimestral = uiState.densidadeTrimestral)
        }

        // 3. Banner Horizontal de Receita Confirmada vs. A Confirmar
        item {
            val confirmadaSemana = uiState.resumoFinanceiro.receitaConfirmadaSemana
            val aConfirmarSemana = uiState.resumoFinanceiro.receitaAConfirmarSemana
            val totalSemana = confirmadaSemana + aConfirmarSemana

            val confirmadaMes = uiState.resumoFinanceiro.receitaConfirmadaMes
            val aConfirmarMes = uiState.resumoFinanceiro.receitaAConfirmarMes

            val proporcaoConfirmada = if (totalSemana > 0.0) {
                (confirmadaSemana / totalSemana).toFloat().coerceIn(0.05f, 1f)
            } else {
                0f
            }

            BentoCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coords ->
                        if (coords.isAttached) {
                            onRegistrarAlvoTutorial("dashboard_financeiro", coords.boundsInRoot())
                        }
                    }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "RECEITA CONFIRMADA (SEMANA)",
                            style = MaterialTheme.typography.labelMedium,
                            color = BentoTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = moeda.format(confirmadaSemana),
                            style = TabularMetricStyle.copy(
                                color = BentoWhite,
                                fontSize = metricFontSize
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "A confirmar: ${moeda.format(aConfirmarSemana)}",
                            style = TabularLabelStyle.copy(color = BentoTextSecondary),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.width(8.dp))

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "MÊS CONFIRMADO",
                            style = MaterialTheme.typography.labelSmall,
                            color = BentoTextMuted,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = moeda.format(confirmadaMes),
                            style = TabularBodyStyle.copy(color = BentoWhite),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Previsto: ${moeda.format(aConfirmarMes)}",
                            style = TabularLabelStyle.copy(color = BentoTextMuted),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(BentoBorderSubtle)
                ) {
                    if (proporcaoConfirmada > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(proporcaoConfirmada)
                                .height(10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(BentoWhite)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${uiState.resumoFinanceiro.totalServicosSemana} serviço(s) ativo(s)",
                        style = TabularLabelStyle.copy(color = BentoTextSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (totalSemana > 0.0) {
                            "${(proporcaoConfirmada * 100).toInt()}% confirmado"
                        } else {
                            "0% confirmado"
                        },
                        style = TabularLabelStyle.copy(color = BentoWhite),
                        maxLines = 1
                    )
                }
            }
        }
    }
}
