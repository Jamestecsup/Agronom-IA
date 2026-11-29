package com.agronomia.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp

/**
 * Escala oficial de 10 pasos de radio de esquina de Material 3 Expressive (`ShapeTokens` 14_1_0).
 */
object ExpressiveCorners {
    val None = RectangleShape
    val ExtraSmall = 4.dp
    val Small = 8.dp
    val Medium = 12.dp
    val Large = 16.dp
    val LargeIncreased = 20.dp
    val ExtraLarge = 28.dp
    val ExtraLargeIncreased = 32.dp
    val ExtraExtraLarge = 48.dp
    val Full = CircleShape

    /**
     * Regla obligatoria de redondez óptica al anidar contenedores:
     * `inner radius = outer radius - padding`.
     */
    fun nestedRadius(outerRadius: Dp, padding: Dp): Dp =
        (outerRadius - padding).coerceAtLeast(0.dp)
}

val AgronomIaShapes = Shapes(
    extraSmall = RoundedCornerShape(ExpressiveCorners.ExtraSmall),
    small = RoundedCornerShape(ExpressiveCorners.Small),
    medium = RoundedCornerShape(ExpressiveCorners.Medium),
    large = RoundedCornerShape(ExpressiveCorners.Large),
    extraLarge = RoundedCornerShape(ExpressiveCorners.ExtraLarge)
)
