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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import br.com.agendapro.ui.components.BentoCard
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
import java.util.Locale

@Composable
fun StatsScreen(
    uiState: AgendaUiState,
    modifier: Modifier = Modifier
) {
    val moeda = remember { NumberFormat.getCurrencyInstance(Locale("pt", "BR")) }
    val porcentagemConclusao = (uiState.taxaConclusaoGeral * 100f).toInt().coerceIn(0, 100)
    val maxSemanal = remember(uiState.distribuicaoSemanal) {
        (uiState.distribuicaoSemanal.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BentoBackgroundOled),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Métricas Principais: Taxa de Conclusão e Streak Ativo
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BentoCard(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "TAXA DE CONCLUSÃO",
                        style = MaterialTheme.typography.labelMedium,
                        color = BentoTextSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "$porcentagemConclusao%",
                        style = TabularHeroStyle.copy(color = BentoWhite)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${uiState.todosServicos.count { it.concluido }} de ${uiState.todosServicos.size} serviços",
                        style = TabularLabelStyle.copy(color = BentoTextSecondary)
                    )
                }

                BentoCard(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SEQUÊNCIA ATIVA",
                        style = MaterialTheme.typography.labelMedium,
                        color = BentoTextSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "${uiState.streakDiasAtivos}d",
                        style = TabularHeroStyle.copy(color = BentoWhite)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Dias seguidos concluindo",
                        style = MaterialTheme.typography.labelSmall,
                        color = BentoTextSecondary
                    )
                }
            }
        }

        // Gráfico de Barras Vertical Monocromático da Distribuição Semanal
        item {
            BentoCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "DISTRIBUIÇÃO SEMANAL",
                            style = MaterialTheme.typography.labelMedium,
                            color = BentoTextSecondary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Serviços de Domingo a Sábado",
                            style = MaterialTheme.typography.titleMedium,
                            color = BentoWhite
                        )
                    }
                    Text(
                        text = "${uiState.resumoFinanceiro.totalServicosSemana} total",
                        style = TabularLabelStyle.copy(color = BentoWhite)
                    )
                }

                Spacer(Modifier.height(20.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    val lista = uiState.distribuicaoSemanal.ifEmpty {
                        listOf("DOM", "SEG", "TER", "QUA", "QUI", "SEX", "SÁB").map { it to 0 }
                    }

                    lista.forEach { (diaLabel, contagem) ->
                        val fracaoAltura = if (contagem > 0) {
                            (contagem.toFloat() / maxSemanal.toFloat()).coerceIn(0.14f, 1f)
                        } else {
                            0.06f
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Text(
                                text = contagem.toString(),
                                style = TabularLabelStyle.copy(
                                    color = if (contagem > 0) BentoWhite else BentoTextMuted
                                )
                            )
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .width(20.dp)
                                    .height(100.dp),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(20.dp)
                                        .height((100f * fracaoAltura).dp)
                                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                        .background(
                                            if (contagem > 0) BentoWhite else BentoBorderSubtle
                                        )
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = diaLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (contagem > 0) BentoWhite else BentoTextSecondary
                            )
                        }
                    }
                }
            }
        }

        // Consolidação Financeira Tabular
        item {
            BentoCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "RESUMO FINANCEIRO (JANELA 90 DIAS)",
                    style = MaterialTheme.typography.labelMedium,
                    color = BentoTextSecondary
                )
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Receita Semanal",
                            style = MaterialTheme.typography.bodySmall,
                            color = BentoTextSecondary
                        )
                        Text(
                            text = moeda.format(uiState.resumoFinanceiro.receitaSemanaAtual),
                            style = TabularMetricStyle.copy(color = BentoWhite)
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Receita do Mês",
                            style = MaterialTheme.typography.bodySmall,
                            color = BentoTextSecondary
                        )
                        Text(
                            text = moeda.format(uiState.resumoFinanceiro.receitaMesSelecionado),
                            style = TabularMetricStyle.copy(color = BentoWhite)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                val faturamentoTotal90Dias = uiState.todosServicos.sumOf { it.valor }
                Text(
                    text = "Volume total retido (90 dias): ${moeda.format(faturamentoTotal90Dias)}",
                    style = TabularBodyStyle.copy(color = BentoTextSecondary)
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
