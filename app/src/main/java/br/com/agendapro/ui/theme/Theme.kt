package br.com.agendapro.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val BentoDarkColorScheme = darkColorScheme(
    primary = BentoWhite,
    onPrimary = BentoBackgroundOled,
    primaryContainer = BentoSurfaceCard,
    onPrimaryContainer = BentoWhite,
    secondary = BentoTextSecondary,
    onSecondary = BentoBackgroundOled,
    secondaryContainer = BentoSurfacePressed,
    onSecondaryContainer = BentoWhite,
    tertiary = BentoWhite,
    onTertiary = BentoBackgroundOled,
    tertiaryContainer = BentoSurfaceCard,
    onTertiaryContainer = BentoWhite,
    background = BentoBackgroundOled,
    onBackground = BentoWhite,
    surface = BentoSurfaceCard,
    onSurface = BentoWhite,
    surfaceVariant = BentoSurfacePressed,
    onSurfaceVariant = BentoTextSecondary,
    outline = BentoBorderSubtle,
    outlineVariant = BentoBorderSubtle,
    error = BentoErrorAccent,
    onError = BentoBackgroundOled,
    errorContainer = BentoErrorSoft,
    onErrorContainer = BentoErrorAccent
)

@Composable
fun AgendaProTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BentoDarkColorScheme,
        typography = AgendaProTypography,
        content = content
    )
}
