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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.agendapro.ui.components.BentoCard
import br.com.agendapro.ui.theme.BentoBackgroundOled
import br.com.agendapro.ui.theme.BentoBorderSubtle
import br.com.agendapro.ui.theme.BentoErrorAccent
import br.com.agendapro.ui.theme.BentoTextMuted
import br.com.agendapro.ui.theme.BentoTextSecondary
import br.com.agendapro.ui.theme.BentoWhite
import br.com.agendapro.ui.theme.TabularLabelStyle
import br.com.agendapro.ui.viewmodel.AgendaUiState
import java.time.format.DateTimeFormatter

@Composable
fun NotesScreen(
    uiState: AgendaUiState,
    onAdicionarNota: (String) -> Unit,
    onExcluirNota: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var rascunhoNota by remember { mutableStateOf("") }
    val formatoDataHora = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy • HH:mm") }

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

        item { Spacer(Modifier.height(16.dp)) }
    }
}
