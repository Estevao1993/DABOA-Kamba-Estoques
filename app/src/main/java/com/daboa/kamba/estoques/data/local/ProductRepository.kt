package com.daboa.kamba.estoques.data.local

import androidx.room.withTransaction
import com.daboa.kamba.estoques.domain.catalog.ProductNamePolicy
import java.util.UUID

sealed interface ProductResult {
 data class Success(val product: ProductEntity) : ProductResult
 data class Invalid(val message: String) : ProductResult
 data object DuplicateCode : ProductResult
 data object CategoryUnavailable : ProductResult
 data object NotFound : ProductResult
}

class ProductRepository(private val database: AppDatabase) {
 private val dao get() = database.productDao()
 private val categoryDao get() = database.categoryDao()
 suspend fun listActive(): List<ProductEntity> = dao.listActive()
 suspend fun search(query: String): List<ProductEntity> {
  val normalized = ProductNamePolicy.normalized(query)
  return if (normalized.isBlank()) dao.listActive() else dao.search(normalized)
 }
 suspend fun create(nameInput: String, codeInput: String, categoryId: String, baseUnit: String, quantityType: String, nowUtcMillis: Long = System.currentTimeMillis()): ProductResult {
  ProductNamePolicy.validateName(nameInput)?.let { return ProductResult.Invalid(it) }
  ProductNamePolicy.validateCode(codeInput)?.let { return ProductResult.Invalid(it) }
  if (baseUnit !in setOf("un", "kg", "g", "L", "mL", "m")) return ProductResult.Invalid("Seleciona uma unidade-base válida.")
  if (quantityType !in setOf("CONTAVEL", "MENSURAVEL")) return ProductResult.Invalid("Seleciona o tipo de quantidade.")
  if (quantityType == "CONTAVEL" && baseUnit != "un") return ProductResult.Invalid("Produtos contáveis devem usar a unidade-base un.")
  if (quantityType == "MENSURAVEL" && baseUnit == "un") return ProductResult.Invalid("Produtos mensuráveis devem usar kg, g, L, mL ou m.")
  val name = ProductNamePolicy.displayName(nameInput)
  val code = codeInput.trim().ifBlank { null }
  val normalizedCode = code?.let(ProductNamePolicy::normalized)
  return database.withTransaction {
   val category = categoryDao.findById(categoryId)
   if (category == null || !category.isActive) return@withTransaction ProductResult.CategoryUnavailable
   if (normalizedCode != null && dao.findByNormalizedCode(normalizedCode) != null) return@withTransaction ProductResult.DuplicateCode
   val product = ProductEntity(UUID.randomUUID().toString(), name, ProductNamePolicy.normalized(name), code, normalizedCode, categoryId, baseUnit, quantityType, true, nowUtcMillis, nowUtcMillis)
   dao.insert(product)
   ProductResult.Success(product)
  }
 }

 suspend fun update(
  id: String,
  nameInput: String,
  codeInput: String,
  categoryId: String,
  baseUnit: String,
  quantityType: String,
  nowUtcMillis: Long = System.currentTimeMillis()
 ): ProductResult {
  ProductNamePolicy.validateName(nameInput)?.let { return ProductResult.Invalid(it) }
  ProductNamePolicy.validateCode(codeInput)?.let { return ProductResult.Invalid(it) }
  if (baseUnit !in setOf("un", "kg", "g", "L", "mL", "m")) return ProductResult.Invalid("Seleciona uma unidade-base válida.")
  if (quantityType !in setOf("CONTAVEL", "MENSURAVEL")) return ProductResult.Invalid("Seleciona o tipo de quantidade.")
  if (quantityType == "CONTAVEL" && baseUnit != "un") return ProductResult.Invalid("Produtos contáveis devem usar a unidade-base un.")
  if (quantityType == "MENSURAVEL" && baseUnit == "un") return ProductResult.Invalid("Produtos mensuráveis devem usar kg, g, L, mL ou m.")
  val name = ProductNamePolicy.displayName(nameInput)
  val code = codeInput.trim().ifBlank { null }
  val normalizedCode = code?.let(ProductNamePolicy::normalized)
  return database.withTransaction {
   val current = dao.findById(id) ?: return@withTransaction ProductResult.NotFound
   if (!current.isActive) return@withTransaction ProductResult.Invalid("Produto desativado não pode ser editado.")
   val category = categoryDao.findById(categoryId)
   if (category == null || !category.isActive) return@withTransaction ProductResult.CategoryUnavailable
   if (normalizedCode != null) {
    val duplicate = dao.findByNormalizedCode(normalizedCode)
    if (duplicate != null && duplicate.id != id) return@withTransaction ProductResult.DuplicateCode
   }
   val updated = current.copy(
    name = name,
    nameNormalized = ProductNamePolicy.normalized(name),
    code = code,
    codeNormalized = normalizedCode,
    categoryId = categoryId,
    baseUnit = baseUnit,
    quantityType = quantityType,
    updatedAtUtcMillis = nowUtcMillis
   )
   dao.update(updated)
   ProductResult.Success(updated)
  }
 }

 suspend fun deactivate(id: String, nowUtcMillis: Long = System.currentTimeMillis()): ProductResult = database.withTransaction {
  val current = dao.findById(id) ?: return@withTransaction ProductResult.NotFound
  if (!current.isActive) return@withTransaction ProductResult.Success(current)
  dao.deactivate(id, nowUtcMillis)
  ProductResult.Success(current.copy(isActive = false, updatedAtUtcMillis = nowUtcMillis))
 }
}
