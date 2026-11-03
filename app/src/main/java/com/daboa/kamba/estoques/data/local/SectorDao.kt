package com.daboa.kamba.estoques.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface SectorDao {
    @Query("SELECT * FROM stock_sectors ORDER BY id ASC")
    suspend fun listAllForBackup(): List<SectorEntity>

    @Query("SELECT * FROM stock_sectors WHERE is_active = 1 ORDER BY name_normalized ASC")
    suspend fun listActive(): List<SectorEntity>

    @Query("SELECT * FROM stock_sectors WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): SectorEntity?

    @Query("SELECT * FROM stock_sectors WHERE name_normalized = :normalizedName LIMIT 1")
    suspend fun findByNormalizedName(normalizedName: String): SectorEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(sector: SectorEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAllForRestore(sectors: List<SectorEntity>)

    @Query("DELETE FROM stock_sectors")
    suspend fun deleteAllForRestore()

    @Update
    suspend fun update(sector: SectorEntity)

    @Query("UPDATE stock_sectors SET is_active = 0, updated_at_utc_millis = :updatedAtUtcMillis WHERE id = :id")
    suspend fun deactivate(id: String, updatedAtUtcMillis: Long): Int

    @Query("SELECT * FROM stock_sectors WHERE is_active = 1 AND name_normalized LIKE '%' || :query || '%' ORDER BY name_normalized ASC")
    suspend fun search(query: String): List<SectorEntity>
}
