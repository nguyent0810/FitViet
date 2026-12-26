package com.fitviet.app.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.ui.theme.HrColors

/**
 * FitViet has no photo-upload feature, so "choosing an avatar" (feature #1, Gate 35) means picking
 * a shape × colour combination from the app's own existing token palette — the 3 colours already
 * used for macro/stat bars (Accent/MacroCarb/MacroFat), not new hues, to stay visually consistent
 * with the rest of the app. Per the mockup: 3 tokens × filled/outline = 6 options, shape alternates
 * circle (even id) / 16dp rounded (odd id) independently of the colour/fill pairing. Persisted as
 * [com.fitviet.app.data.local.entity.SettingsEntity.avatarId], a stable `Int` index into [entries]
 * (never the enum itself — Room only ever stores primitives here).
 *
 * Redesign Gate 7a — swapped from the legacy green palette (`Accent`/`MacroBarCarb`/`MacroBarFat`)
 * to [HrColors]' lime one (`Accent`/`MacroCarb`/`MacroFat`), preserving the exact same "3 hues from
 * the app's own current palette" design intent rather than picking new, unrelated hues — a device
 * that already had an avatar chosen keeps the same *role* (e.g. "the carb-tint one"), just
 * repainted in the new palette, same as every other Hr-migrated screen's colors did.
 */
enum class AvatarStyle(val shape: Shape, private val filled: Boolean) {
    ACCENT_FILLED(CircleShape, true),
    ACCENT_OUTLINE(RoundedCornerShape(16.dp), false),
    CARB_FILLED(CircleShape, true),
    CARB_OUTLINE(RoundedCornerShape(16.dp), false),
    FAT_FILLED(CircleShape, true),
    FAT_OUTLINE(RoundedCornerShape(16.dp), false),
    ;

    // Getters, not constructor values: enum entries are created once, so captured colours would not
    // follow a dark/light theme switch (P1-11).
    private val tone: Color
        get() = when (this) {
            ACCENT_FILLED -> HrColors.AccentFill
            ACCENT_OUTLINE -> HrColors.Accent
            CARB_FILLED, CARB_OUTLINE -> HrColors.MacroCarb
            FAT_FILLED, FAT_OUTLINE -> HrColors.MacroFat
        }
    val background: Color get() = if (filled) tone else Color.Transparent
    val border: Color? get() = if (filled) null else tone
    val content: Color get() = if (filled) HrColors.OnAccent else tone

    companion object {
        val Default = ACCENT_FILLED

        /** Never throws on a stale/out-of-range id (e.g. a future downgrade) — falls back to
         * [Default] instead. */
        fun fromId(id: Int): AvatarStyle = entries.getOrNull(id) ?: Default
    }
}

/** What a [MonogramAvatar] shows when there is no name to take an initial from. */
const val AVATAR_FALLBACK_INITIAL = "?"

/**
 * The single glyph shown inside a [MonogramAvatar] for a given display name. Never empty and never
 * throws: a blank name (the default until the user sets one — onboarding's name field is optional)
 * yields [AVATAR_FALLBACK_INITIAL]. Takes the first full code point rather than the first `Char`,
 * so a name starting with an emoji/astral character doesn't render half a surrogate pair.
 *
 * Callers that have a Composable context should prefer `avatarInitial(displayNameOrFallback(name))`
 * so an unnamed user gets the initial of the same neutral name the UI shows ("Bạn"/"You") instead
 * of the bare fallback glyph.
 */
fun avatarInitial(displayName: String): String {
    val trimmed = displayName.trim()
    if (trimmed.isEmpty()) return AVATAR_FALLBACK_INITIAL
    val firstCodePoint = trimmed.codePointAt(0)
    return String(Character.toChars(firstCodePoint)).uppercase().ifEmpty { AVATAR_FALLBACK_INITIAL }
}

/** The name to SHOW for a stored display name: the name itself (trimmed), or the localized neutral
 * fallback ("Bạn" / "You") while it is blank. One shared rule so the header text and the avatar
 * initial can never disagree. */
@Composable
fun displayNameOrFallback(displayName: String): String =
    displayName.trim().ifEmpty { stringResource(R.string.profile_name_fallback) }

@Composable
fun MonogramAvatar(
    initial: String,
    avatarId: Int,
    size: Dp,
    style: TextStyle,
    modifier: Modifier = Modifier,
    borderWidth: Dp = 0.dp,
) {
    val avatarStyle = AvatarStyle.fromId(avatarId)
    Box(
        modifier = modifier
            .size(size)
            .clip(avatarStyle.shape)
            .background(avatarStyle.background)
            // The style's own outline border (for *_OUTLINE variants) draws first; the caller's
            // [borderWidth] selection ring (grid picker's "this one is chosen" indicator) is a
            // separate, wider stroke that overrides it when both apply — a selected outline swatch
            // should read as "selected," not blend its own thin border into the ring.
            .let { m -> avatarStyle.border.let { b -> if (b != null && borderWidth == 0.dp) m.border(1.5.dp, b, avatarStyle.shape) else m } }
            .let { if (borderWidth > 0.dp) it.border(borderWidth, HrColors.Accent, avatarStyle.shape) else it },
        contentAlignment = Alignment.Center,
    ) {
        Text(text = initial, style = style, color = avatarStyle.content)
    }
}
