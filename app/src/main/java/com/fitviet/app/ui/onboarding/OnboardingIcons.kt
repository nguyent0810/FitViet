package com.fitviet.app.ui.onboarding

import androidx.compose.ui.graphics.vector.ImageVector
import com.fitviet.app.ui.common.hrStrokeIcon

/** Line icons for the onboarding selection cards (same 24×24 stroke family as [com.fitviet.app.ui.common.HrIcons]). */
object OnboardingIcons {
    /** Flexed arm — "Tăng cơ". */
    val Muscle: ImageVector by lazy {
        hrStrokeIcon("ObMuscle") {
            moveTo(4f, 18f); lineTo(11f, 18f); curveTo(17f, 18f, 20f, 15f, 19f, 10f)
            lineTo(16f, 4.5f); lineTo(13f, 6f); lineTo(14.5f, 10f)
            curveTo(12.5f, 9f, 10f, 10.5f, 9.5f, 13f)
            moveTo(4f, 13.5f); lineTo(9.5f, 13f)
        }
    }

    /** Flame — "Giảm mỡ" and the streak. */
    val Flame: ImageVector by lazy {
        hrStrokeIcon("ObFlame") {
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

    /** Heart — "Khỏe mạnh". */
    val Heart: ImageVector by lazy {
        hrStrokeIcon("ObHeart") {
            moveTo(12f, 19.5f)
            curveTo(5f, 15f, 3f, 11.5f, 4.5f, 8f)
            curveTo(6f, 4.5f, 10.5f, 4.5f, 12f, 8f)
            curveTo(13.5f, 4.5f, 18f, 4.5f, 19.5f, 8f)
            curveTo(21f, 11.5f, 19f, 15f, 12f, 19.5f)
            close()
        }
    }

    /** Barbell — "Phòng gym". */
    val Gym: ImageVector by lazy {
        hrStrokeIcon("ObGym") {
            moveTo(3f, 12f); lineTo(21f, 12f)
            moveTo(6f, 8f); lineTo(6f, 16f)
            moveTo(8.5f, 6.5f); lineTo(8.5f, 17.5f)
            moveTo(18f, 8f); lineTo(18f, 16f)
            moveTo(15.5f, 6.5f); lineTo(15.5f, 17.5f)
        }
    }

    /** House — "Tại nhà". */
    val Home: ImageVector by lazy {
        hrStrokeIcon("ObHome") {
            moveTo(4f, 11f); lineTo(12f, 4.5f); lineTo(20f, 11f)
            moveTo(6f, 9.5f); lineTo(6f, 19.5f); lineTo(18f, 19.5f); lineTo(18f, 9.5f)
            moveTo(10f, 19.5f); lineTo(10f, 14f); lineTo(14f, 14f); lineTo(14f, 19.5f)
        }
    }

    val Level1: ImageVector by lazy { bars("ObLevel1", 1) }
    val Level2: ImageVector by lazy { bars("ObLevel2", 2) }
    val Level3: ImageVector by lazy { bars("ObLevel3", 3) }

    /** Bathroom scale — body profile. */
    val Scale: ImageVector by lazy {
        hrStrokeIcon("ObScale") {
            moveTo(5f, 4.5f); lineTo(19f, 4.5f); lineTo(19f, 19.5f); lineTo(5f, 19.5f); close()
            moveTo(8.5f, 10f); curveTo(10f, 7.5f, 14f, 7.5f, 15.5f, 10f)
            moveTo(12f, 10f); lineTo(13.2f, 8.4f)
        }
    }

    /** Three ascending bars, the first [filled] of them drawn tall — experience level. */
    private fun bars(name: String, filled: Int): ImageVector = hrStrokeIcon(name, strokeWidth = 2.4f) {
        val xs = listOf(6f, 12f, 18f)
        val tops = listOf(15f, 11f, 6f)
        xs.forEachIndexed { index, x ->
            moveTo(x, 19f)
            lineTo(x, if (index < filled) tops[index] else 18.2f)
        }
    }
}
