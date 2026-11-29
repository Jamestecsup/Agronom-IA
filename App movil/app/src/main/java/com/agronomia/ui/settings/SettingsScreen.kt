package com.agronomia.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agronomia.ui.auth.AccountSettingsScreen
import com.agronomia.ui.components.AgronomIaTopBar
import com.agronomia.ui.theme.AccessibilityPreferences
import com.agronomia.ui.theme.AgronomIaTheme
import com.agronomia.ui.theme.ExpressiveCorners
import com.agronomia.ui.theme.FontScaleMode
import com.agronomia.ui.theme.LocalAccessibilityState

/**
 * Pantalla de Ajustes M3 Expressive:
 * - Grupos contenidos en `surfaceContainerLow` (`28dp`) con redondez óptica en selectores anidados (`12dp`).
 * - Usa exclusivamente roles semánticos de `MaterialTheme.colorScheme` (compatibles con Claro, Oscuro y Alto Contraste).
 */
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accessibilityState = LocalAccessibilityState.current
    val highContrast = accessibilityState.highContrast
    val currentFontMode = accessibilityState.fontScaleMode
    val scrollState = rememberScrollState()

    Scaffold(
        topBar = {
            AgronomIaTopBar(
                title = "Ajustes",
                subtitle = "Accesibilidad y cuenta · TECSUP",
                scrolled = scrollState.canScrollBackward
            )
        },
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Cabecera de sección Accesibilidad
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(ExpressiveCorners.Medium))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .then(
                            if (highContrast) {
                                Modifier.border(
                                    2.dp,
                                    MaterialTheme.colorScheme.outline,
                                    RoundedCornerShape(ExpressiveCorners.Medium)
                                )
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Accesibilidad y visualización",
                        style = AgronomIaTheme.emphasizedTypography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Ajusta la escala tipográfica y el contraste visual en toda la app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 1. Selector de Tamaño de Fuente (Pequeño | Mediano | Grande)
            FontScaleCard(
                currentMode = currentFontMode,
                highContrast = highContrast,
                onSelectMode = { mode ->
                    AccessibilityPreferences.setFontScaleMode(context, mode)
                }
            )

            // 2. Interruptor de Modo de Alto Contraste (WCAG AAA)
            HighContrastCard(
                enabled = highContrast,
                onToggle = { enabled ->
                    AccessibilityPreferences.setHighContrast(context, enabled)
                }
            )

            // Acción secundaria para restablecer preferencias visuales
            OutlinedButton(
                onClick = { AccessibilityPreferences.resetDefaults(context) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                border = BorderStroke(
                    width = if (highContrast) 2.dp else 1.dp,
                    color = MaterialTheme.colorScheme.outline
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Restablecer ajustes visuales",
                    style = AgronomIaTheme.emphasizedTypography.labelLarge
                )
            }

            HorizontalDivider(
                thickness = if (highContrast) 2.dp else 1.dp,
                color = if (highContrast) {
                    MaterialTheme.colorScheme.outline
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                }
            )

            // 3. Bloque de Cuenta y cierre de sesión
            AccountSettingsScreen()
        }
    }
}

@Composable
private fun FontScaleCard(
    currentMode: FontScaleMode,
    highContrast: Boolean,
    onSelectMode: (FontScaleMode) -> Unit
) {
    val outerRadius = ExpressiveCorners.ExtraLarge // 28dp
    val outerPadding = 16.dp
    val nestedRadius = ExpressiveCorners.nestedRadius(outerRadius, outerPadding) // 12dp

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(outerRadius),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(
            width = if (highContrast) 2.dp else 1.dp,
            color = if (highContrast) {
                MaterialTheme.colorScheme.outline
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(outerPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Tamaño de fuente",
                    style = AgronomIaTheme.emphasizedTypography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = currentMode.label,
                        style = AgronomIaTheme.emphasizedTypography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "Escala el texto en todas las pantallas manteniendo intactas las medidas estructurales.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Grupo conectado de 3 opciones opuestas (Pequeño | Mediano | Grande)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FontScaleMode.entries.forEach { mode ->
                    val selected = mode == currentMode
                    val containerBg = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    }
                    val contentColor = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }

                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(role = Role.RadioButton) { onSelectMode(mode) },
                        shape = RoundedCornerShape(nestedRadius),
                        colors = CardDefaults.cardColors(containerColor = containerBg),
                        border = BorderStroke(
                            width = if (highContrast || selected) 2.dp else 1.dp,
                            color = when {
                                highContrast -> MaterialTheme.colorScheme.outline
                                selected -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.outlineVariant
                            }
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val sampleSp = when (mode) {
                                FontScaleMode.SMALL -> 13.sp
                                FontScaleMode.MEDIUM -> 16.sp
                                FontScaleMode.LARGE -> 20.sp
                            }
                            Text(
                                text = "Aa",
                                fontSize = sampleSp,
                                fontWeight = FontWeight.Bold,
                                color = contentColor
                            )
                            Text(
                                text = mode.label,
                                style = if (selected) {
                                    AgronomIaTheme.emphasizedTypography.labelMedium
                                } else {
                                    MaterialTheme.typography.labelMedium
                                },
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Text(
                text = currentMode.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HighContrastCard(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch) { onToggle(!enabled) },
        shape = RoundedCornerShape(ExpressiveCorners.ExtraLarge),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(
            width = if (enabled) 2.dp else 1.dp,
            color = if (enabled) {
                MaterialTheme.colorScheme.outline
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Modo de alto contraste",
                        style = AgronomIaTheme.emphasizedTypography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Activa una paleta WCAG AAA de máxima nitidez inspirada en Canvas Tecsup.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Switch(
                    checked = enabled,
                    onCheckedChange = onToggle,
                    thumbContent = if (enabled) {
                        {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(SwitchDefaults.IconSize)
                            )
                        }
                    } else {
                        null
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                        checkedIconColor = MaterialTheme.colorScheme.primary,
                        uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        uncheckedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )
            }

            HorizontalDivider(
                thickness = if (enabled) 2.dp else 1.dp,
                color = if (enabled) {
                    MaterialTheme.colorScheme.outline
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                }
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
                Text(
                    text = if (enabled) {
                        "Paleta activa: Alto Contraste Canvas Tecsup (WCAG AAA)"
                    } else {
                        "Paleta activa: Botánica M3 Expressive (Claro / Oscuro)"
                    },
                    style = AgronomIaTheme.emphasizedTypography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
