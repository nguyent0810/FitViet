package com.fitviet.app.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration

/**
 * r2-craft-rest — `HrType.overline` is the upper-case section-label tier; text that reaches it in sentence
 * case (a split name, "Lý do", "8 tuần gần nhất") goes through this so every overline reads the same.
 * Upper-cases with the app's current locale (Vietnamese marks survive: "lý do" → "LÝ DO").
 */
@Composable
@ReadOnlyComposable
fun String.overlineCase(): String = uppercase(LocalConfiguration.current.locales[0])
