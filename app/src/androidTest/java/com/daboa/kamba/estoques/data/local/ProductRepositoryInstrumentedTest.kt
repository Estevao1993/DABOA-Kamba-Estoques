package com.daboa.kamba.estoques.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProductRepositoryInstrumentedTest {
 private lateinit var database: AppDatabase
 private lateinit var categories: CategoryRepository
 private lateinit var products: ProductRepository

 @Before fun setUp() {
  val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
  database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
  categories = CategoryRepository(database)
  products = ProductRepository(database)
 }
 @After fun tearDown() { database.close() }

 @Test fun createsProductWithActiveCategoryAndSearchesIt() = runBlocking {
  val category = categories.create("Alimentos") as CategoryResult.Success
  val result = products.create("Arroz integral", "SKU-001", category.category.id, "un", "CONTAVEL", 100L)
  assertTrue(result is ProductResult.Success)
  assertEquals(1, products.search("ARROZ").size)
  assertEquals("un", (result as ProductResult.Success).product.baseUnit)
 }

 @Test fun rejectsDuplicateCodeIgnoringCase() = runBlocking {
  val category = categories.create("Bebidas") as CategoryResult.Success
  assertTrue(products.create("Água", "ITEM-1", category.category.id, "un", "CONTAVEL") is ProductResult.Success)
  assertEquals(ProductResult.DuplicateCode, products.create("Água mineral", "item-1", category.category.id, "un", "CONTAVEL"))
 }

 @Test fun rejectsInactiveCategoryAndInvalidUnitCombination() = runBlocking {
  val category = categories.create("Limpeza") as CategoryResult.Success
  categories.deactivate(category.category.id)
  assertEquals(ProductResult.CategoryUnavailable, products.create("Detergente", "", category.category.id, "un", "CONTAVEL"))
  val active = categories.create("Consumíveis") as CategoryResult.Success
  assertTrue(products.create("Papel", "", active.category.id, "kg", "CONTAVEL") is ProductResult.Invalid)
 }

 @Test fun updatesProductFieldsAndAllowsKeepingItsOwnCode() = runBlocking {
  val category = categories.create("Alimentos") as CategoryResult.Success
  val created = products.create("Arroz", "SKU-10", category.category.id, "un", "CONTAVEL") as ProductResult.Success

  val result = products.update(
   created.product.id, "Arroz integral", "SKU-10", category.category.id, "un", "CONTAVEL", 200L
  )

  assertTrue(result is ProductResult.Success)
  val updated = (result as ProductResult.Success).product
  assertEquals("Arroz integral", updated.name)
  assertEquals("SKU-10", updated.code)
  assertEquals(200L, updated.updatedAtUtcMillis)
  assertEquals(1, products.search("integral").size)
 }

 @Test fun rejectsUpdatingProductToAnotherProductsCode() = runBlocking {
  val category = categories.create("Bebidas") as CategoryResult.Success
  val first = products.create("Água", "SKU-1", category.category.id, "un", "CONTAVEL") as ProductResult.Success
  products.create("Sumo", "SKU-2", category.category.id, "un", "CONTAVEL")

  val result = products.update(first.product.id, "Água mineral", "SKU-2", category.category.id, "un", "CONTAVEL")

  assertEquals(ProductResult.DuplicateCode, result)
  assertEquals("Água", database.productDao().findById(first.product.id)?.name)
 }

 @Test fun deactivationHidesProductButPreservesItsRecord() = runBlocking {
  val category = categories.create("Limpeza") as CategoryResult.Success
  val created = products.create("Detergente", "SKU-D", category.category.id, "un", "CONTAVEL") as ProductResult.Success

  val result = products.deactivate(created.product.id, 300L)

  assertTrue(result is ProductResult.Success)
  assertTrue(products.listActive().isEmpty())
  val persisted = database.productDao().findById(created.product.id)
  assertNotNull(persisted)
  assertFalse(persisted!!.isActive)
  assertEquals(300L, persisted.updatedAtUtcMillis)
 }
 @Test fun searchTreatsSqlWildcardsAsLiteralText() = runBlocking {
  val category = categories.create("Alimentos") as CategoryResult.Success
  products.create("Arroz 100% integral", "SKU_10", category.category.id, "un", "CONTAVEL")
  products.create("Arroz comum", "SKU-20", category.category.id, "un", "CONTAVEL")
  assertEquals(1, products.search("%").size)
  assertEquals(1, products.search("_").size)
  assertEquals(0, products.search("arroz%").size)
 }

 @Test fun rejectsEditingDeactivatedProductWithoutChangingStoredRecord() = runBlocking {
  val category = categories.create("Limpeza") as CategoryResult.Success
  val created = products.create("Detergente", "SKU-D2", category.category.id, "un", "CONTAVEL", 100L) as ProductResult.Success
  products.deactivate(created.product.id, 200L)
  val result = products.update(created.product.id, "Detergente novo", "SKU-D2", category.category.id, "un", "CONTAVEL", 300L)
  assertTrue(result is ProductResult.Invalid)
  val stored = database.productDao().findById(created.product.id)!!
  assertEquals("Detergente", stored.name)
  assertFalse(stored.isActive)
  assertEquals(200L, stored.updatedAtUtcMillis)
 }

}
