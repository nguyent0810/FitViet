package com.fitviet.app.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import com.fitviet.app.domain.FoodGroup
import com.fitviet.app.domain.MuscleGroup

/** Stroke weight of every FitViet line icon, in viewport units (= dp at the 24dp default size). */
const val FV_ICON_STROKE = 1.75f

/** Alpha of the duotone "tone" layer that fills a selected icon (bottom-nav selected tabs). */
const val FV_ICON_TONE_ALPHA = 0.3f

/**
 * Builds one FitViet icon. The grid every icon follows:
 * - 24×24 viewport, live area 2..22 (2dp safe padding); a circle sits on the 3..21 keyline, a square
 *   on 4..20.
 * - One stroke weight ([FV_ICON_STROKE]), round caps and joins, rectangle corners rounded 1.5–2.5.
 * - Three layer kinds: [FvIconBuilder.stroke] (the line drawing), [FvIconBuilder.tone] (a translucent
 *   fill under the lines, for the duotone "selected" variants) and [FvIconBuilder.solid] (small solid
 *   details such as dots, and fully filled states).
 *
 * The colour baked in here is a placeholder: icons are always drawn through `Icon(tint = …)`, whose
 * SrcIn tint keeps each layer's alpha, so one vector serves idle, selected and accent states.
 *
 * Path data is plain SVG syntax so `docs/brand/render_app_icons.py` can render a preview sheet of
 * this exact file.
 */
private inline fun fvIcon(name: String, block: FvIconBuilder.() -> Unit): ImageVector {
    val builder = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    )
    FvIconBuilder(builder).block()
    return builder.build()
}

private class FvIconBuilder(private val builder: ImageVector.Builder) {
    fun stroke(pathData: String) {
        builder.addPath(
            pathData = addPathNodes(pathData),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = FV_ICON_STROKE,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }

    fun solid(pathData: String, alpha: Float = 1f) {
        builder.addPath(pathData = addPathNodes(pathData), fill = SolidColor(Color.Black), fillAlpha = alpha)
    }

    fun tone(pathData: String) = solid(pathData, FV_ICON_TONE_ALPHA)
}

// Shared outlines reused by several icons.
private const val CALENDAR_BODY = "M6.5 5.5h11A2.5 2.5 0 0 1 20 8v9.5a2.5 2.5 0 0 1-2.5 2.5h-11A2.5 2.5 0 0 1 4 17.5V8a2.5 2.5 0 0 1 2.5-2.5z"
private const val CALENDAR_LINES = "M4 10h16M8.5 3.5v4M15.5 3.5v4"
private const val HOUSE_LINES = "M3.5 10.8L12 4l8.5 6.8M6 9v9.5A1.5 1.5 0 0 0 7.5 20h9a1.5 1.5 0 0 0 1.5-1.5V9M10 20v-4.5a1 1 0 0 1 1-1h2a1 1 0 0 1 1 1V20"
private const val HOUSE_FILL = "M6 9L12 4.2L18 9v9.5a1.5 1.5 0 0 1-1.5 1.5h-9A1.5 1.5 0 0 1 6 18.5z"
private const val BOWL_LINES = "M3.5 12h17M19.5 12a7.5 7.5 0 0 1-15 0M12.5 9.5l6-6M15.2 10.2l5.3-4.7M8.6 9.2c-.9-1.1.9-2.1 0-3.4"
private const val BOWL_FILL = "M4.5 12h15a7.5 7.5 0 0 1-15 0z"
private const val CHART_LINES = "M4 4.5v13A2.5 2.5 0 0 0 6.5 20H20M7.5 15.5l3.5-4 3 2.5 5.5-6.5M16 7.5h3.5V11"
private const val CHART_FILL = "M7.5 15.5l3.5-4 3 2.5 5.5-6.5v10H7.5z"
private const val PLAN_CHECK = "M9 14.8l2.1 2 3.9-4"
private const val STAR = "M12 3.8l2.5 5.2 5.7.6-4.3 3.8 1.2 5.6L12 16.1 6.9 19l1.2-5.6-4.3-3.8 5.7-.6z"
private const val HEART = "M12 20.2l-6.9-6.8a4.6 4.6 0 0 1 0-6.5 4.6 4.6 0 0 1 6.5 0l.4.4.4-.4a4.6 4.6 0 0 1 6.5 0 4.6 4.6 0 0 1 0 6.5z"

/** The app's one icon set. Add new icons here, on the grid described at [fvIcon]. */
object FitVietIcons {

    // ── Bottom navigation: outline when idle, duotone (tone fill + lines) when selected ──────────

    val Home: ImageVector by lazy { fvIcon("FvHome") { stroke(HOUSE_LINES) } }
    val HomeSelected: ImageVector by lazy { fvIcon("FvHomeSelected") { tone(HOUSE_FILL); stroke(HOUSE_LINES) } }

    /** Calendar page with a check — the training plan / programs tab. */
    val Plan: ImageVector by lazy { fvIcon("FvPlan") { stroke(CALENDAR_BODY); stroke(CALENDAR_LINES); stroke(PLAN_CHECK) } }
    val PlanSelected: ImageVector by lazy {
        fvIcon("FvPlanSelected") { tone(CALENDAR_BODY); stroke(CALENDAR_BODY); stroke(CALENDAR_LINES); stroke(PLAN_CHECK) }
    }

