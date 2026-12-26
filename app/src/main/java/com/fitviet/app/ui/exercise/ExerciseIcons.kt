package com.fitviet.app.ui.exercise

import androidx.compose.ui.graphics.vector.ImageVector
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.ui.common.hrStrokeIcon

/** Line icons for the exercise library and detail, drawn with the app's shared [hrStrokeIcon] so
 * they match the rest of the icon family (24×24, round caps, single stroke). */
object ExerciseIcons {
    val Search: ImageVector by lazy {
        hrStrokeIcon("ExSearch") {
            moveTo(10.5f, 4.5f)
            arcTo(6f, 6f, 0f, true, true, 10.49f, 4.5f)
            moveTo(15f, 15f)
            lineTo(20f, 20f)
        }
    }

    val Filter: ImageVector by lazy {
        hrStrokeIcon("ExFilter") {
            moveTo(4f, 7f); lineTo(20f, 7f)
            moveTo(7f, 12f); lineTo(17f, 12f)
            moveTo(10f, 17f); lineTo(14f, 17f)
        }
    }

    val Sort: ImageVector by lazy {
        hrStrokeIcon("ExSort") {
            moveTo(8f, 5f); lineTo(8f, 19f)
            moveTo(5f, 16f); lineTo(8f, 19f); lineTo(11f, 16f)
            moveTo(16f, 19f); lineTo(16f, 5f)
            moveTo(13f, 8f); lineTo(16f, 5f); lineTo(19f, 8f)
        }
    }

    val Plus: ImageVector by lazy {
        hrStrokeIcon("ExPlus", strokeWidth = 2.2f) {
            moveTo(12f, 5f); lineTo(12f, 19f)
            moveTo(5f, 12f); lineTo(19f, 12f)
        }
    }

    val Chevron: ImageVector by lazy {
        hrStrokeIcon("ExChevron") {
            moveTo(10f, 6f); lineTo(16f, 12f); lineTo(10f, 18f)
        }
    }

    val Swap: ImageVector by lazy {
        hrStrokeIcon("ExSwap") {
            moveTo(5f, 9f); lineTo(19f, 9f)
            moveTo(15f, 5f); lineTo(19f, 9f); lineTo(15f, 13f)
            moveTo(19f, 15f); lineTo(5f, 15f)
            moveTo(9f, 11f); lineTo(5f, 15f); lineTo(9f, 19f)
        }
    }

    val Trophy: ImageVector by lazy {
        hrStrokeIcon("ExTrophy") {
            moveTo(8f, 4.5f); lineTo(16f, 4.5f); lineTo(16f, 10f)
            arcTo(4f, 4f, 0f, false, true, 8f, 10f)
            close()
            moveTo(8f, 6.5f); lineTo(5f, 6.5f); lineTo(5f, 8f)
            arcTo(3f, 3f, 0f, false, false, 8f, 11f)
            moveTo(16f, 6.5f); lineTo(19f, 6.5f); lineTo(19f, 8f)
            arcTo(3f, 3f, 0f, false, true, 16f, 11f)
            moveTo(12f, 14f); lineTo(12f, 17f)
            moveTo(8.5f, 19.5f); lineTo(15.5f, 19.5f)
        }
    }

    val Warning: ImageVector by lazy {
        hrStrokeIcon("ExWarning") {
            moveTo(12f, 3.5f)
            arcTo(8.5f, 8.5f, 0f, true, true, 11.99f, 3.5f)
            moveTo(12f, 8f); lineTo(12f, 13f)
            moveTo(12f, 16f); lineTo(12f, 16.1f)
        }
    }

    /** A simple pictogram per muscle group, for list placeholders and filter context. */
    fun forMuscleGroup(group: MuscleGroup?): ImageVector = when (group) {
        MuscleGroup.CHEST -> Chest
        MuscleGroup.BACK -> Back
        MuscleGroup.LEGS -> Legs
        MuscleGroup.GLUTEUS -> Glutes
        MuscleGroup.DELTOIDS -> Shoulders
        MuscleGroup.BICEPS, MuscleGroup.TRICEPS, MuscleGroup.FOREARM -> Arm
        MuscleGroup.ABS -> Abs
        MuscleGroup.CARDIO -> Heart
        MuscleGroup.STRETCHING -> Stretch
        MuscleGroup.FUNCTIONAL, null -> Kettlebell
    }

    private val Chest: ImageVector by lazy {
        hrStrokeIcon("MgChest") {
            moveTo(4f, 7f); curveTo(7f, 5f, 10f, 5.5f, 12f, 7f); curveTo(14f, 5.5f, 17f, 5f, 20f, 7f)
            moveTo(4f, 7f); curveTo(4f, 12f, 6f, 15f, 11f, 14f); lineTo(12f, 7f)
            moveTo(20f, 7f); curveTo(20f, 12f, 18f, 15f, 13f, 14f); lineTo(12f, 7f)
            moveTo(8f, 18f); lineTo(16f, 18f)
        }
    }

