package com.agronomia.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.agronomia.ui.theme.AgronomIaTheme
import com.agronomia.ui.theme.LocalAccessibilityState

/** Ícono de Chat / Burbuja de conversación (Filled, 24dp) */
private val ChatBubbleFilledIcon: ImageVector
    get() {
        if (_chatFilledIcon != null) return _chatFilledIcon!!
        _chatFilledIcon = ImageVector.Builder(
            name = "ChatBubbleFilled",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(20f, 2f)
                lineTo(4f, 2f)
                curveTo(2.9f, 2f, 2f, 2.9f, 2f, 4f)
                lineTo(2f, 22f)
                lineTo(6f, 18f)
                lineTo(20f, 18f)
                curveTo(21.1f, 18f, 22f, 17.1f, 22f, 16f)
                lineTo(22f, 4f)
                curveTo(22f, 2.9f, 21.1f, 2f, 20f, 2f)
                close()
                moveTo(7f, 9f)
                lineTo(17f, 9f)
                lineTo(17f, 11f)
                lineTo(7f, 11f)
                close()
                moveTo(7f, 12.5f)
                lineTo(14f, 12.5f)
                lineTo(14f, 14.5f)
                lineTo(7f, 14.5f)
                close()
            }
        }.build()
        return _chatFilledIcon!!
    }
private var _chatFilledIcon: ImageVector? = null

/** Ícono de Chat / Burbuja de conversación (Outlined, 24dp) */
private val ChatBubbleOutlinedIcon: ImageVector
    get() {
        if (_chatOutlinedIcon != null) return _chatOutlinedIcon!!
        _chatOutlinedIcon = ImageVector.Builder(
            name = "ChatBubbleOutlined",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(20f, 2f)
                lineTo(4f, 2f)
                curveTo(2.9f, 2f, 2f, 2.9f, 2f, 4f)
                lineTo(2f, 22f)
                lineTo(6f, 18f)
                lineTo(20f, 18f)
                curveTo(21.1f, 18f, 22f, 17.1f, 22f, 16f)
                lineTo(22f, 4f)
                curveTo(22f, 2.9f, 21.1f, 2f, 20f, 2f)
                close()
                moveTo(20f, 16f)
                lineTo(5.17f, 16f)
                lineTo(4f, 17.17f)
                lineTo(4f, 4f)
                lineTo(20f, 4f)
                lineTo(20f, 16f)
                close()
                moveTo(7f, 9f)
                lineTo(17f, 9f)
                lineTo(17f, 11f)
                lineTo(7f, 11f)
                close()
                moveTo(7f, 12.5f)
                lineTo(14f, 12.5f)
                lineTo(14f, 14.5f)
                lineTo(7f, 14.5f)
                close()
            }
        }.build()
        return _chatOutlinedIcon!!
    }
private var _chatOutlinedIcon: ImageVector? = null

/** Ícono de Jardín / Planta (Filled, 24dp) */
private val GardenFilledIcon: ImageVector
    get() {
        if (_gardenFilledIcon != null) return _gardenFilledIcon!!
        _gardenFilledIcon = ImageVector.Builder(
            name = "GardenFilled",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 3f)
                curveTo(8f, 3f, 4f, 6.5f, 4f, 11f)
                curveTo(4f, 14.5f, 6.5f, 17f, 9.5f, 18f)
                lineTo(9.5f, 21f)
                lineTo(14.5f, 21f)
                lineTo(14.5f, 18f)
                curveTo(17.5f, 17f, 20f, 14.5f, 20f, 11f)
                curveTo(20f, 6.5f, 16f, 3f, 12f, 3f)
                close()
                moveTo(12f, 15f)
                curveTo(9.8f, 15f, 8f, 13.2f, 8f, 11f)
                curveTo(8f, 8.8f, 9.8f, 7f, 12f, 7f)
                curveTo(14.2f, 7f, 16f, 8.8f, 16f, 11f)
                curveTo(16f, 13.2f, 14.2f, 15f, 12f, 15f)
                close()
            }
        }.build()
        return _gardenFilledIcon!!
    }
private var _gardenFilledIcon: ImageVector? = null

/** Ícono de Jardín / Planta (Outlined, 24dp) */
private val GardenOutlinedIcon: ImageVector
    get() {
        if (_gardenOutlinedIcon != null) return _gardenOutlinedIcon!!
        _gardenOutlinedIcon = ImageVector.Builder(
            name = "GardenOutlined",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 3f)
                curveTo(8.5f, 3f, 5f, 6f, 5f, 10.5f)
                curveTo(5f, 13.8f, 7.3f, 16.5f, 10.5f, 17.5f)
                lineTo(10.5f, 21f)
                lineTo(13.5f, 21f)
                lineTo(13.5f, 17.5f)
                curveTo(16.7f, 16.5f, 19f, 13.8f, 19f, 10.5f)
                curveTo(19f, 6f, 15.5f, 3f, 12f, 3f)
                close()
                moveTo(12f, 15.5f)
                curveTo(9.2f, 15.5f, 7f, 13.3f, 7f, 10.5f)
                curveTo(7f, 7.7f, 9.2f, 5f, 12f, 5f)
                curveTo(14.8f, 5f, 17f, 7.7f, 17f, 10.5f)
                curveTo(17f, 13.3f, 14.8f, 15.5f, 12f, 15.5f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 7f)
                curveTo(10.1f, 7f, 8.5f, 8.6f, 8.5f, 10.5f)
                lineTo(10.5f, 10.5f)
                curveTo(10.5f, 9.7f, 11.2f, 9f, 12f, 9f)
                lineTo(12f, 7f)
                close()
            }
        }.build()
        return _gardenOutlinedIcon!!
    }
