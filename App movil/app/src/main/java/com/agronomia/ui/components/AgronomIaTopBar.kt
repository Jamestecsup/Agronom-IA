package com.agronomia.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.agronomia.ui.theme.AgronomIaTheme
import com.agronomia.ui.theme.ExpressiveCorners
import com.agronomia.ui.theme.LocalAccessibilityState

/** Ícono vectorial de marca Hoja/Eco (24dp M3 AppBar IconSize) */
val EcoLeafIcon: ImageVector
    get() {
        if (_ecoLeafIcon != null) return _ecoLeafIcon!!
        _ecoLeafIcon = ImageVector.Builder(
            name = "EcoLeaf",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(16.05f, 3f)
                curveTo(12f, 3f, 7f, 5.5f, 5f, 10f)
                curveTo(3f, 14.5f, 4f, 19.5f, 7.5f, 22.5f)
                curveTo(9.5f, 24f, 13f, 23f, 15.5f, 21f)
                curveTo(18.5f, 18.5f, 20f, 14.5f, 20f, 10f)
                curveTo(20f, 5.5f, 18f, 3f, 16.05f, 3f)
                close()
                moveTo(6.8f, 11.8f)
                curveTo(8.3f, 8.2f, 12.1f, 6.1f, 15.5f, 5.2f)
                curveTo(15.3f, 8.7f, 13.4f, 12.4f, 10f, 14f)
                curveTo(8.8f, 14.6f, 7.6f, 14.9f, 6.8f, 11.8f)
                close()
            }
        }.build()
        return _ecoLeafIcon!!
    }
private var _ecoLeafIcon: ImageVector? = null

/**
 * App Bar M3 Expressive (`AppBarSmall`: altura mínima 64dp, esquinas rectas `CornerNone`,
 * ancho completo, sin sombra proyectada; cambia de `surface` a `surfaceContainer` al hacer scroll
 * usando el resorte de efectos sin sobreimpulso).
 */
@Composable
fun AgronomIaTopBar(
    modifier: Modifier = Modifier,
    title: String = "Agronom-IA",
    subtitle: String? = "TECSUP",
    scrolled: Boolean = false,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val highContrast = LocalAccessibilityState.current.highContrast
    val targetContainer = when {
        highContrast -> MaterialTheme.colorScheme.surface
        scrolled -> MaterialTheme.colorScheme.surfaceContainer
        else -> MaterialTheme.colorScheme.surface
    }
    val containerColor by animateColorAsState(
        targetValue = targetContainer,
        animationSpec = AgronomIaTheme.motionScheme.defaultEffects(),
        label = "AppBarContainerColor"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RectangleShape,
        color = containerColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .defaultMinSize(minHeight = 64.dp)
                    .padding(
                        start = if (navigationIcon != null) 4.dp else 16.dp,
                        end = 8.dp,
                        top = 8.dp,
                        bottom = 8.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (navigationIcon != null) {
                        navigationIcon()
                    } else {
                        val badgeShape = RoundedCornerShape(
                            topStart = ExpressiveCorners.LargeIncreased,
                            topEnd = ExpressiveCorners.Small,
                            bottomEnd = ExpressiveCorners.LargeIncreased,
                            bottomStart = ExpressiveCorners.Medium
                        )
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(badgeShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .then(
                                    if (highContrast) {
                                        Modifier.border(
                                            width = 2.dp,
                                            color = MaterialTheme.colorScheme.outline,
                                            shape = badgeShape
                                        )
                                    } else {
                                        Modifier
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = EcoLeafIcon,
                                contentDescription = "Logo Agronom-IA",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Text(
                            text = title,
                            style = AgronomIaTheme.emphasizedTypography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (highContrast) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    content = actions
                )
            }

            if (highContrast) {
                HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.outline)
            } else if (scrolled) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AgronomIaTopBarPreview() {
    AgronomIaTheme {
        AgronomIaTopBar()
    }
}
