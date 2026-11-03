package com.daboa.kamba.estoques.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface CategoryDao {
    @Query("SELECT * FROM stock_categories ORDER BY id ASC")
    suspend fun listAllForBackup(): List<CategoryEntity>

    @Query("SELECT * FROM stock_categories WHERE is_active = 1 ORDER BY name_normalized ASC")
    suspend fun listActive(): List<CategoryEntity>

    @Query("SELECT * FROM stock_categories WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): CategoryEntity?

    @Query("SELECT * FROM stock_categories WHERE name_normalized = :normalizedName LIMIT 1")
    suspend fun findByNormalizedName(normalizedName: String): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(category: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAllForRestore(categories: List<CategoryEntity>)

    @Query("DELETE FROM stock_categories")
    suspend fun deleteAllForRestore()

    @Update
    suspend fun update(category: CategoryEntity)

    @Query("UPDATE stock_categories SET is_active = 0, updated_at_utc_millis = :updatedAtUtcMillis WHERE id = :id")
    suspend fun deactivate(id: String, updatedAtUtcMillis: Long): Int

    @Query("SELECT * FROM stock_categories WHERE is_active = 1 AND name_normalized LIKE '%' || :query || '%' ORDER BY name_normalized ASC")
    suspend fun search(query: String): List<CategoryEntity>
}
