package com.agronomia.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

private val LightColorScheme = lightColorScheme(
    primary = BotanicalLightPrimary,
    onPrimary = BotanicalLightOnPrimary,
    primaryContainer = BotanicalLightPrimaryContainer,
    onPrimaryContainer = BotanicalLightOnPrimaryContainer,
    secondary = BotanicalLightSecondary,
    onSecondary = BotanicalLightOnSecondary,
    secondaryContainer = BotanicalLightSecondaryContainer,
    onSecondaryContainer = BotanicalLightOnSecondaryContainer,
    tertiary = BotanicalLightTertiary,
    onTertiary = BotanicalLightOnTertiary,
    tertiaryContainer = BotanicalLightTertiaryContainer,
    onTertiaryContainer = BotanicalLightOnTertiaryContainer,
    error = BotanicalLightError,
    onError = BotanicalLightOnError,
    errorContainer = BotanicalLightErrorContainer,
    onErrorContainer = BotanicalLightOnErrorContainer,
    background = BotanicalLightBackground,
    onBackground = BotanicalLightOnBackground,
    surface = BotanicalLightSurface,
    onSurface = BotanicalLightOnSurface,
    surfaceVariant = BotanicalLightSurfaceVariant,
    onSurfaceVariant = BotanicalLightOnSurfaceVariant,
    surfaceDim = BotanicalLightSurfaceDim,
    surfaceBright = BotanicalLightSurfaceBright,
    surfaceContainerLowest = BotanicalLightSurfaceContainerLowest,
    surfaceContainerLow = BotanicalLightSurfaceContainerLow,
    surfaceContainer = BotanicalLightSurfaceContainer,
    surfaceContainerHigh = BotanicalLightSurfaceContainerHigh,
    surfaceContainerHighest = BotanicalLightSurfaceContainerHighest,
    outline = BotanicalLightOutline,
    outlineVariant = BotanicalLightOutlineVariant,
    inverseSurface = BotanicalLightInverseSurface,
    inverseOnSurface = BotanicalLightInverseOnSurface,
    inversePrimary = BotanicalLightInversePrimary,
    scrim = BotanicalLightScrim
)

private val DarkColorScheme = darkColorScheme(
    primary = BotanicalDarkPrimary,
    onPrimary = BotanicalDarkOnPrimary,
    primaryContainer = BotanicalDarkPrimaryContainer,
    onPrimaryContainer = BotanicalDarkOnPrimaryContainer,
    secondary = BotanicalDarkSecondary,
    onSecondary = BotanicalDarkOnSecondary,
    secondaryContainer = BotanicalDarkSecondaryContainer,
    onSecondaryContainer = BotanicalDarkOnSecondaryContainer,
    tertiary = BotanicalDarkTertiary,
    onTertiary = BotanicalDarkOnTertiary,
    tertiaryContainer = BotanicalDarkTertiaryContainer,
    onTertiaryContainer = BotanicalDarkOnTertiaryContainer,
    error = BotanicalDarkError,
    onError = BotanicalDarkOnError,
    errorContainer = BotanicalDarkErrorContainer,
    onErrorContainer = BotanicalDarkOnErrorContainer,
    background = BotanicalDarkBackground,
    onBackground = BotanicalDarkOnBackground,
    surface = BotanicalDarkSurface,
    onSurface = BotanicalDarkOnSurface,
    surfaceVariant = BotanicalDarkSurfaceVariant,
    onSurfaceVariant = BotanicalDarkOnSurfaceVariant,
    surfaceDim = BotanicalDarkSurfaceDim,
    surfaceBright = BotanicalDarkSurfaceBright,
    surfaceContainerLowest = BotanicalDarkSurfaceContainerLowest,
    surfaceContainerLow = BotanicalDarkSurfaceContainerLow,
    surfaceContainer = BotanicalDarkSurfaceContainer,
    surfaceContainerHigh = BotanicalDarkSurfaceContainerHigh,
    surfaceContainerHighest = BotanicalDarkSurfaceContainerHighest,
    outline = BotanicalDarkOutline,
    outlineVariant = BotanicalDarkOutlineVariant,
    inverseSurface = BotanicalDarkInverseSurface,
    inverseOnSurface = BotanicalDarkInverseOnSurface,
    inversePrimary = BotanicalDarkInversePrimary,
    scrim = BotanicalDarkScrim
)

