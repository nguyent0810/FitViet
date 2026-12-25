package com.fitviet.app.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.fitviet.app.R

/** What a personal-record badge starts with in storage (`community_posts.badgeText`), in every
 * language. Only [prBadgeLabel]'s result should reach the screen. */
const val PR_BADGE_PREFIX = "PR MỚI · "

/** [stored] in the language the app is showing right now, so posts made (or seeded) earlier follow a
 * language switch too. */
@Composable
fun prBadgeLabel(stored: String): String =
    if (stored.startsWith(PR_BADGE_PREFIX)) stringResource(R.string.pr_badge, stored.removePrefix(PR_BADGE_PREFIX)) else stored
