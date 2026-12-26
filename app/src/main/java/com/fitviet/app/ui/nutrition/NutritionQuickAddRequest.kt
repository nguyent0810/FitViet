package com.fitviet.app.ui.nutrition

import java.util.concurrent.atomic.AtomicBoolean

/**
 * W2-J — a one-shot "open the quick-add sheet" request from outside the Nutrition tab (Home's
 * "Ghi bữa ăn"). The caller sets it and switches to the tab; [NutritionScreen] consumes it once, so
 * coming back to the tab later never reopens the sheet. Process-wide on purpose: the tab's
 * ViewModel may not exist yet when Home asks.
 */
object NutritionQuickAddRequest {
    private val pending = AtomicBoolean(false)

    fun request() = pending.set(true)

    /** True once per [request]. */
    fun consume(): Boolean = pending.getAndSet(false)
}
