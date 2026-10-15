package com.daboa.kamba.estoques.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "auth_audit_events",
    indices = [Index(value = ["occurred_at_utc_millis"])]
)
data class AuthAuditEventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "event_type")
    val eventType: String,
    @ColumnInfo(name = "user_id")
    val userId: String?,
    @ColumnInfo(name = "occurred_at_utc_millis")
    val occurredAtUtcMillis: Long,
    @ColumnInfo(name = "result_code")
    val resultCode: String
)
