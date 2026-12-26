package com.fitviet.app.domain

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * W3-B — how a one-shot nutrition action (apply a template, generate or regenerate a plan, add a
 * recipe) ended, so the screen can confirm it, stay quiet, or offer a retry.
 */
enum class NutritionActionResult {
    /** It worked: confirm it. */
    DONE,

    /** The same action was already running: the tap is ignored, nothing to say. */
    BUSY,

    /** It failed (the repository said no, or threw): say so and offer a retry. */
    FAILED,
}

/**
 * Runs [action] unless [busy] is already set, keeping [busy] true while it runs (the screen dims its
 * button from it). `false` from [action] and any exception except cancellation become [NutritionActionResult.FAILED]
 * instead of crashing the caller's coroutine.
 */
suspend fun runNutritionAction(busy: MutableStateFlow<Boolean>, action: suspend () -> Boolean): NutritionActionResult {
    if (busy.value) return NutritionActionResult.BUSY
    busy.value = true
    return try {
        if (action()) NutritionActionResult.DONE else NutritionActionResult.FAILED
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        NutritionActionResult.FAILED
    } finally {
        busy.value = false
    }
}
