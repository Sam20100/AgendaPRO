package br.com.agendapro.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.agendapro.data.model.OrigemCadastro
import br.com.agendapro.data.model.Servico
import br.com.agendapro.ui.components.BentoCard
import br.com.agendapro.ui.theme.BentoBackgroundOled
import br.com.agendapro.ui.theme.BentoBorderSubtle
import br.com.agendapro.ui.theme.BentoErrorAccent
import br.com.agendapro.ui.theme.BentoSurfacePressed
import br.com.agendapro.ui.theme.BentoTextMuted
import br.com.agendapro.ui.theme.BentoTextSecondary
import br.com.agendapro.ui.theme.BentoWhite
import br.com.agendapro.ui.theme.TabularBodyStyle
import br.com.agendapro.ui.theme.TabularLabelStyle
import br.com.agendapro.ui.viewmodel.AgendaUiState
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun TimelineScreen(
    uiState: AgendaUiState,
    onSelecionarData: (LocalDate) -> Unit,
    onAlterarMes: (Long) -> Unit,
    onAbrirNovoServico: () -> Unit,
    onAlternarConclusao: (Servico) -> Unit,
    onEditarServico: (Servico) -> Unit,
    onExcluirServico: (Servico) -> Unit,
    onRegistrarAlvoTutorial: (String, Rect) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val localePt = remember { Locale("pt", "BR") }
    val dataSelecionada = uiState.dataSelecionada
    val hoje = remember { LocalDate.now() }

    val listaDias = remember(hoje) {
        (-180L..185L).map { hoje.plusDays(it) }
    }

    val indiceInicial = remember(listaDias, dataSelecionada) {
        val idx = listaDias.indexOf(dataSelecionada)
        if (idx >= 0) (idx - 2).coerceAtLeast(0) else 178
    }

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = indiceInicial)
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(dataSelecionada) {
        val idx = listaDias.indexOf(dataSelecionada)
        if (idx >= 0) {
            val visiveis = listState.layoutInfo.visibleItemsInfo.map { it.index }
            if (idx !in visiveis) {
                val destino = (idx - 2).coerceAtLeast(0)
                listState.animateScrollToItem(destino)
            }
        }
    }

    val mesVisivelNoTopo by remember {
        derivedStateOf {
            val indiceCentro = (listState.firstVisibleItemIndex + 2)
                .coerceIn(0, listaDias.lastIndex)
            listaDias[indiceCentro]
        }
    }

    val formatoMesAno = remember(mesVisivelNoTopo) {
        val mes = mesVisivelNoTopo.month.getDisplayName(TextStyle.FULL, localePt)
            .replaceFirstChar { it.uppercase() }
        "$mes ${mesVisivelNoTopo.year}"
    }

    val diasComServico = remember(uiState.todosServicos) {
        uiState.todosServicos
            .filter { !it.estaCancelado }
            .map { it.toLocalDateTime().toLocalDate() }
            .toSet()
    }

    val formatoDiaCompleto = remember {
        DateTimeFormatter.ofPattern("dd 'de' MMMM", localePt)
    }

    val cronologiaOrdenada = remember(uiState.servicosDoDia) {
        uiState.servicosDoDia.sortedBy { it.toLocalDateTime() }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BentoBackgroundOled),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            BentoCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coords ->
                        if (coords.isAttached) {
                            onRegistrarAlvoTutorial("timeline_dias", coords.boundsInRoot())
                        }
                    },
                contentPadding = PaddingValues(vertical = 14.dp, horizontal = 10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val alvo = (listState.firstVisibleItemIndex - 7).coerceAtLeast(0)
                            coroutineScope.launch {
                                listState.animateScrollToItem(alvo)
                            }
                        }
                    ) {
                        Icon(
                            Icons.Default.ChevronLeft,
                            contentDescription = "Rolar semana para trás",
                            tint = BentoWhite
                        )
                    }

                    Text(
                        text = formatoMesAno,
                        style = MaterialTheme.typography.titleMedium,
                        color = BentoWhite
                    )

                    IconButton(
                        onClick = {
                            val alvo = (listState.firstVisibleItemIndex + 7)
                                .coerceAtMost(listaDias.lastIndex)
                            coroutineScope.launch {
                                listState.animateScrollToItem(alvo)
                            }
                        }
                    ) {
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = "Rolar semana para frente",
                            tint = BentoWhite
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                LazyRow(
                    state = listState,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = listaDias,
                        key = { it.toEpochDay() }
                    ) { dia ->
                        val ativo = dia == dataSelecionada
                        val ehHoje = dia == hoje
                        val temServico = diasComServico.contains(dia)
                        val letraDia = dia.dayOfWeek
                            .getDisplayName(TextStyle.NARROW, localePt)
                            .uppercase()

                        Surface(
                            onClick = {
                                onSelecionarData(dia)
                                val mesDoDia = YearMonth.from(dia)
                                if (mesDoDia != uiState.mesAtual) {
                                    val diffMeses = (mesDoDia.year * 12L + mesDoDia.monthValue) -
                                        (uiState.mesAtual.year * 12L + uiState.mesAtual.monthValue)
                                    onAlterarMes(diffMeses)
                                }
                            },
                            shape = RoundedCornerShape(18.dp),
                            color = when {
                                ativo -> BentoWhite
                                ehHoje -> BentoSurfacePressed
                                else -> BentoBackgroundOled
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = when {
                                    ativo -> BentoWhite
                                    ehHoje -> BentoWhite.copy(alpha = 0.55f)
                                    else -> BentoBorderSubtle
                                }
                            ),
                            modifier = Modifier.width(48.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = letraDia,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (ativo) BentoBackgroundOled else BentoTextSecondary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = dia.dayOfMonth.toString().padStart(2, '0'),
                                    style = TabularBodyStyle.copy(
                                        color = if (ativo) BentoBackgroundOled else BentoWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Spacer(Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                temServico && ativo -> BentoBackgroundOled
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

        if (uiState.eventosExternosDoDia.isNotEmpty()) {
            item {
                BentoCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.EventBusy,
                            contentDescription = null,
                            tint = BentoWhite,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "GOOGLE CALENDAR (SOMENTE LEITURA)",
                            style = MaterialTheme.typography.labelMedium,
                            color = BentoTextSecondary
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    uiState.eventosExternosDoDia.forEach { ev ->
                        val horario = if (ev.diaInteiro) {
                            if (ev.ehFeriado) "Feriado" else "Dia inteiro"
                        } else {
                            "${ev.inicio.format(DateTimeFormatter.ofPattern("HH:mm"))} - " +
                                ev.fim.format(DateTimeFormatter.ofPattern("HH:mm"))
                        }
                        Text(
                            text = "• ${ev.titulo} ($horario)",
                            style = TabularBodyStyle.copy(color = BentoWhite)
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = dataSelecionada.format(formatoDiaCompleto),
                        style = MaterialTheme.typography.titleMedium,
                        color = BentoWhite
                    )
                    Text(
                        text = "${cronologiaOrdenada.size} serviço(s) agendado(s)",
                        style = TabularLabelStyle.copy(color = BentoTextSecondary)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = BentoWhite,
                    modifier = Modifier.clickable(onClick = onAbrirNovoServico)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Adicionar serviço",
                            tint = BentoBackgroundOled,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Agendar",
                            style = MaterialTheme.typography.labelLarge,
                            color = BentoBackgroundOled
                        )
                    }
                }
            }
        }

        if (cronologiaOrdenada.isEmpty()) {
            item {
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Nenhum atendimento nesta data.",
                        style = MaterialTheme.typography.titleSmall,
                        color = BentoWhite
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Toque em Agendar para cadastrar manualmente ou por comando de voz.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BentoTextSecondary
                    )
                }
            }
        } else {
            items(cronologiaOrdenada, key = { it.id }) { servico ->
                TimelineServicoCard(
                    servico = servico,
                    onAlternarConclusao = { onAlternarConclusao(servico) },
                    onEditar = { onEditarServico(servico) },
                    onExcluir = { onExcluirServico(servico) }
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun TimelineServicoCard(
    servico: Servico,
    onAlternarConclusao: () -> Unit,
    onEditar: () -> Unit,
    onExcluir: () -> Unit
) {
    val moeda = remember { NumberFormat.getCurrencyInstance(Locale("pt", "BR")) }
    val horaFormatada = servico.toLocalDateTime().format(DateTimeFormatter.ofPattern("HH:mm"))
    val inativo = servico.estaRealizado || servico.estaCancelado

    BentoCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
        onClick = {
            if (!servico.estaCancelado) {
                onAlternarConclusao()
            }
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (!servico.estaCancelado) {
                        onAlternarConclusao()
                    }
                }
            ) {
                Icon(
                    imageVector = when {
                        servico.estaCancelado -> Icons.Default.Cancel
                        servico.estaRealizado -> Icons.Default.CheckCircle
                        else -> Icons.Default.RadioButtonUnchecked
                    },
                    contentDescription = when {
                        servico.estaCancelado -> "Serviço não realizado"
                        servico.estaRealizado -> "Serviço realizado"
                        else -> "Marcar como realizado"
                    },
                    tint = when {
                        servico.estaCancelado -> BentoErrorAccent
                        servico.estaRealizado -> BentoWhite
                        else -> BentoTextMuted
                    }
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = horaFormatada,
                        style = TabularLabelStyle.copy(
                            color = if (inativo) BentoTextMuted else BentoWhite
                        )
                    )
                    if (servico.estaCancelado) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = BentoErrorAccent.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = "NÃO REALIZADO",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = BentoErrorAccent
                            )
                        }
                    } else if (servico.origemEnum() == OrigemCadastro.VOZ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = BentoSurfacePressed
                        ) {
                            Text(
                                text = "VOZ",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = BentoTextSecondary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(3.dp))

                Text(
                    text = servico.titulo,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (inativo) BentoTextSecondary else BentoWhite,
                    textDecoration = if (inativo) {
                        TextDecoration.LineThrough
                    } else {
                        TextDecoration.None
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = moeda.format(servico.valor),
                    style = TabularBodyStyle.copy(
                        color = if (inativo) BentoTextMuted else BentoTextSecondary
                    )
                )
            }

            IconButton(onClick = onEditar) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = "Editar serviço",
                    tint = BentoTextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(onClick = onExcluir) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Excluir serviço",
                    tint = BentoErrorAccent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
