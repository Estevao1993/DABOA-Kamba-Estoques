package com.daboa.kamba.estoques.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "auth_users",
    indices = [Index(value = ["login_normalized"], unique = true)]
)
data class AuthUserEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "display_name")
    val displayName: String,
    @ColumnInfo(name = "login_normalized")
    val loginNormalized: String,
    @ColumnInfo(name = "password_hash", typeAffinity = ColumnInfo.BLOB)
    val passwordHash: ByteArray,
    @ColumnInfo(name = "password_salt", typeAffinity = ColumnInfo.BLOB)
    val passwordSalt: ByteArray,
    @ColumnInfo(name = "password_scheme")
    val passwordScheme: String,
    @ColumnInfo(name = "password_cost")
    val passwordCost: Int,
    @ColumnInfo(name = "is_active")
    val isActive: Boolean,
    @ColumnInfo(name = "is_initial_admin")
    val isInitialAdmin: Boolean,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long
)
