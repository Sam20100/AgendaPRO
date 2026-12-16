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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    onRegistrarAlvoTutorial: (String, Rect) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val moeda = remember { NumberFormat.getCurrencyInstance(Locale("pt", "BR")) }
    val formatoHora = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val formatoDataHoraCurta = remember { DateTimeFormatter.ofPattern("dd/MM HH:mm") }
    val agora = remember(uiState.todosServicos) { LocalDateTime.now() }

    val proximo = uiState.proximoServicoHoje

    // Fila de compromissos futuros apenas com status PENDENTE (exclui realizados e cancelados)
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

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = paddingHorizontal,
                end = paddingHorizontal,
                top = 12.dp,
                bottom = 96.dp // Reserva espaço limpo para o FAB quadrado no canto inferior direito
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
                    
