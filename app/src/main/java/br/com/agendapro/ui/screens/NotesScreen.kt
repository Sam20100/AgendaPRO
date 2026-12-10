package br.com.agendapro.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.agendapro.BuildConfig
import br.com.agendapro.ui.components.BentoCard
import br.com.agendapro.ui.theme.BentoBackgroundOled
import br.com.agendapro.ui.theme.BentoBorderSubtle
import br.com.agendapro.ui.theme.BentoErrorAccent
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

// Substitua pelo seu usuário/repositório exato no GitHub (ex.: "samuelmarques/AgendaPRO")
private const val GITHUB_REPO = "SEU_USUARIO/AgendaPRO"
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
    modifier: Modifier = Modifier
) {
    var rascunhoNota by remember { mutableStateOf("") }
    val formatoDataHora = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy • HH:mm") }
    val context = LocalContext.current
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

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BentoBackgroundOled),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Campo Minimalista de Captura Rápida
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

        // Rodapé com Versão e Botão Branco de Atualização Sob Demanda
        item {
            Spacer(Modifier.height(8.dp))
            BentoCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "VERSÃO DO APLICATIVO",
                            style = MaterialTheme.typography.labelMedium,
                            color = BentoTextSecondary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "AgendaPRO • v${BuildConfig.VERSION_NAME}",
                            style = TabularLabelStyle.copy(color = BentoWhite)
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
                            text = "Atualizar",
                            color = Color.Black,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    // Telinha Modal de Atualização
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

private suspend fun consultarUltimaReleaseGitHub(
    repo: String,
    versaoLocal: String
): EstadoAtualizacao = withContext(Dispatchers.IO) {
    if (repo.startsWith("SEU_USUARIO/")) {
        return@withContext EstadoAtualizacao.Erro(
            "Configure o nome do repositório GitHub na constante GITHUB_REPO do NotesScreen.kt."
        )
    }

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
