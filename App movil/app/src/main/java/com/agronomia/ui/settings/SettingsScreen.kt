package com.agronomia.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
 * Pantalla de Ajustes de Accesibilidad, Proveedores IA y Cuenta de Agronom-IA.
 *
 * Controles incluidos:
 * 1. Selector conectado de modo de tamaño de fuente: Pequeño, Mediano o Grande.
 * 2. Modo de Alto Contraste (paleta botánica de Agronom-IA).
 * 3. Modelos de IA propios del agricultor (OpenRouter, Nemotron, GPT) con prueba y consentimiento.
 * 4. Gestión de sesión activa.
 */
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accessibilityState = LocalAccessibilityState.current
    val highContrast = accessibilityState.highContrast
    val currentFontMode = accessibilityState.fontScaleMode

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        AgronomIaTopBar(
            title = "Ajustes",
            subtitle = "Accesibilidad, modelos de IA y cuenta"
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Cabecera de accesibilidad
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    modifier = Modifier.size(48.dp),
                    shape = RoundedCornerShape(
                        topStart = ExpressiveCorners.Large,
                        topEnd = ExpressiveCorners.ExtraSmall,
                        bottomEnd = ExpressiveCorners.Large,
                        bottomStart = ExpressiveCorners.Large
                    ),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = if (highContrast) BorderStroke(2.dp, MaterialTheme.colorScheme.outline) else null
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Accesibilidad y Visualización",
                        style = AgronomIaTheme.emphasizedTypography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Configura el tamaño de texto y el contraste visual de la interfaz.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 1. Control conectado de Tamaño de Fuente (Pequeño, Mediano, Grande)
            FontScaleCard(
                currentMode = currentFontMode,
                highContrast = highContrast,
                onSelectMode = { mode ->
                    AccessibilityPreferences.setFontScaleMode(context, mode)
                }
            )

            // 2. Control de Modo de Alto Contraste (Paleta Botánica Agronom-IA)
            HighContrastCard(
                enabled = highContrast,
                onToggle = { enabled ->
                    AccessibilityPreferences.setHighContrast(context, enabled)
                }
            )

            // Botón para restaurar valores por defecto
            OutlinedButton(
                onClick = { AccessibilityPreferences.resetDefaults(context) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = ExpressiveCorners.Full,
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
                    text = "Restablecer ajustes predeterminados",
                    style = AgronomIaTheme.emphasizedTypography.labelLarge
                )
            }

            // 3. Modelos y agentes de IA propios del agricultor
            AiProvidersSettingsSection(highContrast = highContrast)

            // 4. Cuenta activa y cierre de sesión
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
    val outerCorner = ExpressiveCorners.ExtraLarge // 28dp

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(outerCorner),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = if (highContrast) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.outline)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        }
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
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
                    shape = ExpressiveCorners.Full,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = currentMode.label,
                        style = AgronomIaTheme.emphasizedTypography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Ajusta la escala tipográfica en todas las pantallas manteniendo intacta la estructura visual.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Grupo de botones conectados M3 Expressive: Pequeño | Mediano | Grande
            val modes = FontScaleMode.entries
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                modes.forEachIndexed { index, mode ->
                    val selected = mode == currentMode
                    val outerEndRadius = ExpressiveCorners.LargeIncreased // 20dp
                    val seamRadius by animateDpAsState(
                        targetValue = if (selected) ExpressiveCorners.Large else 6.dp,
                        animationSpec = AgronomIaTheme.motionScheme.fastSpatial(),
                        label = "FontSegmentSeam"
                    )
                    val segmentShape = RoundedCornerShape(
                        topStart = if (index == 0 || selected) outerEndRadius else seamRadius,
                        bottomStart = if (index == 0 || selected) outerEndRadius else seamRadius,
                        topEnd = if (index == modes.lastIndex || selected) outerEndRadius else seamRadius,
                        bottomEnd = if (index == modes.lastIndex || selected) outerEndRadius else seamRadius
                    )

                    val containerBg by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        animationSpec = AgronomIaTheme.motionScheme.fastEffects(),
                        label = "FontSegmentBg"
                    )
                    val contentColor = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(segmentShape)
                            .clickable(role = Role.RadioButton) { onSelectMode(mode) },
                        shape = segmentShape,
                        color = containerBg,
                        border = when {
                            highContrast -> BorderStroke(2.dp, MaterialTheme.colorScheme.outline)
                            selected -> null
                            else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            val sampleSp = when (mode) {
                                FontScaleMode.SMALL -> 13.sp
                                FontScaleMode.MEDIUM -> 16.sp
                                FontScaleMode.LARGE -> 20.sp
                            }
                            Text(
                                text = "Aa",
                                fontSize = sampleSp,
                                fontWeight = FontWeight.ExtraBold,
                                color = contentColor
                            )
                            Spacer(modifier = Modifier.height(4.dp))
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

            Spacer(modifier = Modifier.height(12.dp))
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
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ExpressiveCorners.ExtraLarge))
            .clickable(role = Role.Switch) { onToggle(!enabled) },
        shape = RoundedCornerShape(ExpressiveCorners.ExtraLarge),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = if (enabled) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.outline)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        }
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = "Modo de alto contraste",
                        style = AgronomIaTheme.emphasizedTypography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Cambia completamente la paleta de colores de textos, bordes y botones (paleta botánica de alto contraste de Agronom-IA).",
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
                    } else null
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(
                thickness = if (enabled) 1.5.dp else 1.dp,
                color = if (enabled) {
                    MaterialTheme.colorScheme.outline
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                }
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
                Text(
                    text = if (enabled) {
                        "Paleta activa: Alto Contraste Agronom-IA (Verde Bosque / Negro / Brote Planta)"
                    } else {
                        "Paleta activa: Estándar Botánica Agronom-IA (Verde Natural)"
                    },
                    style = AgronomIaTheme.emphasizedTypography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
