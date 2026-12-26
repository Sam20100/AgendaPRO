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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.agendapro.data.model.ModoUsoApp
import br.com.agendapro.ui.components.BentoCard
import br.com.agendapro.ui.components.CalendarioAnualPontinhosCard
import br.com.agendapro.ui.theme.BentoBackgroundOled
import br.com.agendapro.ui.theme.BentoBorderSubtle
import br.com.agendapro.ui.theme.BentoErrorAccent
import br.com.agendapro.ui.theme.BentoTextMuted
import br.com.agendapro.ui.theme.BentoTextSecondary
import br.com.agendapro.ui.theme.BentoWhite
import br.com.agendapro.ui.theme.TabularBodyStyle
import br.com.agendapro.ui.theme.TabularHeroStyle
import br.com.agendapro.ui.theme.TabularLabelStyle
import br.com.agendapro.ui.viewmodel.AgendaUiState
import java.text.NumberFormat
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

@Composable
fun StatsScreen(
    uiState: AgendaUiState,
    modifier: Modifier = Modifier
) {
    val ehFinanceiro = uiState.modoUso == ModoUsoApp.FINANCEIRO
    val moeda = remember { NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR")) }

    val primeiroRegistro = remember(uiState.todosServicos) {
        uiState.todosServicos
            .minByOrNull { it.toLocalDateTime() }
            ?.toLocalDateTime()
            ?.toLocalDate()
    }
    val jaPassouUmMes = remember(primeiroRegistro) {
        primeiroRegistro != null && ChronoUnit.DAYS.between(primeiroRegistro, LocalDate.now()) >= 30
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BentoBackgroundOled),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = if (ehFinanceiro) 196.dp else 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (ehFinanceiro) {
            // 1. Calendário Anual com Pontinhos por Mês
            item {
                CalendarioAnualPontinhosCard(
                    ano = uiState.mesAtual.year,
                    servicos = uiState.todosServicos
                )
            }

            // 2. Cards de ENTRADAS e SAÍDAS do mês (exibidos somente após 1 mês de uso)
            if (jaPassouUmMes) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                                text = moeda.format(uiState.resumoFinanceiro.receitaConfirmadaMes),
                                style = TabularBodyStyle.copy(
                                    color = BentoWhite,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "A confirmar: ${moeda.format(uiState.resumoFinanceiro.receitaAConfirmarMes)}",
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
                                text = moeda.format(uiState.resumoFinanceiro.saidasConfirmadasMes),
                                style = TabularBodyStyle.copy(
                                    color = if (uiState.resumoFinanceiro.saidasConfirmadasMes > 0.0) {
                                        BentoErrorAccent
                                    } else {
                                        BentoWhite
                                    },
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "A confirmar: ${moeda.format(uiState.resumoFinanceiro.saidasAConfirmarMes)}",
                                style = TabularLabelStyle.copy(color = BentoTextMuted),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                item {
                    BentoCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "RESUMO MENSAL DE ENTRADAS E SAÍDAS",
                            style = MaterialTheme.typography.labelSmall,
                            color = BentoTextSecondary
                        )
                        Spacer(Modifier.height(6.dp))
                        val diasAtuais = primeiroRegistro?.let {
                            ChronoUnit.DAYS.between(it, LocalDate.now()).coerceAtLeast(0)
                        } ?: 0L
                        val faltam = (30L - diasAtuais).coerceAtLeast(1L)
                        Text(
                            text = "Os cards de Entradas e Saídas do mês serão liberados após 1 mês completo de registros (faltam $faltam dia(s)).",
                            style = MaterialTheme.typography.bodySmall,
                            color = BentoTextMuted
                        )
                    }
                }
            }
        } else {
            // Modo Completo: mantém Taxa de Conclusão e Streak
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BentoCard(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "TAXA DE CONCLUSÃO",
                            style = MaterialTheme.typography.labelSmall,
                            color = BentoTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "${(uiState.taxaConclusaoGeral * 100).toInt()}%",
                            style = TabularHeroStyle.copy(color = BentoWhite)
                        )
                    }

                    BentoCard(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SEQUÊNCIA ATIVA",
                            style = MaterialTheme.typography.labelSmall,
                            color = BentoTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "${uiState.streakDiasAtivos}d",
                            style = TabularHeroStyle.copy(color = BentoWhite)
                        )
                    }
                }
            }
        }

        // Distribuição Semanal (comum aos dois modos)
        item {
            val maxContagem = (uiState.distribuicaoSemanal.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)

            BentoCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "DISTRIBUIÇÃO SEMANAL",
                    style = MaterialTheme.typography.labelMedium,
                    color = BentoTextSecondary
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    uiState.distribuicaoSemanal.forEach { (dia, quantidade) ->
                        val fracao = (quantidade.toFloat() / maxContagem.toFloat()).coerceIn(0.08f, 1f)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = quantidade.toString(),
                                style = TabularLabelStyle.copy(
                                    color = if (quantidade > 0) BentoWhite else BentoTextMuted
                                )
                            )
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.5f)
                                    .height((68 * fracao).dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (quantidade > 0) BentoWhite else BentoBorderSubtle)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = dia,
                                style = MaterialTheme.typography.labelSmall,
                                color = BentoTextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
