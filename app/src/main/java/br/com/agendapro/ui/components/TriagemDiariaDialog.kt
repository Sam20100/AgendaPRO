package br.com.agendapro.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import br.com.agendapro.data.model.Servico
import br.com.agendapro.ui.theme.BentoBackgroundOled
import br.com.agendapro.ui.theme.BentoBorderSubtle
import br.com.agendapro.ui.theme.BentoErrorAccent
import br.com.agendapro.ui.theme.BentoSurfaceCard
import br.com.agendapro.ui.theme.BentoTextMuted
import br.com.agendapro.ui.theme.BentoTextSecondary
import br.com.agendapro.ui.theme.BentoWhite
import br.com.agendapro.ui.theme.TabularBodyStyle
import br.com.agendapro.ui.theme.TabularLabelStyle
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.util.Locale

private val VerdeConfirmado = Color(0xFF2E7D32)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TriagemDiariaDialog(
    servicosHoje: List<Servico>,
    onConfirmarRealizado: (servico: Servico, titulo: String, valorTexto: String) -> Unit,
    onMarcarNaoRealizado: (Servico) -> Unit,
    onDispensar: () -> Unit
) {
    if (servicosHoje.isEmpty()) return

    var servicoEmEdicaoRapida by remember { mutableStateOf<Servico?>(null) }

    Dialog(
        onDismissRequest = onDispensar,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF121212),
            border = BorderStroke(1.dp, BentoBorderSubtle),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = "CONFIRMAÇÃO DO DIA",
                    style = MaterialTheme.typography.labelMedium,
                    color = BentoTextSecondary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Serviços agendados para hoje",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = BentoWhite
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Arraste para a direita (Realizado) ou para a esquerda (Não realizado).",
                    style = MaterialTheme.typography.bodySmall,
                    color = BentoTextSecondary,
                    lineHeight = 18.sp
                )

                Spacer(Modifier.height(16.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 340.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(servicosHoje, key = { it.id }) { servico ->
                        ItemSwipeTriagem(
                            servico = servico,
                            onSwipeDireitaRealizado = {
                                servicoEmEdicaoRapida = servico
                            },
                            onSwipeEsquerdaNaoRealizado = {
                                onMarcarNaoRealizado(servico)
                            }
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDispensar,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = "Decidir depois",
                            color = BentoTextSecondary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }

    // Tela de Edição Rápida acionada imediatamente ao arrastar para a direita (Realizado)
    servicoEmEdicaoRapida?.let { servico ->
        EdicaoRapidaRealizadoDialog(
            servico = servico,
            onDismiss = { servicoEmEdicaoRapida = null },
            onSalvarConfirmacao = { tituloEditado, valorEditado ->
                onConfirmarRealizado(servico, tituloEditado, valorEditado)
                servicoEmEdicaoRapida = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ItemSwipeTriagem(
    servico: Servico,
    onSwipeDireitaRealizado: () -> Unit,
    onSwipeEsquerdaNaoRealizado: () -> Unit
) {
    val moeda = remember { NumberFormat.getCurrencyInstance(Locale("pt", "BR")) }
    val horaFormatada = servico.toLocalDateTime().format(DateTimeFormatter.ofPattern("HH:mm"))

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { valor ->
            when (valor) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onSwipeDireitaRealizado()
                    false // Mantém na lista até concluir a edição rápida
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    onSwipeEsquerdaNaoRealizado()
                    true
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            val direcao = dismissState.dismissDirection
            val corFundo = when (direcao) {
                SwipeToDismissBoxValue.StartToEnd -> VerdeConfirmado
                SwipeToDismissBoxValue.EndToStart -> BentoErrorAccent
                else -> Color.Transparent
            }
            val alinhamento = when (direcao) {
                SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                else -> Alignment.CenterEnd
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(18.dp))
                    .background(corFundo)
                    .padding(horizontal = 20.dp),
                contentAlignment = alinhamento
            ) {
                if (direcao == SwipeToDismissBoxValue.StartToEnd) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Realizado",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else if (direcao == SwipeToDismissBoxValue.EndToStart) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Não realizado",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.Cancel,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = BentoSurfaceCard,
            border = BorderStroke(1.dp, BentoBorderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = horaFormatada,
                        style = TabularLabelStyle.copy(color = BentoTextSecondary)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = servico.titulo,
                        style = MaterialTheme.typography.titleSmall,
                        color = BentoWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = moeda.format(servico.valor),
                    style = TabularBodyStyle.copy(
                        color = BentoWhite,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

@Composable
private fun EdicaoRapidaRealizadoDialog(
    servico: Servico,
    onDismiss: () -> Unit,
    onSalvarConfirmacao: (titulo: String, valorTexto: String) -> Unit
) {
    var titulo by remember { mutableStateOf(servico.titulo) }
    var valorTexto by remember {
        mutableStateOf(
            if (servico.valor > 0.0) String.format(Locale.US, "%.2f", servico.valor) else ""
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF161616),
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "Confirmar Serviço Realizado",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = BentoWhite
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Ajuste o serviço ou valor final antes de confirmar na receita:",
                    style = MaterialTheme.typography.bodySmall,
                    color = BentoTextSecondary
                )

                OutlinedTextField(
                    value = titulo,
                    onValueChange = { titulo = it },
                    label = { Text("Serviço realizado") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BentoWhite,
                        unfocusedBorderColor = BentoBorderSubtle,
                        focusedTextColor = BentoWhite,
                        unfocusedTextColor = BentoWhite,
                        focusedLabelColor = BentoWhite,
                        unfocusedLabelColor = BentoTextMuted,
                        cursorColor = BentoWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = valorTexto,
                    onValueChange = { valorTexto = it },
                    label = { Text("Valor cobrado (R$)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BentoWhite,
                        unfocusedBorderColor = BentoBorderSubtle,
                        focusedTextColor = BentoWhite,
                        unfocusedTextColor = BentoWhite,
                        focusedLabelColor = BentoWhite,
                        unfocusedLabelColor = BentoTextMuted,
                        cursorColor = BentoWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSalvarConfirmacao(titulo, valorTexto) },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color.Black
                )
            ) {
                Text(
                    text = "Confirmar Receita",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = BentoTextSecondary)
            }
        }
    )
}
