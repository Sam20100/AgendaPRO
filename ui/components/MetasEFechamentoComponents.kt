package br.com.agendapro.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.agendapro.data.model.MetasFinanceirasConfig
import br.com.agendapro.data.model.ProgressoMeta
import br.com.agendapro.data.model.ResumoTrimestral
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
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DialogSurfaceOledMetas = Color(0xFF141414)

private fun formatarDataBr(iso: String): String {
    return runCatching {
        LocalDate.parse(iso, DateTimeFormatter.ISO_LOCAL_DATE)
            .format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
    }.getOrDefault(iso)
}

private fun formatarValorParaCampo(valor: Double): String {
    return if (valor > 0.0) {
        String.format(Locale.US, "%.2f", valor).replace(".", ",")
    } else {
        ""
    }
}

private fun parseValorMonetarioLocal(texto: String): Double? {
    val limpo = texto
        .replace("R$", "", ignoreCase = true)
        .replace("\\s".toRegex(), "")
        .trim()

    if (limpo.isEmpty()) return 0.0

    val normalizado = when {
        limpo.contains(",") && limpo.contains(".") -> limpo.replace(".", "").replace(",", ".")
        limpo.contains(",") -> limpo.replace(",", ".")
        else -> limpo
    }

    return normalizado.toDoubleOrNull()?.takeIf { it >= 0.0 && it.isFinite() }
}

