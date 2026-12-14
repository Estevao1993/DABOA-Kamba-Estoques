package com.daboa.kamba.roomv4v5prototype

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "auth_users", indices = [Index(value = ["login_normalized"], unique = true)])
data class AuthUserEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "display_name") val displayName: String,
    @ColumnInfo(name = "login_normalized") val loginNormalized: String,
    @ColumnInfo(name = "password_hash", typeAffinity = ColumnInfo.BLOB) val passwordHash: ByteArray,
    @ColumnInfo(name = "password_salt", typeAffinity = ColumnInfo.BLOB) val passwordSalt: ByteArray,
    @ColumnInfo(name = "password_scheme") val passwordScheme: String,
    @ColumnInfo(name = "password_cost") val passwordCost: Int,
    @ColumnInfo(name = "is_active") val isActive: Boolean,
    @ColumnInfo(name = "is_initial_admin") val isInitialAdmin: Boolean,
    @ColumnInfo(name = "created_at_utc_millis") val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis") val updatedAtUtcMillis: Long
)

@Entity(tableName = "auth_audit_events", indices = [Index(value = ["occurred_at_utc_millis"])])
data class AuthAuditEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "event_type") val eventType: String,
    @ColumnInfo(name = "user_id") val userId: String?,
    @ColumnInfo(name = "occurred_at_utc_millis") val occurredAtUtcMillis: Long,
    @ColumnInfo(name = "result_code") val resultCode: String
)

@Entity(tableName = "auth_security_state")
data class AuthSecurityStateEntity(
    @PrimaryKey val id: Int = 1,
    @ColumnInfo(name = "failed_attempts") val failedAttempts: Int,
    @ColumnInfo(name = "window_started_at_utc_millis") val windowStartedAtUtcMillis: Long,
    @ColumnInfo(name = "blocked_until_utc_millis") val blockedUntilUtcMillis: Long?,
    @ColumnInfo(name = "last_observed_time_utc_millis") val lastObservedTimeUtcMillis: Long
)

@Entity(tableName = "stock_categories", indices = [Index(value = ["name_normalized"], unique = true)])
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    @ColumnInfo(name = "name_normalized") val nameNormalized: String,
    @ColumnInfo(name = "is_active") val isActive: Boolean,
    @ColumnInfo(name = "created_at_utc_millis") val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis") val updatedAtUtcMillis: Long
)

@Entity(tableName = "stock_sectors", indices = [Index(value = ["name_normalized"], unique = true)])
data class SectorEntity(
    @PrimaryKey val id: String,
    val name: String,
    @ColumnInfo(name = "name_normalized") val nameNormalized: String,
    @ColumnInfo(name = "is_active") val isActive: Boolean,
    @ColumnInfo(name = "created_at_utc_millis") val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis") val updatedAtUtcMillis: Long
)

@Entity(
    tableName = "stock_products",
    foreignKeys = [ForeignKey(entity = CategoryEntity::class, parentColumns = ["id"], childColumns = ["category_id"], onDelete = ForeignKey.RESTRICT, onUpdate = ForeignKey.RESTRICT)],
    indices = [Index(value = ["category_id"]), Index(value = ["name_normalized"]), Index(value = ["code_normalized"], unique = true)]
)
data class ProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    @ColumnInfo(name = "name_normalized") val nameNormalized: String,
    val code: String?,
    @ColumnInfo(name = "code_normalized") val codeNormalized: String?,
    @ColumnInfo(name = "category_id") val categoryId: String,
    @ColumnInfo(name = "base_unit") val baseUnit: String,
    @ColumnInfo(name = "quantity_type") val quantityType: String,
    @ColumnInfo(name = "is_active") val isActive: Boolean,
    @ColumnInfo(name = "created_at_utc_millis") val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis") val updatedAtUtcMillis: Long
)
