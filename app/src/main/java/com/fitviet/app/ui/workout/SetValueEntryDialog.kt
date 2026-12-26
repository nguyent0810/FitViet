package com.fitviet.app.ui.workout

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import com.fitviet.app.R
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.common.rememberHrHaptics
import com.fitviet.app.feedback.HapticEvent
import com.fitviet.app.util.parseDecimalInput
import kotlinx.coroutines.delay

// What may be typed, not what may be confirmed: up to 3 integer digits, then optionally one
// separator and one decimal digit. Both "," (what a Vietnamese-locale decimal keypad produces) and
// "." are accepted. One decimal is all WorkoutViewModel.setEditableWeight's 0.5 kg snap can use.
private val WeightDraftRegex = Regex("""\d{0,3}([.,]\d?)?""")
private val RepsDraftRegex = Regex("""\d{0,3}""")

// A dialog's window takes a moment to gain input focus; requesting field focus before that focuses
// the field without raising the keyboard. A short wait is the simplest reliable way to get both.
private const val AUTO_FOCUS_DELAY_MILLIS = 120L

/** Direct weight entry for the set being logged — opened by tapping the KG stepper's number.
 * [onConfirm] receives the raw parsed value; clamping and the 0.5 kg snap are
 * [WorkoutViewModel.setEditableWeight]'s job, not this dialog's. */
@Composable
internal fun WeightEntryDialog(currentKg: Double, onConfirm: (Double) -> Unit, onDismiss: () -> Unit) {
    NumberEntryDialog(
        title = stringResource(R.string.workout_entry_weight_title),
        initialText = formatSetWeight(currentKg),
        keyboardType = KeyboardType.Decimal,
        isAcceptableDraft = { WeightDraftRegex.matches(it) },
        isConfirmable = { parseDecimalInput(it) != null },
        onConfirmText = { text -> parseDecimalInput(text)?.let(onConfirm) },
        onDismiss = onDismiss,
    )
}

/** Direct reps entry — opened by tapping the REPS stepper's number. A blank or zero draft can't be
 * confirmed, matching [WorkoutViewModel.setEditableReps]'s own floor of 1. */
@Composable
internal fun RepsEntryDialog(currentReps: Int, onConfirm: (Int) -> Unit, onDismiss: () -> Unit) {
    NumberEntryDialog(
        title = stringResource(R.string.workout_entry_reps_title),
        initialText = currentReps.toString(),
        keyboardType = KeyboardType.Number,
        isAcceptableDraft = { RepsDraftRegex.matches(it) },
        isConfirmable = { draft -> (draft.toIntOrNull() ?: 0) >= 1 },
        onConfirmText = { text -> text.toIntOrNull()?.let(onConfirm) },
        onDismiss = onDismiss,
    )
}

/**
 * A plain Material [AlertDialog] (same as every other dialog in the app) holding one numeric field:
 * pre-filled with the current value, fully selected so typing replaces it, and auto-focused so the
 * keypad is already up. Keystrokes that would leave the draft outside [isAcceptableDraft] are
 * dropped rather than shown-then-rejected.
 */
@Composable
private fun NumberEntryDialog(
    title: String,
    initialText: String,
    keyboardType: KeyboardType,
    isAcceptableDraft: (String) -> Boolean,
    isConfirmable: (String) -> Boolean,
    onConfirmText: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var field by remember { mutableStateOf(TextFieldValue(text = initialText, selection = TextRange(0, initialText.length))) }
    val focusRequester = remember { FocusRequester() }
    val canConfirm = isConfirmable(field.text)
    val haptics = rememberHrHaptics()
    val submit: () -> Unit = {
        if (!canConfirm) {
            // Keyboard "Done" on a blank/zero draft: refuse it with the Reject buzz instead of nothing.
            haptics.perform(HapticEvent.Reject)
        } else {
            // Confirming an untouched pre-fill must not rewrite the value: the pre-fill is the
            // one-decimal DISPLAY text, which can differ from the stored planned weight.
            if (field.text != initialText) onConfirmText(field.text)
            onDismiss()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, style = HrType.titleM, color = HrColors.TextHi) },
        text = {
            OutlinedTextField(
                value = field,
                onValueChange = { updated ->
                    // Selection/cursor-only changes always pass; text changes only if still a valid draft.
                    if (updated.text == field.text || isAcceptableDraft(updated.text)) field = updated else haptics.perform(HapticEvent.Reject)
                },
                singleLine = true,
                textStyle = HrType.numericM.copy(color = HrColors.TextHi, textAlign = TextAlign.Center),
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
            )
            // Inside the dialog's own content on purpose: it only runs once the field above is
            // composed, so the requester is guaranteed to be attached when focus is requested.
            LaunchedEffect(Unit) {
                delay(AUTO_FOCUS_DELAY_MILLIS)
                focusRequester.requestFocus()
            }
        },
        confirmButton = {
            TextButton(onClick = submit, enabled = canConfirm) {
                Text(text = stringResource(R.string.workout_entry_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.workout_entry_cancel))
            }
        },
    )
}
