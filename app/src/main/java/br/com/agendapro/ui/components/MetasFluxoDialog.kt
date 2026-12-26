package br.com.agendapro.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import br.com.agendapro.data.model.MetasFinanceirasConfig
import br.com.agendapro.ui.theme.BentoBackgroundOled
import br.com.agendapro.ui.theme.BentoBorderSubtle
import br.com.agendapro.ui.theme.BentoErrorAccent
import br.com.agendapro.ui.theme.BentoSurfaceCard
import br.com.agendapro.ui.theme.BentoTextMuted
import br.com.agendapro.ui.theme.BentoTextSecondary
import br.com.agendapro.ui.theme.BentoWhite
import br.com.agendapro.ui.theme.TabularBodyStyle
import br.com.agendapro.ui.theme.TabularHeroStyle
import br.com.agendapro.ui.theme.TabularLabelStyle
import java.text.NumberFormat
import java.util.Locale

@Composable
fun MetasFluxoDialog(
    configAtual: MetasFinanceirasConfig,
    totalEntradasGeral: Double,
    totalSaidasGeral: Double,
    onDismiss: () -> Unit,
    onSalvarMetas: (meta3m: String, meta6m: String, meta1a: String) -> Boolean
) {
    // Se já existir alguma meta criada, inicia na Tela 2; caso contrário, na Tela 1.
    var editandoMetas by remember(configAtual.possuiAlgumaMeta) {
        mutableStateOf(!configAtual.possuiAlgumaMeta)
    }

    if (editandoMetas) {
        TelaCriarMeta(
            configAtual = configAtual,
            onDismiss = onDismiss,
            onSalvar = { m3, m6, m12 ->
                val ok = onSalvarMetas(m3, m6, m12)
                if (ok) editandoMetas = false
                ok
            }
        )
    } else {
        TelaAcompanhamentoMeta(
            configAtual = configAtual,
            totalEntradasGeral = totalEntradasGeral,
            totalSaidasGeral = totalSaidasGeral,
            onEditarMetas = { editandoMetas = true },
            onDismiss = onDismiss
        )
    }
}

@Composable
private fun TelaCriarMeta(
    configAtual: MetasFinanceirasConfig,
    onDismiss: () -> Unit,
    onSalvar: (String, String, String) -> Boolean
) {
    var valorAlvo by remember {
        mutableStateOf(
            if (configAtual.meta3Meses > 0.0) {
                String.format(Locale.US, "%.2f", configAtual.meta3Meses).replace(".", ",")
            } else {
                ""
            }
        )
    }
    var dataAlvoTexto by remember { mutableStateOf("Em 3 meses") }
    var erro by remember { mutableStateOf<String?>(null) }

    val cores = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = BentoWhite,
        unfocusedBorderColor = BentoBorderSubtle,
        focusedTextColor = BentoWhite,
        unfocusedTextColor = BentoWhite,
        focusedLabelColor = BentoWhite,
        unfocusedLabelColor = BentoTextSecondary,
        cursorColor = BentoWhite,
        focusedContainerColor = BentoBackgroundOled,
        unfocusedContainerColor = BentoBackgroundOled
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF141414),
        title = {
            Text(
                text = "Criar Primeira Meta",
                color = BentoWhite,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Defina seu objetivo antes de acompanhar o progresso. Exemplo: \"Até tal data devo ter juntado pelo menos R$ 100,00\".",
                    style = MaterialTheme.typography.bodySmall,
                    color = BentoTextSecondary
                )

                OutlinedTextField(
                    value = dataAlvoTexto,
                    onValueChange = { dataAlvoTexto = it },
                    label = { Text("Prazo / Data limite") },
                    placeholder = { Text("Ex.: 30/06/2027", color = BentoTextMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = cores,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = valorAlvo,
                    onValueChange = {
                        valorAlvo = it
                        erro = null
                    },
                    label = { Text("Valor mínimo a juntar (R$)") },
                    placeholder = { Text("Ex.: 100,00", color = BentoTextMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = cores,
                    modifier = Modifier.fillMaxWidth()
                )

                erro?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = BentoErrorAccent)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = BentoTextSecondary)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val limpo = valorAlvo.replace("R$", "", ignoreCase = true)
                        .replace(".", "")
                        .replace(",", ".")
                        .trim()
                    val numero = limpo.toDoubleOrNull()
                    if (numero == null || numero <= 0.0) {
                        erro = "Informe um valor maior que zero."
                        return@Button
                    }
                    onSalvar(valorAlvo, "", "")
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BentoWhite,
                    contentColor = BentoBackgroundOled
                )
            ) {
                Text("Criar meta", fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
private fun TelaAcompanhamentoMeta(
    configAtual: MetasFinanceirasConfig,
    totalEntradasGeral: Double,
    totalSaidasGeral: Double,
    onEditarMetas: () -> Unit,
    onDismiss: () -> Unit
) {
    val moeda = remember { NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR")) }
    val saldoGeral = totalEntradasGeral - totalSaidasGeral
    val metaPrincipal = listOf(configAtual.meta3Meses, configAtual.meta6Meses, configAtual.meta1Ano)
        .firstOrNull { it > 0.0 } ?: 0.0
    val progresso = if (metaPrincipal > 0.0) {
        (saldoGeral / metaPrincipal).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF141414),
        title = {
            Text(
                text = "Acompanhamento de Metas",
                color = BentoWhite,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = BentoSurfaceCard,
                    border = BorderStroke(1.dp, BentoBorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "SALDO GERAL ACUMULADO",
                            style = MaterialTheme.typography.labelSmall,
                            color = BentoTextMuted
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = moeda.format(saldoGeral),
                            style = TabularHeroStyle.copy(
                                color = if (saldoGeral < 0.0) BentoErrorAccent else BentoWhite
                            )
                        )
                        Spacer(Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(BentoBorderSubtle)
                        ) {
                            if (progresso > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progresso)
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(BentoWhite)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Meta ativa: ${moeda.format(metaPrincipal)} (${(progresso * 100).toInt()}%)",
                            style = TabularLabelStyle.copy(color = BentoTextSecondary)
                        )
                    }
                }

                HorizontalDivider(color = BentoBorderSubtle, thickness = 1.dp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("ENTROU (GERAL)", style = MaterialTheme.typography.labelSmall, color = BentoTextMuted)
                        Text(
                            text = moeda.format(totalEntradasGeral),
                            style = TabularBodyStyle.copy(color = BentoWhite, fontWeight = FontWeight.SemiBold)
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("SAIU (GERAL)", style = MaterialTheme.typography.labelSmall, color = BentoTextMuted)
                        Text(
                            text = moeda.format(totalSaidasGeral),
                            style = TabularBodyStyle.copy(
                                color = if (totalSaidasGeral > 0.0) BentoErrorAccent else BentoWhite,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onEditarMetas) {
                Text("Editar meta", color = BentoTextSecondary)
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BentoWhite,
                    contentColor = BentoBackgroundOled
                )
            ) {
                Text("Fechar", fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
