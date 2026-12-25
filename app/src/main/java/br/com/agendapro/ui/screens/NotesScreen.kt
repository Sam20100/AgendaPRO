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
                               
