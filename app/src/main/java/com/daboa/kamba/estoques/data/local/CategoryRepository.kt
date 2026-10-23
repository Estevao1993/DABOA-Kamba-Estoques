package com.daboa.kamba.estoques.data.local

import androidx.room.withTransaction
import com.daboa.kamba.estoques.domain.catalog.CategoryNamePolicy
import java.util.UUID

sealed interface CategoryResult {
    data class Success(val category: CategoryEntity) : CategoryResult
    data class Invalid(val message: String) : CategoryResult
    data object DuplicateName : CategoryResult
    data object NotFound : CategoryResult
}

class CategoryRepository(private val database: AppDatabase) {
    private val dao get() = database.categoryDao()

    suspend fun listActive(): List<CategoryEntity> = dao.listActive()

    suspend fun search(query: String): List<CategoryEntity> {
        val normalized = CategoryNamePolicy.normalizedName(query)
        return if (normalized.isBlank()) dao.listActive() else dao.search(normalized)
    }

    suspend fun create(nameInput: String, nowUtcMillis: Long = System.currentTimeMillis()): CategoryResult {
        val error = CategoryNamePolicy.validate(nameInput)
        if (error != null) return CategoryResult.Invalid(error)
        val name = CategoryNamePolicy.displayName(nameInput)
        val normalized = CategoryNamePolicy.normalizedName(name)
        return database.withTransaction {
            if (dao.findByNormalizedName(normalized) != null) return@withTransaction CategoryResult.DuplicateName
            val category = CategoryEntity(
                id = UUID.randomUUID().toString(),
                name = name,
                nameNormalized = normalized,
                isActive = true,
                createdAtUtcMillis = nowUtcMillis,
                updatedAtUtcMillis = nowUtcMillis
            )
            dao.insert(category)
            CategoryResult.Success(category)
        }
    }

    suspend fun rename(id: String, nameInput: String, nowUtcMillis: Long = System.currentTimeMillis()): CategoryResult {
        val error = CategoryNamePolicy.validate(nameInput)
        if (error != null) return CategoryResult.Invalid(error)
        val name = CategoryNamePolicy.displayName(nameInput)
        val normalized = CategoryNamePolicy.normalizedName(name)
        return database.withTransaction {
            val current = dao.findById(id) ?: return@withTransaction CategoryResult.NotFound
            val duplicate = dao.findByNormalizedName(normalized)
            if (duplicate != null && duplicate.id != id) return@withTransaction CategoryResult.DuplicateName
            val updated = current.copy(name = name, nameNormalized = normalized, updatedAtUtcMillis = nowUtcMillis)
            dao.update(updated)
            CategoryResult.Success(updated)
        }
    }

    suspend fun deactivate(id: String, nowUtcMillis: Long = System.currentTimeMillis()): CategoryResult {
        return database.withTransaction {
            val current = dao.findById(id) ?: return@withTransaction CategoryResult.NotFound
            if (!current.isActive) return@withTransaction CategoryResult.Success(current)
            dao.deactivate(id, nowUtcMillis)
            CategoryResult.Success(current.copy(isActive = false, updatedAtUtcMillis = nowUtcMillis))
        }
    }
}
