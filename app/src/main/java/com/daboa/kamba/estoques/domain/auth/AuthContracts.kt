package com.daboa.kamba.estoques.domain.auth

data class AuthUserSummary(val id: String, val displayName: String, val login: String)

sealed interface BootstrapState {
    data object NeedsInitialAdmin : BootstrapState
    data object LoginRequired : BootstrapState
    data object Unavailable : BootstrapState
}

sealed interface AuthResult {
    data class Success(val user: AuthUserSummary) : AuthResult
    data object InvalidInput : AuthResult
    data object AlreadyConfigured : AuthResult
    data object InvalidCredentials : AuthResult
    data class Locked(val remainingMillis: Long) : AuthResult
    data object Failure : AuthResult
}

fun interface AuthClock {
    fun nowMillis(): Long
}
