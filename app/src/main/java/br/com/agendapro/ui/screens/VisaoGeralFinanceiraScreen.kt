package br.com.agendapro.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.agendapro.ui.components.BentoCard
import br.com.agendapro.ui.theme.BentoBackgroundOled
import br.com.agendapro.ui.theme.BentoBorderSubtle
import br.com.agendapro.ui.theme.BentoErrorAccent
import br.com.agendapro.ui.theme.BentoTextMuted
import br.com.agendapro.ui.theme.BentoTextSecondary
import br.com.agendapro.ui.theme.BentoWhite
import br.com.agendapro.ui.theme.TabularBodyStyle
import br.com.agendapro.ui.theme.TabularHeroStyle
import br.com.agendapro.ui.viewmodel.AgendaUiState
import java.text.NumberFormat
import java.util.Locale

@Composable
fun VisaoGeralFinanceiraScreen(
    uiState: AgendaUiState,
    modifier: Modifier = Modifier
) {
    val moeda = remember { NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR")) }
    val totalEntradas = remember(uiState.todosServicos) {
        uiState.todosServicos.filter { !it.estaCancelado && !it.ehSaida }.sumOf { it.valor }
    }
    val totalSaidas = remember(uiState.todosServicos) {
        uiState.todosServicos.filter { !it.estaCancelado && it.ehSaida }.sumOf { it.valor }
    }
    val saldoJornada = totalEntradas - totalSaidas + uiState.resumosTrimestrais.sumOf { it.saldoLiquido }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BentoBackgroundOled),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BentoCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "JORNADA FINANCEIRA",
                    style = MaterialTheme.typography.labelMedium,
                    color = BentoTextSecondary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = moeda.format(saldoJornada),
                    style = TabularHeroStyle.copy(
                        color = if (saldoJornada < 0.0) BentoErrorAccent else BentoWhite
                    )
                )
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = BentoBorderSubtle, thickness = 1.dp)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("ENTRADAS", style = MaterialTheme.typography.labelSmall, color = BentoTextMuted)
                        Text(moeda.format(totalEntradas), style = TabularBodyStyle.copy(color = BentoWhite))
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("SAÍDAS", style = MaterialTheme.typography.labelSmall, color = BentoTextMuted)
                        Text(
                            moeda.format(totalSaidas),
                            style = TabularBodyStyle.copy(
                                color = if (totalSaidas > 0.0) BentoErrorAccent else BentoWhite
                            )
                        )
                    }
                }
            }
        }

        if (uiState.resumosTrimestrais.isNotEmpty()) {
            item {
                Text(
                    text = "TRIMESTRES CONSOLIDADOS",
                    style = MaterialTheme.typography.labelMedium,
                    color = BentoTextSecondary
                )
            }
            items(uiState.resumosTrimestrais) { resumo ->
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = resumo.rotulo,
                            style = MaterialTheme.typography.titleSmall,
                            color = BentoWhite,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = moeda.format(resumo.saldoLiquido),
                            style = TabularBodyStyle.copy(
                                color = if (resumo.saldoLiquido < 0.0) BentoErrorAccent else BentoWhite,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        } else {
            item {
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Seu histórico trimestral aparecerá aqui conforme os ciclos de 90 dias forem concluídos e salvos na nuvem.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BentoTextMuted
                    )
                }
            }
        }
    }
}
