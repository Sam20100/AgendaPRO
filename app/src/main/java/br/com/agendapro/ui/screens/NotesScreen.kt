package br.com.agendapro.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.agendapro.BuildConfig
import br.com.agendapro.data.model.ModoUsoApp
import br.com.agendapro.data.update.AppUpdateManager
import br.com.agendapro.data.update.EstadoDownloadApk
import br.com.agendapro.data.update.ResultadoConsultaUpdate
import br.com.agendapro.ui.components.BentoCard
import br.com.agendapro.ui.theme.BentoBackgroundOled
import br.com.agendapro.ui.theme.BentoBorderSubtle
import br.com.agendapro.ui.theme.BentoErrorAccent
import br.com.agendapro.ui.theme.BentoSurfaceCard
import br.com.agendapro.ui.theme.BentoTextMuted
import br.com.agendapro.ui.theme.BentoTextSecondary
import br.com.agendapro.ui.theme.BentoWhite
import br.com.agendapro.ui.theme.TabularLabelStyle
import br.com.agendapro.ui.viewmodel.AgendaUiState
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val DialogSurfaceOled = Color(0xFF141414)

private sealed interface EstadoAtualizacao {
    data object Oculto : EstadoAtualizacao
    data object Verificando : EstadoAtualizacao
    data class AtualizacaoDisponivel(
        val versaoRemota: String,
        val notasRelease: String,
        val urlDownloadApk: String
    ) : EstadoAtualizacao
    data class Baixando(
        val versaoRemota: String,
        val progresso: Int
    ) : EstadoAtualizacao
    data class JaAtualizado(val versaoAtual: String) : EstadoAtualizacao
    data class Erro(val mensagem: String) : EstadoAtualizacao
}

