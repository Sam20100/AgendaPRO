package br.com.agendapro.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import br.com.agendapro.data.model.Servico
import br.com.agendapro.ui.theme.BentoBackgroundOled
import br.com.agendapro.ui.theme.BentoBorderSubtle
import br.com.agendapro.ui.theme.BentoSurfacePressed
import br.com.agendapro.ui.theme.BentoTextMuted
import br.com.agendapro.ui.theme.BentoTextSecondary
import br.com.agendapro.ui.theme.BentoWhite
import br.com.agendapro.ui.theme.TabularBodyStyle
import br.com.agendapro.ui.theme.TabularLabelStyle
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DotMatrixHeatmap(
    densidadeTrimestral: Map<LocalDate, List<Servico>>,
    modifier: Modifier = Modifier
) {
    val hoje = remember { LocalDate.now() }
    // Matriz exata de 90 dias (15 colunas x 6 linhas)
    val dias90 = remember(hoje) {
        (89 downTo 0).map { hoje.minusDays(it.toLong()) }
    }
    var diaSelecionado by remember { mutableStateOf<LocalDate?>(null) }

    val moeda = remember { NumberFormat.getCurrencyInstance(Locale("pt", "BR")) }
    val formatoData = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }
    val diasComAtividade = densidadeTrimestral.count { it.value.isNotEmpty() }

    BentoCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "DENSIDADE TRIMESTRAL",
                    style = MaterialTheme.typography.labelMedium,
                    color = BentoTextSecondary
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Últimos 90 dias",
                    style = MaterialTheme.typography.titleMedium,
                    color = BentoWhite
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = BentoSurfacePressed
            ) {
                Text(
                    text = "$diasComAtividade dias ativos",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    style = TabularLabelStyle.copy(color = BentoWhite)
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (linha in 0 until 6) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (coluna in 0 until 15) {
                        val indice = linha * 15 + coluna
                        val data = dias90[indice]
                        val servicosDia = densidadeTrimestral[data].orEmpty()
                        val ativo = servicosDia.isNotEmpty()
                        val selecionado = diaSelecionado == data

                        val corPonto = when {
                            servicosDia.size >= 3 -> BentoWhite
                            servicosDia.isNotEmpty() -> BentoWhite.copy(alpha = 0.78f)
                            else -> BentoBorderSubtle
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(CircleShape)
                                .background(corPonto)
                                .then(
                                    if (selecionado) {
                                        Modifier.border(1.5.dp, BentoWhite, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable(enabled = ativo) {
                                    diaSelecionado = if (diaSelecionado == data) null else data
                                }
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = diaSelecionado != null) {
            val data = diaSelecionado
            if (data != null) {
                val servicos = densidadeTrimestral[data].orEmpty()
                val totalValor = servicos.sumOf { it.valor }
                val titulosResumo = servicos.take(2).joinToString(" • ") { it.titulo }
                val restante = if (servicos.size > 2) " +${servicos.size - 2}" else ""

                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BentoBackgroundOled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BentoBorderSubtle, RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${data.format(formatoData)} • ${servicos.size} serviço(s)",
                                style = TabularLabelStyle.copy(color = BentoWhite)
                            )
                            Text(
                                text = "$titulosResumo$restante",
                                style = MaterialTheme.typography.bodySmall,
                                color = BentoTextSecondary,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = moeda.format(totalValor),
                            style = TabularBodyStyle.copy(color = BentoWhite)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Toque em um ponto iluminado para detalhar",
                style = MaterialTheme.typography.labelSmall,
                color = BentoTextMuted
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(BentoBorderSubtle)
                )
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(BentoWhite.copy(alpha = 0.78f))
                )
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(BentoWhite)
                )
            }
        }
    }
}
