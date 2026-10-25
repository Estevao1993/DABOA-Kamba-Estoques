package com.daboa.kamba.estoques.data.local

import androidx.room.withTransaction
import com.daboa.kamba.estoques.domain.catalog.SectorNamePolicy
import java.util.UUID

sealed interface SectorResult {
    data class Success(val sector: SectorEntity) : SectorResult
    data class Invalid(val message: String) : SectorResult
    data object DuplicateName : SectorResult
    data object NotFound : SectorResult
}

class SectorRepository(private val database: AppDatabase) {
    private val dao get() = database.sectorDao()

    suspend fun listActive(): List<SectorEntity> = dao.listActive()

    suspend fun search(query: String): List<SectorEntity> {
        val normalized = SectorNamePolicy.normalizedName(query)
        return if (normalized.isBlank()) dao.listActive() else dao.search(normalized)
    }

    suspend fun create(nameInput: String, nowUtcMillis: Long = System.currentTimeMillis()): SectorResult {
        val error = SectorNamePolicy.validate(nameInput)
        if (error != null) return SectorResult.Invalid(error)
        val name = SectorNamePolicy.displayName(nameInput)
        val normalized = SectorNamePolicy.normalizedName(name)
        return database.withTransaction {
            if (dao.findByNormalizedName(normalized) != null) return@withTransaction SectorResult.DuplicateName
            val sector = SectorEntity(
                id = UUID.randomUUID().toString(),
                name = name,
                nameNormalized = normalized,
                isActive = true,
                createdAtUtcMillis = nowUtcMillis,
                updatedAtUtcMillis = nowUtcMillis
            )
            dao.insert(sector)
            SectorResult.Success(sector)
        }
    }

    suspend fun rename(id: String, nameInput: String, nowUtcMillis: Long = System.currentTimeMillis()): SectorResult {
        val error = SectorNamePolicy.validate(nameInput)
        if (error != null) return SectorResult.Invalid(error)
        val name = SectorNamePolicy.displayName(nameInput)
        val normalized = SectorNamePolicy.normalizedName(name)
        return database.withTransaction {
            val current = dao.findById(id) ?: return@withTransaction SectorResult.NotFound
            val duplicate = dao.findByNormalizedName(normalized)
            if (duplicate != null && duplicate.id != id) return@withTransaction SectorResult.DuplicateName
            val updated = current.copy(name = name, nameNormalized = normalized, updatedAtUtcMillis = nowUtcMillis)
            dao.update(updated)
            SectorResult.Success(updated)
        }
    }

    suspend fun deactivate(id: String, nowUtcMillis: Long = System.currentTimeMillis()): SectorResult =
        database.withTransaction {
            val current = dao.findById(id) ?: return@withTransaction SectorResult.NotFound
            if (!current.isActive) return@withTransaction SectorResult.Success(current)
            dao.deactivate(id, nowUtcMillis)
            SectorResult.Success(current.copy(isActive = false, updatedAtUtcMillis = nowUtcMillis))
        }
}
