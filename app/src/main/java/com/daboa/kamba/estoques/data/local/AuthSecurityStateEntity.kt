package com.daboa.kamba.estoques.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "auth_security_state")
data class AuthSecurityStateEntity(
    @PrimaryKey
    val id: Int = 1,
    @ColumnInfo(name = "failed_attempts")
    val failedAttempts: Int,
    @ColumnInfo(name = "window_started_at_utc_millis")
    val windowStartedAtUtcMillis: Long,
    @ColumnInfo(name = "blocked_until_utc_millis")
    val blockedUntilUtcMillis: Long?,
    @ColumnInfo(name = "last_observed_time_utc_millis")
    val lastObservedTimeUtcMillis: Long
)
