package br.com.marinato.mesadesom.download

import org.junit.Assert.*
import org.junit.Test

class EngineUpdatePolicyTest {
    private val now = 2_000_000_000_000L
    @Test fun firstDownloadChecks() { assertTrue(EngineUpdatePolicy.shouldCheck(now,0,0)) }
    @Test fun successfulCheckWaits24Hours() {
        assertFalse(EngineUpdatePolicy.shouldCheck(now, now - EngineUpdatePolicy.SUCCESS_INTERVAL_MS + 1, 0))
        assertTrue(EngineUpdatePolicy.shouldCheck(now, now - EngineUpdatePolicy.SUCCESS_INTERVAL_MS, 0))
    }
    @Test fun failedCheckWaitsOneHour() {
        assertFalse(EngineUpdatePolicy.shouldCheck(now, 0, now - EngineUpdatePolicy.RETRY_INTERVAL_MS + 1))
        assertTrue(EngineUpdatePolicy.shouldCheck(now, 0, now - EngineUpdatePolicy.RETRY_INTERVAL_MS))
    }
    @Test fun backwardsClockDoesNotBlockForever() { assertTrue(EngineUpdatePolicy.shouldCheck(now, now + 1, now + 1)) }
}
