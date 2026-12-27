package com.fitviet.app.ui.exercise.motion

/**
 * Colours for one theme, as ARGB ints so the Compose renderer and the JVM contact-sheet renderer
 * share them exactly. Built from the app palette's paper and accent tokens by [MotionPalette.of].
 */
class MotionPalette(val background: Int, private val inks: IntArray) {

    /** [ink]'s colour lightened (shade > 0, towards white) or darkened (shade < 0, towards black). */
    fun color(ink: Ink, shade: Float = 0f): Int = shadeArgb(inks[ink.ordinal], shade)

    /** Fully transparent inks (e.g. no rim in the light theme) are skipped by the renderers. */
    fun isInvisible(ink: Ink): Boolean = (inks[ink.ordinal] ushr 24) == 0

    companion object {
        /**
         * @param paper the card colour behind the figure (HrColors.IllustrationPaper)
         * @param accentFill the brand lime used for primary muscles (HrColors.AccentFill)
         */
        fun of(isLight: Boolean, paper: Int, accentFill: Int, style: MotionStyle = MotionStyle.SOLID): MotionPalette {
            val inks = IntArray(Ink.entries.size)
            fun set(ink: Ink, argb: Long) { inks[ink.ordinal] = argb.toInt() }
            fun setNearPaper(ink: Ink, t: Float, towards: Int) { inks[ink.ordinal] = mixArgb(paper, towards, t) }
            val white = 0xFFFFFFFF.toInt(); val black = 0xFF000000.toInt()
            when {
                style == MotionStyle.LINE && isLight -> {
                    val line = 0xFF2A3021.toInt()
                    setNearPaper(Ink.BODY, 0.03f, 0xFFE9ECE1.toInt())
                    setNearPaper(Ink.BODY_FAR, 0.10f, 0xFFD5DACB.toInt())
                    setNearPaper(Ink.SHOE, 0.22f, 0xFFC9CEBF.toInt())
                    inks[Ink.OUTLINE.ordinal] = line
                    set(Ink.METAL, 0xFFE4E7DC); set(Ink.PLATE, 0xFFEDEFE7); set(Ink.PAD, 0xFFE9ECE2); set(Ink.FRAME, 0xFFF0F2EA)
                    set(Ink.CABLE, 0xFF7C8473)
                }
                style == MotionStyle.LINE -> {
                    val line = 0xFFD5DCC8.toInt()
                    setNearPaper(Ink.BODY, 0.05f, white)
                    setNearPaper(Ink.BODY_FAR, 0.02f, white)
                    setNearPaper(Ink.SHOE, 0.12f, white)
                    inks[Ink.OUTLINE.ordinal] = line
                    setNearPaper(Ink.METAL, 0.10f, white); setNearPaper(Ink.PLATE, 0.04f, white)
                    setNearPaper(Ink.PAD, 0.05f, white); setNearPaper(Ink.FRAME, 0.04f, white)
                    set(Ink.CABLE, 0xFF8E9784)
                }
                isLight -> {
                    set(Ink.BODY, 0xFFC9CFBE)
                    set(Ink.BODY_FAR, 0xFFA7AE9D)
                    set(Ink.SHOE, 0xFF4A5240)
                    set(Ink.OUTLINE, 0xFF262C1E)
                    // Equipment a step lighter than the body's contour: present but secondary.
                    set(Ink.METAL, 0xFFA9B0A0); set(Ink.PLATE, 0xFF5E6555); set(Ink.PAD, 0xFF6A7161); set(Ink.FRAME, 0xFFB8BEAF)
                    set(Ink.CABLE, 0xFF6E7666)
                    inks[Ink.RIM.ordinal] = 0x00000000
                }
                else -> {
                    set(Ink.BODY, 0xFFD9E0CC)
                    set(Ink.BODY_FAR, 0xFFA3AB98)
                    set(Ink.SHOE, 0xFF6B7461)
                    set(Ink.OUTLINE, 0xFF0A0D06)
                    set(Ink.METAL, 0xFF6F7866); set(Ink.PLATE, 0xFF2C3326); set(Ink.PAD, 0xFF2A3124); set(Ink.FRAME, 0xFF283023)
                    set(Ink.CABLE, 0xFF8A9380)
                    // A light rim just outside the dark contour lifts the figure off the dark card.
                    inks[Ink.RIM.ordinal] = 0x66E6EDD8
                }
            }
            if (style == MotionStyle.LINE) inks[Ink.RIM.ordinal] = 0x00000000
            set(Ink.HAIR, if (isLight) 0xFF4E5644 else 0xFF5B6450)
            inks[Ink.SHADOW.ordinal] = if (isLight) 0xFF1B2110.toInt() else black
            inks[Ink.HIGHLIGHT.ordinal] = white
            inks[Ink.MUSCLE_PRIMARY.ordinal] = accentFill
            // Secondary muscles: the lime blended into the body tone, then drawn translucent.
            inks[Ink.MUSCLE_SECONDARY.ordinal] = mixArgb(accentFill, if (style == MotionStyle.LINE) paper else inks[Ink.BODY.ordinal], 0.3f)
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