    /** A bowl with chopsticks and a wisp of steam — nutrition (a phở bowl rather than a western plate). */
    val Nutrition: ImageVector by lazy { fvIcon("FvNutrition") { stroke(BOWL_LINES) } }
    val NutritionSelected: ImageVector by lazy { fvIcon("FvNutritionSelected") { tone(BOWL_FILL); stroke(BOWL_LINES) } }

    /** Rising line chart on an axis — progress. */
    val Progress: ImageVector by lazy { fvIcon("FvProgress") { stroke(CHART_LINES) } }
    val ProgressSelected: ImageVector by lazy { fvIcon("FvProgressSelected") { tone(CHART_FILL); stroke(CHART_LINES) } }

    // ── Goals, places, levels (onboarding, Home) ──────────────────────────────────────────────────

    /** A flexed arm — strength / muscle gain ("Tăng cơ"). */
    val Muscle: ImageVector by lazy {
        fvIcon("FvMuscle") {
            stroke(
                "M12.3 12.6A4.6 4.6 0 0 1 20.8 15c0 3.4-3.6 5.5-8.3 5.5-3.3 0-6.3-.6-8-1.8-.5-.4-.7-1-.7-1.6" +
                    "C4 11 5.6 3.5 10.6 3.5a2.4 2.4 0 0 1 2.4 2.4 1.9 1.9 0 0 1-1.9 1.9h-.6c-.5 1.8.3 3.6 1.8 4.8z",
            )
            stroke("M8.4 16.4c1.4-1.3 3.4-1.7 5.2-1")
        }
    }

    /** Flame with an inner flame — fat loss ("Giảm mỡ") and the streak. */
    val Flame: ImageVector by lazy {
        fvIcon("FvFlame") {
            stroke("M12 21c-3.9 0-6.5-2.7-6.5-6.3 0-3.8 3-5.8 4.2-10.2 2.7 1.6 4.1 4 3.9 6.6 1.3-.8 2.1-1.9 2.4-3.4 1.7 1.6 2.5 4.1 2.5 7 0 3.6-2.6 6.3-6.5 6.3z")
            stroke("M12 21c-1.5 0-2.6-1.1-2.6-2.6 0-1.6 1.2-2.5 2.6-4.1 1.4 1.6 2.6 2.5 2.6 4.1 0 1.5-1.1 2.6-2.6 2.6z")
        }
    }

    /** Heart with a pulse line — staying healthy ("Khỏe mạnh"), cardio. */
    val Heart: ImageVector by lazy {
        fvIcon("FvHeart") {
            stroke(HEART)
            stroke("M7.6 12h2.1l1.3-2.3 2 4.3 1.3-2h2.1")
        }
    }

    /** Barbell with two plates a side — the gym. */
    val Barbell: ImageVector by lazy {
        fvIcon("FvBarbell") { stroke("M2.5 12h19M6.5 7v10M9.5 8.5v7M17.5 7v10M14.5 8.5v7") }
    }

    /** A house — training at home (the nav [Home] shape, so the two read as the same "home"). */
    val House: ImageVector by lazy { fvIcon("FvHouse") { stroke(HOUSE_LINES) } }

    /** A figure hanging from a pull-up bar between two posts — training on park bars (W1-F). */
    val PullUpBar: ImageVector by lazy {
        fvIcon("FvPullUpBar") {
            stroke("M3 5h18M5 5v15.5M19 5v15.5")
            stroke("M8.5 5l2.3 6h2.4l2.3-6M12 11v4.5M12 15.5l-1.5 4M12 15.5l1.5 4")
            stroke("M13.3 8.2a1.3 1.3 0 1 1-2.6 0 1.3 1.3 0 1 1 2.6 0z")
        }
    }

    val Level1: ImageVector by lazy { levelBars("FvLevel1", 1) }
    val Level2: ImageVector by lazy { levelBars("FvLevel2", 2) }
    val Level3: ImageVector by lazy { levelBars("FvLevel3", 3) }

    /** Signal-strength bars: the first [active] solid, the rest faint. */
    private fun levelBars(name: String, active: Int): ImageVector = fvIcon(name) {
        val bars = listOf(
            "M6.25 13.5h1a1.25 1.25 0 0 1 1.25 1.25v3.5A1.25 1.25 0 0 1 7.25 19.5h-1A1.25 1.25 0 0 1 5 18.25v-3.5a1.25 1.25 0 0 1 1.25-1.25z",
            "M11.5 9.5h1a1.25 1.25 0 0 1 1.25 1.25v7.5a1.25 1.25 0 0 1-1.25 1.25h-1a1.25 1.25 0 0 1-1.25-1.25v-7.5A1.25 1.25 0 0 1 11.5 9.5z",
            "M16.75 4.5h1A1.25 1.25 0 0 1 19 5.75v12.5a1.25 1.25 0 0 1-1.25 1.25h-1a1.25 1.25 0 0 1-1.25-1.25V5.75a1.25 1.25 0 0 1 1.25-1.25z",
        )
        bars.forEachIndexed { index, bar -> solid(bar, if (index < active) 1f else 0.25f) }
    }

