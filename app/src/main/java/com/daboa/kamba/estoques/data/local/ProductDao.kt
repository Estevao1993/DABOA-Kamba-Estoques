package com.daboa.kamba.estoques.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface ProductDao {
 @Query("SELECT * FROM stock_products ORDER BY id ASC")
 suspend fun listAllForBackup(): List<ProductEntity>
 @Query("SELECT * FROM stock_products WHERE is_active = 1 ORDER BY name_normalized ASC")
 suspend fun listActive(): List<ProductEntity>
 @Query("SELECT * FROM stock_products WHERE id = :id LIMIT 1")
 suspend fun findById(id: String): ProductEntity?
 @Query("SELECT * FROM stock_products WHERE code_normalized = :normalizedCode LIMIT 1")
 suspend fun findByNormalizedCode(normalizedCode: String): ProductEntity?
 @Query("SELECT * FROM stock_products WHERE is_active = 1 AND (instr(name_normalized, :query) > 0 OR instr(code_normalized, :query) > 0) ORDER BY name_normalized ASC")
 suspend fun search(query: String): List<ProductEntity>
 @Insert(onConflict = OnConflictStrategy.ABORT)
 suspend fun insert(product: ProductEntity)
 @Insert(onConflict = OnConflictStrategy.ABORT)
 suspend fun insertAllForRestore(products: List<ProductEntity>)
 @Query("DELETE FROM stock_products")
 suspend fun deleteAllForRestore()
 @Update
 suspend fun update(product: ProductEntity)
 @Query("UPDATE stock_products SET is_active = 0, updated_at_utc_millis = :updatedAtUtcMillis WHERE id = :id")
 suspend fun deactivate(id: String, updatedAtUtcMillis: Long): Int
}
