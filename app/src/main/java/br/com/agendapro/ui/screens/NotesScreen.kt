package br.com.agendapro.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import br.com.agendapro.BuildConfig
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private const val GITHUB_REPO = "Sam20100/AgendaPRO"
private val DialogSurfaceOled = Color(0xFF141414)

private sealed interface EstadoAtualizacao {
    data object Oculto : EstadoAtualizacao
    data object Verificando : EstadoAtualizacao
    data class AtualizacaoDisponivel(
        val versaoRemota: String,
        val notasRelease: String,
        val urlDownloadApk: String
    ) : EstadoAtualizacao
    data class JaAtualizado(val versaoAtual: String) : EstadoAtualizacao
    data class Erro(val mensagem: String) : EstadoAtualizacao
}

@Composable
fun NotesScreen(
    uiState: AgendaUiState,
    onAdicionarNota: (String) -> Unit,
    onExcluirNota: (String) -> Unit,
    onIniciarTutorialAssistido: () -> Unit = {},
    onRegistrarAlvoTutorial: (String, Rect) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var rascunhoNota by remember { mutableStateOf("") }
    val formatoDataHora = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy • HH:mm") }
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var estadoAtualizacao by remember { mutableStateOf<EstadoAtualizacao>(EstadoAtualizacao.Oculto) }

    fun iniciarVerificacaoAtualizacao() {
        estadoAtualizacao = EstadoAtualizacao.Verificando
        scope.launch {
            estadoAtualizacao = consultarUltimaReleaseGitHub(
                repo = GITHUB_REPO,
                versaoLocal = BuildConfig.VERSION_NAME
            )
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

        fun abrirCartao() {
            scope.launch {
                offsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow)
                )
            }
        }

        fun fecharCartao() {
            scope.launch {
                offsetY.animateTo(
                    targetValue = offsetFechadoPx,
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow)
                )
            }
        }

        fun finalizarGestoArraste() {
            val deveAbrir = when {
                ultimoDeltaArraste < -2f && progressoAbertura > 0.12f -> true
                ultimoDeltaArraste > 2f && progressoAbertura < 0.88f -> false
                else -> progressoAbertura >= 0.5f
            }
            ultimoDeltaArraste = 0f
            if (deveAbrir) abrirCartao() else fecharCartao()
        }

        // Permite puxar o cartão para baixo mesmo arrastando pelo conteúdo interno quando no topo da rolagem
        val nestedScrollWallet = remember(offsetFechadoPx) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    val deltaY = available.y
                    if (deltaY < 0f && offsetY.value > 0f) {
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
                        finalizarGestoArraste()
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

        // Camada 2: Cartão Deslizável Contínuo (Arrastar para cima abre, arrastar para baixo fecha)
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
                // Alça Superior Arrastável (Funciona tanto fechada quanto aberta)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            if (coords.isAttached && !estaAberto) {
                                onRegistrarAlvoTutorial("notes_wallet_handle", coords.boundsInRoot())
                            }
                        }
                        .pointerInput(offsetFechadoPx) {
                            detectVerticalDragGestures(
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    ultimoDeltaArraste = dragAmount
                                    scope.launch {
                                        val novo = (offsetY.value + dragAmount)
                                            .coerceIn(0f, offsetFechadoPx)
                                        offsetY.snapTo(novo)
                                    }
                                },
                                onDragEnd = { finalizarGestoArraste() },
                                onDragCancel = { finalizarGestoArraste() }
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

                // Conteúdo Interno do Cartão Expandido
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
                            text = "NOVIDADES DA VERSÃO (v1.1.9)",
                            style = MaterialTheme.typography.labelSmall,
                            color = BentoTextSecondary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "• Separação entre Receita Confirmada (paga) e Receita a Confirmar.\n" +
                                "• Triagem diária ao abrir o app com gestos para Realizado / Não realizado.\n" +
                                "• Tutorial assistido interativo com destaque tela por tela.",
                            style = MaterialTheme.typography.bodySmall,
                            color = BentoWhite,
                            lineHeight = 19.sp
                        )
                    }

                    // Card 2: Tutorial Assistido Interativo (Estilo Play Store)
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
                                    text = "Tutorial assistido",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = BentoWhite
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Destaca cada função e tela passo a passo.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BentoTextSecondary
                                )
                            }

                            Spacer(Modifier.width(12.dp))

                            OutlinedButton(
                                onClick = {
                                    fecharCartao()
                                    onIniciarTutorialAssistido()
                                },
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, BentoWhite)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Explore,
                                    contentDescription = null,
                                    tint = BentoWhite,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Iniciar",
                                    color = BentoWhite,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Card 3: Créditos e Privacidade
                    BentoCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Code,
                                contentDescription = null,
                                tint = BentoWhite,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "CRÉDITOS E ENGENHARIA",
                                style = MaterialTheme.typography.labelMedium,
                                color = BentoTextSecondary
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Idealizado e desenvolvido por Samuel Marques.",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = BentoWhite
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Construído nativamente em Kotlin e Jetpack Compose com interface All-Black OLED de alto contraste e sincronização em nuvem via Firebase.",
                            style = MaterialTheme.typography.bodySmall,
                            color = BentoTextSecondary,
                            lineHeight = 18.sp
                        )

                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(color = BentoBorderSubtle)
                        Spacer(Modifier.height(12.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = BentoWhite,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "PRIVACIDADE E DESEMPENHO",
                                style = MaterialTheme.typography.labelMedium,
                                color = BentoTextSecondary
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Zero processos rodando em segundo plano (execução estrita em primeiro plano) e higienização automática de registros após 90 dias.",
                            style = MaterialTheme.typography.bodySmall,
                            color = BentoTextSecondary,
                            lineHeight = 18.sp
                        )
                    }

                    Spacer(Modifier.height(24.dp))
                }
            }
        }

        // Modal de Verificação de Atualizações GitHub Releases
        if (estadoAtualizacao != EstadoAtualizacao.Oculto) {
            AlertDialog(
                onDismissRequest = {
                    if (estadoAtualizacao !is EstadoAtualizacao.Verificando) {
                        estadoAtualizacao = EstadoAtualizacao.Oculto
                    }
                },
                containerColor = DialogSurfaceOled,
                titleContentColor = BentoWhite,
                textContentColor = BentoTextSecondary,
                shape = RoundedCornerShape(24.dp),
                title = {
                    Text(
                        text = when (estadoAtualizacao) {
                            is EstadoAtualizacao.Verificando -> "Verificando atualizações..."
                            is EstadoAtualizacao.AtualizacaoDisponivel -> "Nova versão disponível"
                            is EstadoAtualizacao.JaAtualizado -> "Aplicativo atualizado"
                            is EstadoAtualizacao.Erro -> "Falha na verificação"
                            EstadoAtualizacao.Oculto -> ""
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = BentoWhite
                    )
                },
                text = {
                    when (val estado = estadoAtualizacao) {
                        is EstadoAtualizacao.Verificando -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = BentoWhite,
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = "Consultando GitHub Releases...",
                                    color = BentoTextSecondary
                                )
                            }
                        }

                        is EstadoAtualizacao.AtualizacaoDisponivel -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Instalada: v${BuildConfig.VERSION_NAME}  →  Nova: v${estado.versaoRemota}",
                                    style = TabularLabelStyle.copy(color = BentoWhite)
                                )
                                if (estado.notasRelease.isNotBlank()) {
                                    Text(
                                        text = estado.notasRelease,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = BentoTextSecondary,
                                        maxLines = 6
                                    )
                                }
                            }
                        }

                        is EstadoAtualizacao.JaAtualizado -> {
                            Text(
                                text = "Você já está usando a versão mais recente (v${estado.versaoAtual}).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = BentoTextSecondary
                            )
                        }

                        is EstadoAtualizacao.Erro -> {
                            Text(
                                text = estado.mensagem,
                                style = MaterialTheme.typography.bodyMedium,
                                color = BentoErrorAccent
                            )
                        }

                        EstadoAtualizacao.Oculto -> Unit
                    }
                },
                confirmButton = {
                    when (val estado = estadoAtualizacao) {
                        is EstadoAtualizacao.AtualizacaoDisponivel -> {
                            Button(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(estado.urlDownloadApk))
                                    context.startActivity(intent)
                                    estadoAtualizacao = EstadoAtualizacao.Oculto
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Color.Black
                                )
                            ) {
                                Text(
                                    text = "Baixar APK",
                                    color = Color.Black,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        is EstadoAtualizacao.Verificando -> Unit

                        else -> {
                            Button(
                                onClick = { estadoAtualizacao = EstadoAtualizacao.Oculto },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Color.Black
                                )
                            ) {
                                Text(
                                    text = "Fechar",
                                    color = Color.Black,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                },
                dismissButton = {
                    if (estadoAtualizacao is EstadoAtualizacao.AtualizacaoDisponivel) {
                        TextButton(
                            onClick = { estadoAtualizacao = EstadoAtualizacao.Oculto },
                            border = BorderStroke(1.dp, BentoBorderSubtle),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Depois", color = BentoTextSecondary)
                        }
                    }
                }
            )
        }
    }
}