    /** Bathroom scale — body weight / body profile. */
    val Scale: ImageVector by lazy {
        fvIcon("FvScale") {
            stroke("M7 4h10a3 3 0 0 1 3 3v10a3 3 0 0 1-3 3H7a3 3 0 0 1-3-3V7a3 3 0 0 1 3-3z")
            stroke("M8.5 10.5a3.5 3.5 0 0 1 7 0zM12 10.5l1.2-1.6")
        }
    }

    /** The [Scale] with a plus under its dial — the "gain weight" goal (W1-F). */
    val ScaleUp: ImageVector by lazy {
        fvIcon("FvScaleUp") {
            stroke("M7 4h10a3 3 0 0 1 3 3v10a3 3 0 0 1-3 3H7a3 3 0 0 1-3-3V7a3 3 0 0 1 3-3z")
            stroke("M8.5 9.5a3.5 3.5 0 0 1 7 0zM12 9.5l1.2-1.6")
            stroke("M12 13v4.5M9.75 15.25h4.5")
        }
    }

    /** Bowl with chopsticks — meals (same drawing as the [Nutrition] tab). */
    val Bowl: ImageVector get() = Nutrition

    // ── Workout ───────────────────────────────────────────────────────────────────────────────────

    /** Play triangle in a circle — start an empty workout. */
    val Play: ImageVector by lazy {
        fvIcon("FvPlay") {
            stroke("M20.5 12a8.5 8.5 0 1 1-17 0 8.5 8.5 0 0 1 17 0z")
            stroke("M10.2 8.7l5.1 3.3-5.1 3.3z")
        }
    }

    /** A weight plate with its centre hole — the plate calculator. */
    val Plate: ImageVector by lazy {
        fvIcon("FvPlate") {
            stroke("M20.5 12a8.5 8.5 0 1 1-17 0 8.5 8.5 0 0 1 17 0z")
            stroke("M14.4 12a2.4 2.4 0 1 1-4.8 0 2.4 2.4 0 0 1 4.8 0z")
            stroke("M7.6 9.2a5.2 5.2 0 0 1 2.2-2.2")
        }
    }

    /** Stopwatch — rest timer. */
    val Timer: ImageVector by lazy {
        fvIcon("FvTimer") {
            stroke("M19 13.5a7 7 0 1 1-14 0 7 7 0 0 1 14 0z")
            stroke("M12 13.5V10M10 3.5h4M12 3.5v3M18.2 6.8l1.3-1.3")
        }
    }

    /** Thermometer — warm-up sets. */
    val WarmUp: ImageVector by lazy {
        fvIcon("FvWarmUp") {
            stroke("M10 14.6V5.5a2 2 0 0 1 4 0v9.1a3.6 3.6 0 1 1-4 0z")
            stroke("M12 11v6M17 6.5h2M17 9.5h2")
        }
    }

    /** Clipboard with lines — a saved workout template. */
    val Template: ImageVector by lazy {
        fvIcon("FvTemplate") {
            stroke("M8.5 5H7.5A2.5 2.5 0 0 0 5 7.5v10A2.5 2.5 0 0 0 7.5 20h9a2.5 2.5 0 0 0 2.5-2.5v-10A2.5 2.5 0 0 0 16.5 5h-1")
            stroke("M10 3.5h4a1 1 0 0 1 1 1v1a1 1 0 0 1-1 1h-4a1 1 0 0 1-1-1v-1a1 1 0 0 1 1-1z")
            stroke("M8.5 11h7M8.5 14.5h7")
        }
    }

    val Trophy: ImageVector by lazy {
        fvIcon("FvTrophy") {
            stroke("M8 4.5h8V10a4 4 0 0 1-8 0z")
            stroke("M16 6.5h2.5a.5.5 0 0 1 .5.5v.5a3.5 3.5 0 0 1-3.2 3.5M8 6.5H5.5a.5.5 0 0 0-.5.5v.5a3.5 3.5 0 0 0 3.2 3.5")
            stroke("M12 14v3.5M8.5 20h7M9.5 17.5h5")
        }
    }

    val Bolt: ImageVector by lazy { fvIcon("FvBolt") { stroke("M13 3L5 13.5h6.5L10.5 21l8.5-11h-6.5z") } }

    /** Chain link — supersets. */
    val Link: ImageVector by lazy {
        fvIcon("FvLink") {
            stroke("M10 14l4-4M8.5 11.5l-2 2a2.83 2.83 0 0 0 4 4l2-2M15.5 12.5l2-2a2.83 2.83 0 0 0-4-4l-2 2")
        }
    }

    val Swap: ImageVector by lazy { fvIcon("FvSwap") { stroke("M4 8h14M14 4l4 4-4 4M20 16H6M10 12l-4 4 4 4") } }
    val Skip: ImageVector by lazy { fvIcon("FvSkip") { stroke("M6 6.5l7.5 5.5L6 17.5zM18 6.5v11") } }
    val Undo: ImageVector by lazy { fvIcon("FvUndo") { stroke("M9 5L4.5 9.5 9 14M4.5 9.5H14a5 5 0 0 1 0 10h-4") } }
    val Repeat: ImageVector by lazy {
        fvIcon("FvRepeat") { stroke("M4 11V9a3 3 0 0 1 3-3h12M16 3l3 3-3 3M20 13v2a3 3 0 0 1-3 3H5M8 21l-3-3 3-3") }
    }

