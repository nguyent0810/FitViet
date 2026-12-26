package com.fitviet.app.ui.dashboard

import androidx.compose.ui.graphics.vector.ImageVector
import com.fitviet.app.ui.common.hrStrokeIcon

/** W1-C line icons for the week streak and coach card (same 24×24 stroke family as [HomeIcons]). */
object StreakIcons {
    /** Shield — a buffer week ("tuần dự phòng"). */
    val Shield: ImageVector by lazy {
        hrStrokeIcon("StShield") {
            moveTo(12f, 3.5f); lineTo(19f, 6f); lineTo(19f, 11.5f)
            curveTo(19f, 15.8f, 16f, 19f, 12f, 20.5f)
            curveTo(8f, 19f, 5f, 15.8f, 5f, 11.5f)
            lineTo(5f, 6f); close()
            moveTo(9f, 12f); lineTo(11.2f, 14.2f); lineTo(15.2f, 10f)
        }
    }

    /** Two bars — "Tạm nghỉ". */
    val Pause: ImageVector by lazy {
        hrStrokeIcon("StPause", strokeWidth = 2.2f) {
            moveTo(9f, 6f); lineTo(9f, 18f)
            moveTo(15f, 6f); lineTo(15f, 18f)
        }
    }

    /** Spark — the coach card. */
    val Spark: ImageVector by lazy {
        hrStrokeIcon("StSpark") {
            moveTo(12f, 3.5f)
            curveTo(12.6f, 8.2f, 15.8f, 11.4f, 20.5f, 12f)
            curveTo(15.8f, 12.6f, 12.6f, 15.8f, 12f, 20.5f)
            curveTo(11.4f, 15.8f, 8.2f, 12.6f, 3.5f, 12f)
            curveTo(8.2f, 11.4f, 11.4f, 8.2f, 12f, 3.5f)
            close()
        }
    }

    /** Close cross — hide a coach hint for today. */
    val Close: ImageVector by lazy {
        hrStrokeIcon("StClose") {
            moveTo(7f, 7f); lineTo(17f, 17f)
            moveTo(17f, 7f); lineTo(7f, 17f)
        }
    }

    /** Trophy — best streak. */
    val Trophy: ImageVector by lazy {
        hrStrokeIcon("StTrophy") {
            moveTo(8f, 4.5f); lineTo(16f, 4.5f); lineTo(16f, 10f)
            curveTo(16f, 12.5f, 14.2f, 14.5f, 12f, 14.5f)
            curveTo(9.8f, 14.5f, 8f, 12.5f, 8f, 10f); close()
            moveTo(8f, 6.5f); lineTo(5f, 6.5f); curveTo(5f, 9f, 6.2f, 10.5f, 8.2f, 10.8f)
            moveTo(16f, 6.5f); lineTo(19f, 6.5f); curveTo(19f, 9f, 17.8f, 10.5f, 15.8f, 10.8f)
            moveTo(12f, 14.5f); lineTo(12f, 18f)
            moveTo(8.5f, 19.5f); lineTo(15.5f, 19.5f)
        }
    }
}
