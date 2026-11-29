package com.agronomia.ui.theme

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.IntOffset

/**
 * Física de resortes oficial de Material 3 Expressive (`ExpressiveMotionTokens` v0_14_0):
 * - Spatial (movimiento, tamaño, posición, rotación, radio): permite rebote natural (damping 0.6–0.8).
 * - Effects (color, opacidad): amortiguamiento crítico (damping 1.0, nunca sobrepasa).
 */
@Immutable
class ExpressiveMotion {
    fun <T> defaultSpatial(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(dampingRatio = 0.8f, stiffness = 380f, visibilityThreshold = visibilityThreshold)

    fun <T> fastSpatial(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(dampingRatio = 0.6f, stiffness = 800f, visibilityThreshold = visibilityThreshold)

    fun <T> slowSpatial(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(dampingRatio = 0.8f, stiffness = 200f, visibilityThreshold = visibilityThreshold)

    fun <T> defaultEffects(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(dampingRatio = 1.0f, stiffness = 1600f, visibilityThreshold = visibilityThreshold)

    fun <T> fastEffects(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(dampingRatio = 1.0f, stiffness = 3800f, visibilityThreshold = visibilityThreshold)

    fun <T> slowEffects(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(dampingRatio = 1.0f, stiffness = 800f, visibilityThreshold = visibilityThreshold)

    fun defaultSpatialOffset(): SpringSpec<IntOffset> =
        spring(
            dampingRatio = 0.8f,
            stiffness = 380f,
            visibilityThreshold = IntOffset.VisibilityThreshold
        )
}

val LocalExpressiveMotion = staticCompositionLocalOf { ExpressiveMotion() }
