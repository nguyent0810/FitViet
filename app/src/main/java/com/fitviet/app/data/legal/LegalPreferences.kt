package com.fitviet.app.data.legal

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Where the acknowledged health-notice version is kept. An interface so the decision logic in
 * [MedicalDisclaimer] and its callers can be tested without Android. */
interface DisclaimerAckStore {
    fun readAcknowledgedVersion(): Int
    fun writeAcknowledgedVersion(version: Int)
}

/** Rules for the one-time medical disclaimer shown at the end of onboarding. */
object MedicalDisclaimer {
    /** Bump when the disclaimer text changes in substance, so everyone sees and confirms it again. */
    const val CURRENT_VERSION = 1

    /** 0 = never acknowledged. */
    fun isAcknowledged(acknowledgedVersion: Int, currentVersion: Int = CURRENT_VERSION): Boolean =
        acknowledgedVersion >= currentVersion
}

/**
 * Small app-level flags that are not part of the user's training data: today only whether the
 * health notice was acknowledged. Kept in SharedPreferences, not Room, so it survives
 * "Reset app" and needs no schema change. Its file (`legal.xml`) may go to Android cloud backup;
 * see res/xml/data_extraction_rules.xml.
 */
class LegalPreferences(private val store: DisclaimerAckStore) {
    constructor(context: Context) : this(SharedPreferencesAckStore(context))

    private val _disclaimerAcknowledged = MutableStateFlow(MedicalDisclaimer.isAcknowledged(store.readAcknowledgedVersion()))
    val disclaimerAcknowledged: StateFlow<Boolean> = _disclaimerAcknowledged.asStateFlow()

    fun acknowledgeDisclaimer() {
        store.writeAcknowledgedVersion(MedicalDisclaimer.CURRENT_VERSION)
        _disclaimerAcknowledged.value = true
    }
}

private class SharedPreferencesAckStore(context: Context) : DisclaimerAckStore {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun readAcknowledgedVersion(): Int = prefs.getInt(KEY_DISCLAIMER_VERSION, 0)

    override fun writeAcknowledgedVersion(version: Int) {
        prefs.edit().putInt(KEY_DISCLAIMER_VERSION, version).apply()
    }

    private companion object {
        const val PREFS_NAME = "legal"
        const val KEY_DISCLAIMER_VERSION = "medical_disclaimer_ack_version"
    }
}
