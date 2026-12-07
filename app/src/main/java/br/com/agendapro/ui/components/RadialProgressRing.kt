package br.com.agendapro.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.agendapro.ui.theme.BentoBorderSubtle
import br.com.agendapro.ui.theme.BentoTextSecondary
import br.com.agendapro.ui.theme.BentoWhite
import br.com.agendapro.ui.theme.TabularLabelStyle
import br.com.agendapro.ui.theme.TabularMetricStyle

@Composable
fun RadialProgressRing(
    concluidos: Int,
    pendentes: Int,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    strokeWidth: Dp = 8.dp
) {
    val total = concluidos + pendentes
    val progressoAlvo = if (total > 0) concluidos.toFloat() / total.toFloat() else 0f

    val progressoAnimado by animateFloatAsState(
        targetValue = progressoAlvo.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "radialProgress"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = strokeWidth.toPx()
            drawArc(
                color = BentoBorderSubtle,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (progressoAnimado > 0f) {
                drawArc(
                    color = BentoWhite,
                    startAngle = -90f,
                    sweepAngle = 360f * progressoAnimado,
                    useCenter = false,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$concluidos/$total",
                style = TabularMetricStyle.copy(color = BentoWhite)
            )
            Text(
                text = if (pendentes == 1) "1 pend." else "$pendentes pend.",
                style = TabularLabelStyle.copy(color = BentoTextSecondary),
                maxLines = 1
            )
        }
    }
}
