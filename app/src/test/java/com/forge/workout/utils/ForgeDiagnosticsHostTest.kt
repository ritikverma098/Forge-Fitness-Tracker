package com.forge.workout.utils

import android.app.Application
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ForgeDiagnosticsHostTest {
    @Test fun productionEventsOmitMessagesNestedCausesAndSuppressedDetails() {
        val sensitive = listOf("Workout name fixture-private-42", "fake backup body fixture-json-43",
            "https://example.test/private?fixture-token=44", "file:///private/fixture-45.json")
        val failure = IOException(sensitive[0], IllegalStateException(sensitive[1])).apply {
            addSuppressed(IllegalArgumentException(sensitive[2] + " " + sensitive[3]))
        }
        ShadowLog.clear()
        DiagnosticEvent.entries.forEach { ForgeDiagnostics.record(it, failure, debug = false) }

        val logs = ShadowLog.getLogsForTag(ForgeDiagnostics.TAG)
        assertEquals(DiagnosticEvent.entries.size, logs.size)
        for ((event, entry) in DiagnosticEvent.entries.zip(logs)) {
            assertEquals(event.severity, entry.type)
            assertEquals(event.code + ": " + event.description, entry.msg)
            assertNull(entry.throwable)
            sensitive.forEach { assertFalse(entry.msg.contains(it)) }
        }
    }

    @Test fun debugCanKeepTheThrowableForLocalTroubleshooting() {
        val failure = IOException("synthetic debug error")
        ShadowLog.clear()
        ForgeDiagnostics.record(DiagnosticEvent.RESTORE_RECOVERY, failure, debug = true)
        assertSame(failure, ShadowLog.getLogsForTag(ForgeDiagnostics.TAG).single().throwable)
    }
}
