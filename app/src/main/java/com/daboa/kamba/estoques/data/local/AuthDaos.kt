package com.daboa.kamba.estoques.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface AuthUserDao {
    @Query("SELECT COUNT(*) FROM auth_users")
    suspend fun countUsers(): Int

    @Query("SELECT * FROM auth_users ORDER BY id ASC")
    suspend fun listAllForBackup(): List<AuthUserEntity>

    @Query("SELECT * FROM auth_users WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): AuthUserEntity?

    @Query("SELECT * FROM auth_users WHERE login_normalized = :normalizedLogin LIMIT 1")
    suspend fun findByNormalizedLogin(normalizedLogin: String): AuthUserEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: AuthUserEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAllForRestore(users: List<AuthUserEntity>)

    @Query("DELETE FROM auth_users")
    suspend fun deleteAllForRestore()

    @Query(
        "UPDATE auth_users SET password_hash = :passwordHash, password_salt = :passwordSalt, " +
            "password_scheme = :passwordScheme, password_cost = :passwordCost, " +
            "updated_at_utc_millis = :updatedAtUtcMillis WHERE id = :id"
    )
    suspend fun updatePassword(
        id: String,
        passwordHash: ByteArray,
        passwordSalt: ByteArray,
        passwordScheme: String,
        passwordCost: Int,
        updatedAtUtcMillis: Long
    )
}

@Dao
interface AuthAuditEventDao {
    @Insert
    suspend fun insert(event: AuthAuditEventEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAllForRestore(events: List<AuthAuditEventEntity>)

    @Query("DELETE FROM auth_audit_events")
    suspend fun deleteAllForRestore()

    @Query("SELECT * FROM auth_audit_events ORDER BY id ASC")
    suspend fun listAllForBackup(): List<AuthAuditEventEntity>

    @Query("SELECT * FROM auth_audit_events ORDER BY occurred_at_utc_millis DESC LIMIT :limit")
    suspend fun latest(limit: Int): List<AuthAuditEventEntity>
}

@Dao
interface AuthSecurityStateDao {
    @Query("SELECT * FROM auth_security_state WHERE id = 1 LIMIT 1")
    suspend fun getState(): AuthSecurityStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveState(state: AuthSecurityStateEntity)
}
