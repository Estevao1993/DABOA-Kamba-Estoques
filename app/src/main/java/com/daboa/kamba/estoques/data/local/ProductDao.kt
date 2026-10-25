package com.daboa.kamba.estoques.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface ProductDao {
 @Query("SELECT * FROM stock_products WHERE is_active = 1 ORDER BY name_normalized ASC")
 suspend fun listActive(): List<ProductEntity>
 @Query("SELECT * FROM stock_products WHERE id = :id LIMIT 1")
 suspend fun findById(id: String): ProductEntity?
 @Query("SELECT * FROM stock_products WHERE code_normalized = :normalizedCode LIMIT 1")
 suspend fun findByNormalizedCode(normalizedCode: String): ProductEntity?
 @Query("SELECT * FROM stock_products WHERE is_active = 1 AND (name_normalized LIKE '%' || :query || '%' OR code_normalized LIKE '%' || :query || '%') ORDER BY name_normalized ASC")
 suspend fun search(query: String): List<ProductEntity>
 @Insert(onConflict = OnConflictStrategy.ABORT)
 suspend fun insert(product: ProductEntity)
 @Update
 suspend fun update(product: ProductEntity)
 @Query("UPDATE stock_products SET is_active = 0, updated_at_utc_millis = :updatedAtUtcMillis WHERE id = :id")
 suspend fun deactivate(id: String, updatedAtUtcMillis: Long): Int
}
