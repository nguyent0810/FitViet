package com.fitviet.app.ui.dashboard

import androidx.compose.ui.graphics.vector.ImageVector
import com.fitviet.app.ui.common.hrStrokeIcon

/** Line icons for Home's quick actions and small cards (24×24 stroke family, see `hrStrokeIcon`). */
object HomeIcons {
    /** Play triangle inside a circle — "Buổi tập trống". */
    val Play: ImageVector by lazy {
        hrStrokeIcon("HmPlay") {
            moveTo(12f, 3.5f)
            arcTo(8.5f, 8.5f, 0f, true, true, 11.99f, 3.5f)
            moveTo(10f, 8.5f); lineTo(15.5f, 12f); lineTo(10f, 15.5f); close()
        }
    }

    /** Calendar with a back-arrow tick — "Thêm buổi đã qua". */
    val CalendarPast: ImageVector by lazy {
        hrStrokeIcon("HmCalendarPast") {
            moveTo(4.5f, 6f); lineTo(19.5f, 6f); lineTo(19.5f, 19.5f); lineTo(4.5f, 19.5f); close()
            moveTo(4.5f, 10f); lineTo(19.5f, 10f)
            moveTo(8.5f, 4f); lineTo(8.5f, 7.5f)
            moveTo(15.5f, 4f); lineTo(15.5f, 7.5f)
            moveTo(15f, 15f); lineTo(9f, 15f)
            moveTo(11f, 13f); lineTo(9f, 15f); lineTo(11f, 17f)
        }
    }

    /** Bowl with steam — "Ghi bữa ăn". */
    val Bowl: ImageVector by lazy {
        hrStrokeIcon("HmBowl") {
            moveTo(3.5f, 12f); lineTo(20.5f, 12f)
            curveTo(20.5f, 16.5f, 16.5f, 19.5f, 12f, 19.5f)
            curveTo(7.5f, 19.5f, 3.5f, 16.5f, 3.5f, 12f)
            moveTo(9f, 9f); curveTo(8f, 7.5f, 10f, 6.5f, 9f, 4.5f)
            moveTo(13f, 9f); curveTo(12f, 7.5f, 14f, 6.5f, 13f, 4.5f)
        }
    }

    /** Bathroom scale — "Cập nhật cân nặng". */
    val Scale: ImageVector by lazy {
        hrStrokeIcon("HmScale") {
            moveTo(5f, 4.5f); lineTo(19f, 4.5f); lineTo(19f, 19.5f); lineTo(5f, 19.5f); close()
            moveTo(8.5f, 10f); curveTo(10f, 7.5f, 14f, 7.5f, 15.5f, 10f)
            moveTo(12f, 10f); lineTo(13.2f, 8.4f)
        }
    }

    val Bell: ImageVector by lazy {
        hrStrokeIcon("HmBell") {
            moveTo(6f, 16.5f); lineTo(6f, 11f)
            curveTo(6f, 7.5f, 8.5f, 5f, 12f, 5f)
            curveTo(15.5f, 5f, 18f, 7.5f, 18f, 11f)
            lineTo(18f, 16.5f); lineTo(19.5f, 18f); lineTo(4.5f, 18f); close()
            moveTo(10f, 20.5f); lineTo(14f, 20.5f)
        }
    }

    val Flame: ImageVector by lazy {
        hrStrokeIcon("HmFlame") {
            moveTo(12f, 20.5f)
            curveTo(8f, 20.5f, 5.5f, 17.5f, 5.5f, 14f)
            curveTo(5.5f, 10f, 9f, 8f, 9.5f, 3.5f)
            curveTo(12.5f, 5.5f, 13.5f, 8f, 13f, 10.5f)
            curveTo(14.5f, 9.5f, 15.5f, 8.5f, 15.8f, 7f)
            curveTo(17.5f, 8.5f, 18.5f, 11f, 18.5f, 14f)
            curveTo(18.5f, 17.5f, 16f, 20.5f, 12f, 20.5f)
            close()
        }
    }

    /** Head and shoulders — avatar for a user without a name. */
    val Person: ImageVector by lazy {
        hrStrokeIcon("HmPerson") {
            moveTo(12f, 4.5f)
            arcTo(3.5f, 3.5f, 0f, true, true, 11.99f, 4.5f)
            moveTo(5f, 19.5f); curveTo(5f, 15.5f, 8f, 13.5f, 12f, 13.5f); curveTo(16f, 13.5f, 19f, 15.5f, 19f, 19.5f)
        }
    }

    val Chevron: ImageVector by lazy {
        hrStrokeIcon("HmChevron") {
            moveTo(10f, 6f); lineTo(16f, 12f); lineTo(10f, 18f)
        }
    }
}
