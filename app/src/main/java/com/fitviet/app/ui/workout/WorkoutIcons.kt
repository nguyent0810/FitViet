package com.fitviet.app.ui.workout

import androidx.compose.ui.graphics.vector.ImageVector
import com.fitviet.app.ui.common.hrStrokeIcon

/** Line icons used only by the workout player (same stroke family as [com.fitviet.app.ui.common.HrIcons]). */
internal object WorkoutIcons {
    val Plus: ImageVector by lazy {
        hrStrokeIcon("WkPlus", strokeWidth = 2f) {
            moveTo(12f, 5f); lineTo(12f, 19f)
            moveTo(5f, 12f); lineTo(19f, 12f)
        }
    }

    val Minus: ImageVector by lazy {
        hrStrokeIcon("WkMinus", strokeWidth = 2f) { moveTo(5f, 12f); lineTo(19f, 12f) }
    }

    val Check: ImageVector by lazy {
        hrStrokeIcon("WkCheck", strokeWidth = 2.6f) {
            moveTo(5f, 12.5f); lineTo(10f, 17.5f); lineTo(19f, 7f)
        }
    }

    val ChevronDown: ImageVector by lazy {
        hrStrokeIcon("WkChevronDown", strokeWidth = 2f) { moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f) }
    }

    val ChevronUp: ImageVector by lazy {
        hrStrokeIcon("WkChevronUp", strokeWidth = 2f) { moveTo(6f, 15f); lineTo(12f, 9f); lineTo(18f, 15f) }
    }

    val More: ImageVector by lazy {
        hrStrokeIcon("WkMore", strokeWidth = 2.6f) {
            moveTo(12f, 5.5f); lineTo(12f, 5.6f)
            moveTo(12f, 12f); lineTo(12f, 12.1f)
            moveTo(12f, 18.5f); lineTo(12f, 18.6f)
        }
    }

    val ListIcon: ImageVector by lazy {
        hrStrokeIcon("WkList") {
            moveTo(9f, 6f); lineTo(20f, 6f)
            moveTo(9f, 12f); lineTo(20f, 12f)
            moveTo(9f, 18f); lineTo(20f, 18f)
            moveTo(4.5f, 6f); lineTo(4.6f, 6f)
            moveTo(4.5f, 12f); lineTo(4.6f, 12f)
            moveTo(4.5f, 18f); lineTo(4.6f, 18f)
        }
    }

    val Trash: ImageVector by lazy {
        hrStrokeIcon("WkTrash") {
            moveTo(4f, 7f); lineTo(20f, 7f)
            moveTo(9f, 7f); lineTo(9f, 4.5f); lineTo(15f, 4.5f); lineTo(15f, 7f)
            moveTo(6f, 7f); lineTo(7f, 20f); lineTo(17f, 20f); lineTo(18f, 7f)
            moveTo(10f, 11f); lineTo(10f, 16f)
            moveTo(14f, 11f); lineTo(14f, 16f)
        }
    }

    val Swap: ImageVector by lazy {
        hrStrokeIcon("WkSwap") {
            moveTo(4f, 8f); lineTo(18f, 8f); moveTo(14f, 4f); lineTo(18f, 8f); lineTo(14f, 12f)
            moveTo(20f, 16f); lineTo(6f, 16f); moveTo(10f, 12f); lineTo(6f, 16f); lineTo(10f, 20f)
        }
    }

    val Link: ImageVector by lazy {
        hrStrokeIcon("WkLink") {
            moveTo(10f, 14f); lineTo(14f, 10f)
            moveTo(8.5f, 11.5f); lineTo(6.5f, 13.5f)
            arcTo(3.2f, 3.2f, 0f, false, false, 10.5f, 17.5f); lineTo(12.5f, 15.5f)
            moveTo(15.5f, 12.5f); lineTo(17.5f, 10.5f)
            arcTo(3.2f, 3.2f, 0f, false, false, 13.5f, 6.5f); lineTo(11.5f, 8.5f)
        }
    }

    val ArrowUp: ImageVector by lazy {
        hrStrokeIcon("WkArrowUp", strokeWidth = 2f) { moveTo(12f, 19f); lineTo(12f, 5f); moveTo(6f, 11f); lineTo(12f, 5f); lineTo(18f, 11f) }
    }

    val ArrowDown: ImageVector by lazy {
        hrStrokeIcon("WkArrowDown", strokeWidth = 2f) { moveTo(12f, 5f); lineTo(12f, 19f); moveTo(6f, 13f); lineTo(12f, 19f); lineTo(18f, 13f) }
    }

    val Skip: ImageVector by lazy {
        hrStrokeIcon("WkSkip", strokeWidth = 2f) { moveTo(5f, 6f); lineTo(13f, 12f); lineTo(5f, 18f); close(); moveTo(18f, 6f); lineTo(18f, 18f) }
    }

    val Undo: ImageVector by lazy {
        hrStrokeIcon("WkUndo") {
            moveTo(9f, 5f); lineTo(4.5f, 9.5f); lineTo(9f, 14f)
            moveTo(4.5f, 9.5f); lineTo(14f, 9.5f)
            arcTo(5f, 5f, 0f, false, true, 14f, 19.5f); lineTo(10f, 19.5f)
        }
    }

    val Flame: ImageVector by lazy {
        hrStrokeIcon("WkFlame") {
            moveTo(12f, 3.5f)
            curveTo(13f, 7f, 17.5f, 8.5f, 17.5f, 14f)
            arcTo(5.5f, 5.5f, 0f, false, true, 6.5f, 14f)
            curveTo(6.5f, 11f, 8.5f, 9.5f, 9.5f, 8f)
            curveTo(10f, 10f, 11f, 11f, 12f, 11f)
            curveTo(12.5f, 8.5f, 12f, 6f, 12f, 3.5f)
            close()
        }
    }

    /** A barbell end with two plates — the plate calculator. */
    val Plates: ImageVector by lazy {
        hrStrokeIcon("WkPlates") {
            moveTo(2.5f, 12f); lineTo(21.5f, 12f)
            moveTo(7f, 6f); lineTo(7f, 18f)
            moveTo(10f, 8f); lineTo(10f, 16f)
            moveTo(17f, 6f); lineTo(17f, 18f)
            moveTo(14f, 8f); lineTo(14f, 16f)
        }
    }

    val Trophy: ImageVector by lazy {
        hrStrokeIcon("WkTrophy") {
            moveTo(8f, 4f); lineTo(16f, 4f); lineTo(16f, 10f)
            arcTo(4f, 4f, 0f, false, true, 8f, 10f); close()
            moveTo(16f, 6f); lineTo(19f, 6f); lineTo(19f, 8f); arcTo(3f, 3f, 0f, false, true, 16f, 11f)
            moveTo(8f, 6f); lineTo(5f, 6f); lineTo(5f, 8f); arcTo(3f, 3f, 0f, false, false, 8f, 11f)
            moveTo(12f, 14f); lineTo(12f, 17.5f)
            moveTo(8.5f, 20f); lineTo(15.5f, 20f); lineTo(15f, 17.5f); lineTo(9f, 17.5f); close()
        }
    }

    val Note: ImageVector by lazy {
        hrStrokeIcon("WkNote") {
            moveTo(5f, 4f); lineTo(15f, 4f); lineTo(19f, 8f); lineTo(19f, 20f); lineTo(5f, 20f); close()
            moveTo(8.5f, 11f); lineTo(15.5f, 11f)
            moveTo(8.5f, 15f); lineTo(13f, 15f)
        }
    }

    val Calendar: ImageVector by lazy {
        hrStrokeIcon("WkCalendar") {
            moveTo(4.5f, 6f); lineTo(19.5f, 6f); lineTo(19.5f, 20f); lineTo(4.5f, 20f); close()
            moveTo(4.5f, 10f); lineTo(19.5f, 10f)
            moveTo(8.5f, 3.5f); lineTo(8.5f, 7.5f)
            moveTo(15.5f, 3.5f); lineTo(15.5f, 7.5f)
        }
    }

    val Bookmark: ImageVector by lazy {
        hrStrokeIcon("WkBookmark") { moveTo(6.5f, 4f); lineTo(17.5f, 4f); lineTo(17.5f, 20f); lineTo(12f, 15.5f); lineTo(6.5f, 20f); close() }
    }

    val Bolt: ImageVector by lazy {
        hrStrokeIcon("WkBolt") { moveTo(13f, 3f); lineTo(5.5f, 13.5f); lineTo(11.5f, 13.5f); lineTo(10.5f, 21f); lineTo(18.5f, 10f); lineTo(12.5f, 10f); close() }
    }

    val Search: ImageVector by lazy {
        hrStrokeIcon("WkSearch") {
            moveTo(15.5f, 15.5f); lineTo(20f, 20f)
            moveTo(10.5f, 4.5f); arcTo(6f, 6f, 0f, true, true, 10.49f, 4.5f)
        }
    }
}
