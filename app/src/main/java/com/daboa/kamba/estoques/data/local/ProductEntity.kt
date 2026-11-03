package com.daboa.kamba.estoques.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "stock_products", foreignKeys = [ForeignKey(entity = CategoryEntity::class, parentColumns = ["id"], childColumns = ["category_id"], onDelete = ForeignKey.RESTRICT, onUpdate = ForeignKey.RESTRICT)], indices = [Index(value = ["category_id"]), Index(value = ["name_normalized"]), Index(value = ["code_normalized"], unique = true)])
data class ProductEntity(
 @PrimaryKey val id: String,
 @ColumnInfo(name = "name") val name: String,
 @ColumnInfo(name = "name_normalized") val nameNormalized: String,
 @ColumnInfo(name = "code") val code: String?,
 @ColumnInfo(name = "code_normalized") val codeNormalized: String?,
 @ColumnInfo(name = "category_id") val categoryId: String,
 @ColumnInfo(name = "base_unit") val baseUnit: String,
 @ColumnInfo(name = "quantity_type") val quantityType: String,
 @ColumnInfo(name = "is_active") val isActive: Boolean,
 @ColumnInfo(name = "created_at_utc_millis") val createdAtUtcMillis: Long,
 @ColumnInfo(name = "updated_at_utc_millis") val updatedAtUtcMillis: Long
)