    val Note: ImageVector by lazy {
        fvIcon("FvNote") {
            stroke("M14.5 4h-8A1.5 1.5 0 0 0 5 5.5v13A1.5 1.5 0 0 0 6.5 20h11a1.5 1.5 0 0 0 1.5-1.5v-10z")
            stroke("M14.5 4v3a1.5 1.5 0 0 0 1.5 1.5h3M8.5 12.5h7M8.5 16h4.5")
        }
    }

    // ── Calendar, people, misc ────────────────────────────────────────────────────────────────────

    val Calendar: ImageVector by lazy { fvIcon("FvCalendar") { stroke(CALENDAR_BODY); stroke(CALENDAR_LINES) } }

    /** Calendar with a back arrow — log a past workout. */
    val CalendarPast: ImageVector by lazy {
        fvIcon("FvCalendarPast") { stroke(CALENDAR_BODY); stroke(CALENDAR_LINES); stroke("M15 15H9M11 13l-2 2 2 2") }
    }

    val Bell: ImageVector by lazy { fvIcon("FvBell") { stroke("M18 16.5V11a6 6 0 0 0-12 0v5.5L4.5 18h15zM10 20.5h4") } }

    /** Head and shoulders — avatar placeholder. */
    val Person: ImageVector by lazy {
        fvIcon("FvPerson") { stroke("M15.5 8a3.5 3.5 0 1 1-7 0 3.5 3.5 0 0 1 7 0zM5 19.5c0-3.8 3-6 7-6s7 2.2 7 6") }
    }

    /** Camera — progress photos. */
    val Camera: ImageVector by lazy {
        fvIcon("FvCamera") {
            stroke("M4 9a2 2 0 0 1 2-2h2l1.5-2.2h5L16 7h2a2 2 0 0 1 2 2v8.5a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2z")
            stroke("M15.5 13a3.5 3.5 0 1 1-7 0 3.5 3.5 0 0 1 7 0z")
        }
    }

    /** Speech bubble — community comment counts. */
    val Comment: ImageVector by lazy {
        fvIcon("FvComment") {
            stroke("M5.5 5h13A1.5 1.5 0 0 1 20 6.5v8a1.5 1.5 0 0 1-1.5 1.5H11l-3.5 3.5V16h-2A1.5 1.5 0 0 1 4 14.5v-8A1.5 1.5 0 0 1 5.5 5z")
        }
    }

    val Star: ImageVector by lazy { fvIcon("FvStar") { stroke(STAR) } }
    val StarFilled: ImageVector by lazy { fvIcon("FvStarFilled") { solid(STAR); stroke(STAR) } }

    val Bookmark: ImageVector by lazy { fvIcon("FvBookmark") { stroke("M7 4h10a1 1 0 0 1 1 1v15l-6-4.5L6 20V5a1 1 0 0 1 1-1z") } }

    // ── Actions and controls ──────────────────────────────────────────────────────────────────────

    val Plus: ImageVector by lazy { fvIcon("FvPlus") { stroke("M12 5v14M5 12h14") } }
    val Minus: ImageVector by lazy { fvIcon("FvMinus") { stroke("M5 12h14") } }
    val Check: ImageVector by lazy { fvIcon("FvCheck") { stroke("M5 12.5l4.5 4.5L19 7.5") } }
    val Close: ImageVector by lazy { fvIcon("FvClose") { stroke("M6.5 6.5l11 11M17.5 6.5l-11 11") } }
    val ChevronLeft: ImageVector by lazy { fvIcon("FvChevronLeft") { stroke("M14.5 6l-6 6 6 6") } }
    val ChevronRight: ImageVector by lazy { fvIcon("FvChevronRight") { stroke("M9.5 6l6 6-6 6") } }
    val ChevronDown: ImageVector by lazy { fvIcon("FvChevronDown") { stroke("M6 9.5l6 6 6-6") } }
    val ChevronUp: ImageVector by lazy { fvIcon("FvChevronUp") { stroke("M6 14.5l6-6 6 6") } }
    val ArrowUp: ImageVector by lazy { fvIcon("FvArrowUp") { stroke("M12 19.5V5M6 11l6-6 6 6") } }
    val ArrowDown: ImageVector by lazy { fvIcon("FvArrowDown") { stroke("M12 4.5V19M6 13l6 6 6-6") } }

    // ── Week streak (W1-C) ────────────────────────────────────────────────────────────────────────

    /** Shield with a tick — a buffer week ("tuần dự phòng"). */
    val Shield: ImageVector by lazy {
        fvIcon("FvShield") { stroke("M12 3.5l7 2.5v5.5c0 4.3-3 7.5-7 9-4-1.5-7-4.7-7-9V6zM9 12l2.2 2.2 4-4.2") }
    }

    /** Two bars — "Tạm nghỉ" (pause). */
    val Pause: ImageVector by lazy { fvIcon("FvPause") { stroke("M9 6v12M15 6v12") } }

    /** Four-point spark — the coach card. */
    val Spark: ImageVector by lazy {
        fvIcon("FvSpark") { stroke("M12 3.5c.6 4.7 3.8 7.9 8.5 8.5-4.7.6-7.9 3.8-8.5 8.5-.6-4.7-3.8-7.9-8.5-8.5 4.7-.6 7.9-3.8 8.5-8.5z") }
    }

