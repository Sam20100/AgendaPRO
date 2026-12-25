package br.com.agendapro.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.agendapro.data.model.ModoUsoApp
import br.com.agendapro.ui.theme.BentoBackgroundOled
import br.com.agendapro.ui.theme.BentoBorderSubtle
import br.com.agendapro.ui.theme.BentoSurfaceCard
import br.com.agendapro.ui.theme.BentoTextMuted
import br.com.agendapro.ui.theme.BentoTextSecondary
import br.com.agendapro.ui.theme.BentoWhite

@Composable
fun SelecaoModoInicialScreen(
    onConfirmarModo: (ModoUsoApp) -> Unit,
    modifier: Modifier = Modifier
) {
    var modoSelecionado by remember { mutableStateOf(ModoUsoApp.PRESTADOR) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BentoBackgroundOled)
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Spacer(Modifier.height(24.dp))
            Text(
                text = "AGENDA PRO",
                style = MaterialTheme.typography.labelMedium,
                color = BentoTextMuted
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Como você quer usar o app?",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = BentoWhite
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Você poderá alternar entre os modos depois na aba Notas, dentro da Central do Aplicativo.",
                style = MaterialTheme.typography.bodyMedium,
                color = BentoTextSecondary
            )

            Spacer(Modifier.height(28.dp))

            OpcaoModoCard(
                titulo = "Modo Completo (Empresário)",
                subtitulo = "Agenda de serviços, clientes, horários, integração Google Calendar, financeiro e notas.",
                icone = Icons.Default.CalendarMonth,
                selecionado = modoSelecionado == ModoUsoApp.PRESTADOR,
                onClick = { modoSelecionado = ModoUsoApp.PRESTADOR }
            )

            Spacer(Modifier.height(14.dp))

            OpcaoModoCard(
                titulo = "Dashboard Financeiro",
                subtitulo = "Sem agenda de horários. Foco direto em entradas, saídas, saldo líquido, métricas e notas rápidas.",
                icone = Icons.Default.AccountBalanceWallet,
                selecionado = modoSelecionado == ModoUsoApp.FINANCEIRO,
                onClick = { modoSelecionado = ModoUsoApp.FINANCEIRO }
            )
        }

        Button(
            onClick = { onConfirmarModo(modoSelecionado) },
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = BentoWhite,
                contentColor = BentoBackgroundOled
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            Text(
                text = "Começar",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun OpcaoModoCard(
    titulo: String,
    subtitulo: String,
    icone: ImageVector,
    selecionado: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (selecionado) BentoSurfaceCard else BentoBackgroundOled,
        border = BorderStroke(
            width = if (selecionado) 1.5.dp else 1.dp,
            color = if (selecionado) BentoWhite else BentoBorderSubtle
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        color = if (selecionado) BentoWhite else BentoSurfaceCard,
                        shape = RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icone,
                    contentDescription = null,
                    tint = if (selecionado) BentoBackgroundOled else BentoTextSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = BentoWhite
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitulo,
                    style = MaterialTheme.typography.bodySmall,
                    color = BentoTextSecondary
                )
            }
        }
    }
}
