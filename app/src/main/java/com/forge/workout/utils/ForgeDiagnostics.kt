package com.forge.workout.utils

import android.util.Log
import com.forge.workout.BuildConfig

internal enum class DiagnosticEvent(val code: String, val severity: Int, val description: String) {
    RESTORE_RECOVERY("FORGE-RESTORE-001", Log.ERROR, "Restore recovery failed"),
    WORKOUT_ENERGY("FORGE-ENERGY-001", Log.ERROR, "Workout energy refresh failed"),
    REST_TIMER("FORGE-TIMER-001", Log.ERROR, "Rest timer operation failed"),
    REST_ALARM_RETRY("FORGE-ALARM-001", Log.WARN, "Rest alarm retry could not be scheduled"),
    REST_ALARM_DELIVERY("FORGE-ALARM-002", Log.WARN, "Rest alarm delivery could not complete"),
}

internal object ForgeDiagnostics {
    const val TAG = "ForgeDiagnostics"

    fun record(event: DiagnosticEvent, failure: Throwable, debug: Boolean = BuildConfig.DEBUG) {
        val message = event.code + ": " + event.description
        if (debug) {
            if (event.severity == Log.ERROR) Log.e(TAG, message, failure) else Log.w(TAG, message, failure)
        } else {
            // The closed event list keeps provider, database and networking exception details out of release logs.
            Log.println(event.severity, TAG, message)
        }
    }
}
