package br.com.agendapro.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val MetaJornadaIcon: ImageVector
    get() = ImageVector.Builder(
        name = "MetaJornadaIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // Seta curva ascendente
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(2.5f, 13.5f)
            curveTo(6f, 11.5f, 9f, 8.5f, 11.5f, 5f)
            moveTo(8.5f, 5.2f)
            lineTo(11.5f, 5f)
            lineTo(11.8f, 8f)
        }
        // Degrau 1 (esquerda)
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(2.5f, 21f)
            lineTo(2.5f, 18f)
            lineTo(7.5f, 18f)
            lineTo(7.5f, 21f)
        }
        // Degrau 2 (meio)
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(7.5f, 21f)
            lineTo(7.5f, 14f)
            lineTo(12.5f, 14f)
            lineTo(12.5f, 21f)
        }
        // Degrau 3 (direita / mais alto)
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(12.5f, 21f)
            lineTo(12.5f, 9.5f)
            lineTo(17.5f, 9.5f)
            lineTo(17.5f, 21f)
        }
        // Base
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round
        ) {
            moveTo(2.5f, 21f)
            lineTo(17.5f, 21f)
        }
        // Haste da bandeira
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round
        ) {
            moveTo(15f, 9.5f)
            lineTo(15f, 2.5f)
        }
        // Bandeira
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(15f, 2.8f)
            lineTo(21.5f, 2.8f)
            lineTo(19.5f, 5.1f)
            lineTo(21.5f, 7.4f)
            lineTo(15f, 7.4f)
        }
    }.build()
