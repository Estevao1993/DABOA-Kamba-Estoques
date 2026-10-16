package com.daboa.kamba.estoques.security

import com.daboa.kamba.estoques.data.local.AuthSecurityStateEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthSecurityPolicyTest {
    private fun emptyState() = AuthSecurityStateEntity(
        failedAttempts = 0,
        windowStartedAtUtcMillis = 0L,
        blockedUntilUtcMillis = null,
        lastObservedTimeUtcMillis = 0L
    )

    @Test
    fun fifthFailureWithinWindowStartsFifteenMinuteLockout() {
        val start = 1_000_000L
        var state = emptyState()
        repeat(4) { index ->
            state = AuthSecurityPolicy.recordFailure(state, start + index * 1_000L)
        }
        assertEquals(4, state.failedAttempts)
        assertFalse(AuthSecurityPolicy.isBlocked(state, start + 4_000L))

        state = AuthSecurityPolicy.recordFailure(state, start + 4_000L)
        assertEquals(5, state.failedAttempts)
        assertEquals(start + 4_000L + AuthSecurityPolicy.LOCKOUT_MILLIS, state.blockedUntilUtcMillis)
        assertTrue(AuthSecurityPolicy.isBlocked(state, start + 5_000L))
    }

    @Test
    fun failureAtWindowBoundaryStartsNewWindow() {
        val start = 2_000_000L
        var state = emptyState()
        repeat(4) { index ->
            state = AuthSecurityPolicy.recordFailure(state, start + index * 1_000L)
        }

        state = AuthSecurityPolicy.recordFailure(state, start + AuthSecurityPolicy.WINDOW_MILLIS)
        assertEquals(1, state.failedAttempts)
        assertEquals(start + AuthSecurityPolicy.WINDOW_MILLIS, state.windowStartedAtUtcMillis)
        assertTrue(state.blockedUntilUtcMillis == null)
    }

    @Test
    fun lockoutExpiresAfterFifteenMinutes() {
        val now = 3_000_000L
        var state = emptyState()
        repeat(AuthSecurityPolicy.MAX_FAILURES) { index ->
            state = AuthSecurityPolicy.recordFailure(state, now + index)
        }
        val until = state.blockedUntilUtcMillis!!
        assertTrue(AuthSecurityPolicy.isBlocked(state, until - 1L))
        assertFalse(AuthSecurityPolicy.isBlocked(state, until))
    }

    @Test
    fun clockRollbackCannotMoveEffectiveTimeBackwards() {
        assertEquals(5_000_000L, AuthSecurityPolicy.effectiveNow(1_000L, 5_000_000L))
    }

    @Test
    fun successfulLoginPolicyClearsFailureState() {
        val now = 4_000_000L
        var state = emptyState()
        repeat(3) { index -> state = AuthSecurityPolicy.recordFailure(state, now + index) }

        val cleared = AuthSecurityPolicy.clearFailures(state, now + 10L)
        assertEquals(0, cleared.failedAttempts)
        assertEquals(0L, cleared.windowStartedAtUtcMillis)
        assertTrue(cleared.blockedUntilUtcMillis == null)
        assertEquals(now + 10L, cleared.lastObservedTimeUtcMillis)
    }
}