    val Search: ImageVector by lazy { fvIcon("FvSearch") { stroke("M17 10.5a6.5 6.5 0 1 1-13 0 6.5 6.5 0 0 1 13 0zM15.4 15.4L20 20") } }
    val Filter: ImageVector by lazy { fvIcon("FvFilter") { stroke("M4 7h16M7 12h10M10 17h4") } }
    val Sort: ImageVector by lazy { fvIcon("FvSort") { stroke("M8 5v14M5 16l3 3 3-3M16 19V5M13 8l3-3 3 3") } }

    /** Vertical ellipsis — overflow menus. */
    val More: ImageVector by lazy {
        fvIcon("FvMore") {
            solid("M10.3 5.5a1.7 1.7 0 1 0 3.4 0 1.7 1.7 0 1 0-3.4 0z")
            solid("M10.3 12a1.7 1.7 0 1 0 3.4 0 1.7 1.7 0 1 0-3.4 0z")
            solid("M10.3 18.5a1.7 1.7 0 1 0 3.4 0 1.7 1.7 0 1 0-3.4 0z")
        }
    }

    /** Bulleted list — the exercise list. */
    val List: ImageVector by lazy {
        fvIcon("FvList") {
            stroke("M9.5 6H20M9.5 12H20M9.5 18H20")
            solid("M3.6 6a1.3 1.3 0 1 0 2.6 0 1.3 1.3 0 1 0-2.6 0z")
            solid("M3.6 12a1.3 1.3 0 1 0 2.6 0 1.3 1.3 0 1 0-2.6 0z")
            solid("M3.6 18a1.3 1.3 0 1 0 2.6 0 1.3 1.3 0 1 0-2.6 0z")
        }
    }

    val Trash: ImageVector by lazy {
        fvIcon("FvTrash") {
            stroke("M4 7h16M9 7V5.5A1.5 1.5 0 0 1 10.5 4h3A1.5 1.5 0 0 1 15 5.5V7")
            stroke("M6 7l.9 11.6A1.5 1.5 0 0 0 8.4 20h7.2a1.5 1.5 0 0 0 1.5-1.4L18 7M10 11v5M14 11v5")
        }
    }

    val Pencil: ImageVector by lazy {
        fvIcon("FvPencil") {
            stroke("M4 20l.9-4.1L15.6 5.2a1.8 1.8 0 0 1 2.5 0l.7.7a1.8 1.8 0 0 1 0 2.5L8.1 19.1zM13.5 7.3l3.2 3.2")
        }
    }

    // ── Feedback and states ───────────────────────────────────────────────────────────────────────

    /** Warning triangle — error states and error messages. */
    val Alert: ImageVector by lazy {
        fvIcon("FvAlert") {
            stroke("M10.3 5a2 2 0 0 1 3.4 0l7 12a2 2 0 0 1-1.7 3H5a2 2 0 0 1-1.7-3z")
            stroke("M12 9.8v3.7")
            solid("M11 16.6a1 1 0 1 0 2 0 1 1 0 1 0-2 0z")
        }
    }

    /** "!" in a circle — safety notes. */
    val AlertCircle: ImageVector by lazy {
        fvIcon("FvAlertCircle") {
            stroke("M20.5 12a8.5 8.5 0 1 1-17 0 8.5 8.5 0 0 1 17 0zM12 7.8v4.9")
            solid("M11 15.9a1 1 0 1 0 2 0 1 1 0 1 0-2 0z")
        }
    }

    /** An open tray — generic empty states. */
    val Tray: ImageVector by lazy {
        fvIcon("FvTray") {
            stroke("M4 13l2.6-6.4A1.8 1.8 0 0 1 8.3 5.5h7.4a1.8 1.8 0 0 1 1.7 1.1L20 13v4.5a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2z")
            stroke("M4 13h4.5l1 2h5l1-2H20")
        }
    }

    // ── Food groups (food library tiles, r2-browse-groups) ──────────────────────────────────────

    /** A pictogram per food group; unknown or future groups get the bowl. */
    fun forFoodGroup(group: FoodGroup?): ImageVector = when (group) {
        FoodGroup.RICE -> FoodRice
        FoodGroup.NOODLES -> Nutrition
        FoodGroup.SOUPS -> FoodPot
        FoodGroup.MAINS -> FoodCloche
        FoodGroup.VEG_DISHES -> FoodWok
        FoodGroup.ROLLS -> FoodRolls
        FoodGroup.STICKY_RICE -> FoodPorridge
        FoodGroup.BREAD -> FoodBaguette
        FoodGroup.SNACKS -> FoodSkewer
        FoodGroup.DESSERTS -> FoodChe
        FoodGroup.DRINKS -> FoodDrink
        FoodGroup.MEAT -> FoodMeat
        FoodGroup.SEAFOOD -> FoodFish
        FoodGroup.EGGS -> FoodEgg
        FoodGroup.DAIRY -> FoodMilk
        FoodGroup.LEGUMES -> FoodBeans
        FoodGroup.VEGETABLES -> FoodCarrot
        FoodGroup.FRUIT -> FoodFruit
        FoodGroup.STAPLES -> FoodGrain
        FoodGroup.NUTS -> FoodPeanut
        FoodGroup.OILS -> FoodOil
        FoodGroup.SEASONINGS -> FoodChili
        FoodGroup.MINE -> Bookmark
        null -> Nutrition
    }

