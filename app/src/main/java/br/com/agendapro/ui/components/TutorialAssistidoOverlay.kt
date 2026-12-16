package br.com.agendapro.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.agendapro.ui.theme.BentoBorderSubtle
import br.com.agendapro.ui.theme.BentoTextSecondary
import br.com.agendapro.ui.theme.BentoWhite
import br.com.agendapro.ui.theme.TabularLabelStyle

data class PassoTutorialAssistido(
    val chaveAlvo: String,
    val titulo: String,
    val descricao: String
)

@Composable
fun TutorialAssistidoOverlay(
    passos: List<PassoTutorialAssistido>,
    indiceAtual: Int,
    alvosRegistrados: Map<String, Rect>,
    onAvancar: () -> Unit,
    onConcluir: () -> Unit
) {
    if (passos.isEmpty() || indiceAtual !in passos.indices) return

    val passo = passos[indiceAtual]
    val ehUltimoPasso = indiceAtual == passos.lastIndex
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(indiceAtual) {
                // Absorve toques fora do cartão explicativo para evitar cliques acidentais no fundo
                detectTapGestures { }
            }
    ) {
        val alturaTelaPx = with(density) { maxHeight.toPx() }
        val larguraTelaPx = with(density) { maxWidth.toPx() }

        val retanguloBruto = alvosRegistrados[passo.chaveAlvo]
            ?: Rect(
                left = larguraTelaPx * 0.15f,
                top = alturaTelaPx * 0.35f,
                right = larguraTelaPx * 0.85f,
                bottom = alturaTelaPx * 0.50f
            )

        val retanguloAnimado by animateRectAsState(
            targetValue = retanguloBruto,
            animationSpec = spring(
                dampingRatio = 0.85f,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "spotlight_rect"
        )

        val paddingDestaquePx = with(density) { 8.dp.toPx() }
        val raioCantoPx = with(density) { 20.dp.toPx() }
        val espessuraBordaPx = with(density) { 2.dp.toPx() }

        // Camada de Escurecimento com Recorte Spotlight Transparente
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                }
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.85f))

            val topLeft = Offset(
                x = (retanguloAnimado.left - paddingDestaquePx).coerceAtLeast(0f),
                y = (retanguloAnimado.top - paddingDestaquePx).coerceAtLeast(0f)
            )
            val tamanho = Size(
                width = (retanguloAnimado.width + paddingDestaquePx * 2f)
                    .coerceAtMost(size.width - topLeft.x),
                height = (retanguloAnimado.height + paddingDestaquePx * 2f)
                    .coerceAtMost(size.height - topLeft.y)
            )

            // Recorta a área do componente destacado
            drawRoundRect(
                color = Color.Transparent,
                topLeft = topLeft,
                size = tamanho,
                cornerRadius = CornerRadius(raioCantoPx, raioCantoPx),
                blendMode = BlendMode.Clear
            )

            // Contorno branco OLED ao redor do destaque
            drawRoundRect(
                color = BentoWhite,
                topLeft = topLeft,
                size = tamanho,
                cornerRadius = CornerRadius(raioCantoPx, raioCantoPx),
                style = Stroke(width = espessuraBordaPx)
            )
        }

        // Posiciona o balão explicativo acima se o alvo estiver na metade inferior da tela,
        // ou abaixo se o alvo estiver na metade superior.
        val alvoNaMetadeInferior = retanguloAnimado.center.y > (alturaTelaPx * 0.52f)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 32.dp),
            contentAlignment = if (alvoNaMetadeInferior) {
                Alignment.TopCenter
            } else {
                Alignment.BottomCenter
            }
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF141414),
                border = BorderStroke(1.dp, BentoBorderSubtle),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        top = if (alvoNaMetadeInferior) 56.dp else 0.dp,
                        bottom = if (!alvoNaMetadeInferior) 68.dp else 0.dp
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TOUR GUIADO",
                            style = MaterialTheme.typography.labelSmall,
                            color = BentoTextSecondary
                        )
                        Text(
                            text = "${indiceAtual + 1} /${passos.size}",
                            style = TabularLabelStyle.copy(
                                color = BentoWhite,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = passo.titulo,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = BentoWhite
                    )

                    Spacer(Modifier.height(6.dp))

                    Text(
                        text = passo.descricao,
                        style = MaterialTheme.typography.bodyMedium,
                        color = BentoTextSecondary,
                        lineHeight = 20.sp
                    )

                    Spacer(Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onConcluir,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = "Pular",
                                color = BentoTextSecondary,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Button(
                            onClick = {
                                if (ehUltimoPasso) onConcluir() else onAvancar()
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color.Black
                            )
                        ) {
                            Text(
                                text = if (ehUltimoPasso) "Concluir" else "Próximo",
                                color = Color.Black,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
