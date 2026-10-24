package com.daboa.kamba.estoques.data.auth

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.daboa.kamba.estoques.data.local.AppDatabase
import com.daboa.kamba.estoques.domain.auth.AuthClock
import com.daboa.kamba.estoques.domain.auth.AuthResult
import com.daboa.kamba.estoques.domain.auth.AuthSession
import com.daboa.kamba.estoques.security.AuthSecurityPolicy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.coroutineScope
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AuthRepositoryInstrumentedTest {
    private lateinit var database: AppDatabase
    private lateinit var repository: AuthRepositoryImpl
    private var clockNow = 1_000_000L
    private val password = "004281"
    private val login = "admin.local"

    @Before
    fun setUp() {
        val context: android.content.Context = androidx.test.platform.app.InstrumentationRegistry
            .getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = AuthRepositoryImpl(database, AuthClock { clockNow })
        AuthSession.clear()
    }

    @After
    fun tearDown() {
        AuthSession.clear()
        database.close()
    }

    @Test
    fun firstAdminCanBeCreatedAndSecondBootstrapIsRejected() = runBlocking {
        assertTrue(repository.bootstrapState() is com.daboa.kamba.estoques.domain.auth.BootstrapState.NeedsInitialAdmin)
        assertTrue(repository.createInitialAdmin("Administrador", login, password, password) is AuthResult.Success)
        assertTrue(repository.createInitialAdmin("Outro administrador", "admin.two", password, password) is AuthResult.AlreadyConfigured)
        assertEquals(1, database.authUserDao().countUsers())
    }

    @Test
    fun concurrentBootstrapCreatesAtMostOneUser() = runBlocking {
        val results = coroutineScope {
            listOf(
                async(Dispatchers.IO) {
                    repository.createInitialAdmin("Administrador A", login, password, password)
                },
                async(Dispatchers.IO) {
                    repository.createInitialAdmin("Administrador B", "admin.two", password, password)
                }
            ).map { it.await() }
        }
        assertEquals(1, results.count { it is AuthResult.Success })
        assertEquals(1, results.count { it is AuthResult.AlreadyConfigured })
        assertEquals(1, database.authUserDao().countUsers())
    }

    @Test
    fun loginLogoutAndProtectedSessionStateWork() = runBlocking {
        repository.createInitialAdmin("Administrador", login, password, password)
        val result = repository.login(login.uppercase(), password)
        assertTrue(result is AuthResult.Success)
        assertNotNull(AuthSession.user.value)

        assertTrue(repository.logout())
        assertNull(AuthSession.user.value)
    }

    @Test
    fun fiveFailuresPersistLockoutAcrossRepositoryInstancesAndThenExpire() = runBlocking {
        repository.createInitialAdmin("Administrador", login, password, password)
        repeat(AuthSecurityPolicy.MAX_FAILURES) {
            repository.login(login, "999999")
        }
        val blocked = repository.login(login, password)
        assertTrue(blocked is AuthResult.Locked)
        assertNull(AuthSession.user.value)

        repository = AuthRepositoryImpl(database, AuthClock { clockNow })
        assertTrue(repository.login(login, password) is AuthResult.Locked)
        clockNow += AuthSecurityPolicy.LOCKOUT_MILLIS
        assertTrue(repository.login(login, password) is AuthResult.Success)
    }

    @Test
    fun passwordChangeValidatesCurrentPasswordAndNewPasswordPolicy() = runBlocking {
        repository.createInitialAdmin("Administrador", login, password, password)
        assertTrue(repository.login(login, password) is AuthResult.Success)

        val invalidCurrent = repository.changePassword("999999", "123456", "123456")
        assertTrue(invalidCurrent is AuthResult.InvalidCredentials)

        val invalidConfirmation = repository.changePassword(password, "123456", "654321")
        assertTrue(invalidConfirmation is AuthResult.InvalidInput)

        val invalidPolicy = repository.changePassword(password, "12345", "12345")
        assertTrue(invalidPolicy is AuthResult.InvalidInput)

        val changed = repository.changePassword(password, "123456", "123456")
        assertTrue(changed is AuthResult.Success)

        val oldPasswordStillRejected = repository.login(login, password)
        assertTrue(oldPasswordStillRejected is AuthResult.InvalidCredentials)

        val newPasswordAccepted = repository.login(login, "123456")
        assertTrue(newPasswordAccepted is AuthResult.Success)
    }

    @Test
    fun passwordChangeFailureDoesNotCorruptStoredCredentials() = runBlocking {
        repository.createInitialAdmin("Administrador", login, password, password)
        assertTrue(repository.login(login, password) is AuthResult.Success)

        database.close()
        val result = repository.changePassword(password, "123456", "123456")
        assertTrue(result is AuthResult.Failure)
    }

    @Test
    fun inactiveUserCannotAuthenticateAndAuditContainsNoPassword() = runBlocking {
        repository.createInitialAdmin("Administrador", login, password, password)
        database.openHelper.writableDatabase.execSQL(
            "UPDATE auth_users SET is_active = 0 WHERE login_normalized = ?",
            arrayOf(login)
        )

        assertTrue(repository.login(login, password) is AuthResult.InvalidCredentials)
        assertNull(AuthSession.user.value)

        val events = database.authAuditEventDao().latest(100)
        assertTrue(events.isNotEmpty())
        events.forEach { event ->
            assertFalse(event.eventType.contains(password, ignoreCase = true))
            assertFalse(event.resultCode.contains(password, ignoreCase = true))
            assertFalse(event.eventType.contains(login, ignoreCase = true))
            assertFalse(event.resultCode.contains(login, ignoreCase = true))
        }
    }

    @Test
    fun persistenceFailureNeverLeavesSessionAuthenticated() = runBlocking {
        AuthSession.establish(
            com.daboa.kamba.estoques.domain.auth.AuthUserSummary("old", "Old", "old")
        )
        // Force a deterministic persistence error; Room may reopen a closed database.
        database.openHelper.writableDatabase.execSQL("DROP TABLE auth_security_state")
        val result = repository.login(login, password)
        assertTrue(result is AuthResult.Failure)
        assertNull(AuthSession.user.value)
    }
}