    /** Rice bowl with a mound of rice (Cơm). */
    val FoodRice: ImageVector by lazy {
        fvIcon("FvFoodRice") {
            stroke("M3.5 12.5h17M19.5 12.5a7.5 7.5 0 0 1-15 0")
            stroke("M6.2 12.5a5.8 4.8 0 0 1 11.6 0")
            stroke("M10.2 9.4l.8-.5M13.2 8.9l.9.3M11.6 11l.8-.2")
        }
    }

    /** Pot with handles and steam (Canh, súp & lẩu). */
    val FoodPot: ImageVector by lazy {
        fvIcon("FvFoodPot") {
            stroke("M5 10.5h14v5.5a4 4 0 0 1-4 4H9a4 4 0 0 1-4-4z")
            stroke("M5 12.5H3M19 12.5h2M4 10.5h16")
            stroke("M9.5 7.5c-.9-1.1.9-2.1 0-3.4M14.5 7.5c-.9-1.1.9-2.1 0-3.4")
        }
    }

    /** Covered serving dish (Món mặn). */
    val FoodCloche: ImageVector by lazy {
        fvIcon("FvFoodCloche") {
            stroke("M3.5 16.5h17M5.5 16.5a6.5 6.5 0 0 1 13 0M12 10V8.5M10.5 8.5h3M6 19.5h12")
        }
    }

    /** Wok with a leaf (Rau xào & luộc). */
    val FoodWok: ImageVector by lazy {
        fvIcon("FvFoodWok") {
            stroke("M3 12h13.5c0 3.6-2.9 6.5-6.5 6.5H9.5C6 18.5 3 15.6 3 12zM16.5 12.5l4.5-2")
            stroke("M7.5 9c0-2.8 2.2-5 5.5-5 0 2.8-2.2 5-5.5 5zM7.5 9l3.2-2.7")
        }
    }

    /** Two fresh spring rolls (Cuốn & gỏi). */
    val FoodRolls: ImageVector by lazy {
        fvIcon("FvFoodRolls") {
            stroke("M3.8 12.7l6.4-6.4a2.4 2.4 0 0 1 3.4 3.4l-6.4 6.4a2.4 2.4 0 0 1-3.4-3.4z")
            stroke("M8.6 17.5l6.4-6.4a2.4 2.4 0 0 1 3.4 3.4l-6.4 6.4a2.4 2.4 0 0 1-3.4-3.4z")
            stroke("M6.6 11.6l1.8 1.8M9.4 8.8l1.8 1.8M11.4 16.4l1.8 1.8M14.2 13.6l1.8 1.8")
        }
    }

    /** Bowl with a spoon (Xôi & cháo). */
    val FoodPorridge: ImageVector by lazy {
        fvIcon("FvFoodPorridge") {
            stroke("M3.5 12.5h17M19.5 12.5a7.5 7.5 0 0 1-15 0")
            stroke("M12.5 12.5l4.6-6.4")
            stroke("M20.1 4.6c-.5 1.1-1.8 1.9-2.6 1.5-.8-.4-.8-1.9-.2-3 .6-1.1 1.8-1.7 2.5-1.3.7.4.8 1.7.3 2.8z")
        }
    }

    /** Baguette with score marks (Bánh mì & bánh). */
    val FoodBaguette: ImageVector by lazy {
        fvIcon("FvFoodBaguette") {
            stroke("M4.6 19.4c-1.5-1.5-.6-4.8 2.6-8l3.6-3.6c3.2-3.2 6.5-4.1 8-2.6s.6 4.8-2.6 8l-3.6 3.6c-3.2 3.2-6.5 4.1-8 2.6z")
            stroke("M8.6 13l2.2 1.4M11.6 10l2.2 1.4M14.6 7l2 1.3")
        }
    }

    /** Street-food skewer (Ăn vặt). */
    val FoodSkewer: ImageVector by lazy {
        fvIcon("FvFoodSkewer") {
            stroke("M3.5 20.5l2.2-2.2M9.5 14.5l1-1M14.5 9.5l1-1M18.3 5.7l2.2-2.2")
            stroke("M10.2 16.3a2.5 2.5 0 1 1-5 0 2.5 2.5 0 0 1 5 0z")
            stroke("M15 11.5a2.5 2.5 0 1 1-5 0 2.5 2.5 0 0 1 5 0z")
            stroke("M19.8 6.7a2.5 2.5 0 1 1-5 0 2.5 2.5 0 0 1 5 0z")
        }
    }

    /** Layered chè in a tall glass with a spoon (Chè & tráng miệng). */
    val FoodChe: ImageVector by lazy {
        fvIcon("FvFoodChe") {
            stroke("M6.5 6.5h11l-1.4 12.6a1.6 1.6 0 0 1-1.6 1.4h-5a1.6 1.6 0 0 1-1.6-1.4z")
            stroke("M7.3 11.5h9.4M7.9 16h8.2")
            stroke("M14 6.5l1.6-4")
        }
    }

    /** Cup with lid and straw (Đồ uống). */
    val FoodDrink: ImageVector by lazy {
        fvIcon("FvFoodDrink") {
            stroke("M7 9.5h10l-1.2 9.6a1.6 1.6 0 0 1-1.6 1.4H9.8a1.6 1.6 0 0 1-1.6-1.4z")
            stroke("M5.5 9.5h13M7 9.5c0-1.7 2.2-3 5-3s5 1.3 5 3")
            stroke("M12.5 6.5l1.2-4h3")
        }
    }

