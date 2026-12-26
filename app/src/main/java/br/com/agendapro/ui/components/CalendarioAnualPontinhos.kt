package br.com.agendapro.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.agendapro.data.model.Servico
import br.com.agendapro.ui.theme.BentoBackgroundOled
import br.com.agendapro.ui.theme.BentoBorderSubtle
import br.com.agendapro.ui.theme.BentoErrorAccent
import br.com.agendapro.ui.theme.BentoTextMuted
import br.com.agendapro.ui.theme.BentoTextSecondary
import br.com.agendapro.ui.theme.BentoWhite
import br.com.agendapro.ui.theme.TabularBodyStyle
import br.com.agendapro.ui.theme.TabularLabelStyle
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val NomesMesesCurtos = listOf(
    "Jan", "Fev", "Mar", "Abr", "Mai", "Jun",
    "Jul", "Ago", "Set", "Out", "Nov", "Dez"
)

@Composable
fun CalendarioAnualPontinhosCard(
    ano: Int,
    servicos: List<Servico>,
    modifier: Modifier = Modifier
) {
    var mesSelecionado by remember { mutableStateOf<YearMonth?>(null) }

    val servicosPorData = remember(servicos, ano) {
        servicos
            .filter { !it.estaCancelado && it.toLocalDateTime().year == ano }
            .groupBy { it.toLocalDateTime().toLocalDate() }
    }

    BentoCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CALENDÁRIO ANUAL • $ano",
                style = MaterialTheme.typography.labelMedium,
                color = BentoTextSecondary
            )
            Text(
                text = "Toque em um mês",
                style = MaterialTheme.typography.labelSmall,
                color = BentoTextMuted
            )
        }

        Spacer(Modifier.height(14.dp))

        // 4 linhas x 3 colunas (Jan..Dez)
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            for (linha in 0 until 4) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (coluna in 0 until 3) {
                        val mesNumero = linha * 3 + coluna + 1
                        val ym = YearMonth.of(ano, mesNumero)
                        MiniMesPontinhos(
                            yearMonth = ym,
                            nomeCurto = NomesMesesCurtos[mesNumero - 1],
                            servicosPorData = servicosPorData,
                            onClick = { mesSelecionado = ym },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    mesSelecionado?.let { ym ->
        DetalhesMesDialog(
            yearMonth = ym,
            servicosPorData = servicosPorData,
            onDismiss = { mesSelecionado = null }
        )
    }
}

@Composable
private fun MiniMesPontinhos(
    yearMonth: YearMonth,
    nomeCurto: String,
    servicosPorData: Map<LocalDate, List<Servico>>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalDias = yearMonth.lengthOfMonth()

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = nomeCurto,
            style = MaterialTheme.typography.labelMedium,
            color = BentoWhite,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))

        val colunas = 7
        val linhas = (totalDias + colunas - 1) / colunas
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            for (r in 0 until linhas) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (c in 0 until colunas) {
                        val dia = r * colunas + c + 1
                        if (dia <= totalDias) {
                            val data = yearMonth.atDay(dia)
                            val itensDia = servicosPorData[data].orEmpty()
                            val temEntrada = itensDia.any { !it.ehSaida }
                            val temSaida = itensDia.any { it.ehSaida }

                            val corPonto = when {
                                temEntrada -> BentoWhite
                                temSaida -> BentoErrorAccent
                                else -> BentoBorderSubtle
                            }

                            Box(
                                modifier = Modifier
                                    .size(4.5.dp)
                                    .clip(CircleShape)
                                    .background(corPonto)
                            )
                        } else {
                            Spacer(modifier = Modifier.size(4.5.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetalhesMesDialog(
    yearMonth: YearMonth,
    servicosPorData: Map<LocalDate, List<Servico>>,
    onDismiss: () -> Unit
) {
    val moeda = remember { NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR")) }
    val formatoDia = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }
    val nomeMes = NomesMesesCurtos[yearMonth.monthValue - 1]

    val diasComMovimento = remember(servicosPorData, yearMonth) {
        servicosPorData
            .filter { (data, lista) ->
                data.year == yearMonth.year && data.monthValue == yearMonth.monthValue && lista.isNotEmpty()
            }
            .toSortedMap(compareByDescending { it })
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF141414),
        title = {
            Text(
                text = "Movimentações • $nomeMes/${yearMonth.year}",
                color = BentoWhite,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            if (diasComMovimento.isEmpty()) {
                Text(
                    text = "Nenhuma entrada ou saída registrada neste mês.",
                    style = MaterialTheme.typography.bodySmall,
                    color = BentoTextSecondary
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(diasComMovimento.entries.toList()) { (data, lista) ->
                        val entradas = lista.filter { !it.ehSaida }.sumOf { it.valor }
                        val saidas = lista.filter { it.ehSaida }.sumOf { it.valor }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = BentoBackgroundOled,
                            border = BorderStroke(1.dp, BentoBorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = data.format(formatoDia),
                                    style = TabularLabelStyle.copy(
                                        color = BentoWhite,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                )
                                Spacer(Modifier.height(6.dp))
                                HorizontalDivider(color = BentoBorderSubtle, thickness = 1.dp)
                                Spacer(Modifier.height(6.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Entradas: ${moeda.format(entradas)}",
                                        style = TabularBodyStyle.copy(color = BentoWhite, fontSize = 12.sp)
                                    )
                                    Text(
                                        text = "Saídas: ${moeda.format(saidas)}",
                                        style = TabularBodyStyle.copy(
                                            color = if (saidas > 0.0) BentoErrorAccent else BentoTextMuted,
                                            fontSize = 12.sp
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BentoWhite,
                    contentColor = BentoBackgroundOled
                )
            ) {
                Text("Fechar", fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
