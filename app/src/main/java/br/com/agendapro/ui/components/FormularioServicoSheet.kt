package br.com.agendapro.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import br.com.agendapro.data.model.ConfiancaExtracao
import br.com.agendapro.data.model.EventoCalendarioExterno
import br.com.agendapro.data.model.ModoUsoApp
import br.com.agendapro.data.model.TipoLancamento
import br.com.agendapro.ui.theme.BentoBackgroundOled
import br.com.agendapro.ui.theme.BentoBorderSubtle
import br.com.agendapro.ui.theme.BentoErrorAccent
import br.com.agendapro.ui.theme.BentoErrorSoft
import br.com.agendapro.ui.theme.BentoSurfaceCard
import br.com.agendapro.ui.theme.BentoSurfacePressed
import br.com.agendapro.ui.theme.BentoTextMuted
import br.com.agendapro.ui.theme.BentoTextSecondary
import br.com.agendapro.ui.theme.BentoWhite
import br.com.agendapro.ui.theme.TabularBodyStyle
import br.com.agendapro.ui.viewmodel.FormularioServicoState
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormularioServicoSheet(
    formulario: FormularioServicoState,
    modoUso: ModoUsoApp,
    conflitos: List<EventoCalendarioExterno>,
    onDismiss: () -> Unit,
    onAtualizarCampos: (
        titulo: String?,
        data: LocalDate?,
        hora: LocalTime?,
        valorTexto: String?,
        tipo: TipoLancamento?
    ) -> Unit,
    onSolicitarPermissaoAudio: () -> Boolean,
    onIniciarGravacao: () -> Unit,
    onFinalizarGravacao: () -> Unit,
    onConfirmarSalvar: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ehModoFinanceiro = modoUso == ModoUsoApp.FINANCEIRO
    val formatoData = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    val formatoHora = DateTimeFormatter.ofPattern("HH:mm")

    val corMicrofone by animateColorAsState(
        targetValue = if (formulario.gravandoAudio) BentoWhite else BentoSurfacePressed,
        label = "corMicrofoneOled"
    )
    val corConteudoMicrofone = if (formulario.gravandoAudio) BentoBackgroundOled else BentoWhite

    val inputColors = OutlinedTextFieldDefaults.colors(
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BentoSurfaceCard,
        contentColor = BentoWhite,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = when {
                    ehModoFinanceiro && formulario.idEdicao == null -> "Novo Lançamento"
                    ehModoFinanceiro -> "Editar Lançamento"
                    formulario.idEdicao == null -> "Novo Serviço"
                    else -> "Editar Serviço"
                },
                style = MaterialTheme.typography.titleLarge,
                color = BentoWhite,
                fontWeight = FontWeight.Bold
            )

            // Seletor rápido de Entrada / Saída no modo Financeiro
            if (ehModoFinanceiro) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val entradaSelecionada = formulario.tipo == TipoLancamento.ENTRADA
                    val saidaSelecionada = formulario.tipo == TipoLancamento.SAIDA

                    Surface(
                        onClick = { onAtualizarCampos(null, null, null, null, TipoLancamento.ENTRADA) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (entradaSelecionada) BentoWhite else BentoBackgroundOled,
                        border = BorderStroke(1.dp, if (entradaSelecionada) BentoWhite else BentoBorderSubtle),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowUpward,
                                contentDescription = null,
                                tint = if (entradaSelecionada) BentoBackgroundOled else BentoTextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Entrada",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (entradaSelecionada) FontWeight.Bold else FontWeight.Normal,
                                color = if (entradaSelecionada) BentoBackgroundOled else BentoTextSecondary
                            )
                        }
                    }

                    Surface(
                        onClick = { onAtualizarCampos(null, null, null, null, TipoLancamento.SAIDA) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (saidaSelecionada) BentoErrorSoft else BentoBackgroundOled,
                        border = BorderStroke(1.dp, if (saidaSelecionada) BentoErrorAccent else BentoBorderSubtle),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowDownward,
                                contentDescription = null,
                                tint = if (saidaSelecionada) BentoErrorAccent else BentoTextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Saída",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (saidaSelecionada) FontWeight.Bold else FontWeight.Normal,
                                color = if (saidaSelecionada) BentoErrorAccent else BentoTextSecondary
                            )
                        }
                    }
                }
            }

            // Botão Press-and-Hold de Entrada por Voz (Gemini 2.5 Flash)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = corMicrofone,
                border = BorderStroke(1.dp, if (formulario.gravandoAudio) BentoWhite else BentoBorderSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                if (onSolicitarPermissaoAudio()) {
                                    onIniciarGravacao()
                                    tryAwaitRelease()
                                    onFinalizarGravacao()
                                }
                            }
                        )
                    }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (formulario.processandoIA) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = BentoWhite
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Interpretando áudio com Gemini...",
                            style = MaterialTheme.typography.labelLarge,
                            color = BentoWhite
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Gravar áudio",
                            tint = corConteudoMicrofone
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = when {
                                formulario.gravandoAudio -> "Gravando... solte para preencher"
                                ehModoFinanceiro -> "Segure para ditar (ex.: Recebi 1200 dia 5)"
                                else -> "Segure para ditar (ex.: Troca de chuveiro amanhã 15h por 180 reais)"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = corConteudoMicrofone
                        )
                    }
                }
            }

            if (formulario.confiancaIA != null || formulario.horarioInferidoPelaIA) {
                val textoConfianca = when (formulario.confiancaIA) {
                    ConfiancaExtracao.ALTA -> "Extração por voz com alta confiança."
                    ConfiancaExtracao.MEDIA -> "Revise os dados extraídos pela IA antes de salvar."
                    ConfiancaExtracao.BAIXA -> "Baixa confiança na extração. Confira todos os campos."
                    null -> ""
                }
                Text(
                    text = if (formulario.horarioInferidoPelaIA) {
                        "$textoConfianca Horário sugerido automaticamente.".trim()
                    } else {
                        textoConfianca
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = BentoTextSecondary
                )
            }

            // Descrição / Título
            OutlinedTextField(
                value = formulario.titulo,
                onValueChange = { onAtualizarCampos(it, null, null, null, null) },
                label = { Text(if (ehModoFinanceiro) "Descrição do lançamento" else "Descrição do serviço") },
                placeholder = {
                    Text(
                        text = if (ehModoFinanceiro) "Ex.: Pagamento cliente" else "Ex.: Manutenção elétrica",
                        color = BentoTextMuted
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = inputColors,
                modifier = Modifier.fillMaxWidth()
            )

            // Valor
            OutlinedTextField(
                value = formulario.valorTexto,
                onValueChange = { onAtualizarCampos(null, null, null, it, null) },
                label = { Text("Valor (R$)") },
                placeholder = { Text("0,00", color = BentoTextMuted) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(16.dp),
                colors = inputColors,
                modifier = Modifier.fillMaxWidth()
            )

            // Seletores de Data e Hora
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        DatePickerDialog(
                            context,
                            { _, year, month, dayOfMonth ->
                                onAtualizarCampos(
                                    null,
                                    LocalDate.of(year, month + 1, dayOfMonth),
                                    null,
                                    null,
                                    null
                                )
                            },
                            formulario.data.year,
                            formulario.data.monthValue - 1,
                            formulario.data.dayOfMonth
                        ).show()
                    },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BentoBorderSubtle),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = BentoWhite,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = formulario.data.format(formatoData),
                        style = TabularBodyStyle,
                        color = BentoWhite
                    )
                }

                OutlinedButton(
                    onClick = {
                        TimePickerDialog(
                            context,
                            { _, hourOfDay, minute ->
                                onAtualizarCampos(
                                    null,
                                    null,
                                    LocalTime.of(hourOfDay, minute),
                                    null,
                                    null
                                )
                            },
                            formulario.hora.hour,
                            formulario.hora.minute,
                            true
                        ).show()
                    },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BentoBorderSubtle),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = BentoWhite,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = formulario.hora.format(formatoHora),
                        style = TabularBodyStyle,
                        color = BentoWhite
                    )
                }
            }

            // Aviso de conflitos com o calendário do sistema
            if (conflitos.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BentoErrorSoft,
                    border = BorderStroke(1.dp, BentoErrorAccent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = BentoErrorAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Conflito com ${conflitos.size} evento(s) no calendário neste horário.",
                            style = MaterialTheme.typography.bodySmall,
                            color = BentoErrorAccent
                        )
                    }
                }
            }

            // Erro de validação do formulário
            if (!formulario.erroFormulario.isNullOrBlank()) {
                Text(
                    text = formulario.erroFormulario,
                    style = MaterialTheme.typography.bodySmall,
                    color = BentoErrorAccent
                )
            }

            Spacer(Modifier.height(4.dp))

            // Botões de Ação
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BentoBorderSubtle),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancelar", color = BentoTextSecondary)
                }

                Button(
                    onClick = onConfirmarSalvar,
                    enabled = !formulario.processandoIA && !formulario.gravandoAudio,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BentoWhite,
                        contentColor = BentoBackgroundOled,
                        disabledContainerColor = BentoBorderSubtle,
                        disabledContentColor = BentoTextMuted
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Salvar", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