    /** Drumstick (Thịt). */
    val FoodMeat: ImageVector by lazy {
        fvIcon("FvFoodMeat") {
            stroke("M10.4 13.6c-1.6-2.4-1.3-5.8 1-7.9 2.4-2.3 6.1-2.3 8 0 2 2.2 1.6 5.8-.8 7.9-2.1 1.9-5.1 2.2-7.2.8z")
            stroke("M10.4 13.6l-3.1 3.1")
            stroke("M7.3 16.7a1.7 1.7 0 1 0-2.1 2.1 1.7 1.7 0 1 0 2.1-2.1z")
        }
    }

    /** Fish (Cá & hải sản). */
    val FoodFish: ImageVector by lazy {
        fvIcon("FvFoodFish") {
            stroke("M6.5 12c2-3 4.4-4.5 7.3-4.5 2.9 0 5.2 1.6 6.7 4.5-1.5 2.9-3.8 4.5-6.7 4.5-2.9 0-5.3-1.5-7.3-4.5z")
            stroke("M6.5 12L3 8.8v6.4z")
            solid("M17.6 11.2a.9.9 0 1 1-1.8 0 .9.9 0 0 1 1.8 0z")
        }
    }

    /** Egg (Trứng). */
    val FoodEgg: ImageVector by lazy {
        fvIcon("FvFoodEgg") {
            stroke("M12 3.5c3.4 0 6.2 5.2 6.2 9.6a6.2 6.2 0 0 1-12.4 0C5.8 8.7 8.6 3.5 12 3.5z")
            stroke("M9.1 13.6a3 3 0 0 0 2.2 2.9")
        }
    }

    /** Milk carton (Sữa). */
    val FoodMilk: ImageVector by lazy {
        fvIcon("FvFoodMilk") {
            stroke("M9.5 3.5h5M9.5 3.5v2.3L7.5 9.5v9.5A1.5 1.5 0 0 0 9 20.5h6a1.5 1.5 0 0 0 1.5-1.5V9.5l-2-3.7V3.5")
            stroke("M7.5 9.5h9M10 13.5h4")
        }
    }

    /** Bean pod (Đậu & đạm thực vật). */
    val FoodBeans: ImageVector by lazy {
        fvIcon("FvFoodBeans") {
            stroke("M4.8 19.2c-1.6-1.6-1-6 2.8-9.8 3.8-3.8 8.6-5.4 10.8-4.6 1 2.2-.8 7-4.6 10.8-3.8 3.8-7.4 5.2-9 3.6z")
            stroke("M9.9 15.4a1.4 1.4 0 1 1-2.8 0 1.4 1.4 0 0 1 2.8 0zM13.4 12a1.4 1.4 0 1 1-2.8 0 1.4 1.4 0 0 1 2.8 0zM16.8 8.6a1.4 1.4 0 1 1-2.8 0 1.4 1.4 0 0 1 2.8 0z")
        }
    }

    /** Carrot (Rau củ). */
    val FoodCarrot: ImageVector by lazy {
        fvIcon("FvFoodCarrot") {
            stroke("M15.4 8.6c-1.7-1.7-4.4-1.5-5.8.4l-5.5 9.3c-.5.9.5 1.9 1.4 1.4l9.3-5.5c1.9-1.4 2.1-4.1.6-5.6z")
            stroke("M15.4 8.6l4.1-4.1M15.8 5.2c.6-1.3 1.8-1.9 1.8-1.9M18.8 8.2c1.3-.6 1.9-1.8 1.9-1.8")
            stroke("M8.6 12.6l1.6 1.4M6.8 15.6l1.3 1.1")
        }
    }

    /** Apple with a leaf (Trái cây). */
    val FoodFruit: ImageVector by lazy {
        fvIcon("FvFoodFruit") {
            stroke("M12 8c-1.6-1.1-4.6-1.4-6.1.7-1.9 2.7-.9 7.3 1.4 10 1.3 1.5 2.7 2.1 4.7 1.3 2 .8 3.4.2 4.7-1.3 2.3-2.7 3.3-7.3 1.4-10C16.6 6.6 13.6 6.9 12 8z")
            stroke("M12 8c0-1.9.6-3.3 2-4.5")
            stroke("M13.4 5.6c1.1-1.3 2.8-1.7 4.1-1.3-.4 1.5-2 2.4-4.1 1.3z")
        }
    }

    /** Rice stalk (Tinh bột). */
    val FoodGrain: ImageVector by lazy {
        fvIcon("FvFoodGrain") {
            stroke("M12 21V7")
            stroke("M12 8.8c-2-.3-3.3-1.8-3.3-3.8 2 .3 3.3 1.8 3.3 3.8zM12 8.8c2-.3 3.3-1.8 3.3-3.8-2 .3-3.3 1.8-3.3 3.8z")
            stroke("M12 13c-2-.3-3.3-1.8-3.3-3.8 2 .3 3.3 1.8 3.3 3.8zM12 13c2-.3 3.3-1.8 3.3-3.8-2 .3-3.3 1.8-3.3 3.8z")
            stroke("M12 17.2c-2-.3-3.3-1.8-3.3-3.8 2 .3 3.3 1.8 3.3 3.8zM12 17.2c2-.3 3.3-1.8 3.3-3.8-2 .3-3.3 1.8-3.3 3.8z")
        }
    }

