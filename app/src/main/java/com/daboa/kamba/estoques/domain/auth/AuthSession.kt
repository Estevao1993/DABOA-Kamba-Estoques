package com.daboa.kamba.estoques.domain.auth

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Process-memory only. This object deliberately has no persistence mechanism:
 * a process restart always returns the application to the login flow.
 */
object AuthSession {
    private val mutableUser = MutableStateFlow<AuthUserSummary?>(null)
    val user: StateFlow<AuthUserSummary?> = mutableUser.asStateFlow()

    fun establish(user: AuthUserSummary) {
        mutableUser.value = user
    }

    fun clear() {
        mutableUser.value = null
    }
}