private var _gardenOutlinedIcon: ImageVector? = null

/** Destino principal de la barra de navegación (5 pestañas originales de Agronom-IA) */
data class BottomNavItem(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

val bottomNavItems = listOf(
    BottomNavItem(
        title = "Escáner",
        selectedIcon = Icons.Filled.Search,
        unselectedIcon = Icons.Outlined.Search
    ),
    BottomNavItem(
        title = "Chat",
        selectedIcon = ChatBubbleFilledIcon,
        unselectedIcon = ChatBubbleOutlinedIcon
    ),
    BottomNavItem(
        title = "Mi Jardín",
        selectedIcon = GardenFilledIcon,
        unselectedIcon = GardenOutlinedIcon
    ),
    BottomNavItem(
        title = "Calendario",
        selectedIcon = Icons.Filled.DateRange,
        unselectedIcon = Icons.Outlined.DateRange
    ),
    BottomNavItem(
        title = "Ajustes",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings
    )
)

/**
 * Flexible Navigation Bar determinista de Material 3 Expressive (`navigation.md` + `component-tokens.md`):
 * - Garantiza que los **5 destinos** se repartan en 5 segmentos iguales (`Modifier.weight(1f)`).
 * - Contenedor 100 % ancho (`CornerNone`), rol `surfaceContainer`, altura mínima `64.dp` + `navigationBarsPadding()`.
 * - Píldora activa (`56.dp × 32.dp` en vertical, `40.dp` alto en horizontal >= 600dp) en `secondaryContainer`
 *   que se expande en un solo eje desde el centro con el resorte `fastSpatial`.
 */
@Composable
fun AgronomIaBottomBar(
    modifier: Modifier = Modifier,
    selectedIndex: Int = 0,
    onItemSelected: (Int) -> Unit = {}
) {
    val highContrast = LocalAccessibilityState.current.highContrast
    val isHorizontal = LocalConfiguration.current.screenWidthDp >= 600

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RectangleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = if (highContrast) 2.dp else 1.dp,
                color = if (highContrast) {
                    MaterialTheme.colorScheme.outline
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .defaultMinSize(minHeight = 64.dp)
                    .selectableGroup()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                bottomNavItems.forEachIndexed { index, item ->
                    val isSelected = selectedIndex == index
                    NavigationDestinationItem(
                        item = item,
                        isSelected = isSelected,
                        isHorizontal = isHorizontal,
                        highContrast = highContrast,
                        onClick = { onItemSelected(index) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun NavigationDestinationItem(
    item: BottomNavItem,
    isSelected: Boolean,
    isHorizontal: Boolean,
    highContrast: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val motion = AgronomIaTheme.motionScheme

    val indicatorWidth by animateDpAsState(
        targetValue = if (isSelected) 56.dp else 0.dp,
        animationSpec = motion.fastSpatial(),
        label = "NavIndicatorWidth"
    )
    val indicatorAlpha by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = motion.fastEffects(),
        label = "NavIndicatorAlpha"
    )

    val activeIconColor = MaterialTheme.colorScheme.onSecondaryContainer
    val activeLabelColor = if (highContrast) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.primary
    }
    val inactiveColor = if (highContrast) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val iconTint by animateColorAsState(
        targetValue = if (isSelected) activeIconColor else inactiveColor,
        animationSpec = motion.fastEffects(),
        label = "NavIconTint"
    )
    val labelColor by animateColorAsState(
        targetValue = if (isSelected) activeLabelColor else inactiveColor,
        animationSpec = motion.fastEffects(),
        label = "NavLabelColor"
    )

    if (isHorizontal) {
        Box(
            modifier = modifier
                .clip(CircleShape)
                .selectable(
                    selected = isSelected,
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true),
                    role = Role.Tab,
                    onClick = onClick
                )
                .padding(horizontal = 4.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .height(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            Color.Transparent
                        }
                    )
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = item.title,
                    style = if (isSelected) {
                        AgronomIaTheme.emphasizedTypography.labelMedium
                    } else {
                        MaterialTheme.typography.labelMedium
                    },
                    color = if (isSelected) activeIconColor else labelColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    } else {
        Column(
            modifier = modifier
                // A circular clip on the whole destination cuts the ends of long labels
                // (for example, “Calendario”) into a rounded mask.
                .clip(RoundedCornerShape(16.dp))
                .selectable(
                    selected = isSelected,
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true),
                    role = Role.Tab,
                    onClick = onClick
                )
                .padding(vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(56.dp)
                    .height(32.dp),
                contentAlignment = Alignment.Center
            ) {
                if (indicatorAlpha > 0.01f) {
                    Box(
                        modifier = Modifier
                            .width(indicatorWidth)
                            .height(32.dp)
                            .alpha(indicatorAlpha)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                    )
                }
                Icon(
                    imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
            }

            Text(
                text = item.title,
                style = if (isSelected) {
                    AgronomIaTheme.emphasizedTypography.labelSmall
                } else {
                    MaterialTheme.typography.labelSmall
                },
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AgronomIaBottomBarPreview() {
    AgronomIaTheme {
        AgronomIaBottomBar()
    }
}