    private val Back: ImageVector by lazy {
        hrStrokeIcon("MgBack") {
            moveTo(4f, 5f); lineTo(20f, 5f); lineTo(14.5f, 19f); lineTo(9.5f, 19f); close()
            moveTo(12f, 5f); lineTo(12f, 19f)
        }
    }

    private val Legs: ImageVector by lazy {
        hrStrokeIcon("MgLegs") {
            moveTo(7f, 3.5f); lineTo(6f, 12f); lineTo(8f, 20.5f)
            moveTo(11f, 3.5f); lineTo(11f, 12f); lineTo(10f, 20.5f)
            moveTo(13f, 3.5f); lineTo(13f, 12f); lineTo(14f, 20.5f)
            moveTo(17f, 3.5f); lineTo(18f, 12f); lineTo(16f, 20.5f)
        }
    }

    private val Glutes: ImageVector by lazy {
        hrStrokeIcon("MgGlutes") {
            moveTo(12f, 6f); curveTo(8f, 4f, 4f, 7f, 4.5f, 12f); curveTo(5f, 17f, 10f, 18f, 12f, 14f)
            moveTo(12f, 6f); curveTo(16f, 4f, 20f, 7f, 19.5f, 12f); curveTo(19f, 17f, 14f, 18f, 12f, 14f)
            moveTo(12f, 6f); lineTo(12f, 14f)
        }
    }

    private val Shoulders: ImageVector by lazy {
        hrStrokeIcon("MgShoulders") {
            moveTo(12f, 4f)
            arcTo(2.5f, 2.5f, 0f, true, true, 11.99f, 4f)
            moveTo(3.5f, 16f); curveTo(3.5f, 11f, 6f, 9.5f, 9f, 10f)
            moveTo(20.5f, 16f); curveTo(20.5f, 11f, 18f, 9.5f, 15f, 10f)
            moveTo(9f, 10f); lineTo(15f, 10f)
            moveTo(9f, 10f); lineTo(9f, 20f)
            moveTo(15f, 10f); lineTo(15f, 20f)
        }
    }

    private val Arm: ImageVector by lazy {
        hrStrokeIcon("MgArm") {
            moveTo(4f, 18f); lineTo(11f, 18f); curveTo(17f, 18f, 20f, 15f, 19f, 10f)
            lineTo(16f, 4.5f); lineTo(13f, 6f); lineTo(14.5f, 10f)
            curveTo(12.5f, 9f, 10f, 10.5f, 9.5f, 13f)
            moveTo(4f, 13.5f); lineTo(9.5f, 13f)
        }
    }

    private val Abs: ImageVector by lazy {
        hrStrokeIcon("MgAbs") {
            moveTo(7f, 4f); lineTo(17f, 4f); lineTo(17f, 20f); lineTo(7f, 20f); close()
            moveTo(12f, 4f); lineTo(12f, 20f)
            moveTo(7f, 9.5f); lineTo(17f, 9.5f)
            moveTo(7f, 15f); lineTo(17f, 15f)
        }
    }

    private val Heart: ImageVector by lazy {
        hrStrokeIcon("MgHeart") {
            moveTo(12f, 19.5f)
            curveTo(5f, 15f, 3f, 11.5f, 4.5f, 8f)
            curveTo(6f, 4.5f, 10.5f, 4.5f, 12f, 8f)
            curveTo(13.5f, 4.5f, 18f, 4.5f, 19.5f, 8f)
            curveTo(21f, 11.5f, 19f, 15f, 12f, 19.5f)
            close()
            moveTo(7f, 12f); lineTo(10f, 12f); lineTo(11.5f, 9.5f); lineTo(13f, 14f); lineTo(14.5f, 12f); lineTo(17f, 12f)
        }
    }

    private val Stretch: ImageVector by lazy {
        hrStrokeIcon("MgStretch") {
            moveTo(15f, 3.5f)
            arcTo(1.8f, 1.8f, 0f, true, true, 14.99f, 3.5f)
            moveTo(5f, 6f); lineTo(13f, 9f); lineTo(19f, 7f)
            moveTo(13f, 9f); lineTo(12f, 14f); lineTo(7f, 20f)
            moveTo(12f, 14f); lineTo(17f, 20f)
        }
    }

    private val Kettlebell: ImageVector by lazy {
        hrStrokeIcon("MgKettlebell") {
            moveTo(9f, 9f); curveTo(8f, 4f, 16f, 4f, 15f, 9f)
            moveTo(12f, 8.5f)
            curveTo(7f, 8.5f, 5f, 12f, 6f, 16f)
            lineTo(7f, 19.5f); lineTo(17f, 19.5f); lineTo(18f, 16f)
            curveTo(19f, 12f, 17f, 8.5f, 12f, 8.5f)
            close()
        }
    }
}
