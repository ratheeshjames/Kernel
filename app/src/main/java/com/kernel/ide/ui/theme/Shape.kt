package com.kernel.ide.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Heavily rounded Material 3 shape scale for Kernel.
 */
val KernelShapes: Shapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/**
 * Named geometry tokens enforcing pill buttons/indicators and squircle FABs across screens.
 */
object KernelShapeTokens {
    /** Full-pill geometry for buttons, readiness badges, nav active indicators, and sub-actions. */
    val Pill: Shape = CircleShape

    /** Rounded-square squircle geometry reserved for primary and expandable FABs. */
    val SquircleFab: Shape = RoundedCornerShape(16.dp)

    /** Top floating search bar container shape. */
    val SearchBar: Shape = CircleShape

    /** Generously rounded compact chip / tag container. */
    val Chip: Shape = RoundedCornerShape(12.dp)

    /** Standard content card radius. */
    val Card: Shape = RoundedCornerShape(20.dp)

    /** Elevated container and dialog panel radius. */
    val ElevatedContainer: Shape = RoundedCornerShape(24.dp)

    /** Hero card and full modal panel radius. */
    val HeroCard: Shape = RoundedCornerShape(28.dp)

    /** Top-rounded geometry for bottom sheets. */
    val BottomSheet: Shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
}
