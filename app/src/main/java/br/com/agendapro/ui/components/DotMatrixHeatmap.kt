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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun DotMatrixHeatmap(
    densidadeTrimestral: Map<LocalDate, List<Servico>> = emptyMap(),
    todosServicos: List<Servico> = emptyList(),
    modifier: Modifier = Modifier
) {
    val hoje = remember { LocalDate.now() }
    val localePt = remember { Locale("pt", "BR") }
    var mesExibido by remember { mutableStateOf(YearMonth.from(hoje)) }
    var diaSelecionado by remember { mutableStateOf<LocalDate?>(null) }

    // Mescla ambas as fontes de forma segura para nunca faltar dado
    val servicosPorDia = remember(densidadeTrimestral, todosServicos) {
        if (todosServicos.isNotEmpty()) {
            todosServicos.groupBy { it.toLocalDateTime().toLocalDate() }
        } else {
            densidadeTrimestral
        }
    }

    val diasAtivosNoMes = remember(servicosPorDia, mesExibido) {
        servicosPorDia.count { (data, lista) ->
            YearMonth.from(data) == mesExibido && lista.isNotEmpty()
        }
    }

    val tituloMes = remember(mesExibido) {
        val nomeMes = mesExibido.month
            .getDisplayName(TextStyle.FULL, localePt)
            .replaceFirstChar { it.uppercase() }
        "$nomeMes ${mesExibido.year}"
    }

    // Grade fixa de 6 semanas (42 células) para manter a altura do card sempre constante
    val celulasCalendario = remember(mesExibido) {
        val primeiroDia = mesExibido.atDay(1)
        val deslocamentoInicial = primeiroDia.dayOfWeek.value % 7
        val totalDiasMes = mesExibido.lengthOfMonth()
        val lista = mutableListOf<LocalDate?>()

        repeat(deslocamentoInicial) { lista.add(null) }
        for (dia in 1..totalDiasMes) {
            lista.add(mesExibido.atDay(dia))
        }
        while (lista.size < 42) {
            lista.add(null)
        }
        lista.chunked(7)
    }

    val diasSemanaCabecalho = remember { listOf("D", "S", "T", "Q", "Q", "S", "S") }
    val moeda = remember { NumberFormat.getCurrencyInstance(localePt) }
    val formatoData = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }

    BentoCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        mesExibido = mesExibido.minusMonths(1)
                        diaSelecionado = null
                    },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = "Mês anterior",
                        tint = BentoWhite
                    )
                }

                Text(
                    text = tituloMes,
                    style = MaterialTheme.typography.titleMedium,
                    color = BentoWhite,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                IconButton(
                    onClick = {
                        mesExibido = mesExibido.plusMonths(1)
                        diaSelecionado = null
                    },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Próximo mês",
                        tint = BentoWhite
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = BentoSurfacePressed
            ) {
                Text(
                    text = "$diasAtivosNoMes dias ativos",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    style = TabularLabelStyle.copy(color = BentoWhite)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            diasSemanaCabecalho.forEach { sigla ->
                Text(
                    text = sigla,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = BentoTextSecondary
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            celulasCalendario.forEach { semana ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    semana.forEach { data ->
                        if (data == null) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                            )
                        } else {
                            val servicosDia = servicosPorDia[data].orEmpty()
                            val temServico = servicosDia.isNotEmpty()
                            val ehHoje = data == hoje
                            val selecionado = diaSelecionado == data

                            val corFundo = when {
                                selecionado -> BentoWhite
                                ehHoje -> BentoSurfacePressed
                                else -> BentoBackgroundOled
                            }

                            val corBorda = when {
                                selecionado -> BentoWhite
                                ehHoje -> BentoWhite.copy(alpha = 0.6f)
                                temServico -> BentoBorderSubtle
                                else -> Color.Transparent
                            }

                            val corTexto = when {
                                selecionado -> BentoBackgroundOled
                                ehHoje || temServico -> BentoWhite
                                else -> BentoTextSecondary
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(corFundo)
                                    .border(1.dp, corBorda, RoundedCornerShape(10.dp))
                                    .clickable {
                                        diaSelecionado = if (diaSelecionado == data) null else data
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = data.dayOfMonth.toString(),
                                    style = TabularLabelStyle.copy(
                                        color = corTexto,
                                        fontWeight = if (ehHoje || selecionado || temServico) {
                                            FontWeight.Bold
                                        } else {
                                            FontWeight.Normal
                                        }
                                    )
                                )
                                Spacer(Modifier.height(2.dp))
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                temServico && selecionado -> BentoBackgroundOled
                                                temServico -> BentoWhite
                                                else -> Color.Transparent
                                            }
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = diaSelecionado != null) {
            val data = diaSelecionado
            if (data != null) {
                val servicos = servicosPorDia[data].orEmpty()
                val totalValor = servicos.sumOf { it.valor }
                val resumoTexto = if (servicos.isEmpty()) {
                    "Nenhum serviço agendado neste dia"
                } else {
                    val titulos = servicos.take(2).joinToString(" • ") { it.titulo }
                    val restante = if (servicos.size > 2) " +${servicos.size - 2}" else ""
                    "$titulos$restante"
                }

                Spacer(Modifier.height(10.dp))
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
                                text = resumoTexto,
                                style = MaterialTheme.typography.bodySmall,
                                color = BentoTextSecondary,
                                maxLines = 1
                            )
                        }
                        if (servicos.isNotEmpty()) {
                            Text(
                                text = moeda.format(totalValor),
                                style = TabularBodyStyle.copy(color = BentoWhite)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = "Toque em uma data para visualizar o resumo do dia",
            style = MaterialTheme.typography.labelSmall,
            color = BentoTextMuted
        )
    }
}
