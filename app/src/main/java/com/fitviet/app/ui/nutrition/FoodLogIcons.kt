package com.fitviet.app.ui.nutrition

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.fitviet.app.ui.common.hrStrokeIcon

/** Line icons of the food log, drawn in the app's shared stroke style (see [hrStrokeIcon]). */
internal object FoodLogIcons {
    val Plus: ImageVector by lazy {
        hrStrokeIcon("FlPlus", strokeWidth = 2.2f) {
            moveTo(12f, 5f); lineTo(12f, 19f)
            moveTo(5f, 12f); lineTo(19f, 12f)
        }
    }
    val Minus: ImageVector by lazy {
        hrStrokeIcon("FlMinus", strokeWidth = 2.2f) { moveTo(5f, 12f); lineTo(19f, 12f) }
    }
    val Search: ImageVector by lazy {
        hrStrokeIcon("FlSearch", strokeWidth = 2f) {
            moveTo(17f, 10.5f)
            arcTo(6.5f, 6.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = 4f, y1 = 10.5f)
            arcTo(6.5f, 6.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = 17f, y1 = 10.5f)
            moveTo(15.2f, 15.2f); lineTo(20f, 20f)
        }
    }
    val ChevronLeft: ImageVector by lazy {
        hrStrokeIcon("FlChevronL", strokeWidth = 2.2f) { moveTo(14.5f, 6f); lineTo(8.5f, 12f); lineTo(14.5f, 18f) }
    }
    val ChevronRight: ImageVector by lazy {
        hrStrokeIcon("FlChevronR", strokeWidth = 2.2f) { moveTo(9.5f, 6f); lineTo(15.5f, 12f); lineTo(9.5f, 18f) }
    }
    val ChevronDown: ImageVector by lazy {
        hrStrokeIcon("FlChevronD", strokeWidth = 2f) { moveTo(7f, 10f); lineTo(12f, 15f); lineTo(17f, 10f) }
    }
    val Repeat: ImageVector by lazy {
        hrStrokeIcon("FlRepeat", strokeWidth = 2f) {
            moveTo(4f, 11f); lineTo(4f, 9f)
            arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 7f, y1 = 6f)
            lineTo(19f, 6f)
            moveTo(16f, 3f); lineTo(19f, 6f); lineTo(16f, 9f)
            moveTo(20f, 13f); lineTo(20f, 15f)
            arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 17f, y1 = 18f)
            lineTo(5f, 18f)
            moveTo(8f, 21f); lineTo(5f, 18f); lineTo(8f, 15f)
        }
    }
    val Pencil: ImageVector by lazy {
        hrStrokeIcon("FlPencil") {
            moveTo(4f, 20f); lineTo(8f, 19f); lineTo(19f, 8f); lineTo(16f, 5f); lineTo(5f, 16f); close()
            moveTo(14f, 7f); lineTo(17f, 10f)
        }
    }
    val Trash: ImageVector by lazy {
        hrStrokeIcon("FlTrash") {
            moveTo(4f, 7f); lineTo(20f, 7f)
            moveTo(9f, 7f); lineTo(9f, 4.5f); lineTo(15f, 4.5f); lineTo(15f, 7f)
            moveTo(6.5f, 7f); lineTo(7.5f, 20f); lineTo(16.5f, 20f); lineTo(17.5f, 7f)
            moveTo(10.5f, 11f); lineTo(10.5f, 16f)
            moveTo(13.5f, 11f); lineTo(13.5f, 16f)
        }
    }
    val Calendar: ImageVector by lazy {
        hrStrokeIcon("FlCalendar") {
            moveTo(4.5f, 6f); lineTo(19.5f, 6f); lineTo(19.5f, 20f); lineTo(4.5f, 20f); close()
            moveTo(4.5f, 10f); lineTo(19.5f, 10f)
            moveTo(8.5f, 3.5f); lineTo(8.5f, 7.5f)
            moveTo(15.5f, 3.5f); lineTo(15.5f, 7.5f)
        }
    }
    val Bolt: ImageVector by lazy {
        hrStrokeIcon("FlBolt") { moveTo(13f, 3f); lineTo(5f, 13.5f); lineTo(11.5f, 13.5f); lineTo(10.5f, 21f); lineTo(19f, 10f); lineTo(12.5f, 10f); close() }
    }
    val Star: ImageVector by lazy { hrStrokeIcon("FlStar", pathBuilder = starPath) }

    /** Filled variant: same star, filled and stroked, for the "favourite" state. */
    val StarFilled: ImageVector by lazy {
        ImageVector.Builder("FlStarFilled", 24.dp, 24.dp, 24f, 24f).path(
            fill = SolidColor(Color.Black),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = starPath,
        ).build()
    }

    private val starPath: PathBuilder.() -> Unit = {
        moveTo(12f, 3.8f)
        lineTo(14.5f, 9f); lineTo(20.2f, 9.6f); lineTo(15.9f, 13.4f); lineTo(17.1f, 19f)
        lineTo(12f, 16.1f); lineTo(6.9f, 19f); lineTo(8.1f, 13.4f); lineTo(3.8f, 9.6f); lineTo(9.5f, 9f)
        close()
    }
}
