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
    conflitos: List<EventoCalendarioExterno>,
    onDismiss: () -> Unit,
    onAtualizarCampos: (
        titulo: String?,
        data: LocalDate?,
        hora: LocalTime?,
        valorTexto: String?
    ) -> Unit,
    onSolicitarPermissaoAudio: () -> Boolean,
    onIniciarGravacao: () -> Unit,
    onFinalizarGravacao: () -> Unit,
    onConfirmarSalvar: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
                text = if (formulario.idEdicao == null) "Novo Serviço" else "Editar Serviço",
                style = MaterialTheme.typography.titleLarge,
                color = BentoWhite,
                fontWeight = FontWeight.Bold
            )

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
                            text = if (formulario.gravandoAudio) {
                                "Gravando... solte para preencher"
                            } else {
                                "Segure para ditar (ex.: Troca de chuveiro amanhã 15h por 180 reais)"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = corConteudoMicrofone
                        )
                    }
                }
            }

            // Indicadores de revisão quando preenchido por IA
            formulario.confiancaIA?.let { confianca ->
                val textoConfianca = when (confianca) {
                    ConfiancaExtracao.ALTA -> "Confiança da IA: ALTA"
                    ConfiancaExtracao.MEDIA -> "Confiança da IA: MÉDIA — revise os campos"
                    ConfiancaExtracao.BAIXA -> "Confiança da IA: BAIXA — verifique atentamente"
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BentoBackgroundOled,
                    border = BorderStroke(1.dp, BentoBorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "$textoConfianca (dados ainda não salvos)",
                            style = MaterialTheme.typography.labelLarge,
                            color = BentoWhite
                        )
                        if (formulario.horarioInferidoPelaIA) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Atenção: o horário foi inferido automaticamente porque não foi mencionado.",
                                style = MaterialTheme.typography.bodySmall,
                                color = BentoTextSecondary
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = formulario.titulo,
                onValueChange = { onAtualizarCampos(it, null, null, null) },
                label = { Text("Descrição do serviço") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = inputColors,
                singleLine = false,
                maxLines = 3
            )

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
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = BentoBackgroundOled,
                        contentColor = BentoWhite
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Default.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = formulario.data.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                        style = TabularBodyStyle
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
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = BentoBackgroundOled,
                        contentColor = BentoWhite
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Default.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = formulario.hora.format(DateTimeFormatter.ofPattern("HH:mm")),
                        style = TabularBodyStyle
                    )
                }
            }

            OutlinedTextField(
                value = formulario.valorTexto,
                onValueChange = { onAtualizarCampos(null, null, null, it) },
                label = { Text("Valor (R$)") },
                placeholder = { Text("0,00", color = BentoTextMuted) },
                textStyle = TabularBodyStyle,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(16.dp),
                colors = inputColors,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // Alerta de conflito com Google Calendar (validação somente leitura)
            if (conflitos.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BentoErrorSoft,
                    border = BorderStroke(1.dp, BentoErrorAccent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = null,
                                tint = BentoErrorAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Conflito / Feriado detectado no Google Calendar:",
                                style = MaterialTheme.typography.labelLarge,
                                color = BentoErrorAccent
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        conflitos.forEach { ev ->
                            Text(
                                text = "• ${ev.titulo}",
                                style = MaterialTheme.typography.bodySmall,
                                color = BentoWhite
                            )
                        }
                    }
                }
            }

            formulario.erroFormulario?.let { erro ->
                Text(
                    text = erro,
                    color = BentoErrorAccent,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, BentoBorderSubtle),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = BentoBackgroundOled,
                        contentColor = BentoTextSecondary
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancelar")
                }

                Button(
                    onClick = onConfirmarSalvar,
                    enabled = !formulario.processandoIA && !formulario.gravandoAudio,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BentoWhite,
                        contentColor = BentoBackgroundOled,
                        disabledContainerColor = BentoBorderSubtle,
                        disabledContentColor = BentoTextMuted
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Confirmar e Salvar", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
