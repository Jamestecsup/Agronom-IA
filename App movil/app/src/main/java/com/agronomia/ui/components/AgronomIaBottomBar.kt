package com.agronomia.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.NavigationItemIconPosition
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalConfiguration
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

/** Destino de nivel superior para la Flexible Navigation Bar de M3 Expressive */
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
        title = "Jardín",
        selectedIcon = GardenFilledIcon,
        unselectedIcon = GardenOutlinedIcon
    ),
    BottomNavItem(
        title = "Horario",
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
 * Flexible Navigation Bar oficial de Material 3 Expressive ([ShortNavigationBar]).
 *
 * Especificación M3 Expressive (`navigation.md` + `component-tokens.md`):
 * - Ocupa el 100 % del ancho inferior (`CornerNone`), color `surfaceContainer`, sin sombra.
 * - Ventanas compactas (< 600dp): ítems verticales (`NavigationItemIconPosition.Top`, indicador 56×32dp).
 * - Ventanas medianas (>= 600dp): ítems horizontales (`NavigationItemIconPosition.Start`, indicador 40dp).
 * - Roles de color: contenedor `surfaceContainer`, píldora activa `secondaryContainer`,
 *   ícono activo `onSecondaryContainer`, etiqueta activa `secondary` enfatizada (Bold),
 *   inactivos `onSurfaceVariant` (Outlined + Medium).
 */
@Composable
fun AgronomIaBottomBar(
    modifier: Modifier = Modifier,
    selectedIndex: Int = 0,
    onItemSelected: (Int) -> Unit = {}
) {
    val highContrast = LocalAccessibilityState.current.highContrast
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val iconPosition = if (screenWidthDp >= 600) {
        NavigationItemIconPosition.Start
    } else {
        NavigationItemIconPosition.Top
    }

    val itemColors = if (highContrast) {
        ShortNavigationBarItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
            selectedTextColor = MaterialTheme.colorScheme.primary,
            selectedIndicatorColor = MaterialTheme.colorScheme.secondaryContainer,
            unselectedIconColor = MaterialTheme.colorScheme.onSurface,
            unselectedTextColor = MaterialTheme.colorScheme.onSurface
        )
    } else {
        ShortNavigationBarItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
            selectedTextColor = MaterialTheme.colorScheme.secondary,
            selectedIndicatorColor = MaterialTheme.colorScheme.secondaryContainer,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (highContrast) {
            HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.outline)
        } else {
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            )
        }

        ShortNavigationBar(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ) {
            bottomNavItems.forEachIndexed { index, item ->
                val isSelected = selectedIndex == index
                ShortNavigationBarItem(
                    selected = isSelected,
                    onClick = { onItemSelected(index) },
                    iconPosition = iconPosition,
                    colors = itemColors,
                    icon = {
                        Icon(
                            imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = item.title,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    label = {
                        Text(
                            text = item.title,
                            style = if (isSelected) {
                                AgronomIaTheme.emphasizedTypography.labelMedium
                            } else {
                                MaterialTheme.typography.labelMedium
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Visible,
                            softWrap = false
                        )
                    }
                )
            }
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
