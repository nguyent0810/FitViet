package com.fitviet.app.ui.navigation

import androidx.compose.ui.graphics.vector.ImageVector
import com.fitviet.app.ui.common.hrStrokeIcon

/**
 * The bottom-nav tab icons. Hand-authored 24dp line icons (see [hrStrokeIcon]) kept to
 * straight segments plus the odd arc/curve so each is trivially well-formed; tinted at the call
 * site (accent when selected, low-emphasis text colour when idle).
 */
internal object NavIcons {
    /** House: roof, walls, door. */
    val Home: ImageVector by lazy {
        hrStrokeIcon("NavHome") {
            moveTo(3.5f, 11f)
            lineTo(12f, 4f)
            lineTo(20.5f, 11f)
            moveTo(6f, 9.5f)
            lineTo(6f, 20f)
            lineTo(18f, 20f)
            lineTo(18f, 9.5f)
            moveTo(10f, 20f)
            lineTo(10f, 14.5f)
            lineTo(14f, 14.5f)
            lineTo(14f, 20f)
        }
    }

    /** Calendar page with binder rings and a check mark — the training plan tab. */
    val Plan: ImageVector by lazy {
        hrStrokeIcon("NavPlan") {
            moveTo(5f, 6.5f)
            lineTo(19f, 6.5f)
            lineTo(19f, 20f)
            lineTo(5f, 20f)
            close()
            moveTo(5f, 10.5f)
            lineTo(19f, 10.5f)
            moveTo(9f, 4f)
            lineTo(9f, 8f)
            moveTo(15f, 4f)
            lineTo(15f, 8f)
            moveTo(9f, 15.5f)
            lineTo(11.2f, 17.5f)
            lineTo(15f, 13.5f)
        }
    }

    /** Bowl with three wisps of steam — the nutrition tab. */
    val Nutrition: ImageVector by lazy {
        hrStrokeIcon("NavNutrition") {
            // Rim, then the bowl itself: a half circle from the rim's right end round to its left.
            moveTo(3.5f, 12f)
            lineTo(20.5f, 12f)
            moveTo(20f, 12f)
            arcTo(8f, 8f, 0f, false, true, 4f, 12f)
            moveTo(8.5f, 5f)
            lineTo(8.5f, 8.5f)
            moveTo(12f, 3.5f)
            lineTo(12f, 8.5f)
            moveTo(15.5f, 5f)
            lineTo(15.5f, 8.5f)
        }
    }

    /** Rising line chart over a baseline — the progress tab. */
    val Progress: ImageVector by lazy {
        hrStrokeIcon("NavProgress") {
            moveTo(4f, 4.5f)
            lineTo(4f, 19.5f)
            lineTo(20f, 19.5f)
            moveTo(7.5f, 15.5f)
            lineTo(11f, 11.5f)
            lineTo(14f, 14f)
            lineTo(19.5f, 7.5f)
            moveTo(16f, 7.5f)
            lineTo(19.5f, 7.5f)
            lineTo(19.5f, 11f)
        }
    }

    /** Community tab icon — unused while the Community tab is hidden (no real backend yet).
     * Two people: one in front (full head + shoulders), one behind to the right. */
    val Community: ImageVector by lazy {
        hrStrokeIcon("NavCommunity") {
            // Front person — head as two half-circle arcs, then shoulders.
            moveTo(12f, 8.5f)
            arcTo(3f, 3f, 0f, true, true, 6f, 8.5f)
            arcTo(3f, 3f, 0f, true, true, 12f, 8.5f)
            moveTo(3.5f, 19.5f)
            curveTo(3.5f, 16.5f, 6f, 14.5f, 9f, 14.5f)
            curveTo(12f, 14.5f, 14.5f, 16.5f, 14.5f, 19.5f)
            // Back person — smaller head, right shoulder only.
            moveTo(19.3f, 9f)
            arcTo(2.4f, 2.4f, 0f, true, true, 14.5f, 9f)
            arcTo(2.4f, 2.4f, 0f, true, true, 19.3f, 9f)
            moveTo(17f, 14.5f)
            curveTo(19.3f, 14.7f, 20.8f, 16.8f, 20.8f, 19.5f)
        }
    }
}