@Composable
fun NotesScreen(
    uiState: AgendaUiState,
    onAdicionarNota: (String) -> Unit,
    onExcluirNota: (String) -> Unit,
    onAlterarModoUso: (ModoUsoApp) -> Unit = {},
    onIniciarTutorialAssistido: () -> Unit = {},
    onRegistrarAlvoTutorial: (String, Rect) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var rascunhoNota by remember { mutableStateOf("") }
    val formatoDataHora = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy • HH:mm") }
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val updateManager = remember(context) { AppUpdateManager(context.applicationContext) }
    var estadoAtualizacao by remember { mutableStateOf<EstadoAtualizacao>(EstadoAtualizacao.Oculto) }

    fun iniciarVerificacaoAtualizacao() {
        estadoAtualizacao = EstadoAtualizacao.Verificando
        scope.launch {
            estadoAtualizacao = when (val res = updateManager.consultarUltimaRelease()) {
                is ResultadoConsultaUpdate.Disponivel -> EstadoAtualizacao.AtualizacaoDisponivel(
                    versaoRemota = res.versaoRemota,
                    notasRelease = res.notasRelease,
                    urlDownloadApk = res.urlDownloadApk
                )
                is ResultadoConsultaUpdate.Atualizado -> EstadoAtualizacao.JaAtualizado(res.versaoAtual)
                is ResultadoConsultaUpdate.Erro -> EstadoAtualizacao.Erro(res.mensagem)
            }
        }
    }

    fun iniciarDownloadEInstalacao(urlApk: String, versaoRemota: String) {
        if (!updateManager.podeInstalarPacotesDesconhecidos()) {
            updateManager.abrirConfiguracaoPermissaoInstalacao()
            estadoAtualizacao = EstadoAtualizacao.Erro(
                "Ative a permissão 'Instalar apps desconhecidos' para o AgendaPRO e toque em Verificar novamente."
            )
            return
        }

        scope.launch {
            updateManager.baixarEValidarApk(urlApk, versaoRemota).collect { estado ->
                when (estado) {
                    is EstadoDownloadApk.Baixando -> {
                        estadoAtualizacao = EstadoAtualizacao.Baixando(
                            versaoRemota = versaoRemota,
                            progresso = estado.progressoPercentual
                        )
                    }
                    is EstadoDownloadApk.Concluido -> {
                        updateManager.iniciarInstalacaoApk(estado.arquivoApk)
                            .onSuccess {
                                estadoAtualizacao = EstadoAtualizacao.Oculto
                            }
                            .onFailure { erro ->
                                estadoAtualizacao = EstadoAtualizacao.Erro(
                                    "Falha ao abrir instalador: ${erro.localizedMessage ?: erro.message ?: "erro desconhecido"}"
                                )
                            }
                    }
                    is EstadoDownloadApk.Falha -> {
                        estadoAtualizacao = EstadoAtualizacao.Erro(estado.mensagem)
                    }
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(BentoBackgroundOled)
    ) {
        val alturaTotalPx = with(density) { maxHeight.toPx() }
        val alturaRecolhidaPx = with(density) { 64.dp.toPx() }
        val offsetFechadoPx = (alturaTotalPx - alturaRecolhidaPx).coerceAtLeast(0f)

        val offsetY = remember { Animatable(0f) }
        var jaInicializouPosicao by remember { mutableStateOf(false) }
        var iniciouAbertoNoGesto by remember { mutableStateOf(false) }
        var ultimoDeltaArraste by remember { mutableFloatStateOf(0f) }

        LaunchedEffect(offsetFechadoPx) {
            if (offsetFechadoPx > 0f) {
                if (!jaInicializouPosicao) {
                    offsetY.snapTo(offsetFechadoPx)
                    jaInicializouPosicao = true
                } else if (offsetY.value > offsetFechadoPx) {
                    offsetY.snapTo(offsetFechadoPx)
                }
            }
        }

        val deslocamentoAtualPx = if (!jaInicializouPosicao) offsetFechadoPx else offsetY.value
        val progressoAbertura = if (offsetFechadoPx > 0f) {
            (1f - (deslocamentoAtualPx / offsetFechadoPx)).coerceIn(0f, 1f)
        } else {
            0f
        }
        val estaAberto = progressoAbertura > 0.5f

        val animSpecSemMola = spring<Float>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        )

        fun abrirCartao() {
            scope.launch {
                offsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = animSpecSemMola
                )
            }
        }

        fun fecharCartao() {
            scope.launch {
                offsetY.animateTo(
                    targetValue = offsetFechadoPx,
                    animationSpec = animSpecSemMola
                )
            }
        }

        fun finalizarGestoArraste(velocidadeY: Float = 0f) {
            val deveAbrir = when {
                velocidadeY < -350f -> true
                velocidadeY > 350f -> false
                !iniciouAbertoNoGesto -> progressoAbertura >= 0.15f ||
                    (ultimoDeltaArraste < -0.5f && progressoAbertura > 0.06f)
                else -> progressoAbertura > 0.85f &&
                    !(ultimoDeltaArraste > 0.5f && progressoAbertura < 0.94f)
            }
            ultimoDeltaArraste = 0f
            if (deveAbrir) abrirCartao() else fecharCartao()
        }

        val nestedScrollWallet = remember(offsetFechadoPx) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    val deltaY = available.y
                    if (deltaY < 0f && offsetY.value > 0f) {
                        if (offsetY.value >= offsetFechadoPx - 1f) {
                            iniciouAbertoNoGesto = false
                        }
                        val novo = (offsetY.value + deltaY).coerceIn(0f, offsetFechadoPx)
                        val consumido = novo - offsetY.value
                        ultimoDeltaArraste = deltaY
                        scope.launch { offsetY.snapTo(novo) }
                        return Offset(0f, consumido)
                    }
                    return Offset.Zero
                }

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource
                ): Offset {
                    val deltaY = available.y
                    if (deltaY > 0f && source == NestedScrollSource.UserInput) {
                        if (offsetY.value <= 1f) {
                            iniciouAbertoNoGesto = true
                        }
                        val novo = (offsetY.value + deltaY).coerceIn(0f, offsetFechadoPx)
                        val consumido = novo - offsetY.value
                        ultimoDeltaArraste = deltaY
                        scope.launch { offsetY.snapTo(novo) }
                        return Offset(0f, consumido)
                    }
                    return Offset.Zero
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    if (offsetY.value > 0f && offsetY.value < offsetFechadoPx) {
                        finalizarGestoArraste(velocidadeY = available.y)
                        return available
                    }
                    return Velocity.Zero
                }
            }
        }

        // Camada 1: Lista principal de Notas Rápidas
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = 84.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "CAPTURA RÁPIDA DE CAMPO",
                        style = MaterialTheme.typography.labelMedium,
                        color = BentoTextSecondary
                    )
                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = rascunhoNota,
                        onValueChange = { rascunhoNota = it },
                        placeholder = {
                            Text(
                                text = "Anote materiais, medidas ou orçamentos...",
                                color = BentoTextMuted
                            )
                        },
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BentoWhite,
                            unfocusedBorderColor = BentoBorderSubtle,
                            focusedTextColor = BentoWhite,
                            unfocusedTextColor = BentoWhite,
                            cursorColor = BentoWhite,
                            focusedContainerColor = BentoBackgroundOled,
                            unfocusedContainerColor = BentoBackgroundOled
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 4
                    )

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = {
                                if (rascunhoNota.isNotBlank()) {
                                    onAdicionarNota(rascunhoNota)
                                    rascunhoNota = ""
                                }
                            },
                            enabled = rascunhoNota.isNotBlank(),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BentoWhite,
                                contentColor = BentoBackgroundOled,
                                disabledContainerColor = BentoBorderSubtle,
                                disabledContentColor = BentoTextMuted
                            )
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Salvar Nota")
                        }
                    }
                }
            }

            item {
                Text(
                    text = "${uiState.notasRapidas.size} lembrete(s) salvo(s)",
                    style = TabularLabelStyle.copy(color = BentoTextSecondary)
                )
            }

            if (uiState.notasRapidas.isEmpty()) {
                item {
                    BentoCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Nenhuma nota rápida registrada.",
                            style = MaterialTheme.typography.titleSmall,
                            color = BentoWhite
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Suas notas funcionam offline e sincronizam com o Firestore quando houver rede.",
                            style = MaterialTheme.typography.bodySmall,
                            color = BentoTextSecondary
                        )
                    }
                }
            } else {
                items(uiState.notasRapidas, key = { it.id }) { nota ->
                    BentoCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = nota.toLocalDateTime().format(formatoDataHora),
                                    style = TabularLabelStyle.copy(color = BentoTextSecondary)
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = nota.conteudo,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = BentoWhite
                                )
                            }

                            IconButton(onClick = { onExcluirNota(nota.id) }) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Excluir nota",
                                    tint = BentoErrorAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Camada 2: Cartão Deslizável Contínuo (sem efeito mola)
        Surface(
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
            color = if (progressoAbertura > 0.25f) BentoBackgroundOled else BentoSurfaceCard,
            border = BorderStroke(1.dp, BentoBorderSubtle),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (progressoAbertura > 0.85f) 0.dp else 10.dp)
                .offset { IntOffset(0, deslocamentoAtualPx.roundToInt()) }
                .nestedScroll(nestedScrollWallet)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            if (coords.isAttached && !estaAberto) {
                                onRegistrarAlvoTutorial("notes_wallet_handle", coords.boundsInRoot())
                            }
                        }
                        .pointerInput(offsetFechadoPx) {
                            val velocityTracker = VelocityTracker()
                            detectVerticalDragGestures(
                                onDragStart = {
                                    velocityTracker.resetTracking()
                                    iniciouAbertoNoGesto = offsetY.value < (offsetFechadoPx * 0.5f)
                                    ultimoDeltaArraste = 0f
                                },
                                onVerticalDrag = { change, dragAmount ->
                                    velocityTracker.addPosition(
                                        change.uptimeMillis,
                                        change.position
                                    )
                                    change.consume()
                                    ultimoDeltaArraste = dragAmount
                                    scope.launch {
                                        val novo = (offsetY.value + dragAmount)
                                            .coerceIn(0f, offsetFechadoPx)
                                        offsetY.snapTo(novo)
                                    }
                                },
                                onDragEnd = {
                                    val velY = velocityTracker.calculateVelocity().y
                                    finalizarGestoArraste(velocidadeY = velY)
                                },
                                onDragCancel = {
                                    finalizarGestoArraste(velocidadeY = 0f)
                                }
                            )
                        }
                        .clickable {
                            if (estaAberto) fecharCartao() else abrirCartao()
                        }
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .width(40.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(BentoTextMuted)
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (estaAberto) {
                                "Central do Aplicativo"
                            } else {
                                "AgendaPRO • v${BuildConfig.VERSION_NAME}"
                            },
                            style = TabularLabelStyle.copy(
                                color = BentoWhite,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (estaAberto) "Arraste p/ fechar" else "Arraste p/ abrir",
                                style = MaterialTheme.typography.labelSmall,
                                color = BentoTextSecondary
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = if (estaAberto) {
                                    Icons.Default.KeyboardArrowDown
                                } else {
                                    Icons.Default.KeyboardArrowUp
                                },
                                contentDescription = if (estaAberto) "Fechar painel" else "Abrir painel",
                                tint = BentoWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = BentoBorderSubtle)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Card 1: Versão Atual e Verificação de Atualizações
                    BentoCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "VERSÃO INSTALADA",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BentoTextSecondary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "AgendaPRO v${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = BentoWhite
                                )
                            }

                            Button(
                                onClick = { iniciarVerificacaoAtualizacao() },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Color.Black
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SystemUpdate,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Verificar",
                                    color = Color.Black,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(color = BentoBorderSubtle)
                        Spacer(Modifier.height(12.dp))

                        Text(
                            text = "NOVIDADES DA VERSÃO (v${BuildConfig.VERSION_NAME})",
                            style = MaterialTheme.typography.labelSmall,
                            color = BentoTextSecondary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "• Dois modos de uso: Modo Completo e Dashboard Financeiro.\n" +
                                "• Separação entre Receita Confirmada (paga) e Receita a Confirmar.\n" +
                                "• Triagem diária ao abrir o app com gestos para Realizado / Não realizado.\n" +
                                "• Autoatualização segura em cache privado com limpeza automática de APKs.",
                            style = MaterialTheme.typography.bodySmall,
                            color = BentoWhite,
                            lineHeight = 19.sp
                        )
                    }

                    // Card 2: Modo de Uso do Aplicativo
                    BentoCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "MODO DE USO DO APLICATIVO",
                            style = MaterialTheme.typography.labelMedium,
                            color = BentoTextSecondary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (uiState.modoUso == ModoUsoApp.FINANCEIRO) {
                                "Foco em entradas, saídas e saldo líquido sem agenda."
                            } else {
                                "Foco em agendamento de serviços, clientes e Google Calendar."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = BentoTextSecondary
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val prestadorAtivo = uiState.modoUso == ModoUsoApp.PRESTADOR
                            val financeiroAtivo = uiState.modoUso == ModoUsoApp.FINANCEIRO

                            Surface(
                                onClick = { onAlterarModoUso(ModoUsoApp.PRESTADOR) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (prestadorAtivo) BentoWhite else BentoBackgroundOled,
                                border = BorderStroke(
                                    1.dp,
                                    if (prestadorAtivo) BentoWhite else BentoBorderSubtle
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 11.dp, horizontal = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Modo Completo",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (prestadorAtivo) FontWeight.Bold else FontWeight.Normal,
                                        color = if (prestadorAtivo) BentoBackgroundOled else BentoTextSecondary
                                    )
                                }
                            }

                            Surface(
                                onClick = { onAlterarModoUso(ModoUsoApp.FINANCEIRO) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (financeiroAtivo) BentoWhite else BentoBackgroundOled,
                                border = BorderStroke(
                                    1.dp,
                                    if (financeiroAtivo) BentoWhite else BentoBorderSubtle
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 11.dp, horizontal = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Financeiro",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (financeiroAtivo) FontWeight.Bold else FontWeight.Normal,
                                        color = if (financeiroAtivo) BentoBackgroundOled else BentoTextSecondary
                                    )
                                }
                            }
                        }
                    }

                    // Card 3: Tutorial Assistido Interativo
                    BentoCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "GUIA INTERATIVO NA TELA",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BentoTextSecondary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Rever as funções do modo atual passo a passo.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BentoWhite
                                )
                            }

                            Spacer(Modifier.width(10.dp))

                            OutlinedButton(
                                onClick = {
                                    fecharCartao()
                                    onIniciarTutorialAssistido()
                                },
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, BentoWhite),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = BentoWhite
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Explore,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Tutorial")
                            }
                        }
                    }

                    // Card 4: Arquitetura, Privacidade e Projeto
                    BentoCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = BentoTextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "PRIVACIDADE & EXECUÇÃO",
                                style = MaterialTheme.typography.labelMedium,
                                color = BentoTextSecondary
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Execução estrita em primeiro plano (zero serviços em background) com armazenamento offline-first.",
                            style = MaterialTheme.typography.bodySmall,
                            color = BentoWhite
                        )

                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(color = BentoBorderSubtle)
                        Spacer(Modifier.height(12.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Code,
                                contentDescription = null,
                                tint = BentoTextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "DESENVOLVIMENTO",
                                style = MaterialTheme.typography.labelMedium,
                                color = BentoTextSecondary
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "AgendaPRO • Open-Source • Samuel Marques",
                            style = MaterialTheme.typography.bodySmall,
                            color = BentoWhite
                        )
                    }

                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

    // Diálogos de Atualização (GitHub Releases)
    when (val estado = estadoAtualizacao) {
        EstadoAtualizacao.Oculto -> Unit

        EstadoAtualizacao.Verificando -> {
            AlertDialog(
                onDismissRequest = {},
                containerColor = DialogSurfaceOled,
                title = {
                    Text(
                        text = "Verificando atualizações",
                        color = BentoWhite
                    )
                },
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = BentoWhite
                        )
                        Text(
                            text = "Consultando última release...",
                            color = BentoTextSecondary
                        )
                    }
                },
                confirmButton = {}
            )
        }

        is EstadoAtualizacao.AtualizacaoDisponivel -> {
            AlertDialog(
                onDismissRequest = { estadoAtualizacao = EstadoAtualizacao.Oculto },
                containerColor = DialogSurfaceOled,
                title = {
                    Text(
                        text = "Nova versão ${estado.versaoRemota}",
                        color = BentoWhite
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Uma atualização está disponível para download.",
                            style = MaterialTheme.typography.bodySmall,
                            color = BentoTextSecondary
                        )
                        if (estado.notasRelease.isNotBlank()) {
                            Text(
                                text = estado.notasRelease,
                                style = MaterialTheme.typography.bodySmall,
                                color = BentoWhite
                            )
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { estadoAtualizacao = EstadoAtualizacao.Oculto }) {
                        Text("Agora não", color = BentoTextSecondary)
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            iniciarDownloadEInstalacao(estado.urlDownloadApk, estado.versaoRemota)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BentoWhite,
                            contentColor = BentoBackgroundOled
                        )
                    ) {
                        Text("Baixar e instalar")
                    }
                }
            )
        }

        is EstadoAtualizacao.Baixando -> {
            AlertDialog(
                onDismissRequest = {},
                containerColor = DialogSurfaceOled,
                title = {
                    Text(
                        text = "Baixando v${estado.versaoRemota}",
                        color = BentoWhite
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LinearProgressIndicator(
                            progress = { (estado.progresso / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                            color = BentoWhite,
                            trackColor = BentoBorderSubtle
                        )
                        Text(
                            text = "${estado.progresso}% concluído",
                            style = TabularLabelStyle.copy(color = BentoTextSecondary)
                        )
                    }
                },
                confirmButton = {}
            )
        }

        is EstadoAtualizacao.JaAtualizado -> {
            AlertDialog(
                onDismissRequest = { estadoAtualizacao = EstadoAtualizacao.Oculto },
                containerColor = DialogSurfaceOled,
                title = {
                    Text(
                        text = "Tudo atualizado",
                        color = BentoWhite
                    )
                },
                text = {
                    Text(
                        text = "Você já está usando a versão mais recente (v${estado.versaoAtual}).",
                        color = BentoTextSecondary
                    )
                },
                confirmButton = {
                    TextButton(onClick = { estadoAtualizacao = EstadoAtualizacao.Oculto }) {
                        Text("OK", color = BentoWhite)
                    }
                }
            )
        }

        is EstadoAtualizacao.Erro -> {
            AlertDialog(
                onDismissRequest = { estadoAtualizacao = EstadoAtualizacao.Oculto },
                containerColor = DialogSurfaceOled,
                title = {
                    Text(
                        text = "Aviso de atualização",
                        color = BentoWhite
                    )
                },
                text = {
                    Text(
                        text = estado.mensagem,
                        color = BentoTextSecondary
                    )
                },
                confirmButton = {
                    TextButton(onClick = { estadoAtualizacao = EstadoAtualizacao.Oculto }) {
                        Text("Fechar", color = BentoWhite)
                    }
                }
            )
        }
    }
}
