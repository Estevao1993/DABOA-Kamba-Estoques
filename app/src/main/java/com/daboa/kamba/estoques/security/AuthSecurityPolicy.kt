package com.daboa.kamba.estoques.security

import com.daboa.kamba.estoques.data.local.AuthSecurityStateEntity

object AuthSecurityPolicy {
    const val WINDOW_MILLIS = 10 * 60 * 1000L
    const val LOCKOUT_MILLIS = 15 * 60 * 1000L
    const val MAX_FAILURES = 5

    /** A backwards wall-clock jump cannot move persisted security time backwards. */
    fun effectiveNow(rawNow: Long, lastObserved: Long): Long = maxOf(rawNow, lastObserved)

    fun isBlocked(state: AuthSecurityStateEntity, now: Long): Boolean =
        state.blockedUntilUtcMillis?.let { now < it } == true

    fun recordFailure(state: AuthSecurityStateEntity, now: Long): AuthSecurityStateEntity {
        val expiredWindow = state.windowStartedAtUtcMillis <= 0L ||
            now < state.windowStartedAtUtcMillis ||
            now - state.windowStartedAtUtcMillis >= WINDOW_MILLIS
        val start = if (expiredWindow) now else state.windowStartedAtUtcMillis
        val attempts = if (expiredWindow) 1 else state.failedAttempts + 1
        val blockedUntil = if (attempts >= MAX_FAILURES) now + LOCKOUT_MILLIS else null
        return state.copy(
            failedAttempts = attempts,
            windowStartedAtUtcMillis = start,
            blockedUntilUtcMillis = blockedUntil,
            lastObservedTimeUtcMillis = now
        )
    }

    fun clearFailures(state: AuthSecurityStateEntity, now: Long): AuthSecurityStateEntity =
        state.copy(
            failedAttempts = 0,
            windowStartedAtUtcMillis = 0L,
            blockedUntilUtcMillis = null,
            lastObservedTimeUtcMillis = now
        )
}
