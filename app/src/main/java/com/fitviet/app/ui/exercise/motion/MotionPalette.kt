package com.fitviet.app.ui.exercise.motion

/**
 * Colours for one theme, as ARGB ints so the Compose renderer and the JVM contact-sheet renderer
 * share them exactly. Built from the app palette's paper and accent tokens by [MotionPalette.of].
 */
class MotionPalette(val background: Int, private val inks: IntArray) {

    /** [ink]'s colour lightened (shade > 0, towards white) or darkened (shade < 0, towards black). */
    fun color(ink: Ink, shade: Float = 0f): Int = shadeArgb(inks[ink.ordinal], shade)

    companion object {
        /**
         * @param paper the card colour behind the figure (HrColors.IllustrationPaper)
         * @param accentFill the brand lime used for primary muscles (HrColors.AccentFill)
         */
        fun of(isLight: Boolean, paper: Int, accentFill: Int): MotionPalette {
            val inks = IntArray(Ink.entries.size)
            fun set(ink: Ink, argb: Long) { inks[ink.ordinal] = argb.toInt() }
            if (isLight) {
                set(Ink.BODY, 0xFFB9BFB0)
                set(Ink.BODY_FAR, 0xFF959C8C)
                set(Ink.HAIR, 0xFF3D4434)
                set(Ink.SHOE, 0xFF353B2D)
                set(Ink.OUTLINE, 0xFF2A3021)
                set(Ink.METAL, 0xFF8E968A)
                set(Ink.PLATE, 0xFF2F352A)
                set(Ink.PAD, 0xFF41483A)
                set(Ink.FRAME, 0xFF6C7464)
                set(Ink.CABLE, 0xFF4C5345)
                set(Ink.SHADOW, 0xFF1B2110)
                set(Ink.HIGHLIGHT, 0xFFFFFFFF)
            } else {
                set(Ink.BODY, 0xFFC3CAB9)
                set(Ink.BODY_FAR, 0xFF8A9281)
                set(Ink.HAIR, 0xFF3A4131)
                set(Ink.SHOE, 0xFF5D6654)
                set(Ink.OUTLINE, 0xFF0E1209)
                set(Ink.METAL, 0xFFA3AC99)
                set(Ink.PLATE, 0xFF3B4234)
                set(Ink.PAD, 0xFF353C2E)
                set(Ink.FRAME, 0xFF5E6756)
                set(Ink.CABLE, 0xFFB9C1AE)
                set(Ink.SHADOW, 0xFF000000)
                set(Ink.HIGHLIGHT, 0xFFFFFFFF)
            }
            inks[Ink.MUSCLE_PRIMARY.ordinal] = accentFill
            // Secondary muscles: the lime blended halfway into the body tone, then drawn translucent.
            inks[Ink.MUSCLE_SECONDARY.ordinal] = mixArgb(accentFill, inks[Ink.BODY.ordinal], 0.35f)
            return MotionPalette(paper, inks)
        }

        fun mixArgb(a: Int, b: Int, t: Float): Int {
            fun ch(c: Int, s: Int) = (c shr s) and 0xFF
            fun m(s: Int) = (ch(a, s) + (ch(b, s) - ch(a, s)) * t).toInt().coerceIn(0, 255)
            return (0xFF shl 24) or (m(16) shl 16) or (m(8) shl 8) or m(0)
        }

        fun shadeArgb(c: Int, shade: Float): Int {
            if (shade == 0f) return c
            val target = if (shade > 0f) 0xFFFFFFFF.toInt() else 0xFF000000.toInt()
            val alpha = c and 0xFF000000.toInt()
            return (mixArgb(c, target, kotlin.math.abs(shade)) and 0x00FFFFFF) or alpha
        }
    }
}
