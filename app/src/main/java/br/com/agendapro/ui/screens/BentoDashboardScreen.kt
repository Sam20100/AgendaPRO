package br.com.agendapro.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.agendapro.data.model.Servico
import br.com.agendapro.ui.components.BentoCard
import br.com.agendapro.ui.components.DotMatrixHeatmap
import br.com.agendapro.ui.components.RadialProgressRing
import br.com.agendapro.ui.theme.BentoBackgroundOled
import br.com.agendapro.ui.theme.BentoBorderSubtle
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
    modifier: Modifier = Modifier
) {
    val moeda = remember { NumberFormat.getCurrencyInstance(Locale("pt", "BR")) }
    val formatoHora = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val agora = remember(uiState.todosServicos) { LocalDateTime.now() }

    val filaProximos = remember(uiState.todosServicos) {
        uiState.todosServicos
            .filter { !it.concluido && !it.toLocalDateTime().isBefore(agora.minusHours(1)) }
            .sortedBy { it.toLocalDateTime() }
            .take(3)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BentoBackgroundOled),
        contentPadding = PaddingValues(16.dp),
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

        // 1 & 2. Grade Assimétrica Superior: Anel de Progresso Radial + Próximo Atendimento (36.sp tabular)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BentoCard(
                    modifier = Modifier
                        .weight(0.9f)
                        .height(176.dp),
                    onClick = onAbrirTimeline
                ) {
                    Text(
                        text = "HOJE",
                        style = MaterialTheme.typography.labelMedium,
                        color = BentoTextSecondary
                    )
                    Spacer(Modifier.weight(1f))
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        RadialProgressRing(
                            concluidos = uiState.servicosConcluidosHoje,
                            pendentes = uiState.servicosPendentesHoje,
                            size = 98.dp,
                            strokeWidth = 8.dp
                        )
                    }
                    Spacer(Modifier.weight(1f))
                }

                BentoCard(
                    modifier = Modifier
                        .weight(1.25f)
                        .height(176.dp),
                    onClick = {
                        uiState.proximoServicoHoje?.let(onEditarServico) ?: onAbrirNovoServico()
                    }
                ) {
                    Text(
                        text = "PRÓXIMO ATENDIMENTO",
                        style = MaterialTheme.typography.labelMedium,
                        color = BentoTextSecondary
                    )
                    Spacer(Modifier.height(8.dp))

                    val proximo = uiState.proximoServicoHoje
                    if (proximo != null) {
                        Text(
                            text = proximo.toLocalDateTime().format(formatoHora),
                            style = TabularHeroStyle.copy(color = BentoWhite)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = proximo.titulo,
                            style = MaterialTheme.typography.titleSmall,
                            color = BentoWhite,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = moeda.format(proximo.valor),
                            style = TabularBodyStyle.copy(color = BentoTextSecondary)
                        )
                    } else {
                        Text(
                            text = "--:--",
                            style = TabularHeroStyle.copy(color = BentoTextMuted)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Agenda livre hoje",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BentoTextSecondary
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "Toque para agendar",
                            style = MaterialTheme.typography.labelSmall,
                            color = BentoTextMuted
                        )
                    }
                }
            }
        }

        // 3. Matriz de Densidade Trimestral (90 dias)
        item {
            DotMatrixHeatmap(densidadeTrimestral = uiState.densidadeTrimestral)
        }

        // 4. Banner Horizontal de Receita Semanal com Preenchimento Proporcional
        item {
            val receitaSemana = uiState.resumoFinanceiro.receitaSemanaAtual
            val receitaMes = uiState.resumoFinanceiro.receitaMesSelecionado
            val proporcaoSemanaNoMes = if (receitaMes > 0.0) {
                (receitaSemana / receitaMes).toFloat().coerceIn(0.06f, 1f)
            } else if (receitaSemana > 0.0) {
                1f
            } else {
                0f
            }

            BentoCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Text(
                            text = "RECEITA DA SEMANA",
                            style = MaterialTheme.typography.labelMedium,
                            color = BentoTextSecondary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = moeda.format(receitaSemana),
                            style = TabularMetricStyle.copy(color = BentoWhite)
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "CONSOLIDADO MÊS",
                            style = MaterialTheme.typography.labelSmall,
                            color = BentoTextMuted
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = moeda.format(receitaMes),
                            style = TabularBodyStyle.copy(color = BentoTextSecondary)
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
                    if (proporcaoSemanaNoMes > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(proporcaoSemanaNoMes)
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
                        text = "${uiState.resumoFinanceiro.totalServicosSemana} serviço(s) na semana",
                        style = TabularLabelStyle.copy(color = BentoTextSecondary)
                    )
                    Text(
                        text = "${(proporcaoSemanaNoMes * 100).toInt()}% do mês",
                        style = TabularLabelStyle.copy(color = BentoWhite)
                    )
                }
            }
        }

        // 5. Botão de Ação Rápida (+) Pareado com a Fila dos Próximos Compromissos
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BentoCard(
                    modifier = Modifier
                        .weight(0.75f)
                        .height(164.dp),
                    containerColor = BentoWhite,
                    borderColor = BentoWhite,
                    onClick = onAbrirNovoServico
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = BentoBackgroundOled,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Novo Serviço",
                                    tint = BentoWhite
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Texto ou Voz",
                            tint = BentoBackgroundOled.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "Novo\nServiço",
                        style = MaterialTheme.typography.titleMedium,
                        color = BentoBackgroundOled,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Texto ou Voz",
                        style = MaterialTheme.typography.labelSmall,
                        color = BentoBackgroundOled.copy(alpha = 0.7f)
                    )
                }

                BentoCard(
                    modifier = Modifier
                        .weight(1.4f)
                        .height(164.dp),
                    onClick = onAbrirTimeline
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "FILA DE COMPROMISSOS",
                            style = MaterialTheme.typography.labelMedium,
                            color = BentoTextSecondary
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowForward,
                            contentDescription = "Ver agenda",
                            tint = BentoTextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))

                    if (filaProximos.isEmpty()) {
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "Sem pendências futuras na fila.",
                            style = MaterialTheme.typography.bodySmall,
                            color = BentoTextMuted
                        )
                        Spacer(Modifier.weight(1f))
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            filaProximos.forEach { item ->
                                val dt = item.toLocalDateTime()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = dt.format(DateTimeFormatter.ofPattern("dd/MM HH:mm")),
                                        style = TabularLabelStyle.copy(color = BentoWhite)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = item.titulo,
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

        item { Spacer(Modifier.height(16.dp)) }
    }
}
