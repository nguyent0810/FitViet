package com.fitviet.app.ui.programs

import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.util.Consumer
import com.fitviet.app.util.programFileUri

/**
 * W2-I — hands a program file another app opened with FitViet (Zalo, Files, Gmail: see the
 * manifest's VIEW/SEND filters) to [onProgramFile], which opens the import preview. Handles both the
 * intent that launched the activity (once: the flag survives recreation, and the intent is rewritten
 * so a config change can't replay it) and intents delivered while FitViet is already open.
 */
@Composable
fun ProgramFileIntentEffect(onProgramFile: (Uri) -> Unit) {
    val activity = LocalActivity.current as? ComponentActivity ?: return
    val currentOnProgramFile by rememberUpdatedState(onProgramFile)
    var launchIntentHandled by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(activity) {
        if (launchIntentHandled) return@LaunchedEffect
        launchIntentHandled = true
        val uri = programFileUri(activity.intent) ?: return@LaunchedEffect
        activity.intent = Intent(activity.intent).setAction(Intent.ACTION_MAIN).setData(null)
        currentOnProgramFile(uri)
    }
    DisposableEffect(activity) {
        val listener = Consumer<Intent> { intent -> programFileUri(intent)?.let { currentOnProgramFile(it) } }
        activity.addOnNewIntentListener(listener)
        onDispose { activity.removeOnNewIntentListener(listener) }
    }
}
