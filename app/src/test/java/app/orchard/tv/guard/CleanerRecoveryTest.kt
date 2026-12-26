package app.orchard.tv.guard

import app.orchard.tv.guard.CleanerRecovery.Decision.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class CleanerRecoveryTest {
    private fun watching() = CleanerRecovery().apply { onWindow(CleanerRecovery.PACKAGE, 0) }

    @Test fun cleanerExitRestoresHomeOnceAfterBackgroundStateSettles() {
        val recovery = watching()
        assertEquals(WAIT, recovery.sample(0, true, true, false))
        assertEquals(WAIT, recovery.sample(5_000, false, true, false))
        assertEquals(RETURN_HOME, recovery.sample(6_000, false, true, false))
        assertFalse(recovery.active)
        assertEquals(STOP, recovery.sample(7_000, false, true, false))
    }

    @Test fun cleanerStillVisibleIsNeverInterrupted() {
        val recovery = watching()
        for (at in listOf(0L, 5_000L, 30_000L, 59_000L)) {
            assertEquals(WAIT, recovery.sample(at, true, true, false))
        }
    }

    @Test fun anotherAppOpeningCancelsCleanupRecovery() {
        val recovery = watching()
        recovery.sample(1_000, false, true, false)
        recovery.onWindow("example.video", 1_200)
        assertEquals(STOP, recovery.sample(3_000, false, true, false))
    }

    @Test fun unavailableWindowStateIsUnknownRatherThanProofOfAnExit() {
        val recovery = watching()
        assertEquals(WAIT, recovery.sample(1_000, null, true, false))
        assertEquals(WAIT, recovery.sample(20_000, null, true, false))
    }

    @Test fun unknownObservationResetsTheExitGracePeriod() {
        val recovery = watching()
        recovery.sample(1_000, false, true, false)
        recovery.sample(1_500, null, true, false)
        assertEquals(WAIT, recovery.sample(2_000, false, true, false))
        assertEquals(RETURN_HOME, recovery.sample(3_000, false, true, false))
    }

    @Test fun cleanerReturningToForegroundResetsTheExitGracePeriod() {
        val recovery = watching()
        recovery.sample(1_000, false, true, false)
        recovery.sample(1_500, true, true, false)
        assertEquals(WAIT, recovery.sample(2_000, false, true, false))
        assertEquals(RETURN_HOME, recovery.sample(3_000, false, true, false))
    }

    @Test fun screenOffCancelsWithoutStartingAnActivity() {
        val recovery = watching()
        assertEquals(STOP, recovery.sample(1_000, false, false, false))
        assertEquals(STOP, recovery.sample(3_000, false, true, false))
    }

    @Test fun alreadyResumedHomeDoesNotGetStartedAgain() {
        val recovery = watching()
        assertEquals(STOP, recovery.sample(1_000, false, true, true))
    }

    @Test fun monitoringStopsAtItsDeadline() {
        val recovery = watching()
        assertEquals(STOP, recovery.sample(CleanerRecovery.WINDOW_MS, true, true, false))
        assertEquals(STOP, recovery.sample(CleanerRecovery.WINDOW_MS + 5_000, false, true, false))
    }

    @Test fun repeatedCleanerWindowEventsDoNotExtendTheDeadline() {
        val recovery = watching()
        recovery.onWindow(CleanerRecovery.PACKAGE, 59_000)
        assertEquals(STOP, recovery.sample(CleanerRecovery.WINDOW_MS, false, true, false))
    }

    @Test fun unrelatedAppsDoNotArmARecoveryWindow() {
        val recovery = CleanerRecovery()
        recovery.onWindow("example.video", 0)
        assertEquals(STOP, recovery.sample(2_000, false, true, false))
    }

    @Test fun alreadyMissingWindowCanBeRecoveredAfterALateWindowEvent() {
        val recovery = watching()
        assertEquals(WAIT, recovery.sample(0, false, true, false))
        assertEquals(RETURN_HOME, recovery.sample(CleanerRecovery.SETTLE_MS, false, true, false))
    }

    @Test fun noActiveWindowIsAnExitEvenWhenTheProcessIsStillReportedForeground() {
        // W50A keeps a finishing cleaner activity in foregroundActivities with no window.
        assertEquals(false, CleanerRecovery.windowVisible(true) { false })
    }

    @Test fun anExistingActiveWindowKeepsTheCleanerUndisturbed() {
        assertEquals(true, CleanerRecovery.windowVisible(true) { true })
    }

    @Test fun absentWindowCapabilityMustNotBeMistakenForABlackScreen() {
        var queried = false
        assertNull(CleanerRecovery.windowVisible(false) { queried = true; false })
        assertFalse(queried)
    }

    @Test fun failedWindowQueryIsUnknownRatherThanProofOfAnExit() {
        assertNull(CleanerRecovery.windowVisible(true) { error("binder unavailable") })
    }
}