private suspend fun consultarUltimaReleaseGitHub(
    repo: String,
    versaoLocal: String
): EstadoAtualizacao = withContext(Dispatchers.IO) {
    runCatching {
        val url = URL("https://api.github.com/repos/$repo/releases/latest")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "AgendaPRO-Android")
        }

        val statusCode = conn.responseCode
        if (statusCode == 404) {
            return@withContext EstadoAtualizacao.JaAtualizado(versaoLocal)
        }
        if (statusCode !in 200..299) {
            return@withContext EstadoAtualizacao.Erro("Erro HTTP $statusCode ao consultar atualizações.")
        }

        val resposta = conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()

        val json = JSONObject(resposta)
        val tagName = json.optString("tag_name", "").removePrefix("v").removePrefix("V").trim()
        val bodyNotas = json.optString("body", "").trim()
        val htmlUrl = json.optString("html_url", "https://github.com/$repo/releases")

        var urlApk = htmlUrl
        val assets = json.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                val nomeAsset = asset.optString("name", "")
                if (nomeAsset.endsWith(".apk", ignoreCase = true)) {
                    urlApk = asset.optString("browser_download_url", htmlUrl)
                    break
                }
            }
        }

        if (tagName.isNotEmpty() && ehVersaoMaisNova(remota = tagName, local = versaoLocal)) {
            EstadoAtualizacao.AtualizacaoDisponivel(
                versaoRemota = tagName,
                notasRelease = bodyNotas,
                urlDownloadApk = urlApk
            )
        } else {
            EstadoAtualizacao.JaAtualizado(versaoLocal)
        }
    }.getOrElse { erro ->
        EstadoAtualizacao.Erro(
            "Sem conexão ou falha ao consultar GitHub: ${erro.localizedMessage ?: "erro desconhecido"}"
        )
    }
}

private fun ehVersaoMaisNova(remota: String, local: String): Boolean {
    val partesRemota = remota.split(".").mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
    val partesLocal = local.split(".").mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
    val tamanhoMax = maxOf(partesRemota.size, partesLocal.size)

    for (i in 0 until tamanhoMax) {
        val r = partesRemota.getOrElse(i) { 0 }
        val l = partesLocal.getOrElse(i) { 0 }
        if (r > l) return true
        if (r < l) return false
    }
    return false
}
