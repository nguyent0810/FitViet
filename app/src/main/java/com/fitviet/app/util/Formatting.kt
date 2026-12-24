package com.fitviet.app.util

import java.text.NumberFormat
import java.util.Locale

private val viLocale = Locale.forLanguageTag("vi-VN")
private val integerFormatter: NumberFormat = NumberFormat.getIntegerInstance(viLocale)
private val oneDecimalFormatter: NumberFormat = NumberFormat.getNumberInstance(viLocale).apply {
    minimumFractionDigits = 1
    maximumFractionDigits = 1
}

/** Matches the prototype's `n.toLocaleString('vi-VN')` — e.g. 4120 -> "4.120". */
fun formatVi(value: Int): String = integerFormatter.format(value)

fun formatVi(value: Double): String = integerFormatter.format(Math.round(value))

/** One-decimal vi-VN display — e.g. 72.0 -> "72,0" — matches the prototype's measurement tiles. */
fun formatOneDecimalVi(value: Double): String = oneDecimalFormatter.format(value)

/** Parses free-typed numeric input, accepting either "72.5" or the vi-VN "72,5". */
fun parseDecimalInput(input: String): Double? = input.replace(',', '.').toDoubleOrNull()

/** Compact "12,4k" style used for large stat-tile numbers; falls back to the plain integer under 1000. */
fun formatCompactKg(value: Double): String {
    if (value < 1000) return formatVi(value)
    val thousands = value / 1000.0
    return String.format(viLocale, "%.1fk", thousands)
}

/** m:ss countdown/elapsed display, e.g. 75 -> "1:15". */
fun formatMinutesSeconds(totalSeconds: Int): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}

/** Drops a trailing ".0" so integer-valued weights read as "40" not "40.0", matching the prototype.
 * Fractions keep one decimal: rounding them to whole numbers showed a 42.5 kg set as "43 kg" and a
 * +0.5 cm change as "+1 cm". */
fun formatWeight(kg: Double): String = formatOneDecimal(kg)

/**
 * One-decimal formatting for values that don't tend to land on round numbers — e.g. unit-converted
 * kg->lb / cm->in (see [com.fitviet.app.util.formatWeightUnit]/[formatLengthUnit]). Drops
 * the decimal when it rounds to a whole number.
 */
fun formatOneDecimal(value: Double): String {
    val rounded = Math.round(value * 10) / 10.0
    return if (rounded == rounded.toLong().toDouble()) rounded.toLong().toString() else String.format(viLocale, "%.1f", rounded)
}