@Composable
fun MetasFinanceirasCard(
    config: MetasFinanceirasConfig,
    progressos: List<ProgressoMeta>,
    resumosTrimestrais: List<ResumoTrimestral>,
    onEditarMetas: () -> Unit,
    onSelecionarResumo: (ResumoTrimestral) -> Unit,
    modifier: Modifier = Modifier
) {
    val moeda = remember { NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR")) }

    BentoCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Flag,
                    contentDescription = null,
                    tint = BentoTextSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "METAS FINANCEIRAS",
                    style = MaterialTheme.typography.labelMedium,
                    color = BentoTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onEditarMetas)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = null,
                    tint = BentoWhite,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (config.possuiAlgumaMeta) "Editar" else "Definir",
                    style = MaterialTheme.typography.labelMedium,
                    color = BentoWhite
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        if (progressos.isEmpty()) {
            Text(
                text = "Estabeleça objetivos de economia para 3 meses, 6 meses e 1 ano. Os cálculos combinam o ciclo atual com os trimestres arquivados na nuvem.",
                style = MaterialTheme.typography.bodySmall,
                color = BentoTextMuted
            )
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onEditarMetas,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BentoBorderSubtle),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = BentoWhite),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Configurar metas")
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                progressos.forEachIndexed { index, meta ->
                    if (index > 0) {
                        HorizontalDivider(color = BentoBorderSubtle, thickness = 1.dp)
                    }
                    ItemProgressoMeta(meta = meta, moeda = moeda)
                }
            }
        }

        if (resumosTrimestrais.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = BentoBorderSubtle, thickness = 1.dp)
            Spacer(Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CloudDone,
                    contentDescription = null,
                    tint = BentoTextMuted,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "TRIMESTRES ARQUIVADOS NA NUVEM",
                    style = MaterialTheme.typography.labelSmall,
                    color = BentoTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                resumosTrimestrais.take(4).forEach { resumo ->
                    Surface(
                        onClick = { onSelecionarResumo(resumo) },
                        shape = RoundedCornerShape(12.dp),
                        color = BentoBackgroundOled,
                        border = BorderStroke(1.dp, BentoBorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = resumo.rotulo,
                                style = MaterialTheme.typography.bodySmall,
                                color = BentoTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            val prefixo = if (resumo.saldoLiquido >= 0.0) "+ " else ""
                            Text(
                                text = "$prefixo${moeda.format(resumo.saldoLiquido)}",
                                style = TabularLabelStyle.copy(
                                    color = if (resumo.saldoLiquido < 0.0) {
                                        BentoErrorAccent
                                    } else {
                                        BentoWhite
                                    },
                                    fontWeight = FontWeight.SemiBold
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ItemProgressoMeta(
    meta: ProgressoMeta,
    moeda: NumberFormat
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = meta.titulo,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = BentoWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = meta.periodoLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = BentoTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (meta.concluida) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Meta atingida",
                        tint = BentoWhite,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = "${(meta.percentual * 100).toInt()}%",
                    style = TabularLabelStyle.copy(
                        color = BentoWhite,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(BentoBorderSubtle)
        ) {
            if (meta.percentual > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(meta.percentual)
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(BentoWhite)
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${moeda.format(meta.valorAtual)} / ${moeda.format(meta.valorMeta)}",
                style = TabularLabelStyle.copy(
                    color = if (meta.valorAtual < 0.0) BentoErrorAccent else BentoTextSecondary
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (meta.concluida) {
                    "Concluída"
                } else {
                    "Faltam ${moeda.format(meta.faltaValor)}"
                },
                style = TabularLabelStyle.copy(
                    color = if (meta.concluida) BentoWhite else BentoTextMuted
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
fun EditarMetasFinanceirasDialog(
    configAtual: MetasFinanceirasConfig,
    onDismiss: () -> Unit,
    onSalvarMetas: (meta3m: String, meta6m: String, meta1a: String) -> Boolean
) {
    var meta3m by remember(configAtual) { mutableStateOf(formatarValorParaCampo(configAtual.meta3Meses)) }
    var meta6m by remember(configAtual) { mutableStateOf(formatarValorParaCampo(configAtual.meta6Meses)) }
    var meta1a by remember(configAtual) { mutableStateOf(formatarValorParaCampo(configAtual.meta1Ano)) }
    var erroLocal by remember { mutableStateOf<String?>(null) }

    val coresCampo = OutlinedTextFieldDefaults.colors(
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
        containerColor = DialogSurfaceOledMetas,
        title = {
            Text(
                text = "Configurar Metas",
                color = BentoWhite,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Defina o valor que deseja acumular em cada horizonte. Deixe em branco ou 0 para ocultar uma meta.",
                    style = MaterialTheme.typography.bodySmall,
                    color = BentoTextSecondary
                )

                OutlinedTextField(
                    value = meta3m,
                    onValueChange = {
                        meta3m = it
                        erroLocal = null
                    },
                    label = { Text("Meta de 3 meses (R$)") },
                    placeholder = { Text("Ex.: 1500,00", color = BentoTextMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = coresCampo,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = meta6m,
                    onValueChange = {
                        meta6m = it
                        erroLocal = null
                    },
                    label = { Text("Meta de 6 meses (R$)") },
                    placeholder = { Text("Ex.: 3000,00", color = BentoTextMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = coresCampo,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = meta1a,
                    onValueChange = {
                        meta1a = it
                        erroLocal = null
                    },
                    label = { Text("Meta de 1 ano (R$)") },
                    placeholder = { Text("Ex.: 6000,00", color = BentoTextMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = coresCampo,
                    modifier = Modifier.fillMaxWidth()
                )

                erroLocal?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = BentoErrorAccent
                    )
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
                    val v3 = parseValorMonetarioLocal(meta3m)
                    val v6 = parseValorMonetarioLocal(meta6m)
                    val v12 = parseValorMonetarioLocal(meta1a)

                    if (v3 == null || v6 == null || v12 == null) {
                        erroLocal = "Formato inválido. Utilize valores como 1500,00 ou 2.500,00."
                        return@Button
                    }

                    val salvo = onSalvarMetas(meta3m, meta6m, meta1a)
                    if (!salvo) {
                        erroLocal = "Não foi possível salvar os valores informados."
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BentoWhite,
                    contentColor = BentoBackgroundOled
                )
            ) {
                Text("Salvar", fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
fun ResumoTrimestralDialog(
    resumo: ResumoTrimestral,
    onDispensar: () -> Unit
) {
    val moeda = remember { NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR")) }
    val saldoPositivo = resumo.saldoLiquido >= 0.0

    AlertDialog(
        onDismissRequest = onDispensar,
        containerColor = DialogSurfaceOledMetas,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "FECHAMENTO TRIMESTRAL • NUVEM",
                    style = MaterialTheme.typography.labelSmall,
                    color = BentoTextMuted
                )
                Text(
                    text = resumo.rotulo,
                    color = BentoWhite,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BentoSurfaceCard,
                    border = BorderStroke(1.dp, BentoBorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = if (saldoPositivo) {
                                "Você acumulou neste trimestre"
                            } else {
                                "Saldo líquido do trimestre"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = BentoTextSecondary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = moeda.format(resumo.saldoLiquido),
                            style = TabularHeroStyle.copy(
                                color = if (saldoPositivo) BentoWhite else BentoErrorAccent
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = BentoBackgroundOled,
                        border = BorderStroke(1.dp, BentoBorderSubtle),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "ENTRADAS",
                                style = MaterialTheme.typography.labelSmall,
                                color = BentoTextMuted
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = moeda.format(resumo.totalEntradas),
                                style = TabularBodyStyle.copy(
                                    color = BentoWhite,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = BentoBackgroundOled,
                        border = BorderStroke(1.dp, BentoBorderSubtle),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "SAÍDAS",
                                style = MaterialTheme.typography.labelSmall,
                                color = BentoTextMuted
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = moeda.format(resumo.totalSaidas),
                                style = TabularBodyStyle.copy(
                                    color = if (resumo.totalSaidas > 0.0) BentoErrorAccent else BentoWhite,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Text(
                    text = "Período consolidado: ${formatarDataBr(resumo.dataInicioIso)} a ${formatarDataBr(resumo.dataFimIso)} (${resumo.quantidadeLancamentos} movimentação(ões) arquivada(s) na nuvem).",
                    style = MaterialTheme.typography.bodySmall,
                    color = BentoTextMuted
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDispensar,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BentoWhite,
                    contentColor = BentoBackgroundOled
                )
            ) {
                Text("Entendi", fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