    /** Peanut (Hạt & quả hạch). */
    val FoodPeanut: ImageVector by lazy {
        fvIcon("FvFoodPeanut") {
            stroke("M12 3.5a4 4 0 0 1 4 4c0 1.5-1 2.5-1 4.5s1 3 1 4.5a4 4 0 0 1-8 0c0-1.5 1-2.5 1-4.5s-1-3-1-4.5a4 4 0 0 1 4-4z")
            stroke("M10.6 7h.01M13.4 8.6h.01M10.6 15.4h.01M13.4 17h.01")
        }
    }

    /** Oil bottle with a drop (Dầu & mỡ). */
    val FoodOil: ImageVector by lazy {
        fvIcon("FvFoodOil") {
            stroke("M10 3.5h4M10.5 3.5v3L8 9.5V19a1.5 1.5 0 0 0 1.5 1.5h5A1.5 1.5 0 0 0 16 19V9.5l-2.5-3v-3")
            stroke("M12 11.8c1 1.2 1.8 2.1 1.8 3a1.8 1.8 0 0 1-3.6 0c0-.9.8-1.8 1.8-3z")
        }
    }

    /** Chili (Gia vị). */
    val FoodChili: ImageVector by lazy {
        fvIcon("FvFoodChili") {
            stroke("M16.6 9.2c.6 5.6-4.4 10.6-11.1 11.3 3.6-2.1 5.8-5.6 6.4-10.4.9-1.7 3.6-2.3 4.7-.9z")
            stroke("M14.4 8.4c0-2.1 1-3.6 3-4.6M16.6 9.2c1-.5 2.1-.4 2.9.3")
        }
    }

    // ── Muscle groups (exercise placeholders) ─────────────────────────────────────────────────────

    /** A pictogram per muscle group, for exercise placeholders. */
    fun forMuscleGroup(group: MuscleGroup?): ImageVector = when (group) {
        MuscleGroup.CHEST -> Chest
        MuscleGroup.BACK -> Back
        MuscleGroup.LEGS -> Legs
        MuscleGroup.GLUTEUS -> Glutes
        MuscleGroup.DELTOIDS -> Shoulders
        MuscleGroup.BICEPS, MuscleGroup.TRICEPS, MuscleGroup.FOREARM -> Muscle
        MuscleGroup.ABS -> Abs
        MuscleGroup.CARDIO -> Heart
        MuscleGroup.STRETCHING -> Stretch
        MuscleGroup.FUNCTIONAL, null -> Kettlebell
    }

    private val Chest: ImageVector by lazy {
        fvIcon("FvChest") {
            stroke("M4 7.5c2.8-2 5.8-2 8-.3 2.2-1.7 5.2-1.7 8 .3M4 7.5c0 4.8 2.2 7.6 7.2 6.6L12 7.2M20 7.5c0 4.8-2.2 7.6-7.2 6.6L12 7.2M8 18h8")
        }
    }

    private val Back: ImageVector by lazy {
        fvIcon("FvBack") { stroke("M5 5h14a1 1 0 0 1 .9 1.4L14.6 19h-5.2L4.1 6.4A1 1 0 0 1 5 5zM12 5v14") }
    }

    private val Legs: ImageVector by lazy {
        fvIcon("FvLegs") { stroke("M7 3.5L6 12l2 8.5M11 3.5V12l-1 8.5M13 3.5V12l1 8.5M17 3.5l1 8.5-2 8.5") }
    }

    private val Glutes: ImageVector by lazy {
        fvIcon("FvGlutes") { stroke("M12 6C8 4 4 7 4.5 12S10 18 12 14M12 6c4-2 8 1 7.5 6S14 18 12 14M12 6v8") }
    }

    private val Shoulders: ImageVector by lazy {
        fvIcon("FvShoulders") {
            stroke("M14.3 5.5a2.3 2.3 0 1 1-4.6 0 2.3 2.3 0 0 1 4.6 0zM3.5 16c0-5 2.5-6.5 5.5-6M20.5 16c0-5-2.5-6.5-5.5-6M9 10h6M9 10v10M15 10v10")
        }
    }

    private val Abs: ImageVector by lazy {
        fvIcon("FvAbs") {
            stroke("M9 4h6a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H9a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2zM12 4v16M7 9.5h10M7 14.5h10")
        }
    }

    private val Stretch: ImageVector by lazy {
        fvIcon("FvStretch") {
            stroke("M16.8 4.5a1.8 1.8 0 1 1-3.6 0 1.8 1.8 0 0 1 3.6 0zM5 7.5l8 3 6-2M13 10.5l-1 4.5-5 5.5M12 15l5 5.5")
        }
    }

    private val Kettlebell: ImageVector by lazy {
        fvIcon("FvKettlebell") { stroke("M8.6 10.4L7.9 7.3A2 2 0 0 1 9.9 4.9h4.2a2 2 0 0 1 2 2.4l-.7 3.1M7.2 19.5a6.2 6.2 0 1 1 9.6 0z") }
    }
}
