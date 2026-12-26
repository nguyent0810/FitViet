package com.fitviet.app.ui.recap

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.fitviet.app.R
import com.fitviet.app.domain.recap.DayPart
import com.fitviet.app.domain.recap.ExerciseInfo
import com.fitviet.app.domain.recap.RecapKind
import com.fitviet.app.domain.recap.RecapPeriod
import com.fitviet.app.domain.recap.RecapPersona
import com.fitviet.app.domain.recap.VolumeComparison
import com.fitviet.app.domain.recap.VolumeThing
import com.fitviet.app.util.labelRes
import java.util.Locale

/** "Tháng 11 2026" / "Năm 2026" / "Tuần 21/12 – 27/12". */
@Composable
@ReadOnlyComposable
internal fun periodLabel(period: RecapPeriod): String = when (period.kind) {
    RecapKind.MONTH -> stringResource(R.string.w2c_period_month, stringResource(period.start.month.labelRes()), period.start.year)
    RecapKind.YEAR -> stringResource(R.string.w2c_period_year, period.start.year)
    RecapKind.WEEK -> stringResource(R.string.w2c_period_week, shortDate(period.start), shortDate(period.end))
}

/** "Tháng 11 của bạn" / "Năm 2026 của bạn". */
@Composable
@ReadOnlyComposable
internal fun coverTitle(period: RecapPeriod): String = when (period.kind) {
    RecapKind.MONTH -> stringResource(R.string.w2c_cover_month, stringResource(period.start.month.labelRes()))
    RecapKind.YEAR -> stringResource(R.string.w2c_cover_year, period.start.year)
    RecapKind.WEEK -> stringResource(R.string.w2c_cover_week)
}

internal fun shortDate(date: java.time.LocalDate): String = "${date.dayOfMonth}/${date.monthValue}"

@StringRes
internal fun DayPart.labelRes(): Int = when (this) {
    DayPart.DAWN -> R.string.w2c_day_part_dawn
    DayPart.MORNING -> R.string.w2c_day_part_morning
    DayPart.NOON -> R.string.w2c_day_part_noon
    DayPart.AFTERNOON -> R.string.w2c_day_part_afternoon
    DayPart.EVENING -> R.string.w2c_day_part_evening
    DayPart.NIGHT -> R.string.w2c_day_part_night
}

@StringRes
internal fun RecapPersona.titleRes(): Int = when (this) {
    RecapPersona.DAWN_WARRIOR -> R.string.w2c_persona_dawn_title
    RecapPersona.NIGHT_OWL -> R.string.w2c_persona_night_title
    RecapPersona.RECORD_HUNTER -> R.string.w2c_persona_records_title
    RecapPersona.ROCK_STEADY -> R.string.w2c_persona_steady_title
    RecapPersona.LEG_DAY -> R.string.w2c_persona_legs_title
    RecapPersona.UPPER_ARCHITECT -> R.string.w2c_persona_upper_title
    RecapPersona.BODYWEIGHT_ARTIST -> R.string.w2c_persona_bodyweight_title
    RecapPersona.BALANCED -> R.string.w2c_persona_balanced_title
    RecapPersona.WARMING_UP -> R.string.w2c_persona_warming_title
}

@Composable
@ReadOnlyComposable
internal fun personaBody(persona: RecapPersona, prCount: Int): String = when (persona) {
    RecapPersona.DAWN_WARRIOR -> stringResource(R.string.w2c_persona_dawn_body)
    RecapPersona.NIGHT_OWL -> stringResource(R.string.w2c_persona_night_body)
    RecapPersona.RECORD_HUNTER -> stringResource(R.string.w2c_persona_records_body, prCount)
    RecapPersona.ROCK_STEADY -> stringResource(R.string.w2c_persona_steady_body)
    RecapPersona.LEG_DAY -> stringResource(R.string.w2c_persona_legs_body)
    RecapPersona.UPPER_ARCHITECT -> stringResource(R.string.w2c_persona_upper_body)
    RecapPersona.BODYWEIGHT_ARTIST -> stringResource(R.string.w2c_persona_bodyweight_body)
    RecapPersona.BALANCED -> stringResource(R.string.w2c_persona_balanced_body)
    RecapPersona.WARMING_UP -> stringResource(R.string.w2c_persona_warming_body)
}

@PluralsRes
private fun VolumeThing.pluralRes(): Int = when (this) {
    VolumeThing.SCOOTER -> R.plurals.w2c_thing_scooter
    VolumeThing.ELEPHANT -> R.plurals.w2c_thing_elephant
    VolumeThing.BUS -> R.plurals.w2c_thing_bus
    VolumeThing.RAIL_CAR -> R.plurals.w2c_thing_rail_car
    VolumeThing.BLUE_WHALE -> R.plurals.w2c_thing_blue_whale
    VolumeThing.JUMBO_JET -> R.plurals.w2c_thing_jumbo_jet
}

/** "4 con voi" / "4 elephants". */
@Composable
internal fun comparisonText(comparison: VolumeComparison): String =
    pluralStringResource(comparison.thing.pluralRes(), comparison.count, comparison.count)

@Composable
@ReadOnlyComposable
internal fun isEnglishUi(): Boolean = (LocalConfiguration.current.locales[0] ?: Locale.ROOT).language == "en"

/** The exercise's name in the app language (Vietnamese names are the app's own, English is the library's). */
@Composable
@ReadOnlyComposable
internal fun exerciseName(info: ExerciseInfo?): String {
    if (info == null) return ""
    return if (isEnglishUi() && info.nameEn.isNotBlank()) info.nameEn else info.nameVi
}

/** Numbers in the app language's style ("492.135" in Vietnamese, "492,135" in English), up to
 * [maxFractionDigits] decimals and no trailing zeros. */
internal fun formatNumber(value: Double, locale: Locale, maxFractionDigits: Int = 0): String =
    java.text.NumberFormat.getNumberInstance(locale).apply {
        maximumFractionDigits = maxFractionDigits
        minimumFractionDigits = 0
    }.format(value)

@Composable
@ReadOnlyComposable
internal fun uiLocale(): Locale = LocalConfiguration.current.locales[0] ?: Locale.ROOT