/**
 * Esquema de colores de Alto Contraste inspirado en Canvas de Tecsup (WCAG AAA).
 */
private val HighContrastColorScheme = lightColorScheme(
    primary = HcPrimary,
    onPrimary = HcOnPrimary,
    primaryContainer = HcPrimaryContainer,
    onPrimaryContainer = HcOnPrimaryContainer,
    secondary = HcSecondary,
    onSecondary = HcOnSecondary,
    secondaryContainer = HcSecondaryContainer,
    onSecondaryContainer = HcOnSecondaryContainer,
    tertiary = HcTertiary,
    onTertiary = HcOnTertiary,
    tertiaryContainer = HcTertiaryContainer,
    onTertiaryContainer = HcOnTertiaryContainer,
    background = HcBackground,
    onBackground = HcOnBackground,
    surface = HcSurface,
    onSurface = HcOnSurface,
    surfaceVariant = HcSurfaceVariant,
    onSurfaceVariant = HcOnSurfaceVariant,
    surfaceDim = HcSurfaceVariant,
    surfaceBright = HcSurface,
    surfaceContainerLowest = HcSurface,
    surfaceContainerLow = HcSurface,
    surfaceContainer = HcSurfaceContainer,
    surfaceContainerHigh = HcSurfaceVariant,
    surfaceContainerHighest = HcSurfaceVariant,
    outline = HcOutline,
    outlineVariant = HcOutlineVariant,
    error = HcError,
    onError = HcOnError,
    errorContainer = HcErrorContainer,
    onErrorContainer = HcOnErrorContainer
)

object AgronomIaTheme {
    val emphasizedTypography: EmphasizedTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalEmphasizedTypography.current

    val motionScheme: ExpressiveMotion
        @Composable
        @ReadOnlyComposable
        get() = LocalExpressiveMotion.current
}

/**
 * Tema principal M3 Expressive de Agronom-IA.
 *
 * Integra:
 * - Esquema botánico completo de 26+ roles en modo claro y oscuro, más Alto Contraste (WCAG AAA).
 * - Física de resortes oficial M3 Expressive ([AgronomIaTheme.motionScheme]).
 * - Escala tipográfica base + escala enfatizada opt-in ([AgronomIaTheme.emphasizedTypography]).
 * - Escalado reactivo de tamaño de fuente desde [AccessibilityPreferences].
 */
@Composable
fun AgronomIaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    @Suppress("UNUSED_PARAMETER") dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        AccessibilityPreferences.init(context)
    }

    val accessibilityState by AccessibilityPreferences.state.collectAsState()
    val currentDensity = LocalDensity.current

    val customDensity = Density(
        density = currentDensity.density,
        fontScale = accessibilityState.fontScaleMode.scaleFactor
    )

    val colorScheme = when {
        accessibilityState.highContrast -> HighContrastColorScheme
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val activeTypography = buildTypography(highContrast = accessibilityState.highContrast)
    val emphasizedTypography = buildEmphasizedTypography(highContrast = accessibilityState.highContrast)
    val expressiveMotion = ExpressiveMotion()

    CompositionLocalProvider(
        LocalAccessibilityState provides accessibilityState,
        LocalEmphasizedTypography provides emphasizedTypography,
        LocalExpressiveMotion provides expressiveMotion,
        LocalDensity provides customDensity
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = AgronomIaShapes,
            typography = activeTypography,
            content = content
        )
    }
}
