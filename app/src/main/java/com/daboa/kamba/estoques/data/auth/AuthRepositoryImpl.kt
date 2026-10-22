package com.daboa.kamba.estoques.data.auth

import androidx.room.withTransaction
import com.daboa.kamba.estoques.data.local.AppDatabase
import com.daboa.kamba.estoques.data.local.AuthAuditEventEntity
import com.daboa.kamba.estoques.data.local.AuthSecurityStateEntity
import com.daboa.kamba.estoques.data.local.AuthUserEntity
import com.daboa.kamba.estoques.domain.auth.AuthClock
import com.daboa.kamba.estoques.domain.auth.AuthResult
import com.daboa.kamba.estoques.domain.auth.AuthSession
import com.daboa.kamba.estoques.domain.auth.AuthUserSummary
import com.daboa.kamba.estoques.domain.auth.BootstrapState
import com.daboa.kamba.estoques.security.AuthSecurityPolicy
import com.daboa.kamba.estoques.security.PasswordHasher
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AuthRepositoryImpl(
    private val database: AppDatabase,
    private val clock: AuthClock = AuthClock { System.currentTimeMillis() }
) {
    suspend fun bootstrapState(): BootstrapState = withContext(Dispatchers.IO) {
        try {
            if (database.authUserDao().countUsers() == 0) {
                BootstrapState.NeedsInitialAdmin
            } else {
                BootstrapState.LoginRequired
            }
        } catch (_: Exception) {
            BootstrapState.Unavailable
        }
    }

    suspend fun createInitialAdmin(
        displayName: String,
        login: String,
        password: String,
        confirmation: String
    ): AuthResult = withContext(Dispatchers.IO) {
        AuthSession.clear()
        val cleanName = displayName.trim()
        val normalizedLogin = normalizeLogin(login)
        if (cleanName.length !in 2..80 ||
            !isValidLogin(normalizedLogin) ||
            !isValidPin(password) ||
            password != confirmation
        ) return@withContext AuthResult.InvalidInput

        val salt = PasswordHasher.newSalt()
        val passwordChars = password.toCharArray()
        val hash = try {
            PasswordHasher.derive(passwordChars, salt)
        } catch (_: Exception) {
            return@withContext AuthResult.Failure
        } finally {
            passwordChars.fill('\u0000')
        }

        val now = clock.nowMillis()
        val userId = UUID.randomUUID().toString()
        val user = AuthUserEntity(
            id = userId,
            displayName = cleanName,
            loginNormalized = normalizedLogin,
            passwordHash = hash,
            passwordSalt = salt,
            passwordScheme = PasswordHasher.SCHEME,
            passwordCost = PasswordHasher.ITERATIONS,
            isActive = true,
            isInitialAdmin = true,
            createdAtUtcMillis = now,
            updatedAtUtcMillis = now
        )

        try {
            database.withTransaction {
                if (database.authUserDao().countUsers() != 0) {
                    database.authAuditEventDao().insert(
                        AuthAuditEventEntity(
                            eventType = "ADMIN_BOOTSTRAP_DENIED",
                            userId = null,
                            occurredAtUtcMillis = now,
                            resultCode = "ALREADY_CONFIGURED"
                        )
                    )
                    return@withTransaction false
                }
                database.authUserDao().insertUser(user)
                database.authAuditEventDao().insert(
                    AuthAuditEventEntity(
                        eventType = "ADMIN_BOOTSTRAP_SUCCESS",
                        userId = userId,
                        occurredAtUtcMillis = now,
                        resultCode = "SUCCESS"
                    )
                )
                true
            }.let { created ->
                if (created) AuthResult.Success(AuthUserSummary(userId, cleanName, normalizedLogin))
                else AuthResult.AlreadyConfigured
            }
        } catch (_: Exception) {
            AuthResult.Failure
        }
    }

    suspend fun login(login: String, password: String): AuthResult = withContext(Dispatchers.IO) {
        AuthSession.clear()
        if (!isValidPin(password) || login.length > 128) {
            return@withContext AuthResult.InvalidCredentials
        }

        val normalizedLogin = normalizeLogin(login)
        val passwordChars = password.toCharArray()
        try {
            database.withTransaction {
                val securityDao = database.authSecurityStateDao()
                val auditDao = database.authAuditEventDao()
                val userDao = database.authUserDao()
                val previous = securityDao.getState() ?: AuthSecurityStateEntity(
                    failedAttempts = 0,
                    windowStartedAtUtcMillis = 0L,
                    blockedUntilUtcMillis = null,
                    lastObservedTimeUtcMillis = 0L
                )
                val now = AuthSecurityPolicy.effectiveNow(
                    rawNow = clock.nowMillis(),
                    lastObserved = previous.lastObservedTimeUtcMillis
                )
                var state = previous.copy(lastObservedTimeUtcMillis = now)

                if (AuthSecurityPolicy.isBlocked(state, now)) {
                    securityDao.saveState(state)
                    auditDao.insert(
                        AuthAuditEventEntity(
                            eventType = "LOGIN_BLOCKED",
                            userId = null,
                            occurredAtUtcMillis = now,
                            resultCode = "LOCKOUT_ACTIVE"
                        )
                    )
                    return@withTransaction AuthResult.Locked(
                        remainingMillis = (state.blockedUntilUtcMillis!! - now).coerceAtLeast(0L)
                    )
                }

                if (state.blockedUntilUtcMillis != null) {
                    state = AuthSecurityPolicy.clearFailures(state, now)
                }

                val user = if (isValidLogin(normalizedLogin)) {
                    userDao.findByNormalizedLogin(normalizedLogin)
                } else {
                    null
                }

                // Perform comparable work for unknown logins to reduce account enumeration timing.
                val salt = user?.passwordSalt ?: DUMMY_SALT
                val expected = user?.passwordHash ?: DUMMY_HASH
                val scheme = user?.passwordScheme ?: PasswordHasher.SCHEME
                val cost = user?.passwordCost ?: PasswordHasher.ITERATIONS
                val passwordMatches = PasswordHasher.verify(
                    password = passwordChars,
                    salt = salt,
                    expectedHash = expected,
                    scheme = scheme,
                    iterations = cost
                )
                val authenticatedUser = user?.takeIf { it.isActive && passwordMatches }

                if (authenticatedUser != null) {
                    securityDao.saveState(AuthSecurityPolicy.clearFailures(state, now))
                    auditDao.insert(
                        AuthAuditEventEntity(
                            eventType = "LOGIN_SUCCESS",
                            userId = authenticatedUser.id,
                            occurredAtUtcMillis = now,
                            resultCode = "SUCCESS"
                        )
                    )
                    AuthResult.Success(AuthUserSummary(authenticatedUser.id, authenticatedUser.displayName, authenticatedUser.loginNormalized))
                } else {
                    val failed = AuthSecurityPolicy.recordFailure(state, now)
                    securityDao.saveState(failed)
                    auditDao.insert(
                        AuthAuditEventEntity(
                            eventType = "LOGIN_FAILURE",
                            userId = user?.id,
                            occurredAtUtcMillis = now,
                            resultCode = if (failed.blockedUntilUtcMillis != null) {
                                "LOCKOUT_STARTED"
                            } else {
                                "INVALID_CREDENTIALS"
                            }
                        )
                    )
                    if (failed.blockedUntilUtcMillis != null) {
                        AuthResult.Locked(AuthSecurityPolicy.LOCKOUT_MILLIS)
                    } else {
                        AuthResult.InvalidCredentials
                    }
                }
            }.also { result ->
                if (result is AuthResult.Success) AuthSession.establish(result.user)
            }
        } catch (_: Exception) {
            // Fail closed: persistence or transaction errors must never establish a session.
            AuthSession.clear()
            AuthResult.Failure
        } finally {
            passwordChars.fill('\u0000')
        }
    }

    suspend fun changePassword(
        currentPassword: String,
        newPassword: String,
        confirmation: String
    ): AuthResult = withContext(Dispatchers.IO) {
        val currentUserId = AuthSession.user.value?.id ?: return@withContext AuthResult.InvalidCredentials
        val user = try {
            database.authUserDao().findById(currentUserId)
        } catch (_: Exception) {
            return@withContext AuthResult.Failure
        } ?: return@withContext AuthResult.InvalidCredentials

        if (!user.isActive) return@withContext AuthResult.InvalidCredentials
        if (!isValidPin(currentPassword) ||
            !isValidPin(newPassword) ||
            newPassword != confirmation ||
            currentPassword == newPassword
        ) return@withContext AuthResult.InvalidInput

        try {
            database.withTransaction {
                val securityDao = database.authSecurityStateDao()
                val auditDao = database.authAuditEventDao()
                val previous = securityDao.getState() ?: AuthSecurityStateEntity(
                    failedAttempts = 0,
                    windowStartedAtUtcMillis = 0L,
                    blockedUntilUtcMillis = null,
                    lastObservedTimeUtcMillis = 0L
                )
                val now = AuthSecurityPolicy.effectiveNow(
                    rawNow = clock.nowMillis(),
                    lastObserved = previous.lastObservedTimeUtcMillis
                )
                var state = previous.copy(lastObservedTimeUtcMillis = now)

                if (AuthSecurityPolicy.isBlocked(state, now)) {
                    securityDao.saveState(state)
                    auditDao.insert(
                        AuthAuditEventEntity(
                            eventType = "PASSWORD_CHANGE_BLOCKED",
                            userId = user.id,
                            occurredAtUtcMillis = now,
                            resultCode = "LOCKOUT_ACTIVE"
                        )
                    )
                    return@withTransaction AuthResult.Locked(
                        remainingMillis = (state.blockedUntilUtcMillis!! - now).coerceAtLeast(0L)
                    )
                }

                if (state.blockedUntilUtcMillis != null) {
                    state = AuthSecurityPolicy.clearFailures(state, now)
                }

                val currentPasswordChars = currentPassword.toCharArray()
                val currentMatches = PasswordHasher.verify(
                    password = currentPasswordChars,
                    salt = user.passwordSalt,
                    expectedHash = user.passwordHash,
                    scheme = user.passwordScheme,
                    iterations = user.passwordCost
                )
                currentPasswordChars.fill('\u0000')

                if (!currentMatches) {
                    val failed = AuthSecurityPolicy.recordFailure(state, now)
                    securityDao.saveState(failed)
                    auditDao.insert(
                        AuthAuditEventEntity(
                            eventType = "PASSWORD_CHANGE_FAILURE",
                            userId = user.id,
                            occurredAtUtcMillis = now,
                            resultCode = if (failed.blockedUntilUtcMillis != null) {
                                "LOCKOUT_STARTED"
                            } else {
                                "INVALID_CURRENT_PASSWORD"
                            }
                        )
                    )
                    if (failed.blockedUntilUtcMillis != null) {
                        return@withTransaction AuthResult.Locked(AuthSecurityPolicy.LOCKOUT_MILLIS)
                    }
                    return@withTransaction AuthResult.InvalidCredentials
                }

                val newSalt = PasswordHasher.newSalt()
                val newPasswordChars = newPassword.toCharArray()
                val newHash = try {
                    PasswordHasher.derive(newPasswordChars, newSalt)
                } catch (_: Exception) {
                    return@withTransaction AuthResult.Failure
                } finally {
                    newPasswordChars.fill('\u0000')
                }

                database.authUserDao().updatePassword(
                    id = user.id,
                    passwordHash = newHash,
                    passwordSalt = newSalt,
                    passwordScheme = PasswordHasher.SCHEME,
                    passwordCost = PasswordHasher.ITERATIONS,
                    updatedAtUtcMillis = now
                )
                securityDao.saveState(AuthSecurityPolicy.clearFailures(state, now))
                auditDao.insert(
                    AuthAuditEventEntity(
                        eventType = "PASSWORD_CHANGE_SUCCESS",
                        userId = user.id,
                        occurredAtUtcMillis = now,
                        resultCode = "SUCCESS"
                    )
                )
                AuthResult.Success(AuthUserSummary(user.id, user.displayName, user.loginNormalized))
            }
        } catch (_: Exception) {
            AuthResult.Failure
        }
    }

    suspend fun logout(): Boolean = withContext(Dispatchers.IO) {
        val currentUserId = AuthSession.user.value?.id
        AuthSession.clear()
        try {
            database.withTransaction {
                database.authAuditEventDao().insert(
                    AuthAuditEventEntity(
                        eventType = "LOGOUT",
                        userId = currentUserId,
                        occurredAtUtcMillis = clock.nowMillis(),
                        resultCode = "SUCCESS"
                    )
                )
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun normalizeLogin(value: String): String = value.trim().lowercase(Locale.ROOT)

    private fun isValidLogin(value: String): Boolean =
        value.length in 3..32 && value.all { it.isLetterOrDigit() || it == '.' || it == '_' || it == '-' }

    private fun isValidPin(value: String): Boolean =
        value.length == PIN_LENGTH && value.all { it in '0'..'9' }

    private companion object {
        const val PIN_LENGTH = 6
        val DUMMY_SALT = ByteArray(PasswordHasher.SALT_BYTES) { (it + 1).toByte() }
        val DUMMY_HASH = ByteArray(PasswordHasher.KEY_BITS / 8)
    }
}
